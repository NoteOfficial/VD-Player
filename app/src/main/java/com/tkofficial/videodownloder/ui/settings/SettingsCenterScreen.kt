package com.tkofficial.videodownloder.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.tkofficial.videodownloder.core.DeveloperIdentity
import com.tkofficial.videodownloder.core.LocaleHelper
import com.tkofficial.videodownloder.core.openAppDetailsSettings
import com.tkofficial.videodownloder.engine.CookieCaptureWebViewDialog
import com.tkofficial.videodownloder.engine.PasteCookiesDialog
import com.tkofficial.videodownloder.models.ApiPlatformSlot
import com.tkofficial.videodownloder.models.AppLanguage
import com.tkofficial.videodownloder.models.AspectRatioMode
import com.tkofficial.videodownloder.models.DecoderMode
import com.tkofficial.videodownloder.models.PlatformApiCheckStatus
import com.tkofficial.videodownloder.models.PlatformApiEntry
import com.tkofficial.videodownloder.models.ThemePreset
import com.tkofficial.videodownloder.ui.components.PulsingRippleLoader
import com.tkofficial.videodownloder.ui.components.VaButton
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.VaIconButton
import com.tkofficial.videodownloder.ui.components.VaLogoEmblem
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaStatusChip
import com.tkofficial.videodownloder.ui.profile.ProfileViewModel
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens

enum class SettingsSection(val id: String, @StringRes val titleRes: Int, val icon: ImageVector) {
    GENERAL("general", R.string.sec_general, Icons.Rounded.Settings),
    DOWNLOADS("downloads", R.string.sec_downloads, Icons.Rounded.Download),
    NOTIFICATIONS("notifications", R.string.sec_notifications, Icons.Rounded.Notifications),
    GALLERY("gallery", R.string.sec_gallery, Icons.Rounded.PhotoLibrary),
    VIDEO_PLAYER("video_player", R.string.sec_video_player, Icons.Rounded.VideoLibrary),
    MUSIC_PLAYER("music_player", R.string.sec_music_player, Icons.Rounded.MusicNote),
    BROWSER("browser", R.string.sec_browser, Icons.Rounded.Public),
    NETWORK("network", R.string.sec_network, Icons.Rounded.Wifi),
    API("api", R.string.sec_api, Icons.Rounded.Api),
    PRIVACY("privacy", R.string.sec_privacy, Icons.Rounded.PrivacyTip),
    STORAGE("storage", R.string.sec_storage, Icons.Rounded.Storage),
    LANGUAGE("language", R.string.sec_language, Icons.Rounded.Language),
    BACKUP("backup", R.string.sec_backup, Icons.Rounded.Backup),
    ACCESSIBILITY("accessibility", R.string.sec_accessibility, Icons.Rounded.AccessibilityNew),
    MAINTENANCE("maintenance", R.string.sec_maintenance, Icons.Rounded.Build),
    ABOUT("about", R.string.sec_about, Icons.Rounded.Info)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCenterScreen(
    initialSection: String,
    viewModel: ProfileViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenThemeStudio: () -> Unit = {},
    onOpenStorageAnalyzer: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenLegal: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalVaTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()
    val platformTestStates by viewModel.platformTestStates.collectAsStateWithLifecycle()
    val isTestingAllApis by viewModel.isTestingAllApis.collectAsStateWithLifecycle()
    var activeSection by remember(initialSection) {
        mutableStateOf(SettingsSection.entries.firstOrNull { it.id == initialSection })
    }

    val apiImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importApiConfig(uri)
    }
    val apiExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportApiConfig(uri)
    }
    val cookieImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importCookiesFromUri(uri)
    }
    val diagExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.exportSanitizedDiagnostics(uri)
    }
    val cookieHealth by viewModel.cookieHealth.collectAsStateWithLifecycle()
    val vaultProfileLabel by viewModel.vaultProfileLabel.collectAsStateWithLifecycle()
    var showPasteCookiesDialog by remember { mutableStateOf(false) }
    var cookieCaptureTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    var hasNotifPerm by remember { mutableStateOf(LocaleHelper.hasNotificationPermission(context)) }
    var hasVideoPerm by remember { mutableStateOf(LocaleHelper.hasVideoPermission(context)) }
    var hasImagesPerm by remember { mutableStateOf(LocaleHelper.hasImagesPermission(context)) }
    var hasAudioPerm by remember { mutableStateOf(LocaleHelper.hasAudioPermission(context)) }
    var hasCameraPerm by remember { mutableStateOf(LocaleHelper.hasCameraPermission(context)) }

    fun syncPermissionFlags() {
        hasNotifPerm = LocaleHelper.hasNotificationPermission(context)
        hasVideoPerm = LocaleHelper.hasVideoPermission(context)
        hasImagesPerm = LocaleHelper.hasImagesPermission(context)
        hasAudioPerm = LocaleHelper.hasAudioPermission(context)
        hasCameraPerm = LocaleHelper.hasCameraPermission(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncPermissionFlags()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        syncPermissionFlags()
    }
    val videoPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        syncPermissionFlags()
    }
    val imagesPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        syncPermissionFlags()
    }
    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        syncPermissionFlags()
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        syncPermissionFlags()
    }
    val grantAllLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        syncPermissionFlags()
    }

    BackHandler(enabled = activeSection != null && initialSection == "hub") {
        activeSection = null
    }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(activeSection?.let { stringResource(it.titleRes) } ?: stringResource(R.string.menu_settings))
                },
                navigationIcon = {
                    VaIconButton(onClick = {
                        if (activeSection != null && initialSection == "hub") {
                            activeSection = null
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tokens.background)
            )
        },
        containerColor = tokens.background
    ) { padding ->
        AnimatedContent(
            targetState = activeSection,
            transitionSpec = {
                if (tokens.reduceMotion) {
                    fadeIn() togetherWith fadeOut()
                } else if (targetState != null) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "settings_section_transition"
        ) { currentSection ->
        if (currentSection == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(SettingsSection.entries, key = { it.id }, contentType = { "settings_sec" }) { sec ->
                    val title = stringResource(sec.titleRes)
                    VaCard(
                        onClick = { activeSection = sec },
                        lightweight = true,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("settings_sec_${sec.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(sec.icon, contentDescription = title, tint = tokens.iconTint)
                            Spacer(Modifier.width(14.dp))
                            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    when (currentSection) {
                        SettingsSection.GENERAL -> VaCard {
                            var name by remember(settings.userDisplayName) { mutableStateOf(settings.userDisplayName) }
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(stringResource(R.string.set_user_greeting)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            VaButton(onClick = { viewModel.updateSettings { it.copy(userDisplayName = name.ifBlank { "Media Explorer" }) } }) {
                                Text(stringResource(R.string.set_update_greeting))
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.set_start_tab), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val tabLabels = listOf(
                                    "home" to stringResource(R.string.nav_home),
                                    "gallery" to stringResource(R.string.nav_gallery),
                                    "player" to stringResource(R.string.nav_player),
                                    "browser" to stringResource(R.string.nav_browser)
                                )
                                tabLabels.forEach { (tab, label) ->
                                    FilterChip(
                                        selected = settings.startDestination == tab,
                                        onClick = { viewModel.updateSettings { it.copy(startDestination = tab) } },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = tokens.borderSubtle)
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.set_quick_theme), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemePreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = !settings.themeConfig.followSystem && settings.themeConfig.preset == preset.name,
                                        onClick = {
                                            viewModel.updateSettings {
                                                it.copy(
                                                    themeConfig = it.themeConfig.copy(
                                                        preset = preset.name,
                                                        followSystem = false
                                                    )
                                                )
                                            }
                                        },
                                        label = { Text(stringResource(preset.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            SettingSwitch(stringResource(R.string.theme_follow_system), settings.themeConfig.followSystem) { follow ->
                                viewModel.updateSettings {
                                    it.copy(themeConfig = it.themeConfig.copy(followSystem = follow))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            VaOutlinedButton(
                                onClick = onOpenThemeStudio,
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(stringResource(R.string.set_open_theme_studio))
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = tokens.borderSubtle)
                            Spacer(Modifier.height(12.dp))
                            Text("Device Layout Mode", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Auto detects PC/Chromebook/tablet screens and switches seamlessly between Mobile and PC Desktop layouts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val modeOptions = listOf(
                                    com.tkofficial.videodownloder.models.DeviceUiMode.AUTO to "Auto Detect",
                                    com.tkofficial.videodownloder.models.DeviceUiMode.MOBILE to "Mobile",
                                    com.tkofficial.videodownloder.models.DeviceUiMode.PC to "PC Desktop"
                                )
                                modeOptions.forEach { (mode, label) ->
                                    FilterChip(
                                        selected = settings.deviceUiMode == mode,
                                        onClick = { viewModel.updateSettings { it.copy(deviceUiMode = mode) } },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("settings_device_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        SettingsSection.DOWNLOADS -> VaCard {
                            var maxConcurrentDraft by remember(settings.maxConcurrentDownloads) {
                                mutableIntStateOf(settings.maxConcurrentDownloads)
                            }
                            var speedLimitDraft by remember(settings.speedLimitKbps) {
                                mutableIntStateOf(settings.speedLimitKbps)
                            }
                            Text(stringResource(R.string.set_max_concurrent, maxConcurrentDraft), style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = maxConcurrentDraft.toFloat(),
                                valueRange = 1f..5f,
                                steps = 3,
                                onValueChange = { v -> maxConcurrentDraft = v.toInt() },
                                onValueChangeFinished = {
                                    viewModel.updateSettings { it.copy(maxConcurrentDownloads = maxConcurrentDraft) }
                                }
                            )
                            SettingSwitch(stringResource(R.string.set_wifi_only), settings.wifiOnlyDownloads) { v ->
                                viewModel.updateSettings { it.copy(wifiOnlyDownloads = v) }
                            }
                            val limitLabel = if (speedLimitDraft == 0) {
                                stringResource(R.string.set_unlimited)
                            } else {
                                stringResource(R.string.set_speed_kbps, speedLimitDraft)
                            }
                            Text(stringResource(R.string.set_speed_limit, limitLabel), style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = speedLimitDraft.toFloat(),
                                valueRange = 0f..10240f,
                                onValueChange = { v -> speedLimitDraft = (v / 128).toInt() * 128 },
                                onValueChangeFinished = {
                                    viewModel.updateSettings { it.copy(speedLimitKbps = speedLimitDraft) }
                                }
                            )
                            SettingSwitch(stringResource(R.string.set_auto_retry), settings.autoRetryOnFailure) { v ->
                                viewModel.updateSettings { it.copy(autoRetryOnFailure = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_auto_rename), settings.autoRenameDuplicates) { v ->
                                viewModel.updateSettings { it.copy(autoRenameDuplicates = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_duplicate_check), settings.duplicateCheckEnabled) { v ->
                                viewModel.updateSettings { it.copy(duplicateCheckEnabled = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_verify_sha256), settings.verifySha256AfterDownload) { v ->
                                viewModel.updateSettings { it.copy(verifySha256AfterDownload = v) }
                            }
                        }

                        SettingsSection.NOTIFICATIONS -> VaCard {
                            SettingSwitch(stringResource(R.string.set_notify_active), settings.notifyActiveDownloads) { v ->
                                viewModel.updateSettings { it.copy(notifyActiveDownloads = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_notify_complete), settings.notifyCompletedDownloads) { v ->
                                viewModel.updateSettings { it.copy(notifyCompletedDownloads = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_notify_failed), settings.notifyFailedDownloads) { v ->
                                viewModel.updateSettings { it.copy(notifyFailedDownloads = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_notify_storage), settings.notifyStorageWarnings) { v ->
                                viewModel.updateSettings { it.copy(notifyStorageWarnings = v) }
                            }
                        }

                        SettingsSection.GALLERY -> VaCard {
                            var gridColsDraft by remember(settings.galleryGridColumns) {
                                mutableIntStateOf(settings.galleryGridColumns)
                            }
                            var slideshowSecDraft by remember(settings.gallerySlideshowSeconds) {
                                mutableIntStateOf(settings.gallerySlideshowSeconds)
                            }
                            Text(stringResource(R.string.set_grid_cols, gridColsDraft), style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = gridColsDraft.toFloat(),
                                valueRange = 2f..5f,
                                steps = 2,
                                onValueChange = { v -> gridColsDraft = v.toInt() },
                                onValueChangeFinished = {
                                    viewModel.updateSettings { it.copy(galleryGridColumns = gridColsDraft) }
                                }
                            )
                            SettingSwitch(stringResource(R.string.set_show_filenames), settings.galleryShowFileNames) { v ->
                                viewModel.updateSettings { it.copy(galleryShowFileNames = v) }
                            }
                            Text(stringResource(R.string.set_slideshow_interval, slideshowSecDraft), style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = slideshowSecDraft.toFloat(),
                                valueRange = 2f..15f,
                                onValueChange = { v -> slideshowSecDraft = v.toInt() },
                                onValueChangeFinished = {
                                    viewModel.updateSettings { it.copy(gallerySlideshowSeconds = slideshowSecDraft) }
                                }
                            )
                        }

                        SettingsSection.VIDEO_PLAYER -> VaCard {
                            var defaultSpeedDraft by remember(settings.videoDefaultSpeed) {
                                mutableFloatStateOf(settings.videoDefaultSpeed)
                            }
                            var subtitleFontDraft by remember(settings.videoSubtitleFontSp) {
                                mutableFloatStateOf(settings.videoSubtitleFontSp)
                            }
                            Text(
                                stringResource(
                                    R.string.set_default_speed,
                                    String.format(java.util.Locale.US, "%.2f", defaultSpeedDraft)
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Slider(
                                value = defaultSpeedDraft,
                                valueRange = 0.5f..2.0f,
                                onValueChange = { v -> defaultSpeedDraft = v },
                                onValueChangeFinished = {
                                    viewModel.updateSettings { it.copy(videoDefaultSpeed = defaultSpeedDraft) }
                                }
                            )
                            Text(stringResource(R.string.set_default_aspect), style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AspectRatioMode.entries.take(3).forEach { mode ->
                                    FilterChip(
                                        selected = settings.videoDefaultAspectRatio == mode,
                                        onClick = { viewModel.updateSettings { it.copy(videoDefaultAspectRatio = mode) } },
                                        label = { Text(mode.labelRes?.let { stringResource(it) } ?: mode.label) }
                                    )
                                }
                            }
                            Text(stringResource(R.string.set_decoder_pref), style = MaterialTheme.typography.titleMedium)
                            DecoderMode.entries.forEach { dec ->
                                FilterChip(
                                    selected = settings.videoDecoderMode == dec,
                                    onClick = { viewModel.updateSettings { it.copy(videoDecoderMode = dec) } },
                                    label = { Text(stringResource(dec.labelRes)) }
                                )
                            }
                            SettingSwitch(stringResource(R.string.set_resume_playback), settings.videoResumePlayback) { v ->
                                viewModel.updateSettings { it.copy(videoResumePlayback = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_auto_next), settings.videoAutoNext) { v ->
                                viewModel.updateSettings { it.copy(videoAutoNext = v) }
                            }
                            Text(stringResource(R.string.set_subtitle_size, subtitleFontDraft.toInt()), style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = subtitleFontDraft,
                                valueRange = 12f..32f,
                                onValueChange = { v -> subtitleFontDraft = v },
                                onValueChangeFinished = {
                                    viewModel.updateSettings { it.copy(videoSubtitleFontSp = subtitleFontDraft) }
                                }
                            )
                        }

                        SettingsSection.MUSIC_PLAYER -> VaCard {
                            SettingSwitch(stringResource(R.string.set_gapless), settings.musicGaplessEnabled) { v ->
                                viewModel.updateSettings { it.copy(musicGaplessEnabled = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_visualizer), settings.musicVisualizerEnabled) { v ->
                                viewModel.updateSettings { it.copy(musicVisualizerEnabled = v) }
                            }
                        }

                        SettingsSection.BROWSER -> VaCard {
                            var homeUrl by remember(settings.browserHomeUrl) { mutableStateOf(settings.browserHomeUrl) }
                            OutlinedTextField(
                                value = homeUrl,
                                onValueChange = { homeUrl = it },
                                label = { Text(stringResource(R.string.set_browser_home)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            VaButton(onClick = { viewModel.updateSettings { it.copy(browserHomeUrl = homeUrl.trim()) } }) {
                                Text(stringResource(R.string.set_save_home_url))
                            }
                            SettingSwitch(stringResource(R.string.set_enable_js), settings.browserJavaScriptEnabled) { v ->
                                viewModel.updateSettings { it.copy(browserJavaScriptEnabled = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_media_sniffer), settings.browserMediaSnifferEnabled) { v ->
                                viewModel.updateSettings { it.copy(browserMediaSnifferEnabled = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_save_history), settings.browserSaveHistory) { v ->
                                viewModel.updateSettings { it.copy(browserSaveHistory = v) }
                            }
                        }

                        SettingsSection.NETWORK -> VaCard {
                            var timeoutDraft by remember(settings.requestTimeoutSeconds) {
                                mutableIntStateOf(settings.requestTimeoutSeconds)
                            }
                            SettingSwitch(stringResource(R.string.set_allow_http), settings.allowCleartextHttp) { v ->
                                viewModel.updateSettings { it.copy(allowCleartextHttp = v) }
                            }
                            Text(stringResource(R.string.set_request_timeout, timeoutDraft), style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = timeoutDraft.toFloat(),
                                valueRange = 10f..120f,
                                onValueChange = { v -> timeoutDraft = v.toInt() },
                                onValueChangeFinished = {
                                    viewModel.updateSettings { it.copy(requestTimeoutSeconds = timeoutDraft) }
                                }
                            )
                        }

                        SettingsSection.API -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            var expandedSlot by remember { mutableStateOf<ApiPlatformSlot?>(ApiPlatformSlot.ALL_IN_ONE) }
                            var showBackupRow by remember { mutableStateOf(false) }

                            val slotEntries = remember(settings.platformApis, settings.customExtractorEndpoint, settings.apiEnabled) {
                                ApiPlatformSlot.entries.associateWith { slot ->
                                    val stored = settings.platformApis[slot]
                                    if (stored != null && stored.endpoint.isNotBlank()) {
                                        stored
                                    } else if (slot == ApiPlatformSlot.ALL_IN_ONE && settings.customExtractorEndpoint.isNotBlank()) {
                                        PlatformApiEntry(
                                            slot = slot.name,
                                            enabled = settings.apiEnabled,
                                            endpoint = settings.customExtractorEndpoint,
                                            encryptedApiKey = settings.encryptedExtractorApiKey,
                                            checkStatus = PlatformApiCheckStatus.UNKNOWN.name
                                        )
                                    } else {
                                        null
                                    }
                                }
                            }

                            val connectedCount = remember(slotEntries) {
                                slotEntries.values.count { entry ->
                                    entry != null && entry.enabled && entry.endpoint.isNotBlank() &&
                                        entry.checkStatus != PlatformApiCheckStatus.FAILED.name
                                }
                            }
                            val overallConnected = connectedCount > 0
                            val overallColor = if (overallConnected) tokens.success else tokens.danger

                            // Dual Downloader Engine Switcher (Link API vs Built-in Chaquopy/yt-dlp Code Engine)
                            DownloaderEngineModeCard(
                                currentMode = settings.downloaderEngineMode,
                                onSelectMode = viewModel::setDownloaderEngineMode,
                                onCleanCache = viewModel::cleanEngineStagingCache
                            )

                            // Compact Authorized Cookie Vault inside API Management
                            CookieVaultCard(
                                profileLabel = vaultProfileLabel,
                                health = cookieHealth,
                                onSaveLabel = viewModel::updateVaultProfileLabel,
                                onSignInCapture = { url, domain -> cookieCaptureTarget = url to domain },
                                onImportFile = { cookieImportLauncher.launch(arrayOf("text/plain", "application/json", "*/*")) },
                                onPasteCookies = { showPasteCookiesDialog = true },
                                onVerify = viewModel::refreshCookieHealth,
                                onClear = viewModel::clearCookieVault,
                                onExportDiagnostics = { diagExportLauncher.launch("vd_diagnostics_safe.txt") }
                            )

                            // Header Summary Card — only green/red indicator, never raw keys/URLs
                            VaCard(highlighted = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(stringResource(R.string.api_hub_title), style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            stringResource(R.string.api_hub_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    ApiStatusPill(
                                        connected = overallConnected,
                                        connectedLabel = stringResource(R.string.api_indicator_connected),
                                        notConnectedLabel = stringResource(R.string.api_indicator_not_connected)
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                VaButton(
                                    enabled = !isTestingAllApis,
                                    onClick = viewModel::testAllPlatformApis,
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    if (isTestingAllApis) {
                                        PulsingRippleLoader(size = 22.dp, primaryColor = tokens.cardSurface, secondaryColor = tokens.tertiaryAccent)
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.api_checking_status))
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.api_check_all_btn))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier.size(8.dp).background(overallColor, CircleShape)
                                    )
                                    Text(
                                        text = if (overallConnected) {
                                            "${stringResource(R.string.api_indicator_connected)} ($connectedCount/${ApiPlatformSlot.entries.size})"
                                        } else {
                                            stringResource(R.string.api_indicator_not_connected)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = overallColor
                                    )
                                }
                            }

                            // 6 Separate Platform API Slot Cards
                            ApiPlatformSlot.entries.forEach { slot ->
                                val entry = slotEntries[slot]
                                val isConfigured = entry != null && entry.endpoint.isNotBlank() && entry.enabled
                                val isConnected = isConfigured && entry?.checkStatus != PlatformApiCheckStatus.FAILED.name
                                val isTestingSlot = platformTestStates[slot] == true
                                PlatformApiSlotCard(
                                    slot = slot,
                                    isConfigured = isConfigured,
                                    isConnected = isConnected,
                                    isExpanded = expandedSlot == slot,
                                    isTesting = isTestingSlot,
                                    onToggleExpand = {
                                        expandedSlot = if (expandedSlot == slot) null else slot
                                    },
                                    onSave = { rawInput ->
                                        viewModel.savePlatformApi(slot, rawInput)
                                    },
                                    onCheck = {
                                        viewModel.testPlatformApi(slot)
                                    },
                                    onRemove = {
                                        viewModel.clearPlatformApi(slot)
                                    }
                                )
                            }

                            // Friendly User API Setup Tutorial Card
                            ApiSetupTutorialCard()

                            // Optional backup import/export row (collapsed, no internal paths shown)
                            VaCard(lightweight = true) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { showBackupRow = !showBackupRow },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stringResource(R.string.api_backup_options), style = MaterialTheme.typography.titleMedium)
                                    Icon(
                                        if (showBackupRow) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = tokens.iconTint
                                    )
                                }
                                AnimatedVisibility(visible = showBackupRow) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                                    ) {
                                        VaOutlinedButton(
                                            onClick = { apiImportLauncher.launch(arrayOf("application/json")) },
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(stringResource(R.string.api_import_json), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        VaOutlinedButton(
                                            onClick = { apiExportLauncher.launch("vd_api_backup.json") },
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(stringResource(R.string.api_export_json), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSection.PRIVACY -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            VaCard {
                                var autoLockDraft by remember(settings.autoLockSeconds) {
                                    mutableIntStateOf(settings.autoLockSeconds)
                                }
                                SettingSwitch(stringResource(R.string.set_hide_recents), settings.hideThumbnailsInRecents) { v ->
                                    viewModel.updateSettings { it.copy(hideThumbnailsInRecents = v) }
                                }
                                Text(stringResource(R.string.set_autolock_timeout, autoLockDraft), style = MaterialTheme.typography.titleMedium)
                                Slider(
                                    value = autoLockDraft.toFloat(),
                                    valueRange = 15f..300f,
                                    onValueChange = { v -> autoLockDraft = v.toInt() },
                                    onValueChangeFinished = {
                                        viewModel.updateSettings { it.copy(autoLockSeconds = autoLockDraft) }
                                    }
                                )
                            }

                            VaCard(highlighted = true) {
                                Text(stringResource(R.string.perm_section_title), style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.perm_section_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val missingAll = LocaleHelper.allMissingRuntimePermissions(context)
                                if (missingAll.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    VaButton(
                                        onClick = { grantAllLauncher.launch(missingAll) },
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(stringResource(R.string.perm_grant_all_btn))
                                    }
                                }
                                Spacer(Modifier.height(12.dp))

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    PermissionStatusRow(
                                        name = stringResource(R.string.perm_notif_name),
                                        granted = hasNotifPerm,
                                        onRequest = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                        onOpenSettings = { context.openAppDetailsSettings() }
                                    )
                                }
                                PermissionStatusRow(
                                    name = stringResource(R.string.perm_video_name),
                                    granted = hasVideoPerm,
                                    onRequest = { videoPermLauncher.launch(LocaleHelper.videoReadPermissions()) },
                                    onOpenSettings = { context.openAppDetailsSettings() }
                                )
                                PermissionStatusRow(
                                    name = stringResource(R.string.perm_photos_name),
                                    granted = hasImagesPerm,
                                    onRequest = { imagesPermLauncher.launch(LocaleHelper.imagesReadPermissions()) },
                                    onOpenSettings = { context.openAppDetailsSettings() }
                                )
                                PermissionStatusRow(
                                    name = stringResource(R.string.perm_audio_name),
                                    granted = hasAudioPerm,
                                    onRequest = { audioPermLauncher.launch(LocaleHelper.audioReadPermissionName()) },
                                    onOpenSettings = { context.openAppDetailsSettings() }
                                )
                                PermissionStatusRow(
                                    name = stringResource(R.string.perm_camera_name),
                                    granted = hasCameraPerm,
                                    onRequest = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                    onOpenSettings = { context.openAppDetailsSettings() }
                                )
                            }
                        }

                        SettingsSection.STORAGE -> VaCard {
                            Text(stringResource(R.string.set_storage_desc))
                            Spacer(Modifier.height(10.dp))
                            VaButton(onClick = onOpenStorageAnalyzer) { Text(stringResource(R.string.set_open_storage)) }
                        }

                        SettingsSection.LANGUAGE -> VaCard {
                            Text(stringResource(R.string.set_language_title), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            AppLanguage.entries.forEach { lang ->
                                VaOutlinedButton(
                                    onClick = { viewModel.setLanguage(lang) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("lang_btn_${lang.tag}")
                                ) {
                                    Text("${lang.label}${if (settings.language == lang) " ✓" else ""}")
                                }
                            }
                        }

                        SettingsSection.BACKUP -> VaCard {
                            Text(stringResource(R.string.set_backup_desc))
                            Spacer(Modifier.height(10.dp))
                            VaButton(onClick = onOpenBackupRestore) { Text(stringResource(R.string.set_open_backup)) }
                        }

                        SettingsSection.ACCESSIBILITY -> VaCard {
                            SettingSwitch(stringResource(R.string.set_battery_saver), settings.batterySaverMode) { v ->
                                viewModel.updateSettings { it.copy(batterySaverMode = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_low_end), settings.lowEndDeviceMode) { v ->
                                viewModel.updateSettings { it.copy(lowEndDeviceMode = v) }
                            }
                            SettingSwitch(stringResource(R.string.set_high_contrast), settings.highContrastLabels) { v ->
                                viewModel.updateSettings { it.copy(highContrastLabels = v) }
                            }
                        }

                        SettingsSection.MAINTENANCE -> VaCard {
                            Text(stringResource(R.string.set_maint_desc))
                            Spacer(Modifier.height(10.dp))
                            VaButton(onClick = viewModel::clearAppCache) { Text(stringResource(R.string.set_clear_cache_now)) }
                        }

                        SettingsSection.ABOUT -> VaCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VaLogoEmblem(sizeDp = 52)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(DeveloperIdentity.APP_NAME, style = MaterialTheme.typography.titleLarge)
                                    Text(stringResource(R.string.about_version, DeveloperIdentity.VERSION_NAME, DeveloperIdentity.VERSION_CODE))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.about_package, DeveloperIdentity.PACKAGE_NAME))
                            Text(stringResource(R.string.about_developer, DeveloperIdentity.DEVELOPER_NAME))
                            Text(stringResource(R.string.about_email, DeveloperIdentity.DEVELOPER_EMAIL))
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.about_official_updates, DeveloperIdentity.DEVELOPER_EMAIL),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.primaryAccent
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                VaOutlinedButton(
                                    onClick = {
                                        val opened = runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DeveloperIdentity.TELEGRAM_URL)))
                                        }.isSuccess
                                        if (!opened) {
                                            Toast.makeText(
                                                context,
                                                LocaleHelper.getLocalizedString(context, settings.language, R.string.msg_no_telegram_app),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.btn_open_telegram), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                VaOutlinedButton(
                                    onClick = {
                                        val subject = LocaleHelper.getLocalizedString(
                                            context,
                                            settings.language,
                                            R.string.email_feedback_subject,
                                            DeveloperIdentity.APP_NAME
                                        )
                                        val mail = Intent(Intent.ACTION_SENDTO).apply {
                                            data = Uri.parse("mailto:${DeveloperIdentity.DEVELOPER_EMAIL}")
                                            putExtra(Intent.EXTRA_SUBJECT, subject)
                                        }
                                        val opened = runCatching { context.startActivity(mail) }.isSuccess
                                        if (!opened) {
                                            Toast.makeText(
                                                context,
                                                LocaleHelper.getLocalizedString(context, settings.language, R.string.msg_no_email_app),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.btn_send_email), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            VaButton(onClick = onOpenLegal, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)) {
                                Text(stringResource(R.string.menu_legal))
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showPasteCookiesDialog) {
        PasteCookiesDialog(
            onDismiss = { showPasteCookiesDialog = false },
            onSave = { rawCookies, defaultDomain ->
                showPasteCookiesDialog = false
                viewModel.importCookiesRaw(rawCookies, defaultDomain)
            }
        )
    }

    cookieCaptureTarget?.let { (url, domain) ->
        CookieCaptureWebViewDialog(
            initialUrl = url,
            targetDomain = domain,
            onDismiss = { cookieCaptureTarget = null },
            onCaptured = { formatted ->
                cookieCaptureTarget = null
                if (formatted.isNotBlank()) {
                    viewModel.importCookiesRaw(formatted, domain)
                }
            }
        )
    }
}

@Composable
private fun PermissionStatusRow(
    name: String,
    granted: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalVaTokens.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
            VaStatusChip(
                label = stringResource(if (granted) R.string.perm_status_granted else R.string.perm_status_not_granted),
                color = if (granted) tokens.success else tokens.warning
            )
        }
        if (!granted) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VaButton(onClick = onRequest, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.perm_request_btn))
                }
                VaOutlinedButton(onClick = onOpenSettings, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.perm_open_settings))
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ApiStatusPill(
    connected: Boolean,
    connectedLabel: String,
    notConnectedLabel: String
) {
    val tokens = LocalVaTokens.current
    val color = if (connected) tokens.success else tokens.danger
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Text(
            text = if (connected) connectedLabel else notConnectedLabel,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlatformApiSlotCard(
    slot: ApiPlatformSlot,
    isConfigured: Boolean,
    isConnected: Boolean,
    isExpanded: Boolean,
    isTesting: Boolean,
    onToggleExpand: () -> Unit,
    onSave: (String) -> Unit,
    onCheck: () -> Unit,
    onRemove: () -> Unit
) {
    val tokens = LocalVaTokens.current
    var draftInput by remember(slot) { mutableStateOf("") }
    val slotIcon = when (slot) {
        ApiPlatformSlot.ALL_IN_ONE -> Icons.Rounded.Public
        ApiPlatformSlot.TIKTOK -> Icons.Rounded.MusicNote
        ApiPlatformSlot.YOUTUBE -> Icons.Rounded.PlayCircle
        ApiPlatformSlot.INSTAGRAM -> Icons.Rounded.CameraAlt
        ApiPlatformSlot.FACEBOOK -> Icons.Rounded.ThumbUp
        ApiPlatformSlot.SNAPCHAT -> Icons.Rounded.ChatBubbleOutline
    }

    VaCard(
        lightweight = true,
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Icon(slotIcon, contentDescription = null, tint = tokens.iconTint, modifier = Modifier.size(22.dp))
                Text(
                    text = stringResource(slot.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isTesting) {
                    PulsingRippleLoader(size = 24.dp)
                } else {
                    ApiStatusPill(
                        connected = isConnected,
                        connectedLabel = stringResource(R.string.api_indicator_connected),
                        notConnectedLabel = stringResource(R.string.api_indicator_not_connected)
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                OutlinedTextField(
                    value = draftInput,
                    onValueChange = { draftInput = it },
                    label = { Text(stringResource(R.string.api_input_label)) },
                    placeholder = {
                        Text(
                            stringResource(
                                if (isConfigured) R.string.api_saved_securely_hint else R.string.api_input_placeholder
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("api_slot_input_${slot.name.lowercase()}")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaButton(
                        enabled = draftInput.isNotBlank(),
                        onClick = {
                            onSave(draftInput)
                            draftInput = ""
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.set_api_save), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    VaOutlinedButton(
                        enabled = isConfigured && !isTesting,
                        onClick = onCheck,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) {
                        if (isTesting) {
                            PulsingRippleLoader(size = 20.dp)
                        } else {
                            Text(stringResource(R.string.api_check_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (isConfigured) {
                        VaIconButton(
                            onClick = onRemove,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.api_remove_btn),
                                tint = tokens.danger
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiSetupTutorialCard() {
    val tokens = LocalVaTokens.current
    VaCard(lightweight = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = tokens.primaryAccent)
            Text(stringResource(R.string.api_tutorial_title), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.api_tutorial_step_1), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.api_tutorial_step_2), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.api_tutorial_step_3), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.api_tutorial_step_4), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = tokens.success, modifier = Modifier.size(16.dp))
            Text(
                stringResource(R.string.api_tutorial_privacy_note),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.success
            )
        }
    }
}

