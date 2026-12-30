package com.tkofficial.videodownloder

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import com.tkofficial.videodownloder.core.DeveloperIdentity
import com.tkofficial.videodownloder.models.MediaFormatOption
import com.tkofficial.videodownloder.utilities.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QualityAndIntegrityTest {

    @Test
    fun `normalizeQualityLabel handles 8K portrait 4K 2K HD SD and audio bitrates`() {
        assertEquals("8K", FormatUtils.normalizeQualityLabel(null, height = 4320, width = 7680))
        assertEquals("4K", FormatUtils.normalizeQualityLabel(null, height = 3840, width = 2160))
        assertEquals("2K", FormatUtils.normalizeQualityLabel("1440p"))
        assertEquals("1080p (No WM)", FormatUtils.normalizeQualityLabel("1080p", labelHint = "no watermark"))
        assertEquals("720p", FormatUtils.normalizeQualityLabel("720p HD"))
        assertEquals("480p", FormatUtils.normalizeQualityLabel(null, height = 480, width = 854))
        assertEquals("360p", FormatUtils.normalizeQualityLabel("360p"))
        assertEquals("Audio 320kbps", FormatUtils.normalizeQualityLabel(null, isAudio = true, abrKbps = 320))
        assertEquals("Audio 128kbps", FormatUtils.normalizeQualityLabel("128k", isAudio = true))
    }

    @Test
    fun `sortAndDedupeOptions sorts strictly highest to lowest and never fabricates 8K for 4K source`() {
        val raw = listOf(
            MediaFormatOption("a", "MP3 Audio", "https://cdn.example.com/a128.mp3", "audio/mpeg", "Audio 128kbps", -1L, true),
            MediaFormatOption("b", "SD", "https://cdn.example.com/360.mp4", "video/mp4", "360p", -1L, true),
            MediaFormatOption("c", "Best Audio", "https://cdn.example.com/a320.mp3", "audio/mpeg", "Audio 320kbps", -1L, true),
            MediaFormatOption("d", "4K Video", "https://cdn.example.com/4k.mp4", "video/mp4", "4K", -1L, true),
            MediaFormatOption("e", "Duplicate 4K", "https://cdn.example.com/4k.mp4", "video/mp4", "4K", -1L, true),
            MediaFormatOption("f", "1080p Video", "https://cdn.example.com/1080.mp4", "video/mp4", "1080p", -1L, true),
            MediaFormatOption("g", "2K Video", "https://cdn.example.com/2k.mp4", "video/mp4", "2K", -1L, true),
            MediaFormatOption("h", "720p Video", "https://cdn.example.com/720.mp4", "video/mp4", "720p", -1L, true)
        )
        val sorted = FormatUtils.sortAndDedupeOptions(raw)
        assertEquals(7, sorted.size)
        assertFalse("4K source must never invent an 8K option", sorted.any { it.quality.contains("8K") })
        assertEquals(
            listOf("4K", "2K", "1080p", "720p", "360p", "Audio 320kbps", "Audio 128kbps"),
            sorted.map { it.quality }
        )
    }

    @Test
    fun `sortAndDedupeOptions puts real 8K first when source actually provides 8K`() {
        val raw = listOf(
            MediaFormatOption("a", "1080p", "https://cdn.example.com/1080.mp4", "video/mp4", "1080p", -1L, true),
            MediaFormatOption("b", "8K", "https://cdn.example.com/8k.mp4", "video/mp4", "8K", -1L, true),
            MediaFormatOption("c", "4K", "https://cdn.example.com/4k.mp4", "video/mp4", "4K", -1L, true)
        )
        val sorted = FormatUtils.sortAndDedupeOptions(raw)
        assertEquals(listOf("8K", "4K", "1080p"), sorted.map { it.quality })
    }

    @Test
    fun `developer identity multi-layer decode and integrity guard pass for official package`() {
        assertTrue(DeveloperIdentity.verifyIdentityIntegrity())
        assertEquals("VD Player", DeveloperIdentity.APP_NAME)
        assertEquals("com.tkofficial.videodownloder", DeveloperIdentity.PACKAGE_NAME)
        assertEquals("1.0.0", DeveloperIdentity.VERSION_NAME)
        assertEquals(1, DeveloperIdentity.VERSION_CODE)
        assertEquals("Mr TK", DeveloperIdentity.DEVELOPER_NAME)
        assertEquals("Official Creator & Lead Developer", DeveloperIdentity.DEVELOPER_PROFILE_TAG)
        assertEquals("@MR_TK_68", DeveloperIdentity.TELEGRAM_HANDLE)
        assertEquals("https://t.me/MR_TK_68", DeveloperIdentity.TELEGRAM_URL)
        assertEquals("tkofficial68@gmail.com", DeveloperIdentity.DEVELOPER_EMAIL)

        val realCtx = ApplicationProvider.getApplicationContext<Context>()
        DeveloperIdentity.enforceIntegrityOrCrash(realCtx)
    }

    @Test(expected = SecurityException::class)
    fun `enforceIntegrityOrCrash throws SecurityException when package name is tampered`() {
        val realCtx = ApplicationProvider.getApplicationContext<Context>()
        val fakeCtx = object : ContextWrapper(realCtx) {
            override fun getPackageName(): String = "com.clone.tampered.app"
        }
        DeveloperIdentity.enforceIntegrityOrCrash(fakeCtx)
    }
}
