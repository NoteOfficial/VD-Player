package com.tkofficial.videodownloder.ui.browser

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class BrowserDownloadStatus { DOWNLOADING, COMPLETED, FAILED, CANCELLED }

data class BrowserLocalDownloadItem(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val url: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val progressPercent: Int = 0,
    val status: BrowserDownloadStatus = BrowserDownloadStatus.DOWNLOADING,
    val savedUriString: String? = null,
    val savedPathLabel: String = "",
    val error: String? = null
)

/**
 * Direct local-storage file downloader for the built-in Browser.
 * Saves ANY file (videos, audio, photos, PDFs, ZIPs, APKs, documents, data: URIs)
 * directly to device Downloads/VDPlayer using MediaStore on API 29+ and legacy
 * public Downloads (with app-private fallback) on API 24-28.
 */
class BrowserLocalDownloader(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _downloads = MutableStateFlow<List<BrowserLocalDownloadItem>>(emptyList())
    val downloads: StateFlow<List<BrowserLocalDownloadItem>> = _downloads.asStateFlow()

    fun enqueueDownload(
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        referer: String? = null
    ): String {
        val id = UUID.randomUUID().toString()
        val guessedMime = mimeType?.substringBefore(';')?.trim()?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: guessMimeFromUrl(url)
        val rawName = when {
            url.startsWith("data:", ignoreCase = true) -> {
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(guessedMime) ?: "bin"
                "browser_file_${System.currentTimeMillis()}.$ext"
            }
            else -> URLUtil.guessFileName(url, contentDisposition, guessedMime)
        }
        val cleanExt = rawName.substringAfterLast('.', "").takeIf { it.length in 1..6 }
            ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(guessedMime)?.takeIf { it.isNotBlank() }
            ?: "bin"
        val safeRaw = com.tkofficial.videodownloder.security.DownloadSecurityGuard.sanitizeSafeFileName(rawName, cleanExt)
        val fileName = FormatUtils.sanitizeFileName(safeRaw, cleanExt)
        val risky = com.tkofficial.videodownloder.security.DownloadSecurityGuard.isRiskyExecutableFile(fileName)

        val initial = BrowserLocalDownloadItem(
            id = id,
            fileName = fileName,
            mimeType = guessedMime,
            url = url
        )
        _downloads.update { listOf(initial) + it.take(49) }

        val job = scope.launch {
            if (url.startsWith("data:", ignoreCase = true)) {
                handleDataUri(id, fileName, guessedMime, url, risky)
            } else {
                handleHttpDownload(id, fileName, guessedMime, url, userAgent, referer, risky)
            }
        }
        activeJobs[id] = job
        job.invokeOnCompletion { activeJobs.remove(id) }
        return id
    }

    fun cancelDownload(id: String) {
        activeJobs[id]?.cancel()
        updateItem(id) { it.copy(status = BrowserDownloadStatus.CANCELLED) }
    }

    fun removeRecord(id: String) {
        activeJobs[id]?.cancel()
        _downloads.update { list -> list.filterNot { it.id == id } }
    }

    fun openDownloadedFile(item: BrowserLocalDownloadItem) {
        val uriStr = item.savedUriString ?: return
        runCatching {
            val uri = Uri.parse(uriStr)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, item.fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareDownloadedFile(item: BrowserLocalDownloadItem) {
        val uriStr = item.savedUriString ?: return
        runCatching {
            val uri = Uri.parse(uriStr)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = item.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, item.fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun handleDataUri(id: String, fileName: String, mimeType: String, dataUrl: String, isRisky: Boolean) {
        try {
            val comma = dataUrl.indexOf(',')
            require(comma > 0) { "Invalid data URL" }
            val meta = dataUrl.substring(5, comma)
            val payload = dataUrl.substring(comma + 1)
            val bytes = if (meta.contains(";base64", ignoreCase = true)) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                Uri.decode(payload).toByteArray(Charsets.UTF_8)
            }
            val shaPrefix = java.security.MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .take(6)
                .joinToString("") { "%02x".format(it) }
            val target = openOutputTarget(fileName, mimeType)
            target.stream.use { it.write(bytes) }
            target.commit()
            val securityTag = if (isRisky) " • Verify source before opening • SHA-256: $shaPrefix" else " • SHA-256: $shaPrefix"
            updateItem(id) {
                it.copy(
                    downloadedBytes = bytes.size.toLong(),
                    totalBytes = bytes.size.toLong(),
                    progressPercent = 100,
                    status = BrowserDownloadStatus.COMPLETED,
                    savedUriString = target.uriString,
                    savedPathLabel = target.label + securityTag
                )
            }
        } catch (e: Exception) {
            updateItem(id) {
                it.copy(status = BrowserDownloadStatus.FAILED, error = e.localizedMessage ?: "Failed to save data URI")
            }
        }
    }

    private fun handleHttpDownload(
        id: String,
        fileName: String,
        mimeType: String,
        url: String,
        userAgent: String?,
        referer: String?,
        isRisky: Boolean
    ) {
        var target: OutputTarget? = null
        try {
            val check = com.tkofficial.videodownloder.security.DownloadSecurityGuard
                .validateDownloadUrl(url, allowCleartextHttp = true)
            if (!check.allowed) {
                error(check.reason ?: "Blocked unsafe download URL.")
            }
            val reqBuilder = Request.Builder().url(url)
            if (!userAgent.isNullOrBlank()) reqBuilder.header("User-Agent", userAgent)
            if (!referer.isNullOrBlank()) reqBuilder.header("Referer", referer)
            val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            if (!cookie.isNullOrBlank()) reqBuilder.header("Cookie", cookie)

            okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("HTTP ${resp.code}: ${resp.message}")
                }
                val body = resp.body ?: error("Empty response body")
                val resolvedMime = resp.header("Content-Type")?.substringBefore(';')?.trim()
                    ?.takeIf { it.isNotBlank() && it != "application/octet-stream" } ?: mimeType
                val total = body.contentLength()
                target = openOutputTarget(fileName, resolvedMime)

                val digest = java.security.MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                var lastEmitMs = 0L
                val buf = ByteArray(64 * 1024)
                body.byteStream().use { input ->
                    target!!.stream.use { out ->
                        while (true) {
                            val read = input.read(buf)
                            if (read < 0) break
                            if (activeJobs[id]?.isCancelled == true) {
                                throw CancellationException("Cancelled")
                            }
                            out.write(buf, 0, read)
                            digest.update(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 160L) {
                                lastEmitMs = now
                                val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 99) else 0
                                updateItem(id) {
                                    it.copy(
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        progressPercent = pct,
                                        mimeType = resolvedMime
                                    )
                                }
                            }
                        }
                        out.flush()
                    }
                }
                target!!.commit()
                val shaPrefix = digest.digest().take(6).joinToString("") { "%02x".format(it) }
                val warningSuffix = if (isRisky) " • Verify source before opening" else ""
                val protoSuffix = if (check.isCleartextHttp) " • HTTP" else ""
                updateItem(id) {
                    it.copy(
                        downloadedBytes = downloaded,
                        totalBytes = if (total > 0L) total else downloaded,
                        progressPercent = 100,
                        mimeType = resolvedMime,
                        status = BrowserDownloadStatus.COMPLETED,
                        savedUriString = target!!.uriString,
                        savedPathLabel = "${target!!.label}$protoSuffix$warningSuffix • SHA-256: $shaPrefix"
                    )
                }
            }
        } catch (_: CancellationException) {
            target?.abort()
            updateItem(id) { it.copy(status = BrowserDownloadStatus.CANCELLED) }
        } catch (e: Exception) {
            target?.abort()
            updateItem(id) {
                it.copy(status = BrowserDownloadStatus.FAILED, error = e.localizedMessage ?: "Download failed")
            }
        }
    }

    private data class OutputTarget(
        val stream: OutputStream,
        val uriString: String,
        val label: String,
        val commit: () -> Unit,
        val abort: () -> Unit
    )

    private fun openOutputTarget(fileName: String, mimeType: String): OutputTarget {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { "application/octet-stream" })
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/VDPlayer")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                val out = resolver.openOutputStream(uri)
                if (out != null) {
                    return OutputTarget(
                        stream = out,
                        uriString = uri.toString(),
                        label = "Downloads/VDPlayer/$fileName",
                        commit = {
                            runCatching {
                                resolver.update(
                                    uri,
                                    ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                                    null,
                                    null
                                )
                            }
                        },
                        abort = { runCatching { resolver.delete(uri, null, null) } }
                    )
                }
                runCatching { resolver.delete(uri, null, null) }
            }
        }

        // Legacy fallback (API 24-28 or MediaStore unavailable)
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?.resolve("VDPlayer")
            ?: File(context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        val file = FormatUtils.resolveUniqueFile(dir, fileName)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return OutputTarget(
            stream = FileOutputStream(file),
            uriString = uri.toString(),
            label = file.absolutePath,
            commit = {},
            abort = { runCatching { file.delete() } }
        )
    }

    private fun updateItem(id: String, transform: (BrowserLocalDownloadItem) -> BrowserLocalDownloadItem) {
        _downloads.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    private fun guessMimeFromUrl(url: String): String {
        val ext = url.substringBefore('?').substringBefore('#').substringAfterLast('.', "").lowercase()
        if (ext.isBlank()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }
}
