package com.tkofficial.videodownloder.engine

import org.json.JSONArray
import java.net.URI

data class ParsedCookie(
    val domain: String,
    val includeSubdomains: Boolean,
    val path: String,
    val secure: Boolean,
    val expiresEpochSec: Long,
    val name: String,
    val value: String
)

data class CookieHealthReport(
    val totalCount: Int,
    val activeCount: Int,
    val expiredCount: Int,
    val facebookReady: Boolean,
    val instagramReady: Boolean,
    val tiktokReady: Boolean,
    val youtubeReady: Boolean,
    val maskedSummary: String
)

/**
 * Normalizes Netscape cookies.txt (including headerless and #HttpOnly_ lines),
 * Cookie-Editor JSON arrays, and raw Cookie headers; merges multi-platform entries safely
 * and builds HTTPS domain-scoped Cookie headers excluding expired cookies.
 */
object CookieFormatter {

    private const val NETSCAPE_HEADER = "# Netscape HTTP Cookie File"

    fun parseAndNormalize(rawInput: String, defaultDomain: String = ""): List<ParsedCookie> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()

        return when {
            trimmed.startsWith("[") -> parseJsonArray(trimmed)
            trimmed.contains('\t') -> parseNetscape(trimmed)
            else -> parseHeaderString(trimmed, defaultDomain)
        }
    }

    private fun parseNetscape(raw: String): List<ParsedCookie> {
        val out = mutableListOf<ParsedCookie>()
        for (rawLine in raw.lines()) {
            var line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#HttpOnly_")) {
                line = line.removePrefix("#HttpOnly_")
            } else if (line.startsWith("#")) {
                continue
            }
            val parts = line.split('\t')
            if (parts.size < 7) continue
            val domain = parts[0].trim().lowercase()
            val name = parts[5].trim()
            if (domain.isEmpty() || name.isEmpty()) continue
            val includeSub = parts[1].trim().equals("TRUE", ignoreCase = true) || domain.startsWith(".")
            val path = parts[2].trim().ifEmpty { "/" }
            val secure = parts[3].trim().equals("TRUE", ignoreCase = true)
            val expires = parts[4].trim().toDoubleOrNull()?.toLong() ?: 0L
            val value = parts[6]
            out.add(ParsedCookie(domain, includeSub, path, secure, expires, name, value))
        }
        return out
    }

    private fun parseJsonArray(raw: String): List<ParsedCookie> = runCatching {
        val arr = JSONArray(raw)
        val out = mutableListOf<ParsedCookie>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val domain = obj.optString("domain").trim().lowercase()
            val name = obj.optString("name").trim()
            if (domain.isEmpty() || name.isEmpty()) continue
            val value = obj.optString("value")
            val path = obj.optString("path", "/").ifEmpty { "/" }
            val secure = obj.optBoolean("secure", true)
            val expires = when {
                obj.has("expirationDate") && !obj.isNull("expirationDate") ->
                    obj.optDouble("expirationDate", 0.0).toLong()
                obj.has("expires") && !obj.isNull("expires") ->
                    obj.optLong("expires", 0L)
                else -> 0L
            }
            val includeSub = domain.startsWith(".") || !obj.optBoolean("hostOnly", false)
            out.add(ParsedCookie(domain, includeSub, path, secure, expires, name, value))
        }
        out
    }.getOrDefault(emptyList())

    private fun parseHeaderString(raw: String, defaultDomain: String): List<ParsedCookie> {
        val cleanDomain = defaultDomain.trim().lowercase().ifEmpty { return emptyList() }
        val body = raw.removePrefix("Cookie:").removePrefix("cookie:").trim()
        return body.split(';').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val name = pair.substring(0, idx).trim()
            val value = pair.substring(idx + 1).trim()
            if (name.isEmpty()) return@mapNotNull null
            ParsedCookie(
                domain = cleanDomain,
                includeSubdomains = cleanDomain.startsWith("."),
                path = "/",
                secure = true,
                expiresEpochSec = 0L,
                name = name,
                value = value
            )
        }
    }

    fun mergeCookies(existing: List<ParsedCookie>, incoming: List<ParsedCookie>): List<ParsedCookie> {
        val map = LinkedHashMap<String, ParsedCookie>()
        for (c in existing) {
            map[cookieKey(c)] = c
        }
        for (c in incoming) {
            map[cookieKey(c)] = c
        }
        return map.values.toList()
    }

    private fun cookieKey(c: ParsedCookie): String =
        "${c.domain.lowercase()}|${c.path}|${c.name}"

    fun toNetscapeString(cookies: List<ParsedCookie>): String {
        val sb = StringBuilder(NETSCAPE_HEADER).append('\n')
        for (c in cookies) {
            val flag = if (c.includeSubdomains) "TRUE" else "FALSE"
            val secure = if (c.secure) "TRUE" else "FALSE"
            sb.append(c.domain).append('\t')
                .append(flag).append('\t')
                .append(c.path.ifEmpty { "/" }).append('\t')
                .append(secure).append('\t')
                .append(c.expiresEpochSec.coerceAtLeast(0L)).append('\t')
                .append(c.name).append('\t')
                .append(c.value).append('\n')
        }
        return sb.toString()
    }

    fun buildHealthReport(
        cookies: List<ParsedCookie>,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): CookieHealthReport {
        val active = cookies.filter { it.expiresEpochSec == 0L || it.expiresEpochSec > nowEpochSec }
        val expired = cookies.size - active.size
        fun hasAny(domains: Set<String>, names: Set<String>): Boolean = active.any { c ->
            domains.any { d -> c.domain.trimStart('.').endsWith(d) } &&
                c.name.lowercase() in names
        }
        val fbReady = hasAny(setOf("facebook.com", "fb.com"), setOf("c_user", "xs", "datr"))
        val igReady = hasAny(setOf("instagram.com"), setOf("sessionid", "ds_user_id"))
        val ttReady = hasAny(setOf("tiktok.com"), setOf("sessionid", "ttwid", "sid_tt"))
        val ytReady = hasAny(setOf("youtube.com", "google.com"), setOf("sapisid", "sid", "__secure-3psid", "login_info"))

        val readyPlatforms = buildList {
            if (fbReady) add("Facebook")
            if (igReady) add("Instagram")
            if (ttReady) add("TikTok")
            if (ytReady) add("YouTube")
        }
        val summary = if (active.isEmpty()) {
            "No active cookies stored"
        } else {
            val plat = if (readyPlatforms.isEmpty()) "Generic" else readyPlatforms.joinToString(", ")
            "${active.size} active, $expired expired • Ready: $plat"
        }
        return CookieHealthReport(
            totalCount = cookies.size,
            activeCount = active.size,
            expiredCount = expired,
            facebookReady = fbReady,
            instagramReady = igReady,
            tiktokReady = ttReady,
            youtubeReady = ytReady,
            maskedSummary = LogSanitizer.sanitize(summary)
        )
    }

    /**
     * Builds an HTTPS domain-scoped Cookie header excluding expired cookies.
     * Returns null for plaintext HTTP or mismatched hosts.
     */
    fun buildCookieHeaderForUrl(
        url: String,
        cookies: List<ParsedCookie>,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.rawPath.orEmpty().ifEmpty { "/" }

        val pairs = cookies.filter { c ->
            val notExpired = c.expiresEpochSec == 0L || c.expiresEpochSec > nowEpochSec
            val d = c.domain.lowercase().trimStart('.')
            val hostMatch = d.isNotEmpty() && (host == d || host.endsWith(".$d"))
            val pathMatch = path.startsWith(c.path.ifEmpty { "/" })
            notExpired && hostMatch && pathMatch
        }.map { "${it.name}=${it.value}" }

        return if (pairs.isEmpty()) null else pairs.joinToString("; ")
    }
}
