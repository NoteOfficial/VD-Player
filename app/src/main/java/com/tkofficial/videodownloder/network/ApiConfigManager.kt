package com.tkofficial.videodownloder.network

import android.content.Context
import android.net.Uri
import com.tkofficial.videodownloder.data.AppSettings
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

data class NormalizedEndpoint(
    val baseUrl: String,
    val extractedApiKey: String? = null
)

@Serializable
data class MediaServiceFileConfig(
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("status") val status: String = "not_configured",
    @SerialName("primary_endpoint") val primaryEndpoint: String = "",
    @SerialName("secondary_endpoint") val secondaryEndpoint: String = "",
    @SerialName("backup_endpoint") val backupEndpoint: String = "",
    @SerialName("api_version") val apiVersion: String = "v1",
    @SerialName("request_timeout_seconds") val requestTimeoutSeconds: Int = 30,
    @SerialName("connect_timeout_seconds") val connectTimeoutSeconds: Int = 15,
    @SerialName("retry_limit") val retryLimit: Int = 2
)

@Serializable
data class AppSettingsFileRoot(
    @SerialName("media_service") val mediaService: MediaServiceFileConfig = MediaServiceFileConfig()
)

enum class ApiConfigStatus(val code: String) {
    NOT_CONFIGURED("API Not Configured"),
    CONFIGURED_READY("Configured"),
    CONNECTED("Connected / Ready"),
    CONNECTION_FAILED("API Connection Failed"),
    INVALID_CONFIG("Invalid Configuration"),
    AUTH_FAILED("Authentication Failed"),
    DOWNLOAD_BLOCKED("Download Blocked")
}

data class ApiTestResult(
    val status: ApiConfigStatus,
    val message: String,
    val activeEndpoint: String? = null,
    val httpCode: Int? = null
)

class ApiConfigManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    companion object {
        private const val ASSET_CONFIG_PATH = "configuration/app_settings.json"
        internal const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }

        fun parseConfigJson(rawJson: String): Result<MediaServiceFileConfig> = runCatching {
            val root = json.decodeFromString<AppSettingsFileRoot>(rawJson)
            root.mediaService.copy(
                requestTimeoutSeconds = root.mediaService.requestTimeoutSeconds.coerceIn(5, 120),
                connectTimeoutSeconds = root.mediaService.connectTimeoutSeconds.coerceIn(5, 60),
                retryLimit = root.mediaService.retryLimit.coerceIn(0, 5),
                apiVersion = root.mediaService.apiVersion.ifBlank { "v1" }
            )
        }

        fun serializeConfigJson(config: MediaServiceFileConfig): String {
            return json.encodeToString(AppSettingsFileRoot(config))
        }

        fun isValidEndpointUrl(endpoint: String, allowHttp: Boolean = false): Boolean {
            val trimmed = endpoint.trim()
            if (trimmed.isBlank()) return false
            return try {
                val uri = URI(trimmed)
                val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
                val okScheme = if (allowHttp) (scheme == "https" || scheme == "http") else (scheme == "https")
                okScheme && !uri.host.isNullOrBlank()
            } catch (_: Exception) {
                false
            }
        }

        fun resolveOrderedEndpoints(settings: AppSettings): List<String> {
            return listOf(
                settings.customExtractorEndpoint,
                settings.secondaryExtractorEndpoint,
                settings.backupExtractorEndpoint
            ).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }

        fun computeStaticStatus(settings: AppSettings): ApiConfigStatus {
            val endpoints = resolveOrderedEndpoints(settings)
            if (endpoints.isEmpty()) return ApiConfigStatus.NOT_CONFIGURED
            if (endpoints.any { !isValidEndpointUrl(it, allowHttp = settings.allowCleartextHttp) }) {
                return ApiConfigStatus.INVALID_CONFIG
            }
            return if (settings.apiEnabled) ApiConfigStatus.CONFIGURED_READY else ApiConfigStatus.NOT_CONFIGURED
        }
        fun normalizeEndpointInput(rawEndpoint: String): NormalizedEndpoint {
            val trimmed = rawEndpoint.trim()
            if (trimmed.isBlank()) return NormalizedEndpoint("")
            val httpUrl = trimmed.toHttpUrlOrNull() ?: return NormalizedEndpoint(trimmed)
            val keyParamNames = setOf("api_key", "apikey", "key", "token")
            val sampleTargetParams = setOf("url", "link", "q", "query", "song", "message", "text", "word")
            var extractedKey: String? = null
            var changed = false
            val builder = httpUrl.newBuilder()
            for (name in httpUrl.queryParameterNames) {
                val lower = name.lowercase(Locale.US)
                if (lower in keyParamNames) {
                    val value = httpUrl.queryParameter(name)?.trim()
                    if (!value.isNullOrBlank() && extractedKey == null) {
                        extractedKey = value
                    }
                    builder.removeAllQueryParameters(name)
                    changed = true
                } else if (lower in sampleTargetParams) {
                    builder.removeAllQueryParameters(name)
                    changed = true
                }
            }
            val cleanUrl = if (changed) builder.build().toString() else trimmed
            return NormalizedEndpoint(baseUrl = cleanUrl, extractedApiKey = extractedKey)
        }

        fun extractRawApiKey(rawInput: String): String {
            val trimmed = rawInput.trim()
            if (trimmed.isBlank() || trimmed == "YOUR_DOWNLOADER_API_KEY") return ""
            if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return normalizeEndpointInput(trimmed).extractedApiKey.orEmpty().trim()
            }
            val lower = trimmed.lowercase(Locale.US)
            if (lower.startsWith("bearer ")) {
                return trimmed.substring(7).trim()
            }
            val queryLike = if (trimmed.startsWith("?")) trimmed.substring(1) else trimmed
            val queryMatch = Regex(
                """^(?:api_key|apikey|key|token)=([^&\s]+)""",
                RegexOption.IGNORE_CASE
            ).find(queryLike)
            if (queryMatch != null) {
                val rawVal = queryMatch.groupValues[1]
                return runCatching {
                    java.net.URLDecoder.decode(rawVal, "UTF-8").trim()
                }.getOrDefault(rawVal.trim())
            }
            return trimmed
        }

        fun prefersGetQueryMethod(rawEndpoint: String): Boolean {
            val trimmed = rawEndpoint.trim()
            val httpUrl = trimmed.toHttpUrlOrNull() ?: return false
            val lowerHost = httpUrl.host.lowercase(Locale.US)
            val lowerPath = httpUrl.encodedPath.lowercase(Locale.US).trimEnd('/')
            val hasKeyQuery = httpUrl.queryParameterNames.any {
                it.lowercase(Locale.US) in setOf("api_key", "apikey", "key", "token")
            }
            if (hasKeyQuery || lowerHost.endsWith(".workers.dev")) return true
            if (lowerPath.isEmpty()) return true
            val knownGetPaths = setOf(
                "/facebook", "/tiktok", "/instagram", "/twitter",
                "/pinterest", "/terabox", "/all", "/download"
            )
            return knownGetPaths.any { lowerPath == it || lowerPath.endsWith(it) }
        }

        fun buildGetQueryUrl(endpoint: String, targetUrl: String, apiKey: String): String {
            val httpUrl = endpoint.trim().toHttpUrlOrNull()
            if (httpUrl == null) {
                val sep = if (endpoint.contains('?')) "&" else "?"
                val encodedTarget = java.net.URLEncoder.encode(targetUrl, "UTF-8")
                return if (apiKey.isNotBlank()) {
                    val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
                    "$endpoint${sep}api_key=$encodedKey&url=$encodedTarget"
                } else {
                    "$endpoint${sep}url=$encodedTarget"
                }
            }
            val builder = httpUrl.newBuilder()
            val hasExistingKey = httpUrl.queryParameterNames.any {
                it.lowercase(Locale.US) in setOf("api_key", "apikey", "key", "token")
            }
            if (apiKey.isNotBlank() && !hasExistingKey) {
                builder.setQueryParameter("api_key", apiKey.trim())
            }
            val lowerPath = httpUrl.encodedPath.lowercase(Locale.US).trimEnd('/')
            val targetParam = if (lowerPath.endsWith("/terabox")) "link" else "url"
            builder.removeAllQueryParameters("url")
            builder.removeAllQueryParameters("link")
            builder.setQueryParameter(targetParam, targetUrl)
            return builder.build().toString()
        }

        fun detectPlatformSlot(targetUrl: String): com.tkofficial.videodownloder.models.ApiPlatformSlot {
            val host = runCatching { URI(targetUrl.trim()).host.orEmpty().lowercase(Locale.US) }.getOrDefault("")
            return when {
                host.contains("tiktok.com") -> com.tkofficial.videodownloder.models.ApiPlatformSlot.TIKTOK
                host.contains("youtube.com") || host == "youtu.be" || host.endsWith(".youtu.be") ->
                    com.tkofficial.videodownloder.models.ApiPlatformSlot.YOUTUBE
                host.contains("instagram.com") || host.contains("instagr.am") ->
                    com.tkofficial.videodownloder.models.ApiPlatformSlot.INSTAGRAM
                host.contains("facebook.com") || host.contains("fb.watch") || host == "fb.com" || host.endsWith(".fb.com") ->
                    com.tkofficial.videodownloder.models.ApiPlatformSlot.FACEBOOK
                host.contains("snapchat.com") || host.contains("snap.com") ->
                    com.tkofficial.videodownloder.models.ApiPlatformSlot.SNAPCHAT
                else -> com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE
            }
        }

        /** Scrubs any api_key/token query params or Bearer tokens so raw secrets never appear in UI messages. */
        fun maskSecretsInText(text: String): String {
            return text
                .replace(Regex("""([?&](?:api_key|apikey|key|token)=)[^&\s"'<>]+""", RegexOption.IGNORE_CASE), "$1***")
                .replace(Regex("""(Bearer\s+)[^\s"'<>]+""", RegexOption.IGNORE_CASE), "$1***")
                .replace(Regex("""sk_[a-zA-Z0-9_-]{8,}"""), "***")
        }

        fun resolveDefaultConfig(assetConfig: MediaServiceFileConfig): MediaServiceFileConfig {
            return if (assetConfig.enabled && assetConfig.primaryEndpoint.isNotBlank()) {
                assetConfig
            } else if (CustomApiConfig.isConfigured()) {
                CustomApiConfig.toFileConfig()
            } else {
                assetConfig
            }
        }
    }

    fun loadDefaultAssetConfig(): MediaServiceFileConfig {
        val assetCfg = runCatching {
            context.assets.open(ASSET_CONFIG_PATH).bufferedReader(Charsets.UTF_8).use { reader ->
                parseConfigJson(reader.readText()).getOrDefault(MediaServiceFileConfig())
            }
        }.getOrDefault(MediaServiceFileConfig())
        return resolveDefaultConfig(assetCfg)
    }

    suspend fun importConfigFromUri(uri: Uri): Result<MediaServiceFileConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to read selected JSON file.")
            parseConfigJson(text).getOrThrow()
        }
    }

    suspend fun exportConfigToUri(uri: Uri, settings: AppSettings): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = MediaServiceFileConfig(
                enabled = settings.apiEnabled,
                status = if (resolveOrderedEndpoints(settings).isEmpty()) "not_configured" else "configured",
                primaryEndpoint = settings.customExtractorEndpoint,
                secondaryEndpoint = settings.secondaryExtractorEndpoint,
                backupEndpoint = settings.backupExtractorEndpoint,
                apiVersion = settings.apiVersion,
                requestTimeoutSeconds = settings.requestTimeoutSeconds,
                connectTimeoutSeconds = settings.connectTimeoutSeconds,
                retryLimit = settings.retryLimit
            )
            val payload = serializeConfigJson(cfg)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(payload)
            } ?: error("Unable to write JSON file.")
        }
    }

    suspend fun testConnection(
        settings: AppSettings,
        decryptedApiKey: String
    ): ApiTestResult = withContext(Dispatchers.IO) {
        val endpoints = resolveOrderedEndpoints(settings)
        if (endpoints.isEmpty()) {
            return@withContext ApiTestResult(
                status = ApiConfigStatus.NOT_CONFIGURED,
                message = ApiConfigStatus.NOT_CONFIGURED.code
            )
        }

        val invalid = endpoints.firstOrNull { !isValidEndpointUrl(it, allowHttp = settings.allowCleartextHttp) }
        if (invalid != null) {
            return@withContext ApiTestResult(
                status = ApiConfigStatus.INVALID_CONFIG,
                message = "Invalid Configuration"
            )
        }

        val client = okHttpClient.newBuilder()
            .connectTimeout(settings.connectTimeoutSeconds.coerceIn(5, 60).toLong(), TimeUnit.SECONDS)
            .readTimeout(settings.requestTimeoutSeconds.coerceIn(10, 120).toLong(), TimeUnit.SECONDS)
            .build()

        var lastError = ApiConfigStatus.CONNECTION_FAILED.code
        var lastStatus = ApiConfigStatus.CONNECTION_FAILED
        var lastCode: Int? = null
        val versionHeader = settings.apiVersion.ifBlank { "v1" }

        for (rawEndpoint in endpoints) {
            val normalized = normalizeEndpointInput(rawEndpoint)
            val endpoint = normalized.baseUrl
            val effectiveKey = extractRawApiKey(decryptedApiKey).ifBlank { normalized.extractedApiKey.orEmpty() }
            val host = FormatUtils.extractHost(endpoint)
            val attempts = (settings.retryLimit.coerceIn(0, 3)) + 1
            val preferGetProbe = prefersGetQueryMethod(rawEndpoint)

            for (attempt in 0 until attempts) {
                var stopEndpointRetries = false
                val res = runCatching {
                    fun baseReq(url: String = endpoint): Request.Builder = Request.Builder()
                        .url(url)
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .header("Accept", "application/json")
                        .header("X-Api-Version", versionHeader)
                        .apply {
                            if (effectiveKey.isNotBlank()) {
                                header("Authorization", "Bearer $effectiveKey")
                                header("X-API-Key", effectiveKey)
                            }
                        }

                    fun runGetProbe(): Boolean {
                        val getProbeUrl = buildGetQueryUrl(endpoint, "", effectiveKey)
                        client.newCall(baseReq(getProbeUrl).get().build()).execute().use { getResp ->
                            lastCode = getResp.code
                            val bodyText = getResp.body?.string().orEmpty()
                            val isJsonReply = getResp.header("Content-Type")
                                ?.contains("json", ignoreCase = true) == true ||
                                bodyText.trimStart().startsWith("{")
                            val lowerBody = bodyText.lowercase(Locale.US)
                            return when {
                                getResp.isSuccessful ||
                                    getResp.code == 405 ||
                                    ((getResp.code == 400 || getResp.code == 422) && isJsonReply) ||
                                    (getResp.code == 404 && isJsonReply &&
                                        (lowerBody.contains("url") || lowerBody.contains("key_info") || lowerBody.contains("platform"))) -> {
                                    lastStatus = ApiConfigStatus.CONNECTED
                                    lastError = "Connected / Ready • HTTP ${getResp.code}"
                                    true
                                }
                                getResp.code == 401 || getResp.code == 403 -> {
                                    lastStatus = ApiConfigStatus.AUTH_FAILED
                                    val detail = if (lowerBody.contains("missing api_key")) {
                                        "Missing API key"
                                    } else if (lowerBody.contains("invalid api_key") || lowerBody.contains("invalid key")) {
                                        "Invalid API key"
                                    } else {
                                        "HTTP ${getResp.code}"
                                    }
                                    lastError = "Authentication Failed ($detail)"
                                    stopEndpointRetries = true
                                    false
                                }
                                else -> {
                                    lastStatus = ApiConfigStatus.CONNECTION_FAILED
                                    lastError = "API Connection Failed (HTTP ${getResp.code})"
                                    false
                                }
                            }
                        }
                    }

                    if (preferGetProbe) {
                        if (runGetProbe()) {
                            return@withContext ApiTestResult(
                                status = ApiConfigStatus.CONNECTED,
                                message = lastError,
                                activeEndpoint = endpoint,
                                httpCode = lastCode
                            )
                        }
                        return@runCatching
                    }

                    // 1. Fast HEAD probe for standard REST/Cobalt endpoints
                    client.newCall(baseReq().head().build()).execute().use { headResp ->
                        lastCode = headResp.code
                        when {
                            headResp.isSuccessful || headResp.code == 405 -> {
                                return@withContext ApiTestResult(
                                    status = ApiConfigStatus.CONNECTED,
                                    message = "Connected / Ready • HTTP ${headResp.code}",
                                    activeEndpoint = endpoint,
                                    httpCode = headResp.code
                                )
                            }
                            headResp.code == 401 || headResp.code == 403 -> {
                                lastStatus = ApiConfigStatus.AUTH_FAILED
                                lastError = "Authentication Failed (HTTP ${headResp.code})"
                                stopEndpointRetries = true
                            }
                            headResp.code in listOf(400, 404, 415, 422, 501) -> {
                                // Many POST-only extractor APIs (Cobalt, FastAPI, Express) reject HEAD.
                                // Probe with a lightweight POST JSON validation payload before concluding failure.
                                val postReq = baseReq()
                                    .post("""{"url":""}""".toRequestBody(JSON_MEDIA_TYPE))
                                    .build()
                                client.newCall(postReq).execute().use { postResp ->
                                    lastCode = postResp.code
                                    val isJsonReply = postResp.header("Content-Type")
                                        ?.contains("json", ignoreCase = true) == true
                                    when {
                                        postResp.isSuccessful ||
                                            postResp.code == 405 ||
                                            ((postResp.code == 400 || postResp.code == 422) && isJsonReply) -> {
                                            return@withContext ApiTestResult(
                                                status = ApiConfigStatus.CONNECTED,
                                                message = "Connected / Ready • HTTP ${postResp.code}",
                                                activeEndpoint = endpoint,
                                                httpCode = postResp.code
                                            )
                                        }
                                        postResp.code == 401 || postResp.code == 403 -> {
                                            lastStatus = ApiConfigStatus.AUTH_FAILED
                                            lastError = "Authentication Failed (HTTP ${postResp.code})"
                                            stopEndpointRetries = true
                                        }
                                        postResp.code in listOf(404, 501) -> {
                                            if (runGetProbe()) {
                                                return@withContext ApiTestResult(
                                                    status = ApiConfigStatus.CONNECTED,
                                                    message = lastError,
                                                    activeEndpoint = endpoint,
                                                    httpCode = lastCode
                                                )
                                            }
                                        }
                                        else -> {
                                            lastStatus = ApiConfigStatus.CONNECTION_FAILED
                                            lastError = "API Connection Failed (HTTP ${postResp.code})"
                                        }
                                    }
                                }
                            }
                            else -> {
                                lastStatus = ApiConfigStatus.CONNECTION_FAILED
                                lastError = "API Connection Failed (HTTP ${headResp.code})"
                            }
                        }
                    }
                }
                res.onFailure { err ->
                    lastStatus = ApiConfigStatus.CONNECTION_FAILED
                    lastError = "API Connection Failed: ${maskSecretsInText(err.localizedMessage ?: "Host unreachable")}"
                }
                if (stopEndpointRetries) break
            }
        }

        ApiTestResult(
            status = lastStatus,
            message = maskSecretsInText(lastError),
            httpCode = lastCode
        )
    }
}
