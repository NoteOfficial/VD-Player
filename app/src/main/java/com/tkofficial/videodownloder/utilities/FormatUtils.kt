package com.tkofficial.videodownloder.utilities

import android.content.Context
import android.net.Uri
import com.tkofficial.videodownloder.models.MediaCategory
import java.io.File
import java.io.FileInputStream
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        return String.format(
            Locale.US,
            "%.2f %s",
            bytes / 1024.0.pow(digitGroups.toDouble()),
            units[digitGroups]
        )
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 B/s"
        return "${formatBytes(bytesPerSec)}/s"
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "00:00"
        val totalSeconds = durationMs / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatEta(seconds: Long): String {
        if (seconds <= 0L) return "--:--"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "${h}h ${m}m" else if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    fun isValidDownloadUrl(url: String, allowHttp: Boolean = false): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            val validScheme = if (allowHttp) (scheme == "https" || scheme == "http") else (scheme == "https")
            validScheme && !uri.host.isNullOrBlank() && !trimmed.any { it.isWhitespace() }
        } catch (_: Exception) {
            false
        }
    }

    fun extractHost(url: String): String {
        return try {
            URI(url.trim()).host?.removePrefix("www.") ?: "Web"
        } catch (_: Exception) {
            "Web"
        }
    }

    /** Normalizes a URL for duplicate detection (strips fragments, trailing slashes, and common tracking params). */
    fun normalizeComparableUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        return try {
            val withoutFragment = trimmed.substringBefore('#')
            val uri = URI(withoutFragment)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return withoutFragment.trimEnd('/')
            val host = uri.host?.lowercase(Locale.US)?.removePrefix("www.") ?: return withoutFragment.trimEnd('/')
            val port = if (uri.port != -1 && uri.port != 80 && uri.port != 443) ":${uri.port}" else ""
            val path = (uri.rawPath ?: "").trimEnd('/')
            val trackingKeys = setOf("fbclid", "gclid", "igsh", "igshid", "_r", "_t", "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "ref", "si")
            val filteredQuery = uri.rawQuery
                ?.split('&')
                ?.filter { pair ->
                    val k = pair.substringBefore('=').lowercase(Locale.US)
                    k.isNotBlank() && k !in trackingKeys
                }
                ?.sorted()
                ?.joinToString("&")
                .orEmpty()
            val queryPart = if (filteredQuery.isNotBlank()) "?$filteredQuery" else ""
            "$scheme://$host$port$path$queryPart"
        } catch (_: Exception) {
            trimmed.substringBefore('#').trimEnd('/').lowercase(Locale.US)
        }
    }

    fun sanitizeFileName(rawName: String, fallbackExt: String = "bin"): String {
        val raw = rawName.trim()
        val lastDotRaw = raw.lastIndexOf('.')
        val rawExt = if (lastDotRaw > 0 && lastDotRaw < raw.length - 1 && (raw.length - lastDotRaw - 1) <= 6) {
            raw.substring(lastDotRaw + 1).lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
        } else ""
        val ext = rawExt.ifBlank { fallbackExt.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").ifBlank { "bin" } }
        val baseRaw = if (rawExt.isNotBlank()) raw.substring(0, lastDotRaw) else raw

        val cleanedBase = baseRaw
            .replace("..", "_")
            .replace(Regex("""[\\/:*?"<>|\u0000-\u001F\u007F]"""), " ")
            .replace(Regex("""[^\p{L}\p{M}\p{N}._\-() ]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""_{2,}"""), "_")
            .trim(' ', '.', '_', '-')

        val limitedBase = if (cleanedBase.length > 80) {
            cleanedBase.take(80).trimEnd(' ', '.', '_', '-')
        } else cleanedBase

        val finalBase = if (limitedBase.isBlank()) "download_${System.currentTimeMillis()}" else limitedBase
        return "$finalBase.$ext"
    }

    /** Produces a clean human-readable display title without path separators or control chars. */
    fun cleanDisplayTitle(rawTitle: String, fallback: String = "Media"): String {
        val cleaned = rawTitle
            .replace(Regex("""[\u0000-\u001F\u007F]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return if (cleaned.isBlank()) fallback else cleaned.take(120)
    }

    fun classifyMimeType(mimeType: String?, fileName: String? = null): MediaCategory {
        val mime = mimeType?.lowercase(Locale.US).orEmpty()
        val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.US).orEmpty()
        return when {
            mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp") -> MediaCategory.VIDEO
            mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "aac", "ogg", "flac", "wav", "opus") -> MediaCategory.AUDIO
            mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic") -> MediaCategory.IMAGE
            mime.contains("zip") || mime.contains("rar") || ext in setOf("zip", "tar", "gz", "7z") -> MediaCategory.ARCHIVE
            mime.startsWith("application/pdf") || mime.startsWith("text/") || ext in setOf("pdf", "txt", "doc", "docx", "json", "srt", "vtt", "lrc") -> MediaCategory.DOCUMENT
            else -> MediaCategory.OTHER
        }
    }

    fun extensionFromMime(mimeType: String?): String {
        val mime = mimeType?.lowercase(Locale.US)?.substringBefore(';')?.trim().orEmpty()
        return when (mime) {
            "video/mp4" -> "mp4"
            "video/webm" -> "webm"
            "video/x-matroska" -> "mkv"
            "audio/mpeg" -> "mp3"
            "audio/mp4", "audio/aac" -> "m4a"
            "audio/ogg" -> "ogg"
            "audio/flac" -> "flac"
            "audio/wav", "audio/x-wav" -> "wav"
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "application/pdf" -> "pdf"
            "application/zip" -> "zip"
            else -> "bin"
        }
    }

    fun computeFileHash(file: File, algorithm: String = "SHA-256"): String {
        if (!file.exists() || !file.isFile) return ""
        val digest = MessageDigest.getInstance(algorithm)
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(16 * 1024)
            var read: Int
            while (fis.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun computeBytesSha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun resolveUniqueFile(directory: File, desiredName: String): File {
        if (!directory.exists()) directory.mkdirs()
        var candidate = File(directory, desiredName)
        if (!candidate.exists()) return candidate
        val dotIdx = desiredName.lastIndexOf('.')
        val base = if (dotIdx > 0) desiredName.substring(0, dotIdx) else desiredName
        val ext = if (dotIdx > 0) desiredName.substring(dotIdx) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(directory, "$base ($counter)$ext")
            counter++
        }
        return candidate
    }

    fun getAppMediaRoot(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val root = File(base, "VDPlayer")
        if (!root.exists()) root.mkdirs()
        return root
    }

    fun getAppSubDir(context: Context, category: MediaCategory): File {
        val sub = when (category) {
            MediaCategory.VIDEO -> "Videos"
            MediaCategory.AUDIO -> "Audio"
            MediaCategory.IMAGE -> "Images"
            MediaCategory.DOCUMENT -> "Documents"
            MediaCategory.ARCHIVE -> "Archives"
            MediaCategory.OTHER -> "Files"
        }
        val dir = File(getAppMediaRoot(context), sub)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getVaultDir(context: Context): File {
        val dir = File(context.filesDir, "vault")
        if (!dir.exists()) dir.mkdirs()
        val nomedia = File(dir, ".nomedia")
        if (!nomedia.exists()) nomedia.createNewFile()
        return dir
    }

    fun getFileNameFromUri(context: Context, uri: Uri): String {
        if (uri.scheme == "file") return File(uri.path ?: "").name
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                return cursor.getString(nameIndex) ?: "media_${System.currentTimeMillis()}"
            }
        }
        return uri.lastPathSegment ?: "media_${System.currentTimeMillis()}"
    }

    /**
     * Normalizes a real media format label from API metadata (supports up to 8K / 4320p).
     * Never fabricates resolutions higher than the reported metadata.
     */
    fun normalizeQualityLabel(
        rawQuality: String?,
        height: Long? = null,
        width: Long? = null,
        isAudio: Boolean = false,
        abrKbps: Long? = null,
        labelHint: String? = null
    ): String {
        val combined = "${rawQuality.orEmpty()} ${labelHint.orEmpty()}".lowercase(Locale.US)
        if (isAudio) {
            val detectedKbps = abrKbps?.takeIf { it > 0L }
                ?: Regex("""(\d{2,4})\s*k(?:bps)?""").find(combined)?.groupValues?.get(1)?.toLongOrNull()
            return if (detectedKbps != null && detectedKbps in 16L..2000L) {
                "Audio ${detectedKbps}kbps"
            } else if (combined.contains("flac") || combined.contains("lossless")) {
                "Lossless Audio"
            } else if (combined.contains("mp3")) {
                "MP3 Audio"
            } else {
                "Best Audio"
            }
        }

        // Handle both landscape (width x height) and portrait vertical videos (TikTok/Reels: e.g. 2160x3840)
        val dimMax = maxOf(height ?: 0L, width ?: 0L)
        val dimMin = if ((height ?: 0L) > 0L && (width ?: 0L) > 0L) minOf(height!!, width!!) else dimMax
        val isNoWm = combined.contains("no wm") || combined.contains("nowatermark") || combined.contains("no watermark")
        val wmSuffix = if (isNoWm) " (No WM)" else ""

        // Use shorter edge for standard resolution naming when both edges are known (e.g. 1080x1920 -> 1080p, 2160x3840 -> 4K)
        val effectiveP = when {
            dimMin > 0L -> dimMin
            else -> Regex("""(\d{3,4})\s*p""").find(combined)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        }

        return when {
            effectiveP >= 4320L || combined.contains("8k") || combined.contains("4320") -> "8K$wmSuffix"
            effectiveP >= 2160L || combined.contains("4k") || combined.contains("2160") || combined.contains("uhd") -> "4K$wmSuffix"
            effectiveP >= 1440L || combined.contains("2k") || combined.contains("1440") || combined.contains("qhd") -> "2K$wmSuffix"
            effectiveP >= 1080L || combined.contains("1080") || combined.contains("fhd") || combined.contains("full hd") -> "1080p$wmSuffix"
            effectiveP >= 720L || combined.contains("720") -> "720p$wmSuffix"
            effectiveP >= 540L || combined.contains("540") -> "540p$wmSuffix"
            effectiveP >= 480L || combined.contains("480") -> "480p$wmSuffix"
            effectiveP >= 360L || combined.contains("360") -> "360p$wmSuffix"
            effectiveP >= 240L || combined.contains("240") -> "240p$wmSuffix"
            effectiveP >= 144L || combined.contains("144") -> "144p$wmSuffix"
            isNoWm -> "HD No WM"
            combined.contains("hd") -> "HD"
            combined.contains("sd") || combined.contains("watermark") -> "SD"
            !rawQuality.isNullOrBlank() -> rawQuality.trim().take(24)
            else -> "Original"
        }
    }

    /** Computes sort priority so highest real video resolution comes first, then best audio bitrate. */
    fun qualitySortRank(
        quality: String,
        mimeType: String,
        label: String = "",
        estimatedBytes: Long = -1L
    ): Int {
        val m = mimeType.lowercase(Locale.US)
        val text = "$quality $label".lowercase(Locale.US)
        val isAudio = m.startsWith("audio/") || (text.contains("audio") && !m.startsWith("video/"))
        val isImage = m.startsWith("image/")

        if (isImage) {
            val resBoost = when {
                text.contains("8k") || text.contains("4320") -> 40
                text.contains("4k") || text.contains("2160") -> 30
                text.contains("original") -> 25
                else -> 10
            }
            return 500 + resBoost
        }

        if (isAudio) {
            val kbps = Regex("""(\d{2,4})\s*k(?:bps)?""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val base = when {
                text.contains("lossless") || m.contains("flac") -> 380
                kbps > 0 -> (100 + kbps.coerceAtMost(320) * 0.8f).toInt()
                text.contains("best") -> 260
                m.contains("mpeg") || text.contains("mp3") -> 220
                else -> 180
            }
            return base
        }

        val noWmBonus = if (text.contains("no wm") || text.contains("nowatermark") || text.contains("no watermark")) 20 else 0
        val base = when {
            text.contains("8k") || text.contains("4320") -> 1800
            text.contains("4k") || text.contains("2160") || text.contains("uhd") -> 1600
            text.contains("2k") || text.contains("1440") || text.contains("qhd") -> 1400
            text.contains("1080") || text.contains("fhd") || text.contains("full hd") -> 1200
            text.contains("720") -> 1000
            text.contains("hd") -> 950
            text.contains("540") -> 860
            text.contains("480") -> 800
            text.contains("360") -> 700
            text.contains("sd") -> 650
            text.contains("240") -> 600
            text.contains("144") -> 550
            text.contains("original") || text.contains("primary") || text.contains("default") -> 920
            else -> 760
        }
        val sizeBonus = if (estimatedBytes > 0L) (estimatedBytes / (2L * 1024L * 1024L)).toInt().coerceIn(0, 15) else 0
        return base + noWmBonus + sizeBonus
    }

    /** Removes duplicate URLs and sorts options strictly highest real quality first (video -> image -> audio). */
    fun sortAndDedupeOptions(options: List<com.tkofficial.videodownloder.models.MediaFormatOption>): List<com.tkofficial.videodownloder.models.MediaFormatOption> {
        val seenUrls = LinkedHashSet<String>()
        return options
            .filter { opt -> opt.downloadUrl.isNotBlank() && seenUrls.add(opt.downloadUrl.trim()) }
            .sortedWith(
                compareByDescending<com.tkofficial.videodownloder.models.MediaFormatOption> {
                    qualitySortRank(it.quality, it.mimeType, it.label, it.estimatedBytes)
                }.thenByDescending { it.estimatedBytes }
            )
            .mapIndexed { idx, opt -> opt.copy(id = "opt_$idx") }
    }
}
