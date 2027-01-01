import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "../../main/python")))

import downloader


class DownloaderTest(unittest.TestCase):
    def test_sanitize_filename(self):
        cleaned = downloader.sanitize_filename("../../bad:name*with?chars.mp4")
        self.assertNotIn(":", cleaned)
        self.assertNotIn("*", cleaned)
        self.assertNotIn("..", cleaned)
        self.assertTrue(cleaned.endswith(".mp4"))

        long_name = downloader.sanitize_filename("a" * 180 + ".mp4", max_len=120)
        self.assertLessEqual(len(long_name), 120)
        self.assertTrue(long_name.endswith(".mp4"))

    def test_mask_sensitive_redacts_tokens_and_cookies(self):
        raw = (
            "Authorization: Bearer abc.def.ghi\n"
            "https://cdn.example.com/v.mp4?token=secret123&sig=xyz987&fmt=mp4\n"
            ".example.com\tTRUE\t/\tTRUE\t0\tsessionid\tsuper_secret_cookie\n"
            '{"name":"xs","value":"hidden_val"}'
        )
        masked = downloader.mask_sensitive(raw)
        self.assertNotIn("abc.def.ghi", masked)
        self.assertNotIn("secret123", masked)
        self.assertNotIn("xyz987", masked)
        self.assertNotIn("super_secret_cookie", masked)
        self.assertNotIn("hidden_val", masked)
        self.assertIn("fmt=mp4", masked)

    def test_error_taxonomy(self):
        self.assertEqual(downloader.classify_error("This stream is DRM protected"), "DRM_PROTECTED")
        self.assertEqual(downloader.classify_error("HTTP Error 403: Forbidden"), "AUTH_REQUIRED")
        self.assertEqual(downloader.classify_error("Video not available in your country"), "GEO_BLOCKED")
        self.assertEqual(downloader.classify_error("HTTP Error 429: Too Many Requests"), "RATE_LIMITED")
        self.assertEqual(downloader.classify_error("ENOSPC: No space left on device"), "STORAGE_FULL")
        self.assertEqual(downloader.classify_error("There is no video in this post"), "FORMAT_UNAVAILABLE")
        self.assertEqual(downloader.classify_error("HTTP Error 400: Bad Request"), "FORMAT_UNAVAILABLE")
        self.assertEqual(downloader.classify_error("Connection timed out"), "NETWORK_DROP")

    def test_muxer_friendly_codec(self):
        self.assertTrue(downloader._is_muxer_friendly_codec("avc1.640028", "mp4a.40.2", "mp4"))
        self.assertTrue(downloader._is_muxer_friendly_codec("hev1.1.6.L120", "none", "mp4"))
        self.assertFalse(downloader._is_muxer_friendly_codec("vp9", "opus", "webm"))

    def test_build_format_list_priority_and_progressive_fallback(self):
        info = {
            "formats": [
                {"format_id": "251", "ext": "webm", "vcodec": "none", "acodec": "opus", "abr": 160},
                {"format_id": "137", "ext": "mp4", "vcodec": "avc1", "acodec": "none", "height": 1080},
                {"format_id": "248", "ext": "webm", "vcodec": "vp9", "acodec": "none", "height": 1080},
                {"format_id": "22", "ext": "mp4", "vcodec": "avc1", "acodec": "mp4a", "height": 720},
            ]
        }
        fmts = downloader._build_format_list(info)
        self.assertEqual(fmts[0]["id"], "22")
        self.assertIn("Ready", fmts[0]["label"])
        self.assertTrue(any(f["id"] == "137" and f["requiresMerge"] for f in fmts))

    def test_build_format_list_guarantees_progressive_fallback_when_empty(self):
        fmts = downloader._build_format_list({"formats": []})
        self.assertEqual(len(fmts), 1)
        self.assertFalse(fmts[0]["requiresMerge"])

    def test_best_thumbnail_prefers_https_and_highest_res(self):
        info = {
            "thumbnails": [
                {"url": "http://img.example.com/big.jpg", "width": 1920, "height": 1080},
                {"url": "https://img.example.com/sm.jpg", "width": 320, "height": 180},
                {"url": "https://img.example.com/hd.jpg", "width": 1280, "height": 720},
            ]
        }
        self.assertEqual(downloader._best_thumbnail(info), "https://img.example.com/hd.jpg")

    def test_progressive_selectors_never_include_silent_video_only_id(self):
        sels = downloader._build_progressive_selectors("137", 1080, allow_raw_format_id=False)
        self.assertNotIn("137", sels)
        for s in sels:
            self.assertIn("acodec!=none", s)
            self.assertIn("vcodec!=none", s)

    def test_video_only_selectors_prefer_muxer_friendly_codecs(self):
        sels = downloader._build_video_only_selectors("137", 1080)
        self.assertTrue(sels[0].startswith("bestvideo[height=1080][vcodec^=avc][ext=mp4]"))
        self.assertIn("bestvideo[height<=1080][vcodec^=avc][ext=mp4]", sels)

    def test_quality_display_names(self):
        self.assertEqual(downloader._quality_display_name(4320), "8K")
        self.assertEqual(downloader._quality_display_name(2160), "4K")
        self.assertEqual(downloader._quality_display_name(1440), "2K")
        self.assertEqual(downloader._quality_display_name(1080), "1080p")
        self.assertEqual(downloader._quality_display_name(720), "720p")

    def test_youtube_client_profiles_include_multi_client_fallbacks(self):
        profiles = downloader._client_profiles_for_url("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        self.assertGreaterEqual(len(profiles), 5)
        self.assertIsNone(profiles[0])
        self.assertEqual(downloader._client_profiles_for_url("https://example.com/video.mp4"), [None])

    def test_parse_innertube_player_json_progressive_mux_and_audio(self):
        import json

        payload = {
            "playabilityStatus": {"status": "OK"},
            "videoDetails": {
                "title": "Demo Video",
                "lengthSeconds": "120",
                "thumbnail": {
                    "thumbnails": [
                        {"url": "https://i.ytimg.com/vi/abc/hqdefault.jpg", "width": 480, "height": 360},
                        {"url": "https://i.ytimg.com/vi/abc/maxresdefault.jpg", "width": 1280, "height": 720},
                    ]
                },
            },
            "streamingData": {
                "formats": [
                    {
                        "itag": 18,
                        "url": "https://rr1.googlevideo.com/prog360.mp4",
                        "mimeType": 'video/mp4; codecs="avc1.42001E, mp4a.40.2"',
                        "height": 360,
                        "bitrate": 500000,
                        "contentLength": "5000000",
                    }
                ],
                "adaptiveFormats": [
                    {
                        "itag": 137,
                        "url": "https://rr1.googlevideo.com/video1080.mp4",
                        "mimeType": 'video/mp4; codecs="avc1.640028"',
                        "height": 1080,
                        "bitrate": 2500000,
                        "contentLength": "25000000",
                    },
                    {
                        "itag": 140,
                        "url": "https://rr1.googlevideo.com/audio128.m4a",
                        "mimeType": 'audio/mp4; codecs="mp4a.40.2"',
                        "bitrate": 128000,
                        "contentLength": "2000000",
                    },
                ],
            },
        }
        parsed = downloader.parse_innertube_player_json(json.dumps(payload), client_ua="TestUA/1.0")
        self.assertTrue(parsed["ok"])
        self.assertEqual(parsed["title"], "Demo Video")
        self.assertEqual(parsed["durationMs"], 120000)
        self.assertEqual(parsed["thumbnailUrl"], "https://i.ytimg.com/vi/abc/maxresdefault.jpg")
        ids = [f["id"] for f in parsed["formats"]]
        self.assertTrue(any(i.startswith("it_direct::18") for i in ids))
        self.assertTrue(any(i.startswith("it_mux::137") for i in ids))
        mux_fmt = next(f for f in parsed["formats"] if f["id"].startswith("it_mux::137"))
        self.assertTrue(mux_fmt["requiresMerge"])
        self.assertEqual(mux_fmt["audioDirectUrl"], "https://rr1.googlevideo.com/audio128.m4a")
        self.assertEqual(mux_fmt["userAgent"], "TestUA/1.0")
        self.assertTrue(any(f["mediaKind"] == "audio" for f in parsed["formats"]))

    def test_parse_innertube_player_json_rejects_unplayable(self):
        import json

        payload = {"playabilityStatus": {"status": "LOGIN_REQUIRED", "reason": "Sign in required"}}
        parsed = downloader.parse_innertube_player_json(json.dumps(payload))
        self.assertFalse(parsed["ok"])
        self.assertIn("Sign in", parsed.get("error", ""))

    def test_youtube_fallback_never_returns_thumbnail_only(self):
        import json
        from unittest import mock

        with mock.patch.object(
            downloader,
            "_extract_youtube_innertube",
            return_value={"ok": False, "error": "no streams"},
        ):
            raw = downloader._fallback_media_images(
                "https://youtu.be/fEEzGOml4_s",
                None,
                "FORMAT_UNAVAILABLE",
                "yt-dlp failed",
            )
        res = json.loads(raw)
        self.assertFalse(res.get("ok"))

    def test_tiktok_photo_unsupported_url_falls_through_to_media_images(self):
        import json
        from unittest import mock

        fake_yt_dlp = mock.MagicMock()
        fake_ydl_ctx = fake_yt_dlp.YoutubeDL.return_value.__enter__.return_value
        fake_ydl_ctx.extract_info.side_effect = RuntimeError(
            "ERROR: Unsupported URL: https://www.tiktok.com/@fantasyworld661/photo/7694346058352168214"
        )
        fake_fallback = json.dumps({
            "ok": True,
            "title": "TikTok Slide",
            "formats": [{"id": "img::https://cdn.example.com/slide1.jpg", "mediaKind": "image"}],
        })
        with mock.patch.object(downloader, "yt_dlp", fake_yt_dlp), \
             mock.patch.object(downloader.media_images, "validate_safe_url", return_value=(True, "")), \
             mock.patch.object(downloader, "_fallback_media_images", return_value=fake_fallback) as fb:
            raw = downloader.fetch_info("https://www.tiktok.com/@fantasyworld661/photo/7694346058352168214")
        data = json.loads(raw)
        self.assertTrue(data["ok"])
        fb.assert_called_once()


if __name__ == "__main__":
    unittest.main()

