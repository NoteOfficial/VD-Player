package com.tkofficial.videodownloder.core

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.runtime.staticCompositionLocalOf
import com.tkofficial.videodownloder.models.DeviceUiMode

/**
 * True when VD Player should render its adaptive PC / Desktop layout (left sidebar / rail,
 * roomy multi-pane spacing, wide centered content) instead of the compact Mobile bottom bar.
 */
val LocalIsPcMode = staticCompositionLocalOf { false }

/**
 * Current user preference for interface mode (AUTO, MOBILE, or PC).
 */
val LocalDeviceUiMode = staticCompositionLocalOf { DeviceUiMode.AUTO }

object DeviceModeHelper {
    const val PC_AUTO_WIDTH_THRESHOLD_DP = 760
    const val PC_SMALLEST_WIDTH_THRESHOLD_DP = 600
    const val PC_SIDEBAR_EXPANDED_WIDTH_DP = 900

    /**
     * Pure JVM-testable resolution combining explicit user mode with detected screen metrics.
     */
    fun resolveIsPcMode(
        mode: DeviceUiMode,
        screenWidthDp: Int,
        smallestScreenWidthDp: Int,
        hasDesktopHardware: Boolean = false
    ): Boolean = when (mode) {
        DeviceUiMode.PC -> true
        DeviceUiMode.MOBILE -> false
        DeviceUiMode.AUTO -> hasDesktopHardware ||
            screenWidthDp >= PC_AUTO_WIDTH_THRESHOLD_DP ||
            smallestScreenWidthDp >= PC_SMALLEST_WIDTH_THRESHOLD_DP
    }

    /**
     * Detects ChromeOS, Android Desktop mode, TV/desk dock, or PC/emulator without touchscreen.
     */
    fun detectDesktopHardware(context: Context): Boolean {
        val pm = context.packageManager
        val isChromeOs = runCatching {
            pm.hasSystemFeature("org.chromium.arc") ||
                pm.hasSystemFeature("org.chromium.arc.device_management") ||
                (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1 &&
                    pm.hasSystemFeature(PackageManager.FEATURE_PC))
        }.getOrDefault(false)
        if (isChromeOs) return true

        val hasTouch = runCatching {
            pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        }.getOrDefault(true)
        if (!hasTouch) return true

        val uiModeType = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        return uiModeType == Configuration.UI_MODE_TYPE_DESK
    }

    /**
     * Human-readable label for the current detected form factor.
     */
    fun formatModeSummary(isPcMode: Boolean, preference: DeviceUiMode): String = when (preference) {
        DeviceUiMode.PC -> "PC Desktop (Manual)"
        DeviceUiMode.MOBILE -> "Mobile (Manual)"
        DeviceUiMode.AUTO -> if (isPcMode) "Auto • PC Desktop detected" else "Auto • Mobile detected"
    }
}
