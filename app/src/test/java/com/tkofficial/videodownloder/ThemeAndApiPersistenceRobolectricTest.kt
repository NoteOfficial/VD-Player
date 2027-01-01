package com.tkofficial.videodownloder

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tkofficial.videodownloder.data.PreferencesRepository
import com.tkofficial.videodownloder.models.ApiPlatformSlot
import com.tkofficial.videodownloder.models.PlatformApiCheckStatus
import com.tkofficial.videodownloder.models.PlatformApiEntry
import com.tkofficial.videodownloder.models.ThemeConfig
import com.tkofficial.videodownloder.models.ThemePreset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeAndApiPersistenceRobolectricTest {

    @Test
    fun `theme config persists synchronously for cold launch and in DataStore`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writerRepo = PreferencesRepository(context)
        val chosenTheme = ThemeConfig(
            preset = ThemePreset.ROYAL_SAPPHIRE.name,
            reduceMotion = false,
            borderRadiusDp = 22f
        )

        writerRepo.updateSettings { it.copy(themeConfig = chosenTheme) }

        // Simulate app restart with a brand-new PreferencesRepository instance
        val coldStartRepo = PreferencesRepository(context)
        val syncTheme = coldStartRepo.readCachedThemeConfigSync()
        assertEquals(ThemePreset.ROYAL_SAPPHIRE.name, syncTheme.preset)
        assertEquals(22f, syncTheme.borderRadiusDp, 0.01f)

        val asyncSettings = coldStartRepo.settingsFlow.first()
        assertEquals(ThemePreset.ROYAL_SAPPHIRE.name, asyncSettings.themeConfig.preset)
        assertEquals(22f, asyncSettings.themeConfig.borderRadiusDp, 0.01f)
    }

    @Test
    fun `all six platform API slots persist across PreferencesRepository instances`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writerRepo = PreferencesRepository(context)
        val slots = ApiPlatformSlot.entries.associateWith { slot ->
            PlatformApiEntry(
                slot = slot.name,
                enabled = true,
                endpoint = "https://${slot.name.lowercase()}.example.com/",
                encryptedApiKey = "enc_${slot.name.lowercase()}",
                checkStatus = PlatformApiCheckStatus.CONNECTED.name,
                lastCheckedAtMs = 1_700_000_000_000L
            )
        }

        writerRepo.updateSettings { it.copy(platformApis = slots) }

        val coldStartRepo = PreferencesRepository(context)
        val restored = coldStartRepo.settingsFlow.first().platformApis
        assertEquals(ApiPlatformSlot.entries.size, restored.size)
        ApiPlatformSlot.entries.forEach { slot ->
            val entry = restored[slot]
            assertTrue("Missing slot $slot", entry != null)
            assertEquals("https://${slot.name.lowercase()}.example.com/", entry?.endpoint)
            assertEquals("enc_${slot.name.lowercase()}", entry?.encryptedApiKey)
            assertEquals(PlatformApiCheckStatus.CONNECTED.name, entry?.checkStatus)
        }
    }
}
