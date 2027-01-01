package com.tkofficial.videodownloder.engine

import com.tkofficial.videodownloder.models.AnalyzedMedia
import com.tkofficial.videodownloder.models.MediaFormatOption
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Pure-Kotlin OkHttp fallback extractor used when the embedded Python/yt-dlp runtime is
 * unavailable on a device, crashes natively, or fails to extract direct media/photos.
 */
class KotlinDirectExtractor(
    private val okHttpClient: OkHttpClient,
    private val cookieVault: CookieVault
) {

    suspend fun extract(rawUrl: String): Result<AnalyzedMedia> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        val (safe, reason) = validatePublicHttpsUrl(url, resolveDns = true)
        if (!safe) {
            return@withContext Result.failure(IllegalArgumentException("INVALID_URL: $reason"))
        }

        val client = buildRedirectSafeClient(okHttpClient, cookieVault)

        // 1. Direct media URL probe (video/*, audio/*, image/*)
        probeDirectMedia(client, url)?.let { return@withContext Result.success(it) }

        // 2. YouTube InnerTube player API (NEVER return thumbnail-only success for a YouTube video link!)
        if (extractYouTubeVideoId(url) != null) {
            extractYouTubeInnerTube(client, url)?.let { return@withContext Result.success(it) }
            return@withContext Result.failure(
                IllegalStateException("FORMAT_UNAVAILABLE: YouTube video stream unavailable. Please retry or check network.")
            )
        }

        // 2b. TikTok videos & /photo/ slideshows via TikWM API (no watermark)
        val host = runCatching { URI(url).host?.lowercase(Locale.US).orEmpty() }.getOrDefault("")
        if (host.contains("tiktok.com")) {
            extractTikTokViaTikWm(client, url)?.let { return@withContext Result.success(it) }
        }

        // 3. HTML / OpenGraph / HTML5 / social JSON extraction across UA profiles
        val uaProfiles = buildList {
            add(HybridExtractionEngine.DESKTOP_UA)
            add(HybridExtractionEngine.MOBILE_UA)
            if (isSocialCrawlerHost(host)) {
                add(HybridExtractionEngine.CRAWLER_UA)
            }
        }

        var lastError = "No downloadable media found on this page."
        for (ua in uaProfiles) {
            val html = fetchPageHtml(client, url, ua)
            if (html.isNullOrBlank()) {
                lastError = "Unable to load page content."
                continue
            }
            val parsed = parseHtmlMedia(url, html)
            if (parsed != null && parsed.options.isNotEmpty()) {
                return@withContext Result.success(parsed)
            }
        }

        Result.failure(IllegalStateException("FORMAT_UNAVAILABLE: $lastError"))
    }

    private fun probeDirectMedia(client: OkHttpClient, url: String): AnalyzedMedia? {
        val probeMethods = listOf("HEAD" to null, "GET" to "bytes=0-0")
        for ((method, range) in probeMethods) {
            val req = Request.Builder()
                .url(url)
                .method(method, null)
                .header("User-Agent", HybridExtractionEngine.DESKTOP_UA)
                .header("Accept", "*/*")
                .apply {
                    HybridExtractionEngine.inferCdnReferer(url)?.let { header("Referer", it) }
                    if (range != null) header("Range", range)
                }
                .build()
            val result = runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) return@use null
                    val ctype = resp.header("Content-Type").orEmpty()
                        .substringBefore(';').trim().lowercase(Locale.US)
                    val isDirect = ctype.startsWith("video/") ||
                        ctype.startsWith("audio/") ||
                        ctype.startsWith("image/")
                    if (!isDirect) return@use null
                    val length = when {
                        resp.code == 206 -> {
                            resp.header("Content-Range")
                                ?.substringAfter('/')
                                ?.toLongOrNull() ?: -1L
                        }
                        else -> resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    }
                    val fileName = runCatching {
                        URI(url).path?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                    }.getOrNull() ?: "VD Player Media"
                    val title = FormatUtils.cleanDisplayTitle(fileName)
                    val prefix = if (ctype.startsWith("image/")) "img::" else "direct_url::"
                    val fid = "$prefix$url"
                    val label = when {
                        ctype.startsWith("image/") -> "Image (Original)"
                        ctype.startsWith("audio/") -> "Audio (Direct)"
                        else -> "Video (Direct)"
                    }
                    val opt = MediaFormatOption(
                        id = fid,
                        label = label,
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = url,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = null
                        ),
                        mimeType = ctype,
                        quality = "Original",
                        estimatedBytes = length,
                        supportsRange = false
                    )
                    AnalyzedMedia(
                        sourceUrl = url,
                        title = title,
                        platform = FormatUtils.extractHost(url),
                        thumbnailUrl = if (ctype.startsWith("image/")) url else null,
                        durationMs = null,
                        totalBytes = length,
                        mimeType = ctype,
                        mediaCategory = FormatUtils.classifyMimeType(ctype, title),
                        supportsRange = false,
                        options = listOf(opt),
                        analysisNotes = "Direct HTTPS media stream"
                    )
                }
            }.getOrNull()
            if (result != null) return result
        }
        return null
    }

    private fun extractYouTubeInnerTube(client: OkHttpClient, url: String): AnalyzedMedia? {
        val videoId = extractYouTubeVideoId(url) ?: return null
        val jsonType = "application/json; charset=utf-8".toMediaType()
        val clients = listOf(
            Triple(
                "ANDROID_VR",
                "1.60.19",
                "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 14; en_US; Quest 3; Build/UP1A.231005.007)"
            ),
            Triple(
                "IOS",
                "19.29.1",
                "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X)"
            ),
            Triple(
                "ANDROID",
                "19.29.37",
                "com.google.android.youtube/19.29.37 (Linux; U; Android 14; en_US) gzip"
            ),
        )
        var bestResult: AnalyzedMedia? = null
        var bestMaxH = -1

        for ((clientName, clientVersion, clientUa) in clients) {
            val payload = JSONObject().apply {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject().apply {
                            put("clientName", clientName)
                            put("clientVersion", clientVersion)
                            put("hl", "en")
                            put("gl", "US")
                            if (clientName.startsWith("ANDROID")) {
                                put("androidSdkVersion", 34)
                                put("osName", "Android")
                                put("osVersion", "14")
                            } else if (clientName == "IOS") {
                                put("deviceModel", "iPhone16,2")
                                put("osName", "iPhone")
                                put("osVersion", "17.5.1.21F90")
                            }
                        }
                    )
                )
            }
            val clientId = when (clientName) {
                "ANDROID_VR" -> "28"
                "IOS" -> "5"
                else -> "3"
            }
            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                .post(payload.toString().toRequestBody(jsonType))
                .header("User-Agent", clientUa)
                .header("X-YouTube-Client-Name", clientId)
                .header("X-YouTube-Client-Version", clientVersion)
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/")
                .build()
            val body = runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()
                }
            }.getOrNull() ?: continue

            val parsed = parseInnerTubeResponse(url, body, clientUa) ?: continue
            val maxH = parsed.options
                .filter { it.mimeType.startsWith("video/") }
                .maxOfOrNull { it.quality.removeSuffix("p").toIntOrNull() ?: 0 } ?: 0
            if (maxH > bestMaxH) {
                bestMaxH = maxH
                bestResult = parsed
            }
            if (maxH >= 720) return parsed
        }
        return bestResult
    }

    private fun extractTikTokViaTikWm(client: OkHttpClient, url: String): AnalyzedMedia? {
        val encoded = URLEncoder.encode(url, "UTF-8")
        val req = Request.Builder()
            .url("https://www.tikwm.com/api/?url=$encoded&hd=1")
            .header("User-Agent", HybridExtractionEngine.MOBILE_UA)
            .header("Accept", "application/json")
            .build()
        val body = runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull() ?: return null
        return parseTikWmJson(url, body)
    }

    private fun fetchPageHtml(client: OkHttpClient, url: String, userAgent: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .apply {
                HybridExtractionEngine.inferCdnReferer(url)?.let { header("Referer", it) }
            }
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val ctype = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
                if (ctype.isNotBlank() && !ctype.contains("html") && !ctype.contains("json") && !ctype.contains("text")) {
                    return@use null
                }
                val bytes = resp.body?.byteStream()?.use { stream ->
                    readLimited(stream, MAX_HTML_BYTES)
                } ?: return@use null
                String(bytes, Charsets.UTF_8)
            }
        }.getOrNull()
    }

    private fun readLimited(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    companion object {
        private const val MAX_HTML_BYTES = 2 * 1024 * 1024

        private val YT_ID_REGEX = Regex(
            """(?:youtube\.com/(?:watch\?.*v=|shorts/|embed/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})""",
            RegexOption.IGNORE_CASE
        )

        private val OG_TITLE_REGEX = Regex(
            """<meta[^>]+(?:property|name)=["'](?:og:title|twitter:title)["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        private val HTML_TITLE_REGEX = Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)

        private val META_CONTENT_FIRST_REGEX = Regex(
            """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        private val META_PROP_FIRST_REGEX = Regex(
            """<meta[^>]+(?:property|name)=["']([^"']+)["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )

        private val VIDEO_TAG_SRC_REGEX = Regex("""<(?:video|source)[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val AUDIO_TAG_SRC_REGEX = Regex("""<audio[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val AUDIO_SOURCE_REGEX = Regex(
            """<source[^>]+type=["']audio/[^"']*["'][^>]+src=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        private val IMG_TAG_REGEX = Regex(
            """<img[^>]+(?:data-src|src)=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        private val IMG_SRCSET_REGEX = Regex("""srcset=["']([^"']+)["']""", RegexOption.IGNORE_CASE)

        private val SOCIAL_VIDEO_JSON_PATTERNS = listOf(
            "HD" to Regex(""""(?:browser_native_hd_url|playable_url_quality_hd|hd_src_no_ratelimit|hd_src)"\s*:\s*"([^"]+)""""),
            "SD" to Regex(""""(?:browser_native_sd_url|playable_url|sd_src_no_ratelimit|sd_src)"\s*:\s*"([^"]+)""""),
            "Original" to Regex(""""(?:video_url|playAddr|downloadAddr)"\s*:\s*"([^"]+)""""),
        )
        private val SOCIAL_AUDIO_JSON_REGEX = Regex(""""audio_url"\s*:\s*"([^"]+)"""")
        private val SOCIAL_IMAGE_JSON_REGEX = Regex(""""(?:display_url|display_src)"\s*:\s*"([^"]+)"""")

        fun buildRedirectSafeClient(baseClient: OkHttpClient, cookieVault: CookieVault): OkHttpClient {
            return baseClient.newBuilder()
                .connectTimeout(18, TimeUnit.SECONDS)
                .readTimeout(22, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .addNetworkInterceptor { chain ->
                    val req = chain.request()
                    val urlStr = req.url.toString()
                    val (safe, reason) = validatePublicHttpsUrl(urlStr, resolveDns = true)
                    if (!safe) {
                        throw IOException("Blocked unsafe redirect target: $reason")
                    }
                    val cookieHeader = cookieVault.buildCookieHeaderForUrl(urlStr)
                    val updated = req.newBuilder().apply {
                        removeHeader("Cookie")
                        if (!cookieHeader.isNullOrBlank()) header("Cookie", cookieHeader)
                    }.build()
                    chain.proceed(updated)
                }
                .build()
        }

        fun isSocialCrawlerHost(host: String): Boolean {
            val h = host.lowercase(Locale.US)
            return h.contains("facebook.com") || h.contains("fb.watch") ||
                h.contains("fbcdn.net") || h.contains("fbsbx.com") ||
                h.contains("instagram.com") || h.contains("cdninstagram.com") ||
                h.contains("tiktok.com")
        }

        fun extractYouTubeVideoId(url: String): String? =
            YT_ID_REGEX.find(url)?.groupValues?.getOrNull(1)

        /** Double-pass JSON and HTML entity unescaping for embedded social media CDN URLs. */
        fun decodeJsonUrl(raw: String): String {
            var s = raw.trim()
            repeat(2) {
                s = s
                    .replace("\\\\/", "/")
                    .replace("\\/", "/")
                    .replace("\\u0026", "&")
                    .replace("\\u0025", "%")
                    .replace("\\u003d", "=")
                    .replace("\\u003D", "=")
                    .replace("\\u003f", "?")
                    .replace("\\u003F", "?")
                    .replace("\\u002f", "/")
                    .replace("\\u002F", "/")
                    .replace("\\u00253A", ":")
                    .replace("\\u00252F", "/")
                    .replace("&amp;", "&")
            }
            return s.trim()
        }

        fun isForbiddenIp(addr: InetAddress): Boolean {
            if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress || addr.isMulticastAddress
            ) {
                return true
            }
            val bytes = addr.address
            if (addr is Inet4Address && bytes.size == 4) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                if (b0 == 0) return true
                if (b0 == 100 && b1 in 64..127) return true // CGNAT 100.64.0.0/10
                if (b0 == 198 && (b1 == 18 || b1 == 19)) return true // Benchmark 198.18.0.0/15
                if (b0 >= 224) return true // Multicast / reserved
            }
            if (addr is Inet6Address && bytes.size == 16) {
                val b0 = bytes[0].toInt() and 0xFF
                if ((b0 and 0xFE) == 0xFC) return true // ULA fc00::/7
                // Check IPv4-mapped IPv6 ::ffff:a.b.c.d
                val isV4Mapped = (0 until 10).all { bytes[it].toInt() == 0 } &&
                    (bytes[10].toInt() and 0xFF) == 0xFF &&
                    (bytes[11].toInt() and 0xFF) == 0xFF
                if (isV4Mapped) {
                    val v4Bytes = bytes.copyOfRange(12, 16)
                    val v4 = runCatching { InetAddress.getByAddress(v4Bytes) }.getOrNull()
                    if (v4 != null) return isForbiddenIp(v4)
                }
            }
            return false
        }

        fun validatePublicHttpsUrl(rawUrl: String, resolveDns: Boolean = true): Pair<Boolean, String> {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) return false to "Empty URL"
            if (trimmed.any { it.isWhitespace() }) return false to "URL contains whitespace"
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false to "Malformed URL"
            val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
            if (scheme != "https") return false to "Only HTTPS URLs are allowed"
            val host = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: return false to "Missing host"
            if (host.isBlank()) return false to "Missing host"
            if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") ||
                host.endsWith(".internal")
            ) {
                return false to "Private local host blocked"
            }

            // Always validate literal IP strings even when resolveDns == false
            val literalHost = host.removePrefix("[").removeSuffix("]")
            val looksLikeLiteralIp = literalHost.all { it.isDigit() || it == '.' } || literalHost.contains(':')
            if (looksLikeLiteralIp) {
                val addr = runCatching { InetAddress.getByName(literalHost) }.getOrNull()
                    ?: return false to "Invalid IP host"
                if (isForbiddenIp(addr)) return false to "Private or loopback IP blocked"
            } else if (resolveDns) {
                val resolved = runCatching { InetAddress.getAllByName(host) }.getOrNull()
                if (resolved.isNullOrEmpty()) return false to "Host could not be resolved"
                if (resolved.any { isForbiddenIp(it) }) {
                    return false to "Host resolves to a private or reserved IP"
                }
            }
            return true to ""
        }

        /** Pure HTML / OpenGraph / JSON media parser suitable for JVM unit testing. */
        fun parseHtmlMedia(sourceUrl: String, html: String): AnalyzedMedia? {
            if (html.isBlank()) return null
            val rawTitle = OG_TITLE_REGEX.find(html)?.groupValues?.getOrNull(1)
                ?: HTML_TITLE_REGEX.find(html)?.groupValues?.getOrNull(1)
                ?: "VD Player Media"
            val title = FormatUtils.cleanDisplayTitle(decodeHtmlEntities(rawTitle))

            val videos = LinkedHashMap<String, Pair<String, String>>() // url -> (quality, mime)
            val audios = LinkedHashSet<String>()
            val images = LinkedHashSet<String>()

            fun addVideo(raw: String, quality: String) {
                val candidate = normalizeCandidateUrl(sourceUrl, raw) ?: return
                val lower = candidate.lowercase(Locale.US)
                if (lower.contains(".m3u8") || lower.contains(".mpd")) return
                if (!validatePublicHttpsUrl(candidate, resolveDns = false).first) return
                val mime = if (lower.contains(".webm")) "video/webm" else "video/mp4"
                val prev = videos[candidate]
                if (prev == null || (prev.first == "SD" && quality == "HD")) {
                    videos[candidate] = quality to mime
                }
            }

            fun addAudio(raw: String) {
                val candidate = normalizeCandidateUrl(sourceUrl, raw) ?: return
                val lower = candidate.lowercase(Locale.US)
                if (lower.contains(".m3u8") || lower.contains(".mpd")) return
                if (!validatePublicHttpsUrl(candidate, resolveDns = false).first) return
                audios.add(candidate)
            }

            fun addImage(raw: String) {
                val candidate = normalizeCandidateUrl(sourceUrl, raw) ?: return
                val lower = candidate.lowercase(Locale.US)
                if (lower.endsWith(".svg") || lower.contains("favicon") ||
                    lower.contains("sprite") || lower.contains("/emoji/")
                ) return
                if (!validatePublicHttpsUrl(candidate, resolveDns = false).first) return
                images.add(candidate)
            }

            fun handleMeta(prop: String, content: String) {
                val p = prop.lowercase(Locale.US)
                when {
                    p in setOf("og:video:secure_url", "og:video:url", "og:video", "twitter:player:stream") ->
                        addVideo(content, "HD")
                    p in setOf("og:audio:secure_url", "og:audio:url", "og:audio") ->
                        addAudio(content)
                    p in setOf("og:image:secure_url", "og:image:url", "og:image", "twitter:image", "twitter:image:src") ->
                        addImage(content)
                }
            }

            for (m in META_PROP_FIRST_REGEX.findAll(html)) {
                handleMeta(m.groupValues[1], m.groupValues[2])
            }
            for (m in META_CONTENT_FIRST_REGEX.findAll(html)) {
                handleMeta(m.groupValues[2], m.groupValues[1])
            }

            for ((quality, pattern) in SOCIAL_VIDEO_JSON_PATTERNS) {
                for (m in pattern.findAll(html)) {
                    addVideo(m.groupValues[1], quality)
                }
            }
            for (m in SOCIAL_AUDIO_JSON_REGEX.findAll(html)) {
                addAudio(m.groupValues[1])
            }
            for (m in SOCIAL_IMAGE_JSON_REGEX.findAll(html)) {
                addImage(m.groupValues[1])
            }

            for (m in VIDEO_TAG_SRC_REGEX.findAll(html)) {
                val src = m.groupValues[1]
                if (!src.lowercase(Locale.US).contains("audio")) addVideo(src, "Original")
            }
            for (m in AUDIO_TAG_SRC_REGEX.findAll(html)) {
                addAudio(m.groupValues[1])
            }
            for (m in AUDIO_SOURCE_REGEX.findAll(html)) {
                addAudio(m.groupValues[1])
            }
            for (m in IMG_TAG_REGEX.findAll(html)) {
                addImage(m.groupValues[1])
            }
            for (m in IMG_SRCSET_REGEX.findAll(html)) {
                val best = pickHighestSrcsetUrl(m.groupValues[1])
                if (!best.isNullOrBlank()) addImage(best)
            }

            val options = mutableListOf<MediaFormatOption>()
            videos.entries.take(8).forEachIndexed { idx, (videoUrl, meta) ->
                val (quality, mime) = meta
                val fid = "direct_url::$videoUrl"
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = "Video $quality #${idx + 1}",
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = null
                        ),
                        mimeType = mime,
                        quality = quality,
                        estimatedBytes = -1L,
                        supportsRange = false
                    )
                )
            }
            audios.take(4).forEachIndexed { idx, audioUrl ->
                val lower = audioUrl.lowercase(Locale.US)
                val mime = when {
                    lower.contains(".mp3") -> "audio/mpeg"
                    lower.contains(".ogg") -> "audio/ogg"
                    else -> "audio/mp4"
                }
                val fid = "direct_url::$audioUrl"
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = "Audio #${idx + 1}",
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = null
                        ),
                        mimeType = mime,
                        quality = "Best Audio",
                        estimatedBytes = -1L,
                        supportsRange = false
                    )
                )
            }
            images.take(12).forEachIndexed { idx, imgUrl ->
                val lower = imgUrl.lowercase(Locale.US)
                val mime = when {
                    lower.contains(".png") -> "image/png"
                    lower.contains(".webp") -> "image/webp"
                    lower.contains(".gif") -> "image/gif"
                    else -> "image/jpeg"
                }
                val fid = "img::$imgUrl"
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = "Photo #${idx + 1}",
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = null
                        ),
                        mimeType = mime,
                        quality = "Original",
                        estimatedBytes = -1L,
                        supportsRange = false
                    )
                )
            }

            if (options.isEmpty()) return null
            val first = options.first()
            return AnalyzedMedia(
                sourceUrl = sourceUrl,
                title = title,
                platform = FormatUtils.extractHost(sourceUrl),
                thumbnailUrl = images.firstOrNull(),
                durationMs = null,
                totalBytes = -1L,
                mimeType = first.mimeType,
                mediaCategory = FormatUtils.classifyMimeType(first.mimeType, title),
                supportsRange = false,
                options = options,
                analysisNotes = "Ready via VIP API"
            )
        }

        private fun normalizeCandidateUrl(baseUrl: String, raw: String): String? {
            val cleaned = decodeJsonUrl(raw)
            if (cleaned.isBlank() || cleaned.startsWith("data:", true) || cleaned.startsWith("javascript:", true)) {
                return null
            }
            return when {
                cleaned.startsWith("//") -> "https:$cleaned"
                cleaned.startsWith("https://", true) -> cleaned
                cleaned.startsWith("http://", true) -> null
                else -> runCatching { URI(baseUrl).resolve(cleaned).toString() }.getOrNull()
                    ?.takeIf { it.startsWith("https://", true) }
            }
        }

        private fun pickHighestSrcsetUrl(srcset: String): String? {
            var bestUrl: String? = null
            var bestScore = -1
            for (part in srcset.split(',')) {
                val tokens = part.trim().split(Regex("""\s+"""))
                val candidate = tokens.firstOrNull()?.takeIf { it.isNotBlank() } ?: continue
                val descriptor = tokens.getOrNull(1).orEmpty().lowercase(Locale.US)
                val score = when {
                    descriptor.endsWith("w") -> descriptor.removeSuffix("w").toIntOrNull() ?: 0
                    descriptor.endsWith("x") -> ((descriptor.removeSuffix("x").toFloatOrNull() ?: 0f) * 1000).toInt()
                    else -> 1
                }
                if (score >= bestScore) {
                    bestScore = score
                    bestUrl = candidate
                }
            }
            return bestUrl
        }

        private fun decodeHtmlEntities(raw: String): String = raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")

        /** Pure JVM-testable parser for YouTube InnerTube player JSON. */
        fun parseInnerTubeResponse(sourceUrl: String, rawJson: String, clientUa: String): AnalyzedMedia? {
            val data = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val status = data.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
            if (status.isNotBlank() && status != "OK") return null

            val vd = data.optJSONObject("videoDetails") ?: return null
            val title = FormatUtils.cleanDisplayTitle(vd.optString("title", "YouTube Video"))
            val durationMs = vd.optLong("lengthSeconds", 0L).takeIf { it > 0L }?.times(1000L)
            val thumbs = vd.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            var bestThumb: String? = null
            var bestThumbScore = -1
            if (thumbs != null) {
                for (i in 0 until thumbs.length()) {
                    val t = thumbs.optJSONObject(i) ?: continue
                    val u = t.optString("url")
                    if (!u.startsWith("https://")) continue
                    val sc = t.optInt("width", 0) * t.optInt("height", 0)
                    if (sc > bestThumbScore) {
                        bestThumbScore = sc
                        bestThumb = u
                    }
                }
            }

            val streaming = data.optJSONObject("streamingData") ?: return null
            val progArr = streaming.optJSONArray("formats")
            val adapArr = streaming.optJSONArray("adaptiveFormats")
            val options = mutableListOf<MediaFormatOption>()
            val seen = mutableSetOf<String>()

            var bestAacUrl: String? = null
            var bestAacBr = -1
            var bestAacSize = -1L

            if (adapArr != null) {
                for (i in 0 until adapArr.length()) {
                    val f = adapArr.optJSONObject(i) ?: continue
                    val fu = f.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    val mimeFull = f.optString("mimeType")
                    val mimeBase = mimeFull.substringBefore(';').trim().lowercase(Locale.US)
                    if (mimeBase.startsWith("audio/") &&
                        (mimeBase.contains("mp4") || mimeFull.contains("mp4a", true) || mimeFull.contains("aac", true))
                    ) {
                        val br = f.optInt("bitrate", 0)
                        if (br > bestAacBr) {
                            bestAacBr = br
                            bestAacUrl = fu
                            bestAacSize = f.optLong("contentLength", -1L)
                        }
                    }
                }
            }

            if (progArr != null) {
                for (i in 0 until progArr.length()) {
                    val f = progArr.optJSONObject(i) ?: continue
                    val fu = f.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    val mimeBase = f.optString("mimeType", "video/mp4").substringBefore(';').trim().lowercase(Locale.US)
                    val h = f.optInt("height", 0)
                    val q = if (h > 0) "${h}p" else f.optString("qualityLabel", "HD")
                    if (!seen.add("prog:$q")) continue
                    val fid = "it_direct::${f.optString("itag", q)}"
                    options.add(
                        MediaFormatOption(
                            id = fid,
                            label = "$q • Ready",
                            downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                                sourceUrl = sourceUrl,
                                formatId = fid,
                                requiresMerge = false,
                                directUrl = fu,
                                targetHeight = h,
                                mediaKind = "video",
                                userAgent = clientUa
                            ),
                            mimeType = mimeBase.ifBlank { "video/mp4" },
                            quality = q,
                            estimatedBytes = f.optLong("contentLength", -1L),
                            supportsRange = false
                        )
                    )
                }
            }

            if (bestAacUrl != null && adapArr != null) {
                for (i in 0 until adapArr.length()) {
                    val f = adapArr.optJSONObject(i) ?: continue
                    val fu = f.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    val mimeFull = f.optString("mimeType").lowercase(Locale.US)
                    if (!mimeFull.startsWith("video/mp4")) continue
                    if (listOf("avc1", "h264", "hvc1", "hev1", "mp4v").none { mimeFull.contains(it) }) continue
                    val h = f.optInt("height", 0)
                    if (h <= 0) continue
                    val q = "${h}p"
                    if (!seen.add("mux:$q")) continue
                    val vSize = f.optLong("contentLength", -1L)
                    val estTotal = if (vSize > 0 && bestAacSize > 0) vSize + bestAacSize else vSize
                    val fid = "it_mux::${f.optString("itag", q)}"
                    options.add(
                        MediaFormatOption(
                            id = fid,
                            label = "$q • HD Audio",
                            downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                                sourceUrl = sourceUrl,
                                formatId = fid,
                                requiresMerge = true,
                                directUrl = fu,
                                targetHeight = h,
                                mediaKind = "video",
                                audioDirectUrl = bestAacUrl,
                                userAgent = clientUa
                            ),
                            mimeType = "video/mp4",
                            quality = q,
                            estimatedBytes = estTotal,
                            supportsRange = false
                        )
                    )
                }
            }

            if (bestAacUrl != null) {
                val fid = "it_direct::audio_best"
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = "Audio • M4A",
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = bestAacUrl,
                            mediaKind = "audio",
                            userAgent = clientUa
                        ),
                        mimeType = "audio/mp4",
                        quality = if (bestAacBr > 0) "Audio ${bestAacBr / 1000}kbps" else "Audio",
                        estimatedBytes = bestAacSize,
                        supportsRange = false
                    )
                )
            }

            if (options.isEmpty()) return null
            if (!bestThumb.isNullOrBlank()) {
                val tid = "img::$bestThumb"
                options.add(
                    MediaFormatOption(
                        id = tid,
                        label = "Thumbnail HD",
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = tid,
                            requiresMerge = false,
                            directUrl = null,
                            mediaKind = "image"
                        ),
                        mimeType = "image/jpeg",
                        quality = "HD",
                        estimatedBytes = -1L,
                        supportsRange = false
                    )
                )
            }
            val first = options.first()
            return AnalyzedMedia(
                sourceUrl = sourceUrl,
                title = title,
                platform = "YouTube",
                thumbnailUrl = bestThumb,
                durationMs = durationMs,
                totalBytes = first.estimatedBytes,
                mimeType = first.mimeType,
                mediaCategory = FormatUtils.classifyMimeType(first.mimeType, title),
                supportsRange = false,
                options = options,
                analysisNotes = "Direct YouTube stream"
            )
        }

        /** Pure JVM-testable parser for TikWM API responses (videos & /photo/ slideshows). */
        fun parseTikWmJson(sourceUrl: String, rawJson: String): AnalyzedMedia? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            if (root.optInt("code", -1) != 0) return null
            val data = root.optJSONObject("data") ?: return null
            val title = FormatUtils.cleanDisplayTitle(data.optString("title", "TikTok Media").ifBlank { "TikTok Media" })
            val cover = data.optString("cover").takeIf { it.startsWith("https://") }
                ?: data.optString("origin_cover").takeIf { it.startsWith("https://") }
            val options = mutableListOf<MediaFormatOption>()

            listOf(
                Triple("hdplay", "HD Video (No Watermark)", "1080p"),
                Triple("play", "Video (No Watermark)", "720p"),
                Triple("wmplay", "Video (Standard)", "SD")
            ).forEach { (key, label, q) ->
                val vu = data.optString(key).takeIf { it.startsWith("https://") } ?: return@forEach
                val fid = "direct_url::$vu"
                val sz = data.optLong(if (key == "hdplay") "hd_size" else "size", -1L)
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = label,
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = null,
                            mediaKind = "video"
                        ),
                        mimeType = "video/mp4",
                        quality = q,
                        estimatedBytes = if (sz > 0) sz else -1L,
                        supportsRange = false
                    )
                )
            }

            val music = data.optString("music").takeIf { it.startsWith("https://") }
            if (music != null) {
                val fid = "direct_url::$music"
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = "TikTok Audio",
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = null,
                            mediaKind = "audio"
                        ),
                        mimeType = "audio/mpeg",
                        quality = "Audio",
                        estimatedBytes = -1L,
                        supportsRange = false
                    )
                )
            }

            val imagesArr = data.optJSONArray("images")
            if (imagesArr != null && imagesArr.length() > 0) {
                for (i in 0 until imagesArr.length()) {
                    val iu = imagesArr.optString(i).takeIf { it.startsWith("https://") } ?: continue
                    val fid = "img::$iu"
                    options.add(
                        MediaFormatOption(
                            id = fid,
                            label = "Slide ${i + 1}",
                            downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                                sourceUrl = sourceUrl,
                                formatId = fid,
                                requiresMerge = false,
                                directUrl = null,
                                mediaKind = "image"
                            ),
                            mimeType = "image/jpeg",
                            quality = "HD",
                            estimatedBytes = -1L,
                            supportsRange = false
                        )
                    )
                }
            } else if (cover != null) {
                val fid = "img::$cover"
                options.add(
                    MediaFormatOption(
                        id = fid,
                        label = "Cover Photo",
                        downloadUrl = HybridExtractionEngine.encodeLocalFormatSpec(
                            sourceUrl = sourceUrl,
                            formatId = fid,
                            requiresMerge = false,
                            directUrl = null,
                            mediaKind = "image"
                        ),
                        mimeType = "image/jpeg",
                        quality = "HD",
                        estimatedBytes = -1L,
                        supportsRange = false
                    )
                )
            }

            if (options.isEmpty()) return null
            val first = options.first()
            return AnalyzedMedia(
                sourceUrl = sourceUrl,
                title = title,
                platform = "TikTok",
                thumbnailUrl = cover ?: imagesArr?.optString(0)?.takeIf { it.startsWith("https://") },
                durationMs = data.optLong("duration", 0L).takeIf { it > 0L }?.times(1000L),
                totalBytes = first.estimatedBytes,
                mimeType = first.mimeType,
                mediaCategory = FormatUtils.classifyMimeType(first.mimeType, title),
                supportsRange = false,
                options = options,
                analysisNotes = "No-watermark TikTok extractor"
            )
        }
    }
}
