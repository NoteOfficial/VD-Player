package com.tkofficial.videodownloder.engine

/**
 * Redacts cookies, Bearer tokens, auth headers, JSON cookie values, Netscape rows,
 * and signed query parameters before logs are displayed or exported.
 */
object LogSanitizer {

    private val bearerRegex = Regex("""(?i)(Bearer\s+)[A-Za-z0-9._\-+/=]+""")
    private val kvRegex = Regex("""(?i)\b(cookie|authorization|sessionid|xs|c_user|sapisid|ttwid|api_key)\s*[:=]\s*([^\s;&,"']+)""")
    private val jsonValueRegex = Regex("""(?i)("value"\s*:\s*")[^"]*(")""")
    private val queryRegex = Regex("""([?&](token|sig|signature|key|api_key|expires|oh|oe)=)([^&#\s]+)""", RegexOption.IGNORE_CASE)

    fun sanitize(raw: String): String {
        if (raw.isEmpty()) return ""
        var text = raw
        text = bearerRegex.replace(text, "$1***")
        text = kvRegex.replace(text, "$1=***")
        text = jsonValueRegex.replace(text, "$1***$2")
        text = queryRegex.replace(text, "$1***")
        return text.lines().joinToString("\n") { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                val cols = line.split('\t')
                if (cols.size >= 7) {
                    val copy = cols.toMutableList()
                    copy[6] = "***"
                    copy.joinToString("\t")
                } else {
                    line
                }
            } else {
                line
            }
        }
    }
}
