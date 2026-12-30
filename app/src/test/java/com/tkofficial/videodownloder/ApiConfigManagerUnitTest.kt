package com.tkofficial.videodownloder

import com.tkofficial.videodownloder.data.AppSettings
import com.tkofficial.videodownloder.network.ApiConfigManager
import com.tkofficial.videodownloder.network.ApiConfigStatus
import com.tkofficial.videodownloder.network.MediaServiceFileConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiConfigManagerUnitTest {

    @Test
    fun `parseConfigJson parses valid app_settings payload and clamps bounds`() {
        val raw = """
            {
              "media_service": {
                "enabled": true,
                "status": "configured",
                "primary_endpoint": "https://api.example.com/v1/extract",
                "secondary_endpoint": "https://sec.example.com/v1/extract",
                "backup_endpoint": "https://bak.example.com/v1/extract",
                "api_version": "v2",
                "request_timeout_seconds": 500,
                "connect_timeout_seconds": 1,
                "retry_limit": 9
              }
            }
        """.trimIndent()

        val parsed = ApiConfigManager.parseConfigJson(raw).getOrThrow()
        assertTrue(parsed.enabled)
        assertEquals("https://api.example.com/v1/extract", parsed.primaryEndpoint)
        assertEquals("https://sec.example.com/v1/extract", parsed.secondaryEndpoint)
        assertEquals("https://bak.example.com/v1/extract", parsed.backupEndpoint)
        assertEquals("v2", parsed.apiVersion)
        assertEquals(120, parsed.requestTimeoutSeconds)
        assertEquals(5, parsed.connectTimeoutSeconds)
        assertEquals(5, parsed.retryLimit)
    }

    @Test
    fun `serializeConfigJson round-trips cleanly`() {
        val cfg = MediaServiceFileConfig(
            enabled = true,
            status = "configured",
            primaryEndpoint = "https://primary.example.org/api",
            secondaryEndpoint = "https://secondary.example.org/api",
            backupEndpoint = "",
            apiVersion = "v1",
            requestTimeoutSeconds = 45,
            connectTimeoutSeconds = 20,
            retryLimit = 3
        )
        val json = ApiConfigManager.serializeConfigJson(cfg)
        val restored = ApiConfigManager.parseConfigJson(json).getOrThrow()
        assertEquals(cfg, restored)
    }

    @Test
    fun `endpoint validation enforces https unless allowHttp is enabled`() {
        assertTrue(ApiConfigManager.isValidEndpointUrl("https://api.example.com/extract", allowHttp = false))
        assertFalse(ApiConfigManager.isValidEndpointUrl("http://api.example.com/extract", allowHttp = false))
        assertTrue(ApiConfigManager.isValidEndpointUrl("http://api.example.com/extract", allowHttp = true))
        assertFalse(ApiConfigManager.isValidEndpointUrl("ftp://api.example.com/extract", allowHttp = true))
        assertFalse(ApiConfigManager.isValidEndpointUrl("not-a-url", allowHttp = true))
        assertFalse(ApiConfigManager.isValidEndpointUrl("", allowHttp = true))
    }

    @Test
    fun `resolveOrderedEndpoints preserves priority and deduplicates`() {
        val settings = AppSettings(
            customExtractorEndpoint = "  https://p.example.com/api  ",
            secondaryExtractorEndpoint = "https://s.example.com/api",
            backupExtractorEndpoint = "https://p.example.com/api"
        )
        val endpoints = ApiConfigManager.resolveOrderedEndpoints(settings)
        assertEquals(
            listOf("https://p.example.com/api", "https://s.example.com/api"),
            endpoints
        )
    }

    @Test
    fun `computeStaticStatus handles unconfigured, invalid, and ready states`() {
        assertEquals(ApiConfigStatus.NOT_CONFIGURED, ApiConfigManager.computeStaticStatus(AppSettings()))
        assertEquals(
            ApiConfigStatus.INVALID_CONFIG,
            ApiConfigManager.computeStaticStatus(
                AppSettings(
                    apiEnabled = true,
                    customExtractorEndpoint = "http://insecure.example.com",
                    allowCleartextHttp = false
                )
            )
        )
        assertEquals(
            ApiConfigStatus.NOT_CONFIGURED,
            ApiConfigManager.computeStaticStatus(
                AppSettings(
                    apiEnabled = false,
                    customExtractorEndpoint = "https://api.example.com/extract"
                )
            )
        )
        assertEquals(
            ApiConfigStatus.CONFIGURED_READY,
            ApiConfigManager.computeStaticStatus(
                AppSettings(
                    apiEnabled = true,
                    customExtractorEndpoint = "https://api.example.com/extract"
                )
            )
        )
    }

    @Test
    fun `resolveDefaultConfig prefers enabled asset config and falls back cleanly`() {
        val enabledAsset = MediaServiceFileConfig(
            enabled = true,
            status = "configured",
            primaryEndpoint = "https://asset.example.com/resolve"
        )
        assertEquals(enabledAsset, ApiConfigManager.resolveDefaultConfig(enabledAsset))

        val disabledAsset = MediaServiceFileConfig(enabled = false, primaryEndpoint = "")
        val resolved = ApiConfigManager.resolveDefaultConfig(disabledAsset)
        assertEquals(
            com.tkofficial.videodownloder.network.CustomApiConfig.isConfigured(),
            resolved.enabled && resolved.primaryEndpoint.isNotBlank()
        )
    }

    @Test
    fun `CustomApiConfig toFileConfig clamps timeout and retry bounds cleanly`() {
        val fileCfg = com.tkofficial.videodownloder.network.CustomApiConfig.toFileConfig()
        assertTrue(fileCfg.requestTimeoutSeconds in 5..120)
        assertTrue(fileCfg.connectTimeoutSeconds in 5..60)
        assertTrue(fileCfg.retryLimit in 0..5)
        assertTrue(fileCfg.apiVersion.isNotBlank())
    }

    @Test
    fun `normalizeEndpointInput extracts api_key and strips sample target params`() {
        val raw = "https://all-downloader-by.synaxbots.workers.dev/?api_key=test-api-key&url=https://www.facebook.com/share/r/sample/"
        val normalized = ApiConfigManager.normalizeEndpointInput(raw)
        assertEquals("https://all-downloader-by.synaxbots.workers.dev/", normalized.baseUrl)
        assertEquals("test-api-key", normalized.extractedApiKey)

        val clean = ApiConfigManager.normalizeEndpointInput("https://extractor.example.com/api/extract")
        assertEquals("https://extractor.example.com/api/extract", clean.baseUrl)
        assertEquals(null, clean.extractedApiKey)
    }

    @Test
    fun `prefersGetQueryMethod identifies workers dev and query-key APIs`() {
        assertTrue(ApiConfigManager.prefersGetQueryMethod("https://all-downloader-by.synaxbots.workers.dev/"))
        assertTrue(ApiConfigManager.prefersGetQueryMethod("https://example.org/facebook?api_key=demo"))
        assertTrue(ApiConfigManager.prefersGetQueryMethod("https://example.org/"))
        assertFalse(ApiConfigManager.prefersGetQueryMethod("https://extractor.example.com/api/extract"))
    }

    @Test
    fun `buildGetQueryUrl sets api_key and uses link param for terabox`() {
        val fbUrl = ApiConfigManager.buildGetQueryUrl(
            endpoint = "https://all-downloader-by.synaxbots.workers.dev/",
            targetUrl = "https://www.facebook.com/share/r/demo/",
            apiKey = "test-api-key"
        )
        assertTrue(fbUrl.contains("api_key=test-api-key"))
        assertTrue(fbUrl.contains("url=https%3A%2F%2Fwww.facebook.com%2Fshare%2Fr%2Fdemo%2F"))

        val teraUrl = ApiConfigManager.buildGetQueryUrl(
            endpoint = "https://all-downloader-by.synaxbots.workers.dev/terabox",
            targetUrl = "https://terabox.com/s/demo123",
            apiKey = "test-api-key"
        )
        assertTrue(teraUrl.contains("api_key=test-api-key"))
        assertTrue(teraUrl.contains("link=https%3A%2F%2Fterabox.com%2Fs%2Fdemo123"))
        assertFalse(teraUrl.contains("&url="))
    }

    @Test
    fun `extractRawApiKey extracts key from full URL, query pair, Bearer prefix, and rejects placeholder`() {
        assertEquals("plain-key-123", ApiConfigManager.extractRawApiKey("  plain-key-123  "))
        assertEquals(
            "demo-key-456",
            ApiConfigManager.extractRawApiKey(
                "https://all-downloader-by.synaxbots.workers.dev/?api_key=demo-key-456&url=https://www.facebook.com/share/r/demo/"
            )
        )
        assertEquals("demo-key-789", ApiConfigManager.extractRawApiKey("api_key=demo-key-789&url=https://example.com"))
        assertEquals("demo-key-000", ApiConfigManager.extractRawApiKey("Bearer demo-key-000"))
        assertEquals("", ApiConfigManager.extractRawApiKey("YOUR_DOWNLOADER_API_KEY"))
        assertEquals("", ApiConfigManager.extractRawApiKey("https://example.com/?url=https://video.example.com"))
        assertEquals("", ApiConfigManager.extractRawApiKey("   "))
    }

    @Test
    fun `detectPlatformSlot identifies all six platforms and short links`() {
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.TIKTOK,
            ApiConfigManager.detectPlatformSlot("https://vt.tiktok.com/ZStrYPWtA/")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.TIKTOK,
            ApiConfigManager.detectPlatformSlot("https://www.tiktok.com/@creator/video/123")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.YOUTUBE,
            ApiConfigManager.detectPlatformSlot("https://youtu.be/dQw4w9WgXcQ")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.YOUTUBE,
            ApiConfigManager.detectPlatformSlot("https://youtube.com/shorts/abc123")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.INSTAGRAM,
            ApiConfigManager.detectPlatformSlot("https://instagr.am/reel/xyz/")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.FACEBOOK,
            ApiConfigManager.detectPlatformSlot("https://www.facebook.com/share/r/sample/")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.FACEBOOK,
            ApiConfigManager.detectPlatformSlot("https://fb.watch/demo123/")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.SNAPCHAT,
            ApiConfigManager.detectPlatformSlot("https://www.snapchat.com/spotlight/W7_abc")
        )
        assertEquals(
            com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE,
            ApiConfigManager.detectPlatformSlot("https://example.org/watch/99")
        )
    }

    @Test
    fun `maskSecretsInText redacts query keys, bearer tokens, and secret prefixes`() {
        val raw = "Failed calling https://worker.example.dev/?api_key=demo_secret_12345&url=https://x.com with Bearer tok_9876543210 and sk_live_abcdef123456"
        val masked = ApiConfigManager.maskSecretsInText(raw)
        assertFalse(masked.contains("demo_secret_12345"))
        assertFalse(masked.contains("tok_9876543210"))
        assertFalse(masked.contains("sk_live_abcdef123456"))
        assertTrue(masked.contains("api_key=***"))
        assertTrue(masked.contains("Bearer ***"))
    }
}
