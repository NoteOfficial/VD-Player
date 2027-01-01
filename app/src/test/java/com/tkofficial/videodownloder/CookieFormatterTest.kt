package com.tkofficial.videodownloder

import com.tkofficial.videodownloder.engine.CookieFormatter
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
class CookieFormatterTest {

    @Test
    fun `parses netscape headerless and HttpOnly lines accurately`() {
        val raw = """
            #HttpOnly_.facebook.com	TRUE	/	TRUE	2000000000	xs	sample_xs_val
            .facebook.com	TRUE	/	TRUE	2000000000	c_user	123456789
            # comment line ignored
            .tiktok.com	TRUE	/	TRUE	0	ttwid	sample_ttwid
        """.trimIndent()

        val parsed = CookieFormatter.parseAndNormalize(raw)
        assertEquals(3, parsed.size)
        assertEquals("xs", parsed[0].name)
        assertEquals(".facebook.com", parsed[0].domain)
        assertTrue(parsed[0].includeSubdomains)
        assertEquals("c_user", parsed[1].name)
        assertEquals("ttwid", parsed[2].name)
    }

    @Test
    fun `parses Cookie-Editor JSON array format`() {
        val json = """
            [
              {"domain": ".instagram.com", "name": "sessionid", "value": "ig_sess", "path": "/", "secure": true, "expirationDate": 2000000000.5},
              {"domain": ".youtube.com", "name": "SAPISID", "value": "yt_sap", "path": "/", "secure": true, "expires": 0, "hostOnly": false}
            ]
        """.trimIndent()

        val parsed = CookieFormatter.parseAndNormalize(json)
        assertEquals(2, parsed.size)
        assertEquals("sessionid", parsed[0].name)
        assertEquals(2000000000L, parsed[0].expiresEpochSec)
        assertEquals("SAPISID", parsed[1].name)
    }

    @Test
    fun `merges raw header cookies with existing without clobbering other domains`() {
        val existing = CookieFormatter.parseAndNormalize(
            ".facebook.com\tTRUE\t/\tTRUE\t2000000000\tc_user\told_user\n" +
                ".instagram.com\tTRUE\t/\tTRUE\t2000000000\tsessionid\tig_keep"
        )
        val incoming = CookieFormatter.parseAndNormalize("Cookie: c_user=new_user; datr=abc", ".facebook.com")
        val merged = CookieFormatter.mergeCookies(existing, incoming)
        assertEquals(3, merged.size)
        assertEquals("new_user", merged.first { it.name == "c_user" }.value)
        assertEquals("ig_keep", merged.first { it.domain == ".instagram.com" }.value)
        assertEquals("abc", merged.first { it.name == "datr" }.value)
    }

    @Test
    fun `health report marks ready platforms and counts expired cookies`() {
        val now = 1_750_000_000L
        val cookies = CookieFormatter.parseAndNormalize(
            """
            .facebook.com	TRUE	/	TRUE	${now + 3600}	c_user	u1
            .facebook.com	TRUE	/	TRUE	${now - 10}	xs	expired_val
            .instagram.com	TRUE	/	TRUE	${now + 3600}	sessionid	ig1
            .tiktok.com	TRUE	/	TRUE	0	ttwid	tt1
            .youtube.com	TRUE	/	TRUE	${now + 3600}	SAPISID	yt1
            """.trimIndent()
        )
        val report = CookieFormatter.buildHealthReport(cookies, nowEpochSec = now)
        assertEquals(5, report.totalCount)
        assertEquals(4, report.activeCount)
        assertEquals(1, report.expiredCount)
        assertTrue(report.facebookReady)
        assertTrue(report.instagramReady)
        assertTrue(report.tiktokReady)
        assertTrue(report.youtubeReady)
        assertFalse(report.maskedSummary.contains("expired_val"))
    }

    @Test
    fun `buildCookieHeaderForUrl enforces HTTPS, domain scope, and expiry`() {
        val now = 1_750_000_000L
        val cookies = CookieFormatter.parseAndNormalize(
            """
            .facebook.com	TRUE	/	TRUE	${now + 3600}	c_user	u1
            .facebook.com	TRUE	/	TRUE	${now - 5}	xs	old_xs
            .instagram.com	TRUE	/	TRUE	${now + 3600}	sessionid	ig1
            """.trimIndent()
        )
        assertNull(CookieFormatter.buildCookieHeaderForUrl("http://m.facebook.com/video", cookies, now))
        assertNull(CookieFormatter.buildCookieHeaderForUrl("https://evil.example.com/", cookies, now))

        val fbHeader = CookieFormatter.buildCookieHeaderForUrl("https://m.facebook.com/watch", cookies, now)
        assertNotNull(fbHeader)
        assertEquals("c_user=u1", fbHeader)
        assertFalse(fbHeader!!.contains("old_xs"))
        assertFalse(fbHeader.contains("ig1"))
    }
}
