package com.tkofficial.videodownloder

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tkofficial.videodownloder.data.PreferencesRepository
import android.media.MediaCodec
import android.media.MediaExtractor
import com.tkofficial.videodownloder.engine.HybridExtractionEngine
import com.tkofficial.videodownloder.engine.KotlinDirectExtractor
import com.tkofficial.videodownloder.engine.LocalProgressBridge
import com.tkofficial.videodownloder.engine.LogSanitizer
import com.tkofficial.videodownloder.engine.MediaMuxerProcessor
import com.tkofficial.videodownloder.engine.StoragePreflight
import com.tkofficial.videodownloder.engine.isTrustedHttpsLoginUrl
import com.tkofficial.videodownloder.models.DownloaderEngineMode
import com.tkofficial.videodownloder.models.ThemeConfig
import com.tkofficial.videodownloder.models.ThemePreset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalEngineCoreTest {

    @Test
    fun `LogSanitizer redacts bearer tokens, cookies, JSON secrets, Netscape rows, and query params`() {
        val raw = """
            Authorization: Bearer secret_jwt_token_123
            Cookie: sessionid=ig_secret; c_user=999
            {"name":"xs","value":"super_secret_xs"}
            https://cdn.example.com/v.mp4?token=tok123&sig=sig456&oh=hash1
            .facebook.com	TRUE	/	TRUE	2000000000	xs	raw_netscape_secret
        """.trimIndent()

        val safe = LogSanitizer.sanitize(raw)
        assertFalse(safe.contains("secret_jwt_token_123"))
        assertFalse(safe.contains("ig_secret"))
        assertFalse(safe.contains("super_secret_xs"))
        assertFalse(safe.contains("tok123"))
        assertFalse(safe.contains("sig456"))
        assertFalse(safe.contains("hash1"))
        assertFalse(safe.contains("raw_netscape_secret"))
        assertTrue(safe.contains("***"))
    }

    @Test
    fun `local format spec round-trips cleanly without Room schema changes`() {
        val encoded = HybridExtractionEngine.encodeLocalFormatSpec(
            sourceUrl = "https://www.youtube.com/watch?v=abc123",
            formatId = "137+140",
            requiresMerge = true,
            directUrl = "https://cdn.example.com/direct.mp4"
        )
        assertTrue(encoded.startsWith(HybridExtractionEngine.LOCAL_URI_PREFIX))
        val decoded = HybridExtractionEngine.decodeLocalFormatSpec(encoded)
        assertNotNull(decoded)
        assertEquals("https://www.youtube.com/watch?v=abc123", decoded!!.sourceUrl)
        assertEquals("137+140", decoded.formatId)
        assertTrue(decoded.requiresMerge)
        assertEquals("https://cdn.example.com/direct.mp4", decoded.directUrl)
        assertNull(HybridExtractionEngine.decodeLocalFormatSpec("https://example.com/file.mp4"))
    }

    @Test
    fun `CDN helpers pick appropriate Referer and User-Agent per host`() {
        assertEquals("https://www.facebook.com/", HybridExtractionEngine.inferCdnReferer("https://video.fbcdn.net/v/test.mp4"))
        assertEquals("https://www.instagram.com/", HybridExtractionEngine.inferCdnReferer("https://scontent.cdninstagram.com/a.jpg"))
        assertEquals("https://www.tiktok.com/", HybridExtractionEngine.inferCdnReferer("https://v16.tiktokcdn.com/clip.mp4"))
        assertEquals("https://www.youtube.com/", HybridExtractionEngine.inferCdnReferer("https://i.ytimg.com/vi/x/hqdefault.jpg"))
        assertNull(HybridExtractionEngine.inferCdnReferer("https://example.org/file.mp4"))

        assertEquals(HybridExtractionEngine.CRAWLER_UA, HybridExtractionEngine.resolveCdnUserAgent("https://lookaside.fbsbx.com/x.jpg"))
        assertEquals(HybridExtractionEngine.DESKTOP_UA, HybridExtractionEngine.resolveCdnUserAgent("https://i.ytimg.com/vi/x/hqdefault.jpg"))
    }

    @Test
    fun `trusted HTTPS login URL validator rejects http and untrusted hosts`() {
        assertTrue(isTrustedHttpsLoginUrl("https://m.facebook.com/login/"))
        assertTrue(isTrustedHttpsLoginUrl("https://www.instagram.com/accounts/login/"))
        assertTrue(isTrustedHttpsLoginUrl("https://accounts.google.com/ServiceLogin?service=youtube"))
        assertFalse(isTrustedHttpsLoginUrl("http://m.facebook.com/login/"))
        assertFalse(isTrustedHttpsLoginUrl("https://facebook.com.evil.example/login"))
        assertFalse(isTrustedHttpsLoginUrl("file:///etc/passwd"))
    }

    @Test
    fun `StoragePreflight enforces 1_5x headroom with 20MB minimum floor`() {
        val mb = 1024L * 1024L
        assertEquals(20L * mb, StoragePreflight.requiredBytesWithHeadroom(0L))
        assertEquals(30L * mb, StoragePreflight.requiredBytesWithHeadroom(10L * mb))
        assertEquals(120L * mb, StoragePreflight.requiredBytesWithHeadroom(100L * mb))
        assertEquals(10_240L * mb + 500L * mb, StoragePreflight.requiredBytesWithHeadroom(10_240L * mb))
    }

    @Test
    fun `downloaderEngineMode defaults to LOCAL_ENGINE and persists API_LINK cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        assertEquals(DownloaderEngineMode.LOCAL_ENGINE, repo.settingsFlow.first().downloaderEngineMode)

        repo.updateSettings { it.copy(downloaderEngineMode = DownloaderEngineMode.API_LINK) }
        val reloaded = PreferencesRepository(context).settingsFlow.first()
        assertEquals(DownloaderEngineMode.API_LINK, reloaded.downloaderEngineMode)
    }

    @Test
    fun `local format spec preserves targetHeight and mediaKind`() {
        val encoded = HybridExtractionEngine.encodeLocalFormatSpec(
            sourceUrl = "https://www.youtube.com/watch?v=abc123",
            formatId = "137",
            requiresMerge = true,
            directUrl = null,
            targetHeight = 1080,
            mediaKind = "video"
        )
        val decoded = HybridExtractionEngine.decodeLocalFormatSpec(encoded)
        assertNotNull(decoded)
        assertEquals(1080, decoded!!.targetHeight)
        assertEquals("video", decoded.mediaKind)
        assertTrue(decoded.requiresMerge)
    }

    @Test
    fun `KotlinDirectExtractor blocks unsafe and private SSRF targets`() {
        assertTrue(KotlinDirectExtractor.validatePublicHttpsUrl("https://cdn.example.com/video.mp4", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("http://cdn.example.com/video.mp4", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://localhost/secret", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://127.0.0.1/admin", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://10.0.0.5/internal", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://192.168.1.1/router", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://169.254.169.254/latest/meta-data", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://100.64.0.10/cgnat", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://[::1]/loopback", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://[::ffff:127.0.0.1]/mapped", resolveDns = false).first)
        assertFalse(KotlinDirectExtractor.validatePublicHttpsUrl("https://service.internal/x", resolveDns = false).first)
    }

    @Test
    fun `KotlinDirectExtractor unescapes embedded JSON URLs and parses HTML media safely`() {
        val decoded = KotlinDirectExtractor.decodeJsonUrl("https:\\\\/\\\\/video.fbcdn.net\\\\/v.mp4?a\\u003d1\\u0026b=2&amp;c=3")
        assertEquals("https://video.fbcdn.net/v.mp4?a=1&b=2&c=3", decoded)

        val html = """
            <html>
              <head>
                <title>Test Reel</title>
                <meta property="og:video:secure_url" content="https://cdn.example.com/clip.mp4?sig=1&amp;tok=2" />
                <meta property="og:image" content="https://cdn.example.com/cover.jpg" />
              </head>
              <body>
                <script>{"browser_native_hd_url":"https:\/\/video.fbcdn.net\/hd.mp4?a=1\u0026b=2"}</script>
                <video src="https://cdn.example.com/stream.m3u8"></video>
                <audio src="https://cdn.example.com/track.mp3"></audio>
                <img srcset="https://cdn.example.com/small.jpg 480w, https://cdn.example.com/large.jpg 1080w" />
                <img src="https://cdn.example.com/icon.svg" />
                <img src="http://insecure.example.com/bad.jpg" />
              </body>
            </html>
        """.trimIndent()

        val parsed = KotlinDirectExtractor.parseHtmlMedia("https://www.facebook.com/reel/123", html)
        assertNotNull(parsed)
        assertEquals("Test Reel", parsed!!.title)
        val ids = parsed.options.map { it.id }
        assertTrue(ids.contains("direct_url::https://cdn.example.com/clip.mp4?sig=1&tok=2"))
        assertTrue(ids.contains("direct_url::https://video.fbcdn.net/hd.mp4?a=1&b=2"))
        assertTrue(ids.contains("direct_url::https://cdn.example.com/track.mp3"))
        assertTrue(ids.contains("img::https://cdn.example.com/cover.jpg"))
        assertTrue(ids.contains("img::https://cdn.example.com/large.jpg"))
        assertFalse(ids.any { it.contains("stream.m3u8") })
        assertFalse(ids.any { it.contains("icon.svg") })
        assertFalse(ids.any { it.contains("insecure.example.com") })
        assertFalse(ids.any { it.contains("small.jpg") })
    }

    @Test
    fun `encodeLocalFormatSpec avoids duplicating direct URL for img and direct_url specs`() {
        val u = "https://cdn.example.com/photo.jpg"
        val encoded = HybridExtractionEngine.encodeLocalFormatSpec(
            sourceUrl = "https://example.com/post",
            formatId = "img::$u",
            requiresMerge = false,
            directUrl = u
        )
        val decoded = HybridExtractionEngine.decodeLocalFormatSpec(encoded)
        assertNotNull(decoded)
        assertEquals("img::$u", decoded!!.formatId)
        assertNull(decoded.directUrl)
    }

    @Test
    fun `LocalProgressBridge forwards payloads and swallows callback exceptions`() {
        var captured = ""
        val bridge = LocalProgressBridge { captured = it }
        bridge.emit("""{"downloadedBytes":42}""")
        assertEquals("""{"downloadedBytes":42}""", captured)

        val throwingBridge = LocalProgressBridge { throw IllegalStateException("boom") }
        throwingBridge.emit("{}")
    }

    @Test
    fun `MediaMuxerProcessor maps extractor flags to MediaCodec buffer flags and rejects encrypted samples`() {
        assertEquals(0, MediaMuxerProcessor.mapExtractorFlagsToMuxerFlags(0))
        assertEquals(
            MediaCodec.BUFFER_FLAG_KEY_FRAME,
            MediaMuxerProcessor.mapExtractorFlagsToMuxerFlags(MediaExtractor.SAMPLE_FLAG_SYNC)
        )
        assertEquals(
            MediaCodec.BUFFER_FLAG_KEY_FRAME or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME,
            MediaMuxerProcessor.mapExtractorFlagsToMuxerFlags(
                MediaExtractor.SAMPLE_FLAG_SYNC or MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME
            )
        )
        var rejectedEncrypted = false
        try {
            MediaMuxerProcessor.mapExtractorFlagsToMuxerFlags(MediaExtractor.SAMPLE_FLAG_ENCRYPTED)
        } catch (e: IllegalStateException) {
            rejectedEncrypted = e.message?.contains("DRM_PROTECTED") == true
        }
        assertTrue(rejectedEncrypted)
    }

    @Test
    fun `local format spec preserves audioDirectUrl and userAgent`() {
        val encoded = HybridExtractionEngine.encodeLocalFormatSpec(
            sourceUrl = "https://www.youtube.com/watch?v=abc123",
            formatId = "it_mux::137",
            requiresMerge = true,
            directUrl = "https://rr1.googlevideo.com/video1080.mp4",
            targetHeight = 1080,
            mediaKind = "video",
            audioDirectUrl = "https://rr1.googlevideo.com/audio128.m4a",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.56.21"
        )
        val decoded = HybridExtractionEngine.decodeLocalFormatSpec(encoded)
        assertNotNull(decoded)
        assertEquals("https://rr1.googlevideo.com/video1080.mp4", decoded!!.directUrl)
        assertEquals("https://rr1.googlevideo.com/audio128.m4a", decoded.audioDirectUrl)
        assertEquals("com.google.android.apps.youtube.vr.oculus/1.56.21", decoded.userAgent)
        assertTrue(decoded.requiresMerge)
    }

    @Test
    fun `KotlinDirectExtractor parseInnerTubeResponse extracts progressive, muxed, audio, and thumbnail`() {
        val json = """
            {
              "playabilityStatus": {"status": "OK"},
              "videoDetails": {
                "title": "Sample YouTube",
                "lengthSeconds": "95",
                "thumbnail": {
                  "thumbnails": [
                    {"url": "https://i.ytimg.com/vi/xyz/maxresdefault.jpg", "width": 1280, "height": 720}
                  ]
                }
              },
              "streamingData": {
                "formats": [
                  {
                    "itag": 18,
                    "url": "https://rr1.googlevideo.com/prog.mp4",
                    "mimeType": "video/mp4; codecs=\"avc1.42001E, mp4a.40.2\"",
                    "height": 360,
                    "contentLength": "3000000"
                  }
                ],
                "adaptiveFormats": [
                  {
                    "itag": 137,
                    "url": "https://rr1.googlevideo.com/v1080.mp4",
                    "mimeType": "video/mp4; codecs=\"avc1.640028\"",
                    "height": 1080,
                    "contentLength": "15000000"
                  },
                  {
                    "itag": 140,
                    "url": "https://rr1.googlevideo.com/a128.m4a",
                    "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"",
                    "bitrate": 128000,
                    "contentLength": "1500000"
                  }
                ]
              }
            }
        """.trimIndent()
        val parsed = KotlinDirectExtractor.parseInnerTubeResponse("https://youtu.be/xyz", json, "TestUA/1.0")
        assertNotNull(parsed)
        assertEquals("Sample YouTube", parsed!!.title)
        assertEquals(95000L, parsed.durationMs)
        assertTrue(parsed.options.any { it.id == "it_direct::18" })
        assertTrue(parsed.options.any { it.id == "it_mux::137" })
        assertTrue(parsed.options.any { it.id == "it_direct::audio_best" })
        val muxOption = parsed.options.first { it.id == "it_mux::137" }
        val muxSpec = HybridExtractionEngine.decodeLocalFormatSpec(muxOption.downloadUrl)
        assertNotNull(muxSpec)
        assertEquals("https://rr1.googlevideo.com/a128.m4a", muxSpec!!.audioDirectUrl)
        assertEquals("TestUA/1.0", muxSpec.userAgent)
    }

    @Test
    fun `KotlinDirectExtractor parseTikWmJson extracts video, audio, and photo slideshow`() {
        val json = """
            {
              "code": 0,
              "data": {
                "title": "TikTok Photo Post",
                "hdplay": "https://cdn.tikwm.com/hd.mp4",
                "music": "https://cdn.tikwm.com/song.mp3",
                "cover": "https://cdn.tikwm.com/cover.jpg",
                "images": ["https://cdn.tikwm.com/p1.jpg", "https://cdn.tikwm.com/p2.jpg"]
              }
            }
        """.trimIndent()
        val parsed = KotlinDirectExtractor.parseTikWmJson("https://www.tiktok.com/@u/photo/123", json)
        assertNotNull(parsed)
        assertEquals("TikTok Photo Post", parsed!!.title)
        assertTrue(parsed.options.any { it.id == "direct_url::https://cdn.tikwm.com/hd.mp4" })
        assertTrue(parsed.options.any { it.id == "direct_url::https://cdn.tikwm.com/song.mp3" })
        assertTrue(parsed.options.any { it.id == "img::https://cdn.tikwm.com/p1.jpg" })
        assertTrue(parsed.options.any { it.id == "img::https://cdn.tikwm.com/p2.jpg" })
    }

    @Test
    fun `ThemeConfig defaults to LIGHT preset`() {
        assertEquals(ThemePreset.LIGHT.name, ThemeConfig().preset)
    }
}

