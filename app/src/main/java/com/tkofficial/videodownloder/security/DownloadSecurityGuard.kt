package com.tkofficial.videodownloder.security

import java.io.File
import java.io.FileInputStream
import java.net.InetAddress
import java.net.URI
import java.security.MessageDigest
import java.util.Locale

data class DownloadUrlCheck(
    val allowed: Boolean,
    val reason: String? = null,
    val isCleartextHttp: Boolean = false
)

/**
 * Pure JVM-testable security validator for download URLs, filenames,
 * file path confinement, risky executable detection, and SHA-256 checksums.
 */
object DownloadSecurityGuard {

    private val RISKY_EXTENSIONS = setOf(
        "apk", "apks", "xapk", "dex", "jar", "so",
        "exe", "msi", "bat", "cmd", "sh", "scr", "vbs", "ps1"
    )

    private val BLOCKED_HOSTNAMES = setOf(
        "localhost",
        "localhost.localdomain",
        "metadata.google.internal",
        "metadata",
        "ip6-localhost",
        "ip6-loopback"
    )

    /**
     * Validates an external download URL:
     * - Restricts scheme strictly to https (or http when [allowCleartextHttp] is true).
     * - Blocks credential-in-URL phishing patterns (user:pass@host).
     * - Blocks loopback, private RFC1918, link-local, metadata, and unspecified IPs.
     */
    fun validateDownloadUrl(rawUrl: String, allowCleartextHttp: Boolean = false): DownloadUrlCheck {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return DownloadUrlCheck(allowed = false, reason = "Empty download URL.")
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return DownloadUrlCheck(allowed = false, reason = "Malformed URL.")

        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        if (scheme != "https" && scheme != "http") {
            return DownloadUrlCheck(allowed = false, reason = "Blocked unsafe URL scheme ($scheme).")
        }
        val isHttp = scheme == "http"
        if (isHttp && !allowCleartextHttp) {
            return DownloadUrlCheck(
                allowed = false,
                reason = "Insecure HTTP blocked. Use HTTPS or allow HTTP in Downloads settings.",
                isCleartextHttp = true
            )
        }
        if (!uri.rawUserInfo.isNullOrEmpty()) {
            return DownloadUrlCheck(allowed = false, reason = "Blocked URL containing embedded credentials.")
        }
        val host = uri.host?.lowercase(Locale.US)?.trimEnd('.')
            ?: return DownloadUrlCheck(allowed = false, reason = "URL host is missing.")
        if (host in BLOCKED_HOSTNAMES || host.endsWith(".local") || host.endsWith(".internal")) {
            return DownloadUrlCheck(allowed = false, reason = "Blocked local or internal network host.")
        }
        if (isLiteralPrivateOrLoopbackIp(host)) {
            return DownloadUrlCheck(allowed = false, reason = "Blocked private or loopback IP address.")
        }
        return DownloadUrlCheck(allowed = true, isCleartextHttp = isHttp)
    }

    /**
     * Sanitizes an untrusted filename to prevent path traversal, control chars, or null-byte injection.
     */
    fun sanitizeSafeFileName(rawName: String, fallbackExt: String = "bin"): String {
        val stripped = rawName
            .replace('\u0000', '_')
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("..", "_")
            .replace(Regex("[<>:\"|?*\\p{Cntrl}]"), "_")
            .trim()
            .trim('.')
        val ext = fallbackExt.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").ifBlank { "bin" }
        val base = stripped.ifBlank { "download.$ext" }
        return if (base.contains('.')) base.take(120) else "${base.take(110)}.$ext"
    }

    /**
     * Ensures [targetFile] stays strictly inside [allowedBaseDir] after canonical resolution.
     */
    fun isPathConfined(targetFile: File, allowedBaseDir: File): Boolean {
        return runCatching {
            val base = allowedBaseDir.canonicalPath.trimEnd(File.separatorChar) + File.separator
            val target = targetFile.canonicalPath
            target.startsWith(base)
        }.getOrDefault(false)
    }

    /**
     * Returns true if the filename carries an executable or installer extension that deserves a warning.
     */
    fun isRiskyExecutableFile(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return ext in RISKY_EXTENSIONS
    }

    /**
     * Streams a real SHA-256 hex digest from [file].
     */
    fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = fis.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isLiteralPrivateOrLoopbackIp(host: String): Boolean {
        val cleanHost = host.removePrefix("[").removeSuffix("]")
        val looksLikeIp = cleanHost.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")) || cleanHost.contains(':')
        if (!looksLikeIp) return false
        return runCatching {
            val addr = InetAddress.getByName(cleanHost)
            val bytes = addr.address
            if (addr.isLoopbackAddress || addr.isAnyLocalAddress || addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress || addr.isMulticastAddress
            ) {
                return@runCatching true
            }
            if (bytes.size == 4) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                // CGNAT 100.64.0.0/10
                if (b0 == 100 && b1 in 64..127) return@runCatching true
                // 0.0.0.0/8
                if (b0 == 0) return@runCatching true
            } else if (bytes.size == 16) {
                // IPv6 Unique Local fc00::/7
                val b0 = bytes[0].toInt() and 0xFF
                if ((b0 and 0xFE) == 0xFC) return@runCatching true
            }
            false
        }.getOrDefault(false)
    }
}
