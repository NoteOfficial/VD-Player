import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "../../main/python")))

import media_images


class MediaImagesTest(unittest.TestCase):
    def test_decode_json_url_double_pass(self):
        raw = r"https:\/\/scontent.xx.fbcdn.net\/v\/t1.jpg?oh=abc\\u0026oe=123&amp;sig=xyz\x26a\u003d1"
        decoded = media_images._decode_json_url(raw)
        self.assertEqual(
            decoded,
            "https://scontent.xx.fbcdn.net/v/t1.jpg?oh=abc&oe=123&sig=xyz&a=1",
        )

    def test_ssrf_blocks_local_and_private_hosts(self):
        for bad in (
            "http://127.0.0.1/secret",
            "http://localhost:8080/api",
            "http://192.168.1.5/video.mp4",
            "http://10.0.0.2/media",
            "http://169.254.169.254/latest/meta-data/",
            "file:///etc/passwd",
        ):
            ok, _ = media_images.validate_safe_url(bad)
            self.assertFalse(ok, f"Expected blocked URL: {bad}")

    def test_ssrf_allows_public_https(self):
        ok, _ = media_images.validate_safe_url("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        self.assertTrue(ok)

    def test_youtube_id_extraction(self):
        self.assertEqual(media_images._extract_youtube_id("https://youtu.be/dQw4w9WgXcQ"), "dQw4w9WgXcQ")
        self.assertEqual(media_images._extract_youtube_id("https://youtube.com/shorts/abcdefghijk"), "abcdefghijk")
        self.assertIsNone(media_images._extract_youtube_id("https://example.com/watch?v=123"))

    def test_extract_meta_images_filters_svg_and_picks_highest_srcset(self):
        html = """
        <meta property="og:image" content="https://cdn.example.com/cover.jpg" />
        <img src="https://cdn.example.com/icon.svg" />
        <img srcset="https://cdn.example.com/sm.jpg 320w, https://cdn.example.com/lg.jpg 1280w" />
        """
        items = media_images._extract_meta_images(html, "https://example.com/post")
        urls = [i["url"] for i in items]
        self.assertIn("https://cdn.example.com/cover.jpg", urls)
        self.assertIn("https://cdn.example.com/lg.jpg", urls)
        self.assertNotIn("https://cdn.example.com/icon.svg", urls)

    def test_dedupe_best_res(self):
        items = [
            {"url": "https://cdn.example.com/photo.jpg?s=small", "width": 320, "height": 320},
            {"url": "https://cdn.example.com/photo.jpg?s=large", "width": 1080, "height": 1080},
        ]
        res = media_images._dedupe_best_res(items)
        self.assertEqual(len(res), 1)
        self.assertEqual(res[0]["width"], 1080)

    def test_infer_referer(self):
        self.assertEqual(media_images._infer_referer("https://video.fbcdn.net/x.mp4"), "https://www.facebook.com/")
        self.assertEqual(media_images._infer_referer("https://p16.tiktokcdn.com/x.jpg"), "https://www.tiktok.com/")

    def test_parse_tikwm_response_video_audio_and_slideshow(self):
        import json

        payload = {
            "code": 0,
            "data": {
                "title": "Cool TikTok Slideshow",
                "hdplay": "https://cdn.tikwm.com/hd.mp4",
                "play": "https://cdn.tikwm.com/sd.mp4",
                "hd_size": 4500000,
                "size": 2100000,
                "music": "https://cdn.tikwm.com/sound.mp3",
                "music_info": {"title": "Trending Beat"},
                "cover": "https://cdn.tikwm.com/cover.jpg",
                "images": [
                    "https://cdn.tikwm.com/slide1.jpg",
                    "https://cdn.tikwm.com/slide2.jpg",
                ],
            },
        }
        res = media_images.parse_tikwm_response(json.dumps(payload))
        self.assertEqual(res["title"], "Cool TikTok Slideshow")
        self.assertEqual(len(res["videos"]), 2)
        self.assertEqual(res["videos"][0]["quality"], "1080p")
        self.assertEqual(res["videos"][0]["url"], "https://cdn.tikwm.com/hd.mp4")
        self.assertEqual(len(res["audios"]), 1)
        self.assertEqual(res["audios"][0]["title"], "Trending Beat")
        img_urls = [i["url"] for i in res["items"]]
        self.assertIn("https://cdn.tikwm.com/slide1.jpg", img_urls)
        self.assertIn("https://cdn.tikwm.com/slide2.jpg", img_urls)
        self.assertIn("https://cdn.tikwm.com/cover.jpg", img_urls)

        bad = media_images.parse_tikwm_response(json.dumps({"code": -1, "msg": "error"}))
        self.assertEqual(bad["items"], [])
        self.assertEqual(bad["videos"], [])

    def test_is_social_avatar_or_icon(self):
        self.assertTrue(media_images._is_social_avatar_or_icon("https://scontent.cdninstagram.com/s150x150/avatar.jpg"))
        self.assertTrue(media_images._is_social_avatar_or_icon("https://static.xx.fbcdn.net/rsrc.php/v3/ab/icon.png"))
        self.assertTrue(media_images._is_social_avatar_or_icon("https://example.com/profile_pic/user.jpg"))
        self.assertTrue(media_images._is_social_avatar_or_icon("https://example.com/logo.svg"))
        self.assertFalse(media_images._is_social_avatar_or_icon("https://scontent.cdninstagram.com/v/t51.2885-15/full_photo.jpg"))


if __name__ == "__main__":
    unittest.main()

