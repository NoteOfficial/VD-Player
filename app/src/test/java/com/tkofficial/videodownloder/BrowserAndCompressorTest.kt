package com.tkofficial.videodownloder

import com.tkofficial.videodownloder.core.DeviceModeHelper
import com.tkofficial.videodownloder.media.CompressionPreset
import com.tkofficial.videodownloder.media.VideoCompressorEngine
import com.tkofficial.videodownloder.models.DeviceUiMode
import com.tkofficial.videodownloder.security.DownloadSecurityGuard
import com.tkofficial.videodownloder.ui.browser.BrowserAdBlocker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserAndCompressorTest {

    // ---------- Browser Ad Blocker ----------

    @Test
    fun adBlocker_blocksKnownAdsAnalyticsTrackersAndErrorSdks() {
        val shouldBeBlocked = listOf(
            "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
            "https://googleads.g.doubleclick.net/pagead/id",
            "https://www.google-analytics.com/analytics.js",
            "https://www.googletagmanager.com/gtm.js?id=GTM-XXXX",
            "https://static.hotjar.com/c/hotjar-1234.js",
            "https://browser.sentry-cdn.com/7.0.0/bundle.min.js",
            "https://api.mixpanel.com/track/",
            "https://analytics.tiktok.com/i18n/pixel/events.js",
            "https://log.byteoversea.com/service/2/app_log/",
            "https://data.mistat.xiaomi.com/mistats/v2",
            "https://metrics.icloud.com/b/ss/report",
            "https://connect.facebook.net/en_US/fbevents.js",
            "https://d3.example-site.com/ads/banner-300x250.js"
        )
        shouldBeBlocked.forEach { url ->
            assertTrue("Expected blocked: $url", BrowserAdBlocker.shouldBlock(url, isMainFrame = false))
        }
    }

    @Test
    fun adBlocker_allowsMainFramesAndSafeMediaCdns() {
        val shouldAllow = listOf(
            "https://adblock.turtlecute.org/" to true,
            "https://duckduckgo.com/?q=vd+player" to true,
            "https://www.wikipedia.org/wiki/MP4" to true,
            "https://rr1---sn-abcd.googlevideo.com/videoplayback?id=123" to false,
            "https://v16-webapp-prime.tiktokcdn.com/video/tos/test.mp4" to false
        )
        shouldAllow.forEach { (url, isMain) ->
            assertFalse("Expected allowed: $url", BrowserAdBlocker.shouldBlock(url, isMainFrame = isMain))
        }
    }

    @Test
    fun adBlocker_blocksPopunderAndAdNavigationRedirects() {
        assertTrue(BrowserAdBlocker.shouldBlockNavigation("https://popads.net/popunder?x=1"))
        assertTrue(BrowserAdBlocker.shouldBlockNavigation("https://monetag.com/redirect"))
        assertTrue(BrowserAdBlocker.shouldBlockNavigation("https://doubleclick.net/pcs/click"))
        assertFalse(BrowserAdBlocker.shouldBlockNavigation("https://www.wikipedia.org/wiki/Video"))
    }

    // ---------- Video Compressor Math ----------

    @Test
    fun compressor_preservesPortraitDimensionsAndEvenSizes() {
        // 720x1612 portrait at 720p target stays exact 720x1612!
        assertEquals(720 to 1612, VideoCompressorEngine.computeScaledDimensions(720, 1612, 720))
        // 1080x2400 portrait scaled to 720p short-side becomes 720x1600
        assertEquals(720 to 1600, VideoCompressorEngine.computeScaledDimensions(1080, 2400, 720))
        // 1920x1080 landscape scaled to 720p becomes 1280x720
        assertEquals(1280 to 720, VideoCompressorEngine.computeScaledDimensions(1920, 1080, 720))
        // Original (0) keeps even original dims
        assertEquals(720 to 1612, VideoCompressorEngine.computeScaledDimensions(721, 1613, 0))
    }

    @Test
    fun compressor_ultraSaveSmallerThanHighQualityAndRespectsSizeCap() {
        val ultraBps = VideoCompressorEngine.calculateTargetVideoBitrateBps(
            preset = CompressionPreset.ULTRA_SAVE,
            width = 720,
            height = 1612,
            durationMs = 120_000L,
            sourceBitrateBps = 12_000_000L,
            customQualityFactor = 0.24f,
            targetMaxMb = null,
            muteAudio = false
        )
        val highBps = VideoCompressorEngine.calculateTargetVideoBitrateBps(
            preset = CompressionPreset.HIGH_QUALITY,
            width = 720,
            height = 1612,
            durationMs = 120_000L,
            sourceBitrateBps = 12_000_000L,
            customQualityFactor = 0.72f,
            targetMaxMb = null,
            muteAudio = false
        )
        assertTrue("Ultra Save bitrate ($ultraBps) should be lower than High Quality ($highBps)", ultraBps < highBps)

        val social25Bps = VideoCompressorEngine.calculateTargetVideoBitrateBps(
            preset = CompressionPreset.SOCIAL_25MB,
            width = 720,
            height = 1280,
            durationMs = 180_000L,
            sourceBitrateBps = 8_000_000L,
            customQualityFactor = 0.4f,
            targetMaxMb = 25f,
            muteAudio = false
        )
        val estSocialBytes = VideoCompressorEngine.estimateCompressedBytes(
            social25Bps,
            VideoCompressorEngine.DEFAULT_AUDIO_BITRATE_BPS,
            180_000L
        )
        assertTrue("Share 25MB preset should stay <= 26 MB (got $estSocialBytes)", estSocialBytes <= 26L * 1024L * 1024L)
    }

    @Test
    fun compressor_savedPercentCalculationIsAccurate() {
        assertEquals(86, VideoCompressorEngine.computeSavedPercent(469L * 1024 * 1024, 61L * 1024 * 1024))
        assertEquals(0, VideoCompressorEngine.computeSavedPercent(100L, 120L))
        assertEquals(0, VideoCompressorEngine.computeSavedPercent(0L, 50L))
    }

    // ---------- Automatic PC / Mobile Mode ----------

    @Test
    fun deviceMode_autoDetectsPcAndRespectsManualOverrides() {
        assertFalse(DeviceModeHelper.resolveIsPcMode(DeviceUiMode.AUTO, screenWidthDp = 412, smallestScreenWidthDp = 412, hasDesktopHardware = false))
        assertTrue(DeviceModeHelper.resolveIsPcMode(DeviceUiMode.AUTO, screenWidthDp = 1280, smallestScreenWidthDp = 720, hasDesktopHardware = false))
        assertTrue(DeviceModeHelper.resolveIsPcMode(DeviceUiMode.AUTO, screenWidthDp = 500, smallestScreenWidthDp = 500, hasDesktopHardware = true))
        assertTrue(DeviceModeHelper.resolveIsPcMode(DeviceUiMode.PC, screenWidthDp = 390, smallestScreenWidthDp = 390, hasDesktopHardware = false))
        assertFalse(DeviceModeHelper.resolveIsPcMode(DeviceUiMode.MOBILE, screenWidthDp = 1440, smallestScreenWidthDp = 900, hasDesktopHardware = true))
    }

    // ---------- Video Compressor 100% Quality Preset ----------

    @Test
    fun compressor_original100ProducesHigherBitrateAndRespects98PercentCap() {
        val highBps = VideoCompressorEngine.calculateTargetVideoBitrateBps(
            preset = CompressionPreset.HIGH_QUALITY,
            width = 1080,
            height = 1920,
            durationMs = 60_000L,
            sourceBitrateBps = 12_000_000L,
            customQualityFactor = 0.80f,
            targetMaxMb = null,
            muteAudio = false
        )
        val full100Bps = VideoCompressorEngine.calculateTargetVideoBitrateBps(
            preset = CompressionPreset.ORIGINAL_100,
            width = 1080,
            height = 1920,
            durationMs = 60_000L,
            sourceBitrateBps = 12_000_000L,
            customQualityFactor = 1.00f,
            targetMaxMb = null,
            muteAudio = false
        )
        assertTrue("100% Quality ($full100Bps) should exceed 80% High Quality ($highBps)", full100Bps > highBps)
        assertTrue("100% Quality ($full100Bps) should not exceed 98% source cap", full100Bps <= (12_000_000L * 0.98).toLong())
    }

    // ---------- Download Security Guard ----------

    @Test
    fun securityGuard_validatesUrlsProperly() {
        assertTrue(DownloadSecurityGuard.validateDownloadUrl("https://example.com/video.mp4", allowCleartextHttp = false).allowed)
        assertFalse(DownloadSecurityGuard.validateDownloadUrl("http://example.com/video.mp4", allowCleartextHttp = false).allowed)
        assertTrue(DownloadSecurityGuard.validateDownloadUrl("http://example.com/video.mp4", allowCleartextHttp = true).allowed)

        val blocked = listOf(
            "file:///etc/passwd",
            "javascript:alert(1)",
            "https://127.0.0.1/secret.mp4",
            "https://localhost/video.mp4",
            "https://10.0.0.1/internal.mp4",
            "https://169.254.169.254/latest/meta-data/",
            "https://user:pass@example.com/video.mp4",
            ""
        )
        blocked.forEach { url ->
            assertFalse("Expected URL blocked: $url", DownloadSecurityGuard.validateDownloadUrl(url, allowCleartextHttp = true).allowed)
        }
    }

    @Test
    fun securityGuard_sanitizesFilenamesAndFlagsRiskyExtensions() {
        val cleaned = DownloadSecurityGuard.sanitizeSafeFileName("../../evil\\name\u0000.mp4")
        assertFalse(cleaned.contains(".."))
        assertFalse(cleaned.contains('/'))
        assertFalse(cleaned.contains('\\'))
        assertFalse(cleaned.contains('\u0000'))
        assertTrue(cleaned.endsWith(".mp4"))

        assertTrue(DownloadSecurityGuard.isRiskyExecutableFile("update.apk"))
        assertTrue(DownloadSecurityGuard.isRiskyExecutableFile("installer.exe"))
        assertFalse(DownloadSecurityGuard.isRiskyExecutableFile("movie.mp4"))
        assertFalse(DownloadSecurityGuard.isRiskyExecutableFile("document.pdf"))
    }
}
