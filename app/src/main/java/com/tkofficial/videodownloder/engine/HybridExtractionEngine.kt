package com.tkofficial.videodownloder.engine

import android.content.Context
import androidx.annotation.Keep
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.tkofficial.videodownloder.models.AnalyzedMedia
import com.tkofficial.videodownloder.models.MediaFormatOption
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class LocalDownloadProgress(
    val stage: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val etaSeconds: Long
)

data class LocalDownloadOutcome(
    val ok: Boolean,
    val filePath: String? = null,
    val bytesWritten: Long = 0L,
    val errorCode: String? = null,
    val errorMessage: String? = null
)

/**
 * Retained explicitly so R8/ProGuard never strips or renames the Chaquopy callback method
 * invoked from Python during download progress updates.
 */
@Keep
class LocalProgressBridge(
    private val onEmit: (String) -> Unit
) {
    @Keep
    @Suppress("unused")
    fun emit(jsonStr: String) {
        runCatching { onEmit(jsonStr) }
    }
}

/**
 * Bridge between Kotlin and the embedded Chaquopy Python 3.11 + yt-dlp + certifi engine,
 * with automatic pure-Kotlin [KotlinDirectExtractor] and multi-profile OkHttp CDN fallbacks.
 */
class HybridExtractionEngine(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    val cookieVault: CookieVault
) {
    private val appContext: Context = context.applicationContext ?: context
    private val startLock = Any()
    private val kotlinDirectExtractor = KotlinDirectExtractor(okHttpClient, cookieVault)

    @Volatile
    private var pythonInitFailedAtMs: Long = 0L

    @Volatile
    private var pythonInitError: String? = null

    fun isPythonRuntimeAvailable(): Boolean = runCatching {
        ensurePythonStarted()
        true
    }.getOrDefault(false)

    private fun ensurePythonStarted(): Python {
        if (!Python.isStarted()) {
            synchronized(startLock) {
                if (!Python.isStarted()) {
                    val now = System.currentTimeMillis()
                    val lastFail = pythonInitFailedAtMs
                    if (lastFail > 0L && now - lastFail < PYTHON_RETRY_COOLDOWN_MS) {
                        throw IllegalStateException(pythonInitError ?: "VIP API is temporarily unavailable")
                    }
                    try {
                        Python.start(AndroidPlatform(appContext))
                        pythonInitFailedAtMs = 0L
                        pythonInitError = null
                    } catch (t: Throwable) {
                        pythonInitFailedAtMs = now
                        pythonInitError = LogSanitizer.sanitize(t.localizedMessage ?: t.javaClass.simpleName)
                        throw t
                    }
                }
            }
        }
        return Python.getInstance()
    }

    private fun unescapeUrl(raw: String): String = KotlinDirectExtractor.decodeJsonUrl(raw)

    suspend fun analyze(url: String): Result<AnalyzedMedia> = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        val (safe, reason) = KotlinDirectExtractor.validatePublicHttpsUrl(trimmed, resolveDns = true)
        if (!safe) {
            return@withContext Result.failure(IllegalArgumentException("INVALID_URL: $reason"))
        }

        var pythonFailure: Throwable? = null
        val pythonResult: AnalyzedMedia? = try {
            val py = ensurePythonStarted()
            val module = py.getModule("downloader")
            val jsonStr = cookieVault.withTempCookieFile { cookieFile ->
                module.callAttr("fetch_info", trimmed, cookieFile?.absolutePath)?.toString().orEmpty()
            }
            if (jsonStr.isBlank()) {
                pythonFailure = IllegalStateException("ENGINE_OUTDATED: Empty response from VIP API.")
                null
            } else {
                val parsed = parseFetchInfoJson(trimmed, jsonStr)
                if (parsed.isSuccess) {
                    parsed.getOrNull()
                } else {
                    pythonFailure = parsed.exceptionOrNull()
                    null
                }
            }
        } catch (t: Throwable) {
            pythonFailure = t
            null
        }

        if (pythonResult != null && pythonResult.options.isNotEmpty()) {
            return@withContext Result.success(pythonResult)
        }

        val pyErrMsg = pythonFailure?.localizedMessage.orEmpty()
        if (pyErrMsg.startsWith("INVALID_URL:") || pyErrMsg.startsWith("DRM_PROTECTED:")) {
            return@withContext Result.failure(
                pythonFailure ?: IllegalStateException("FORMAT_UNAVAILABLE: Media cannot be extracted.")
            )
        }

        // Automatic pure-Kotlin fallback (handles direct media, YouTube oEmbed/thumbs, OG/HTML5/social JSON)
        val fallbackResult = kotlinDirectExtractor.extract(trimmed)
        if (fallbackResult.isSuccess) {
            return@withContext fallbackResult
        }

        val bestError = pythonFailure ?: fallbackResult.exceptionOrNull()
            ?: IllegalStateException("FORMAT_UNAVAILABLE: Unable to extract media from this URL.")
        Result.failure(bestError)
    }

    fun parseFetchInfoJson(sourceUrl: String, rawJson: String): Result<AnalyzedMedia> = runCatching {
        val obj = JSONObject(rawJson)
        if (!obj.optBoolean("ok", false)) {
            val code = obj.optString("errorCode", "FORMAT_UNAVAILABLE")
            val err = if (code == "DRM_PROTECTED") {
                "This video is protected and cannot be downloaded."
            } else {
                LogSanitizer.sanitize(obj.optString("error", "Unable to extract media"))
            }
            error("$code: $err")
        }

        val title = FormatUtils.cleanDisplayTitle(obj.optString("title", "VD Player Media"))
        val platform = obj.optString("platform", FormatUtils.extractHost(sourceUrl))
        val thumb = obj.optString("thumbnailUrl").takeIf { it.isNotBlank() }?.let(::unescapeUrl)
        val durationMs = obj.optLong("durationMs", 0L).takeIf { it > 0L }
        val notes = obj.optString("analysisNotes").takeIf { it.isNotBlank() }

        val fmtArray = obj.optJSONArray("formats")
        val options = mutableListOf<MediaFormatOption>()
        if (fmtArray != null) {
            for (i in 0 until fmtArray.length()) {
                val f = fmtArray.optJSONObject(i) ?: continue
                val fid = f.optString("id").trim()
                if (fid.isBlank()) continue
                val label = f.optString("label", "Media")
                val quality = f.optString("quality", "HD")
                val mime = f.optString("mimeType", "video/mp4")
                val size = f.optLong("estimatedBytes", -1L)
                val requiresMerge = f.optBoolean("requiresMerge", false)
                val targetHeight = f.optInt("height", 0).coerceAtLeast(0)
                val mediaKind = f.optString("mediaKind", "").ifBlank {
                    when {
                        mime.startsWith("image/") || fid.startsWith("img::") -> "image"
                        mime.startsWith("audio/") -> "audio"
                        else -> "video"
                    }
                }
                val directUrl = f.optString("directUrl").takeIf { it.isNotBlank() }?.let(::unescapeUrl)
                val audioDirectUrl = f.optString("audioDirectUrl").takeIf { it.isNotBlank() }?.let(::unescapeUrl)
                val userAgent = f.optString("userAgent").takeIf { it.isNotBlank() }

                val encodedUrl = encodeLocalFormatSpec(
                    sourceUrl = sourceUrl,
                    formatId = fid,
                    requiresMerge = requiresMerge,
                    directUrl = directUrl,
                    targetHeight = targetHeight,
                    mediaKind = mediaKind,
                    audioDirectUrl = audioDirectUrl,
                    userAgent = userAgent
                )
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = label,
                        downloadUrl = encodedUrl,
                        mimeType = mime,
                        quality = quality,
                        estimatedBytes = size,
                        supportsRange = false
                    )
                )
            }
        }
        if (options.isEmpty()) {
            error("FORMAT_UNAVAILABLE: No downloadable formats were found.")
        }

        val first = options.first()
        AnalyzedMedia(
            sourceUrl = sourceUrl,
            title = title,
            platform = platform,
            thumbnailUrl = thumb,
            durationMs = durationMs,
            totalBytes = first.estimatedBytes,
            mimeType = first.mimeType,
            mediaCategory = FormatUtils.classifyMimeType(first.mimeType, title),
            supportsRange = false,
            options = options,
            analysisNotes = notes
        )
    }

    /**
     * Downloads media via the built-in Chaquopy yt-dlp engine, remuxes split H.264/HEVC+AAC
     * tracks natively via Android [MediaMuxerProcessor], falls back to OkHttp CDN profiles
     * if Python fails and a direct stream URL exists, and cleans up temporary staging files.
     */
    suspend fun downloadLocalEngine(
        spec: LocalEngineFormatSpec,
        finalTargetFile: File,
        maxRateBytesPerSec: Long,
        cancelFlagFile: File,
        onProgress: (LocalDownloadProgress) -> Unit
    ): LocalDownloadOutcome = withContext(Dispatchers.IO) {
        val maxDownloadedSeen = AtomicLong(0L)
        val maxTotalSeen = AtomicLong(0L)
        val stagingDir = StoragePreflight.getStagingDir(appContext)
        if (!StoragePreflight.hasEnoughSpace(stagingDir, 0L)) {
            return@withContext LocalDownloadOutcome(
                ok = false,
                errorCode = "STORAGE_FULL",
                errorMessage = "Insufficient free storage space."
            )
        }

        // Direct image/binary URLs & InnerTube direct streams: redirect-safe OkHttp first, then Python fallback
        if (spec.formatId.startsWith("img::") ||
            spec.formatId.startsWith("direct_url::") ||
            spec.formatId.startsWith("it_direct::") ||
            spec.formatId.startsWith("it_mux::")
        ) {
            // Adaptive InnerTube H.264/HEVC video + AAC audio remux (guaranteed sound!)
            if (spec.formatId.startsWith("it_mux::") && !spec.directUrl.isNullOrBlank() && !spec.audioDirectUrl.isNullOrBlank()) {
                val ts = System.currentTimeMillis()
                val vStage = File(stagingDir, "it_v_$ts.mp4")
                val aStage = File(stagingDir, "it_a_$ts.m4a")
                val vRes = downloadWithCdnProfiles(
                    rawUrl = spec.directUrl,
                    destFile = vStage,
                    cancelFlagFile = cancelFlagFile,
                    onProgress = onProgress,
                    customUserAgent = spec.userAgent
                )
                if (!vRes.ok || cancelFlagFile.exists()) {
                    runCatching { vStage.delete() }
                    return@withContext vRes
                }
                val aRes = downloadWithCdnProfiles(
                    rawUrl = spec.audioDirectUrl,
                    destFile = aStage,
                    cancelFlagFile = cancelFlagFile,
                    onProgress = null,
                    customUserAgent = spec.userAgent
                )
                if (!aRes.ok || cancelFlagFile.exists()) {
                    runCatching { vStage.delete() }
                    runCatching { aStage.delete() }
                    return@withContext aRes
                }
                onProgress(LocalDownloadProgress("MERGING", vStage.length() + aStage.length(), vStage.length() + aStage.length(), 0L, 0L))
                finalTargetFile.parentFile?.mkdirs()
                val muxResult = MediaMuxerProcessor.muxVideoAndAudio(vStage, aStage, finalTargetFile)
                runCatching { vStage.delete() }
                runCatching { aStage.delete() }
                return@withContext muxResult.fold(
                    onSuccess = {
                        LocalDownloadOutcome(
                            ok = true,
                            filePath = it.absolutePath,
                            bytesWritten = it.length()
                        )
                    },
                    onFailure = { err ->
                        LocalDownloadOutcome(
                            ok = false,
                            errorCode = "FORMAT_UNAVAILABLE",
                            errorMessage = LogSanitizer.sanitize(err.localizedMessage ?: "Mux failed")
                        )
                    }
                )
            }

            val targetUrl = spec.directUrl ?: spec.formatId.substringAfter("::")
            val okHttpRes = downloadWithCdnProfiles(
                rawUrl = targetUrl,
                destFile = finalTargetFile,
                cancelFlagFile = cancelFlagFile,
                onProgress = onProgress,
                customUserAgent = spec.userAgent
            )
            if (okHttpRes.ok || cancelFlagFile.exists()) return@withContext okHttpRes

            val pyFallback = try {
                val py = ensurePythonStarted()
                val module = py.getModule("downloader")
                val referer = inferCdnReferer(targetUrl)
                val resJson = cookieVault.withTempCookieFile { cookieFile ->
                    module.callAttr(
                        "download_image_fallback",
                        targetUrl,
                        finalTargetFile.absolutePath,
                        referer,
                        cookieFile?.absolutePath,
                        spec.userAgent
                    )?.toString().orEmpty()
                }
                if (resJson.isBlank()) {
                    null
                } else {
                    val obj = JSONObject(resJson)
                    if (obj.optBoolean("ok", false) && finalTargetFile.exists() && finalTargetFile.length() > 0L) {
                        LocalDownloadOutcome(
                            ok = true,
                            filePath = finalTargetFile.absolutePath,
                            bytesWritten = finalTargetFile.length()
                        )
                    } else {
                        LocalDownloadOutcome(
                            ok = false,
                            errorCode = "FORMAT_UNAVAILABLE",
                            errorMessage = LogSanitizer.sanitize(obj.optString("error", okHttpRes.errorMessage ?: "Download failed"))
                        )
                    }
                }
            } catch (t: Throwable) {
                LocalDownloadOutcome(
                    ok = false,
                    errorCode = "FORMAT_UNAVAILABLE",
                    errorMessage = LogSanitizer.sanitize(t.localizedMessage ?: okHttpRes.errorMessage ?: "Download failed")
                )
            }
            return@withContext pyFallback ?: okHttpRes
        }

        val bridge = LocalProgressBridge { jsonStr ->
            val o = JSONObject(jsonStr)
            val dl = o.optLong("downloadedBytes", 0L)
            val tot = o.optLong("totalBytes", 0L)
            val curDl = maxDownloadedSeen.accumulateAndGet(dl) { prev, next -> if (next > prev) next else prev }
            val curTot = maxTotalSeen.accumulateAndGet(tot) { prev, next -> if (next > prev) next else prev }
            onProgress(
                LocalDownloadProgress(
                    stage = o.optString("stage", "DOWNLOADING"),
                    downloadedBytes = curDl,
                    totalBytes = curTot,
                    speedBytesPerSec = o.optLong("speedBytesPerSec", 0L),
                    etaSeconds = o.optLong("etaSeconds", -1L)
                )
            )
        }

        fun runPythonDownload(forceProgressive: Boolean): Pair<LocalDownloadOutcome, Boolean> {
            return try {
                val py = ensurePythonStarted()
                val module = py.getModule("downloader")
                val pyBridge: PyObject = PyObject.fromJava(bridge)
                val resultJson = cookieVault.withTempCookieFile { cookieFile ->
                    module.callAttr(
                        "download_media",
                        spec.sourceUrl,
                        stagingDir.absolutePath,
                        spec.formatId,
                        pyBridge,
                        cookieFile?.absolutePath,
                        maxRateBytesPerSec,
                        cancelFlagFile.absolutePath,
                        if (forceProgressive) false else spec.requiresMerge,
                        null,
                        spec.targetHeight,
                        forceProgressive,
                        spec.mediaKind
                    )?.toString().orEmpty()
                }
                if (resultJson.isBlank()) {
                    LocalDownloadOutcome(
                        ok = false,
                        errorCode = "FORMAT_UNAVAILABLE",
                        errorMessage = "Empty response from VIP API."
                    ) to false
                } else {
                    val obj = JSONObject(resultJson)
                    if (!obj.optBoolean("ok", false)) {
                        val code = obj.optString("errorCode", "FORMAT_UNAVAILABLE")
                        val cleanMsg = if (code == "DRM_PROTECTED") {
                            "This video is protected and cannot be downloaded."
                        } else {
                            LogSanitizer.sanitize(obj.optString("error", "Download failed"))
                        }
                        LocalDownloadOutcome(
                            ok = false,
                            errorCode = code,
                            errorMessage = cleanMsg
                        ) to false
                    } else {
                        finalTargetFile.parentFile?.mkdirs()
                        if (obj.optBoolean("needsMux", false)) {
                            val vFile = File(obj.optString("videoPath"))
                            val aFile = File(obj.optString("audioPath"))
                            onProgress(
                                LocalDownloadProgress("MERGING", maxDownloadedSeen.get(), maxTotalSeen.get(), 0L, 0L)
                            )
                            val muxResult = MediaMuxerProcessor.muxVideoAndAudio(vFile, aFile, finalTargetFile)
                            runCatching { vFile.delete() }
                            runCatching { aFile.delete() }
                            muxResult.fold(
                                onSuccess = {
                                    LocalDownloadOutcome(
                                        ok = true,
                                        filePath = it.absolutePath,
                                        bytesWritten = it.length()
                                    ) to false
                                },
                                onFailure = { err ->
                                    LocalDownloadOutcome(
                                        ok = false,
                                        errorCode = "FORMAT_UNAVAILABLE",
                                        errorMessage = LogSanitizer.sanitize(err.localizedMessage ?: "Mux failed")
                                    ) to true
                                }
                            )
                        } else {
                            val outFile = File(obj.optString("filePath"))
                            if (finalTargetFile.exists()) finalTargetFile.delete()
                            if (!outFile.renameTo(finalTargetFile)) {
                                outFile.inputStream().use { input ->
                                    finalTargetFile.outputStream().buffered(256 * 1024).use { output ->
                                        input.copyTo(output, bufferSize = 256 * 1024)
                                    }
                                }
                                outFile.delete()
                            }
                            LocalDownloadOutcome(
                                ok = true,
                                filePath = finalTargetFile.absolutePath,
                                bytesWritten = finalTargetFile.length()
                            ) to false
                        }
                    }
                }
            } catch (t: Throwable) {
                LocalDownloadOutcome(
                    ok = false,
                    errorCode = "FORMAT_UNAVAILABLE",
                    errorMessage = LogSanitizer.sanitize(t.localizedMessage ?: "VIP API error")
                ) to false
            }
        }

        val (firstOutcome, shouldRetryProgressive) = runPythonDownload(forceProgressive = false)
        if (firstOutcome.ok || cancelFlagFile.exists()) return@withContext firstOutcome

        // If native muxing failed (e.g., server returned incompatible video codec), retry combined video+audio MP4
        val pyOutcome = if (shouldRetryProgressive && spec.requiresMerge && !spec.mediaKind.equals("audio", true)) {
            runPythonDownload(forceProgressive = true).first
        } else {
            firstOutcome
        }
        if (pyOutcome.ok || cancelFlagFile.exists()) return@withContext pyOutcome

        // Fallback to direct progressive URL via OkHttp ONLY when it is NOT a silent video-only track
        val directFallback = if (!spec.requiresMerge) {
            spec.directUrl?.takeIf { d ->
                val lower = d.lowercase(Locale.US)
                d.isNotBlank() && !lower.contains(".m3u8") && !lower.contains(".mpd")
            }
        } else {
            null
        }
        if (directFallback != null) {
            val directOutcome = downloadWithCdnProfiles(
                rawUrl = directFallback,
                destFile = finalTargetFile,
                cancelFlagFile = cancelFlagFile,
                onProgress = onProgress
            )
            if (directOutcome.ok) return@withContext directOutcome
        }

        pyOutcome
    }

    /** Multi-profile redirect-safe OkHttp CDN retry (CUSTOM -> BROWSER -> MOBILE -> DESKTOP_NO_REF -> CRAWLER). */
    fun downloadWithCdnProfiles(
        rawUrl: String,
        destFile: File,
        cancelFlagFile: File? = null,
        onProgress: ((LocalDownloadProgress) -> Unit)? = null,
        customUserAgent: String? = null
    ): LocalDownloadOutcome {
        val url = unescapeUrl(rawUrl)
        val (safe, reason) = KotlinDirectExtractor.validatePublicHttpsUrl(url, resolveDns = true)
        if (!safe) {
            return LocalDownloadOutcome(ok = false, errorCode = "INVALID_URL", errorMessage = reason)
        }

        val referer = inferCdnReferer(url)
        val profiles = buildList {
            if (!customUserAgent.isNullOrBlank()) {
                add(Triple(customUserAgent, "*/*", referer))
            }
            add(Triple(resolveCdnUserAgent(url), "*/*", referer))
            add(Triple(MOBILE_UA, "*/*", referer))
            add(Triple(DESKTOP_UA, "*/*", null))
            add(Triple(CRAWLER_UA, "*/*", null))
        }
        val client = KotlinDirectExtractor.buildRedirectSafeClient(okHttpClient, cookieVault)
            .newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        var lastError = "CDN request failed"
        for ((ua, accept, ref) in profiles) {
            if (cancelFlagFile?.exists() == true) {
                return LocalDownloadOutcome(ok = false, errorCode = "CANCELLED", errorMessage = "Cancelled")
            }
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", ua)
                .header("Accept", accept)
                .header("Accept-Language", "en-US,en;q=0.9")
                .apply {
                    if (!ref.isNullOrBlank()) header("Referer", ref)
                }
                .build()
            try {
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val ctype = resp.header("Content-Type").orEmpty()
                        if (!ctype.contains("text/html", ignoreCase = true)) {
                            destFile.parentFile?.mkdirs()
                            val totalBytes = resp.body?.contentLength() ?: -1L
                            var written = 0L
                            val startedAt = System.currentTimeMillis()
                            var lastEmit = 0L
                            val buf = ByteArray(256 * 1024)
                            resp.body?.byteStream()?.use { input ->
                                destFile.outputStream().buffered(256 * 1024).use { output ->
                                    while (true) {
                                        if (cancelFlagFile?.exists() == true) {
                                            runCatching { destFile.delete() }
                                            return LocalDownloadOutcome(
                                                ok = false,
                                                errorCode = "CANCELLED",
                                                errorMessage = "Cancelled"
                                            )
                                        }
                                        val read = input.read(buf)
                                        if (read == -1) break
                                        output.write(buf, 0, read)
                                        written += read
                                        val now = System.currentTimeMillis()
                                        if (onProgress != null && now - lastEmit >= 500L) {
                                            lastEmit = now
                                            val elapsedSec = ((now - startedAt).coerceAtLeast(1L)) / 1000.0
                                            val speed = (written / elapsedSec).toLong()
                                            val eta = if (totalBytes > written && speed > 0L) {
                                                (totalBytes - written) / speed
                                            } else -1L
                                            onProgress(
                                                LocalDownloadProgress("DOWNLOADING", written, totalBytes, speed, eta)
                                            )
                                        }
                                    }
                                }
                            }
                            if (destFile.exists() && destFile.length() > 0L) {
                                onProgress?.invoke(
                                    LocalDownloadProgress("DOWNLOADING", written, written, 0L, 0L)
                                )
                                return LocalDownloadOutcome(
                                    ok = true,
                                    filePath = destFile.absolutePath,
                                    bytesWritten = destFile.length()
                                )
                            }
                        } else {
                            lastError = "Server returned HTML instead of media"
                        }
                    } else {
                        lastError = "HTTP ${resp.code}"
                        if (resp.code !in setOf(400, 403, 406, 416)) return@use
                    }
                }
            } catch (t: Throwable) {
                lastError = LogSanitizer.sanitize(t.localizedMessage ?: lastError)
            }
        }
        return LocalDownloadOutcome(ok = false, errorCode = "FORMAT_UNAVAILABLE", errorMessage = lastError)
    }

    companion object {
        const val LOCAL_URI_PREFIX = "localengine://"
        const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        const val CRAWLER_UA = "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"
        private const val PYTHON_RETRY_COOLDOWN_MS = 30_000L

        fun encodeLocalFormatSpec(
            sourceUrl: String,
            formatId: String,
            requiresMerge: Boolean,
            directUrl: String?,
            targetHeight: Int = 0,
            mediaKind: String = "",
            audioDirectUrl: String? = null,
            userAgent: String? = null
        ): String {
            val redundantDirect = !directUrl.isNullOrBlank() &&
                (formatId == "img::$directUrl" || formatId == "direct_url::$directUrl")
            val payload = JSONObject().apply {
                put("s", sourceUrl)
                put("f", formatId)
                put("m", requiresMerge)
                if (!directUrl.isNullOrBlank() && !redundantDirect) put("d", directUrl)
                if (!audioDirectUrl.isNullOrBlank()) put("a", audioDirectUrl)
                if (!userAgent.isNullOrBlank()) put("u", userAgent)
                if (targetHeight > 0) put("h", targetHeight)
                if (mediaKind.isNotBlank()) put("k", mediaKind)
            }.toString()
            return LOCAL_URI_PREFIX + payload
        }

        fun decodeLocalFormatSpec(resolvedUrl: String): LocalEngineFormatSpec? {
            if (!resolvedUrl.startsWith(LOCAL_URI_PREFIX)) return null
            return runCatching {
                val obj = JSONObject(resolvedUrl.removePrefix(LOCAL_URI_PREFIX))
                LocalEngineFormatSpec(
                    sourceUrl = obj.getString("s"),
                    formatId = obj.getString("f"),
                    requiresMerge = obj.optBoolean("m", false),
                    directUrl = obj.optString("d").takeIf { it.isNotBlank() },
                    targetHeight = obj.optInt("h", 0).coerceAtLeast(0),
                    mediaKind = obj.optString("k", ""),
                    audioDirectUrl = obj.optString("a").takeIf { it.isNotBlank() },
                    userAgent = obj.optString("u").takeIf { it.isNotBlank() }
                )
            }.getOrNull()
        }

        fun inferCdnReferer(url: String): String? {
            val host = runCatching { URI(url).host?.lowercase(Locale.US).orEmpty() }.getOrDefault("")
            return when {
                host.contains("fbcdn.net") || host.contains("fbsbx.com") || host.contains("facebook.com") ->
                    "https://www.facebook.com/"
                host.contains("cdninstagram.com") || host.contains("instagram.com") ->
                    "https://www.instagram.com/"
                host.contains("tiktokcdn") || host.contains("tiktok.com") || host.contains("byteoversea") ->
                    "https://www.tiktok.com/"
                host.contains("ytimg.com") || host.contains("youtube.com") || host.contains("googlevideo.com") ->
                    "https://www.youtube.com/"
                else -> null
            }
        }

        fun resolveCdnUserAgent(url: String): String {
            val host = runCatching { URI(url).host?.lowercase(Locale.US).orEmpty() }.getOrDefault("")
            return if (host.contains("fbsbx.com")) CRAWLER_UA else DESKTOP_UA
        }
    }
}

data class LocalEngineFormatSpec(
    val sourceUrl: String,
    val formatId: String,
    val requiresMerge: Boolean,
    val directUrl: String?,
    val targetHeight: Int = 0,
    val mediaKind: String = "",
    val audioDirectUrl: String? = null,
    val userAgent: String? = null
)

