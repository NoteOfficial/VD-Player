package com.tkofficial.videodownloder

import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.network.LinkAnalyzer
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkAnalyzerUnitTest {

    private val analyzer = LinkAnalyzer(OkHttpClient())

    @Test
    fun `parseExtractorJson handles Cobalt tunnel response and error objects`() {
        val okJson = """
            {
              "status": "tunnel",
              "url": "https://cdn.example.com/stream/video.mp4",
              "filename": "Sample Clip.mp4"
            }
        """.trimIndent()

        val okOutcome = analyzer.parseExtractorJson(
            rawJson = okJson,
            endpoint = "https://api.example.com/",
            targetUrl = "https://social.example.com/watch/123",
            allowHttp = false
        )
        assertNull(okOutcome.errorReason)
        val media = okOutcome.media
        assertNotNull(media)
        assertEquals(1, media!!.options.size)
        assertEquals("https://cdn.example.com/stream/video.mp4", media.options.first().downloadUrl)
        assertEquals("Sample Clip.mp4", media.title)
        assertEquals(MediaCategory.VIDEO, media.mediaCategory)

        val errJson = """
            {
              "status": "error",
              "error": { "code": "error.api.link.unsupported", "message": "Unsupported link" }
            }
        """.trimIndent()
        val errOutcome = analyzer.parseExtractorJson(
            rawJson = errJson,
            endpoint = "https://api.example.com/",
            targetUrl = "https://social.example.com/watch/123",
            allowHttp = false
        )
        assertNull(errOutcome.media)
        assertEquals("Unsupported link", errOutcome.errorReason)
    }

    @Test
    fun `parseExtractorJson handles nested yt-dlp formats and filters mhtml storyboards`() {
        val ytDlpJson = """
            {
              "success": true,
              "data": {
                "title": "High Res Demo",
                "thumbnail": "https://img.example.com/thumb.jpg",
                "duration": 95,
                "formats": [
                  {
                    "ext": "mhtml",
                    "protocol": "mhtml",
                    "url": "https://cdn.example.com/storyboard.mhtml"
                  },
                  {
                    "ext": "mp4",
                    "height": 1080,
                    "filesize": 10485760,
                    "url": "https://cdn.example.com/1080p.mp4"
                  },
                  {
                    "ext": "m4a",
                    "vcodec": "none",
                    "format_note": "Audio Only",
                    "filesize_approx": 2097152,
                    "url": "https://cdn.example.com/audio.m4a"
                  }
                ]
              }
            }
        """.trimIndent()

        val outcome = analyzer.parseExtractorJson(
            rawJson = ytDlpJson,
            endpoint = "https://extractor.example.com/v1/info",
            targetUrl = "https://video.example.org/watch?v=abc",
            allowHttp = false
        )
        val media = outcome.media
        assertNotNull(media)
        assertEquals("High Res Demo", media!!.title)
        assertEquals(95_000L, media.durationMs)
        assertEquals("https://img.example.com/thumb.jpg", media.thumbnailUrl)
        assertEquals(2, media.options.size)
        assertEquals("1080p", media.options[0].quality)
        assertEquals(10485760L, media.options[0].estimatedBytes)
        assertEquals("audio/mp4", media.options[1].mimeType)
    }

    @Test
    fun `parseExtractorJson resolves relative urls and enforces https policy`() {
        val customJson = """
            {
              "title": "Relative Stream",
              "options": [
                {
                  "label": "720p MP4",
                  "download_url": "/files/video_720.mp4",
                  "size_bytes": 5242880
                },
                {
                  "label": "Insecure HTTP",
                  "url": "http://insecure.example.com/video.mp4"
                }
              ]
            }
        """.trimIndent()

        val outcomeStrict = analyzer.parseExtractorJson(
            rawJson = customJson,
            endpoint = "https://dl.example.com/api/extract",
            targetUrl = "https://post.example.com/1",
            allowHttp = false
        )
        val mediaStrict = outcomeStrict.media
        assertNotNull(mediaStrict)
        assertEquals(1, mediaStrict!!.options.size)
        assertEquals("https://dl.example.com/files/video_720.mp4", mediaStrict.options.first().downloadUrl)
    }

    @Test
    fun `analyze falls back to GET query when endpoint rejects POST with 405`() = runTest {
        val requests = mutableListOf<Pair<String, String>>()
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                requests += req.method to req.url.toString()
                if (req.method == "POST") {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(405)
                        .message("Method Not Allowed")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                } else {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json")
                        .body(
                            """
                            {
                              "title": "GET Fallback Video",
                              "url": "https://cdn.example.com/fallback.mp4",
                              "mimeType": "video/mp4",
                              "sizeBytes": 4096
                            }
                            """.trimIndent().toResponseBody("application/json".toMediaType())
                        )
                        .build()
                }
            })
            .build()

        val testAnalyzer = LinkAnalyzer(client)
        val result = testAnalyzer.analyze(
            rawUrl = "https://share.example.com/v/42",
            allowHttp = false,
            timeoutSeconds = 15,
            customEndpoint = "https://api.example.com/extract",
            decryptedApiKey = "my-key",
            retryLimit = 0,
            apiEnabled = true
        )

        assertTrue(result.isSuccess)
        val analyzed = result.getOrThrow()
        assertEquals("GET Fallback Video", analyzed.title)
        assertEquals("https://cdn.example.com/fallback.mp4", analyzed.options.first().downloadUrl)
        assertEquals("POST", requests[0].first)
        assertEquals("GET", requests[1].first)
        assertTrue(requests[1].second.contains("url="))
    }

    @Test
    fun `analyze reports authentication failure without retrying same endpoint`() = runTest {
        var hits = 0
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                hits++
                val req = chain.request()
                if (req.url.host == "api.example.com") {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(401)
                        .message("Unauthorized")
                        .body("""{"error":"bad token"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    // Direct webpage HTML with no media -> should surface the API auth error reason
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "text/html")
                        .body("<html><title>Page</title></html>".toResponseBody("text/html".toMediaType()))
                        .build()
                }
            })
            .build()

        val testAnalyzer = LinkAnalyzer(client)
        val result = testAnalyzer.analyze(
            rawUrl = "https://share.example.com/page",
            allowHttp = false,
            timeoutSeconds = 15,
            customEndpoint = "https://api.example.com/extract",
            decryptedApiKey = "wrong",
            retryLimit = 3,
            apiEnabled = true
        )

        assertFalse(result.isSuccess)
        val msg = result.exceptionOrNull()?.message.orEmpty()
        assertTrue(msg.contains("Authentication Failed"))
        // 1 call to api.example.com + probe calls to share.example.com (no 4x retries on api.example.com)
        val apiCalls = hits
        assertTrue(apiCalls <= 4)
    }

    @Test
    fun `parseExtractorJson parses Synax Facebook reel payload with HD SD and thumbnail`() {
        val synaxJson = """
            {
              "ok": true,
              "success": true,
              "platform": "facebook",
              "contentType": "reel",
              "mediaType": "video",
              "title": "Facebook",
              "source": "browser_native_hd_url",
              "mediaUrl": "https://video.fbcdn.example.com/reel_hd.mp4",
              "sdUrl": "https://video.fbcdn.example.com/reel_sd.mp4",
              "thumbnailUrl": "https://scontent.fbcdn.example.com/thumb.jpg"
            }
        """.trimIndent()

        val outcome = analyzer.parseExtractorJson(
            rawJson = synaxJson,
            endpoint = "https://all-downloader-by.synaxbots.workers.dev/",
            targetUrl = "https://www.facebook.com/share/r/demo/",
            allowHttp = false
        )
        assertNull(outcome.errorReason)
        val media = outcome.media
        assertNotNull(media)
        assertEquals("Facebook Reel", media!!.title)
        assertEquals("https://scontent.fbcdn.example.com/thumb.jpg", media.thumbnailUrl)
        assertEquals(MediaCategory.VIDEO, media.mediaCategory)
        assertEquals(2, media.options.size)
        assertEquals("https://video.fbcdn.example.com/reel_hd.mp4", media.options[0].downloadUrl)
        assertEquals("HD", media.options[0].quality)
        assertEquals("HD", media.options[0].label)
        assertEquals("https://video.fbcdn.example.com/reel_sd.mp4", media.options[1].downloadUrl)
        assertEquals("SD", media.options[1].quality)
        assertEquals("SD Video", media.options[1].label)
    }

    @Test
    fun `parseExtractorJson reports ok false error message cleanly`() {
        val errJson = """
            {
              "ok": false,
              "error": "Video URL nahi mila for this link"
            }
        """.trimIndent()
        val outcome = analyzer.parseExtractorJson(
            rawJson = errJson,
            endpoint = "https://all-downloader-by.synaxbots.workers.dev/",
            targetUrl = "https://www.facebook.com/share/r/demo/",
            allowHttp = false
        )
        assertNull(outcome.media)
        assertEquals("Video URL nahi mila for this link", outcome.errorReason)
    }

    @Test
    fun `analyze calls workers dev endpoint via GET first with query api_key and url`() = runTest {
        val requests = mutableListOf<Pair<String, String>>()
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                requests += req.method to req.url.toString()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "application/json")
                    .body(
                        """
                        {
                          "ok": true,
                          "platform": "facebook",
                          "contentType": "reel",
                          "mediaType": "video",
                          "title": "Facebook",
                          "source": "browser_native_hd_url",
                          "mediaUrl": "https://cdn.example.com/reel_720.mp4",
                          "sdUrl": "https://cdn.example.com/reel_360.mp4"
                        }
                        """.trimIndent().toResponseBody("application/json".toMediaType())
                    )
                    .build()
            })
            .build()

        val testAnalyzer = LinkAnalyzer(client)
        val result = testAnalyzer.analyze(
            rawUrl = "https://www.facebook.com/share/r/demo/",
            allowHttp = false,
            timeoutSeconds = 15,
            customEndpoint = "https://all-downloader-by.synaxbots.workers.dev/?api_key=test-api-key&url=https://old.example.com/",
            decryptedApiKey = "",
            retryLimit = 0,
            apiEnabled = true
        )

        assertTrue(result.isSuccess)
        assertEquals(1, requests.size)
        assertEquals("GET", requests[0].first)
        assertTrue(requests[0].second.contains("api_key=test-api-key"))
        assertTrue(requests[0].second.contains("url=https%3A%2F%2Fwww.facebook.com%2Fshare%2Fr%2Fdemo%2F"))
        assertFalse(requests[0].second.contains("old.example.com"))
    }

    @Test
    fun `analyze extracts raw key when full URL is stored in decryptedApiKey`() = runTest {
        var capturedUrl = ""
        var capturedApiKeyHeader = ""
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                capturedUrl = req.url.toString()
                capturedApiKeyHeader = req.header("X-API-Key").orEmpty()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "application/json")
                    .body(
                        """
                        {
                          "ok": true,
                          "platform": "facebook",
                          "mediaType": "video",
                          "mediaUrl": "https://cdn.example.com/reel_720.mp4"
                        }
                        """.trimIndent().toResponseBody("application/json".toMediaType())
                    )
                    .build()
            })
            .build()

        val testAnalyzer = LinkAnalyzer(client)
        val result = testAnalyzer.analyze(
            rawUrl = "https://www.facebook.com/share/r/target/",
            allowHttp = false,
            timeoutSeconds = 15,
            customEndpoint = "https://all-downloader-by.synaxbots.workers.dev/",
            decryptedApiKey = "https://all-downloader-by.synaxbots.workers.dev/?api_key=demo-secret-key&url=https://old.example.com/",
            retryLimit = 0,
            apiEnabled = true
        )

        assertTrue(result.isSuccess)
        assertEquals("demo-secret-key", capturedApiKeyHeader)
        assertTrue(capturedUrl.contains("api_key=demo-secret-key"))
        assertTrue(capturedUrl.contains("url=https%3A%2F%2Fwww.facebook.com%2Fshare%2Fr%2Ftarget%2F"))
        assertFalse(capturedUrl.contains("old.example.com"))
    }

    @Test
    fun `parseExtractorJson parses Synax TikTok payload with proxy video and mp3 streams`() {
        val tiktokJson = """
            {
              "ok": true,
              "platform": "tiktok",
              "title": "Trending Map Timeline Video Editing",
              "thumb": "https://p19.tiktokcdn.example.com/thumb.jpg",
              "nowatermark": "https://all-downloader-by.synaxbots.workers.dev/proxy?media=abc",
              "hd": "https://all-downloader-by.synaxbots.workers.dev/proxy?media=abc",
              "watermark": "https://all-downloader-by.synaxbots.workers.dev/proxy?media=wm",
              "mp3": "https://all-downloader-by.synaxbots.workers.dev/proxy?media=aud",
              "mp3_title": "original sound - Nova Ai",
              "duration": 34
            }
        """.trimIndent()

        val outcome = analyzer.parseExtractorJson(
            rawJson = tiktokJson,
            endpoint = "https://all-downloader-by.synaxbots.workers.dev/",
            targetUrl = "https://vt.tiktok.com/ZStrYPWtA/",
            allowHttp = false
        )
        assertNull(outcome.errorReason)
        val media = outcome.media
        assertNotNull(media)
        assertEquals("Trending Map Timeline Video Editing", media!!.title)
        assertEquals("https://p19.tiktokcdn.example.com/thumb.jpg", media.thumbnailUrl)
        assertEquals(34_000L, media.durationMs)
        assertEquals(3, media.options.size)
        assertEquals("video/mp4", media.options[0].mimeType)
        assertEquals("video/mp4", media.options[1].mimeType)
        assertEquals("audio/mpeg", media.options[2].mimeType)
        assertEquals("original sound - Nova Ai", media.options[2].label)
    }

    @Test
    fun `analyze retries via platform route and expands short share url after transient rate limit`() = runTest {
        val seenUrls = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val urlStr = req.url.toString()
                seenUrls += urlStr
                when {
                    req.url.host == "vt.tiktok.com" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(301)
                        .message("Moved Permanently")
                        .header("Location", "https://www.tiktok.com/@creator/video/123456?_r=1&_t=abc")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                    req.url.encodedPath == "/" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json")
                        .body("""{"ok":false,"error":"Video fetch fail hua ya sabhi free endpoints par rate-limit aa gaya hai."}""".toResponseBody("application/json".toMediaType()))
                        .build()
                    req.url.encodedPath == "/tiktok" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json")
                        .body("""{"ok":true,"platform":"tiktok","title":"Recovered Clip","nowatermark":"https://all-downloader-by.synaxbots.workers.dev/proxy?media=ok"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                    else -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
            })
            .build()

        val testAnalyzer = LinkAnalyzer(client)
        val result = testAnalyzer.analyze(
            rawUrl = "https://vt.tiktok.com/ZStrjWu86/",
            allowHttp = false,
            timeoutSeconds = 15,
            customEndpoint = "https://all-downloader-by.synaxbots.workers.dev/",
            decryptedApiKey = "test-api-key",
            retryLimit = 1,
            apiEnabled = true
        )

        assertTrue(result.isSuccess)
        assertEquals("Recovered Clip", result.getOrThrow().title)
        assertTrue(seenUrls.any { it.contains("/tiktok?") && it.contains("www.tiktok.com%2F%40creator%2Fvideo%2F123456") })
    }

    @Test
    fun `analyze prioritizes dedicated platform slot candidate before ALL_IN_ONE fallback`() = runTest {
        val callLog = mutableListOf<Pair<String, String>>()
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                callLog += req.url.host to (req.header("X-API-Key") ?: req.url.queryParameter("api_key").orEmpty())
                when (req.url.host) {
                    "yt-slot.example.com" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(503)
                        .message("Service Unavailable")
                        .body("""{"error":"overloaded"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                    "all-slot.example.com" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json")
                        .body("""{"ok":true,"title":"Fallback Video","mediaUrl":"https://cdn.example.com/fb.mp4"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                    else -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
            })
            .build()

        val testAnalyzer = LinkAnalyzer(client)
        val result = testAnalyzer.analyze(
            rawUrl = "https://youtu.be/sample123",
            allowHttp = false,
            timeoutSeconds = 15,
            customEndpoint = "",
            decryptedApiKey = "",
            endpointCandidates = listOf(
                "https://yt-slot.example.com/" to "yt-key-111",
                "https://all-slot.example.com/" to "all-key-222"
            ),
            retryLimit = 0,
            apiEnabled = true
        )

        assertTrue(result.isSuccess)
        assertEquals("Fallback Video", result.getOrThrow().title)
        assertEquals("yt-slot.example.com", callLog.first().first)
        assertEquals("yt-key-111", callLog.first().second)
        assertTrue(callLog.any { it.first == "all-slot.example.com" && it.second == "all-key-222" })
    }

    @Test
    fun `analyze masks secret keys when returning API error message`() = runTest {
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                if (req.url.host == "err.example.com") {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(401)
                        .message("Unauthorized")
                        .body("""{"error":"Rejected api_key=sk_test_secret_99999"}""".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "text/html")
                        .body("<html></html>".toResponseBody("text/html".toMediaType()))
                        .build()
                }
            })
            .build()

        val testAnalyzer = LinkAnalyzer(client)
        val result = testAnalyzer.analyze(
            rawUrl = "https://share.example.com/item",
            allowHttp = false,
            timeoutSeconds = 15,
            customEndpoint = "https://err.example.com/",
            decryptedApiKey = "sk_test_secret_99999",
            retryLimit = 0,
            apiEnabled = true
        )

        assertTrue(result.isFailure)
        val msg = result.exceptionOrNull()?.message.orEmpty()
        assertFalse(msg.contains("sk_test_secret_99999"))
    }
}
