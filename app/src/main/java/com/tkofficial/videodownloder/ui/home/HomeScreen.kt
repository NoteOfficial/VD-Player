package com.tkofficial.videodownloder.ui.home

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.tkofficial.videodownloder.core.FastMediaThumb
import com.tkofficial.videodownloder.core.LocaleHelper
import com.tkofficial.videodownloder.core.openAppDetailsSettings
import com.tkofficial.videodownloder.database.DownloadEntity
import com.tkofficial.videodownloder.models.AnalyzedMedia
import com.tkofficial.videodownloder.models.DownloaderEngineMode
import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.models.MediaFormatOption
import com.tkofficial.videodownloder.models.UiState
import com.tkofficial.videodownloder.ui.components.OrbitalAuroraLoader
import com.tkofficial.videodownloder.ui.components.VaButton
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.WaveLineAnalysisLoader
import com.tkofficial.videodownloder.ui.components.WaveLineProgressBar
import com.tkofficial.videodownloder.ui.components.VaIconButton
import com.tkofficial.videodownloder.ui.components.VaLogoEmblem
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaPrimaryButton
import com.tkofficial.videodownloder.ui.components.VaSectionTitle
import com.tkofficial.videodownloder.ui.components.VaStatusChip
import com.tkofficial.videodownloder.ui.components.VaTextButton
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens
import com.tkofficial.videodownloder.utilities.FormatUtils
import java.io.File
import java.util.Calendar

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenMediaStudio: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenHistory: () -> Unit,
    onPlayVideo: (uri: String, title: String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVaTokens.current

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val displayedDownloads by viewModel.displayedDownloads.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var showSearchBar by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DownloadEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DownloadEntity?>(null) }
    var detailsTarget by remember { mutableStateOf<DownloadEntity?>(null) }
    var scheduleTarget by remember { mutableStateOf<Pair<AnalyzedMedia, MediaFormatOption>?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var missingPermissions by remember { mutableStateOf(LocaleHelper.allMissingRuntimePermissions(context).toList()) }
    var permPromptAttempted by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                missingPermissions = LocaleHelper.allMissingRuntimePermissions(context).toList()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val stillMissing = LocaleHelper.allMissingRuntimePermissions(context).toList()
        missingPermissions = stillMissing
        if (stillMissing.isNotEmpty()) permPromptAttempted = true
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // A. Top Header
        item(key = "home_header", contentType = "header") {
            HomeHeaderRow(
                viewModel = viewModel,
                onToggleSearch = { showSearchBar = !showSearchBar },
                onOpenNotifications = onOpenNotifications,
                onOpenProfile = onOpenProfile,
                onOpenSettings = onOpenSettings
            )
        }

        // Unified runtime permissions prompt (Notifications, Videos, Photos, Music)
        if (missingPermissions.isNotEmpty()) {
            item(key = "home_permissions", contentType = "permissions") {
                VaCard(highlighted = true) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.perm_all_title), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (permPromptAttempted) stringResource(R.string.perm_denied_hint) else stringResource(R.string.perm_all_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VaButton(onClick = {
                                val toAsk = LocaleHelper.allMissingRuntimePermissions(context)
                                if (toAsk.isNotEmpty()) {
                                    multiPermLauncher.launch(toAsk)
                                } else {
                                    missingPermissions = emptyList()
                                }
                            }) {
                                Text(stringResource(R.string.perm_grant_all_btn))
                            }
                            if (permPromptAttempted) {
                                VaOutlinedButton(onClick = { context.openAppDetailsSettings() }) {
                                    Text(stringResource(R.string.perm_open_settings))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search Bar
        item(key = "home_search_bar_holder", contentType = "search_bar") {
            AnimatedVisibility(visible = showSearchBar) {
                HomeSearchBar(viewModel = viewModel)
            }
        }

        // B. Smart Downloader Card
        item(key = "home_smart_downloader", contentType = "downloader") {
            HomeSmartDownloaderSection(
                viewModel = viewModel,
                onScheduleOption = { media, opt -> scheduleTarget = media to opt }
            )
        }

        // F. Quick Access
        item(key = "home_quick_access", contentType = "quick_access_row") {
            HomeQuickAccessSection(
                viewModel = viewModel,
                onOpenFileManager = onOpenFileManager,
                onOpenMediaStudio = onOpenMediaStudio,
                onOpenVault = onOpenVault,
                onOpenStorageAnalyzer = onOpenStorageAnalyzer,
                onOpenBrowser = onOpenBrowser,
                onOpenHistory = onOpenHistory,
                onOpenNotifications = onOpenNotifications
            )
        }

        // G. Real Statistics Card
        item(key = "home_stats_card", contentType = "stats") {
            HomeStatsCard(viewModel = viewModel)
        }

        // Live animated download loading card with media preview right BELOW Recent Activity & Stats
        item(key = "home_live_download_banner", contentType = "live_dl_banner") {
            val isEnqueuing by viewModel.isEnqueuing.collectAsStateWithLifecycle()
            LiveDownloadWaveBanner(viewModel = viewModel, isEnqueuing = isEnqueuing)
        }

        // D. Advanced Download Manager Tabs
        item(key = "home_dm_tabs", contentType = "tabs") {
            HomeDownloadsTabRow(viewModel = viewModel)
        }

        if (displayedDownloads.isEmpty()) {
            item(key = "home_empty_downloads", contentType = "empty") {
                VaCard {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyText = when (selectedTab) {
                            DownloadManagerTab.ACTIVE -> stringResource(R.string.empty_active_downloads)
                            DownloadManagerTab.QUEUE -> stringResource(R.string.empty_queue_downloads)
                            DownloadManagerTab.COMPLETED -> stringResource(R.string.empty_completed_downloads)
                            DownloadManagerTab.FAILED -> stringResource(R.string.empty_failed_downloads)
                        }
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(displayedDownloads, key = { it.id }, contentType = { it.status }) { item ->
                DownloadItemCard(
                    item = item,
                    onPause = { viewModel.pauseDownload(item.id) },
                    onResume = { viewModel.resumeDownload(item.id) },
                    onCancel = { viewModel.cancelDownload(item.id) },
                    onRetry = { viewModel.retryDownload(item.id) },
                    onRename = { renameTarget = item },
                    onDelete = { deleteTarget = item },
                    onShare = { viewModel.shareDownload(item) },
                    onOpen = {
                        if (item.mediaType == MediaCategory.VIDEO.name && File(item.localPath).exists()) {
                            onPlayVideo(android.net.Uri.fromFile(File(item.localPath)).toString(), item.title)
                        } else {
                            viewModel.openExternal(item)
                        }
                    },
                    onDetails = { detailsTarget = item },
                    onMoveUp = { viewModel.movePriority(item.id, 1) },
                    onMoveDown = { viewModel.movePriority(item.id, -1) }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    // Rename Dialog
    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.action_rename)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                VaButton(onClick = {
                    viewModel.renameDownload(target.id, newName)
                    renameTarget = null
                }) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = {
                VaTextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.home_delete_file_prompt, target.fileName)) },
            confirmButton = {
                VaButton(onClick = {
                    viewModel.deleteDownload(target.id, deleteFile = true)
                    deleteTarget = null
                }) { Text(stringResource(R.string.btn_confirm)) }
            },
            dismissButton = {
                VaTextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    // Details Dialog
    detailsTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            title = { Text(target.fileName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.home_details_source, target.platform), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.home_details_mime, target.mimeType), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.home_details_size, FormatUtils.formatBytes(target.totalBytes.coerceAtLeast(target.downloadedBytes))),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(
                            R.string.home_details_range,
                            stringResource(if (target.supportsRange) R.string.range_yes else R.string.range_no)
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(R.string.home_details_url, target.url),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    target.sha256Hash?.let {
                        Text(stringResource(R.string.home_details_sha256, it), style = MaterialTheme.typography.labelSmall)
                    }
                    target.errorMessage?.let {
                        Text(stringResource(R.string.home_details_error, it), color = tokens.danger, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                VaButton(onClick = { detailsTarget = null }) { Text(stringResource(R.string.btn_close)) }
            }
        )
    }

    // Schedule Dialog
    scheduleTarget?.let { (media, option) ->
        AlertDialog(
            onDismissRequest = { scheduleTarget = null },
            title = { Text(stringResource(R.string.btn_schedule_download)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.home_schedule_choose_delay, media.title))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5L, 15L, 60L).forEach { mins ->
                            VaOutlinedButton(onClick = {
                                viewModel.enqueueAnalyzedOption(media, option, scheduleMinutes = mins)
                                scheduleTarget = null
                            }) {
                                Text(stringResource(R.string.mins_short, mins.toInt()))
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                VaTextButton(onClick = { scheduleTarget = null }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@Composable
private fun HomeHeaderRow(
    viewModel: HomeViewModel,
    onToggleSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalVaTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val unreadNotifs by viewModel.unreadNotifications.collectAsStateWithLifecycle()
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (currentHour) {
        in 5..11 -> stringResource(R.string.greeting_morning)
        in 12..16 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            VaLogoEmblem(sizeDp = 42)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "$greeting, ${settings.userDisplayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeaderHighlightIconBtn(
                onClick = onToggleSearch,
                testTag = "home_search_btn"
            ) {
                Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search), tint = tokens.iconTint, modifier = Modifier.size(20.dp))
            }
            HeaderHighlightIconBtn(
                onClick = onOpenNotifications,
                testTag = "home_notifications_btn"
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotifs > 0) {
                            Badge { Text(unreadNotifs.coerceAtMost(99).toString()) }
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.cd_notifications), tint = tokens.iconTint, modifier = Modifier.size(20.dp))
                }
            }
            HeaderHighlightIconBtn(
                onClick = onOpenProfile,
                testTag = "home_profile_btn"
            ) {
                Icon(Icons.Rounded.Person, contentDescription = stringResource(R.string.cd_profile), tint = tokens.iconTint, modifier = Modifier.size(20.dp))
            }
            HeaderHighlightIconBtn(
                onClick = onOpenSettings,
                testTag = "home_settings_btn"
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings), tint = tokens.iconTint, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun HeaderHighlightIconBtn(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalVaTokens.current
    val shape = RoundedCornerShape(12.dp)
    VaIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(shape)
                .background(tokens.elevatedSurface.copy(alpha = 0.85f), shape)
                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.42f), shape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun HomeSearchBar(viewModel: HomeViewModel) {
    val tokens = LocalVaTokens.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    OutlinedTextField(
        value = searchQuery,
        onValueChange = viewModel::setSearchQuery,
        modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
        placeholder = { Text(stringResource(R.string.home_search_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                VaIconButton(onClick = { viewModel.setSearchQuery("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.btn_clear))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(tokens.smallRadius)
    )
}

@Composable
private fun HomeSmartDownloaderSection(
    viewModel: HomeViewModel,
    onScheduleOption: (AnalyzedMedia, MediaFormatOption) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVaTokens.current
    val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
    val batchMode by viewModel.batchMode.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val analysisProgress by viewModel.analysisProgress.collectAsStateWithLifecycle()
    val analysisStatusText by viewModel.analysisStatusText.collectAsStateWithLifecycle()
    val isBatchProcessing by viewModel.isBatchProcessing.collectAsStateWithLifecycle()
    val isEnqueuing by viewModel.isEnqueuing.collectAsStateWithLifecycle()

    VaCard(highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.smart_downloader_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.smart_downloader_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Highlighted Single / Batch URL Segmented Control (Engine switcher now lives exclusively in API Management)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.smallRadius))
                .background(tokens.background.copy(alpha = 0.6f))
                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(tokens.smallRadius))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeModeTogglePill(
                label = stringResource(R.string.mode_single_link),
                selected = !batchMode,
                onClick = { viewModel.setBatchMode(false) },
                modifier = Modifier.weight(1f).testTag("single_mode_chip")
            )
            HomeModeTogglePill(
                label = stringResource(R.string.mode_batch_links),
                selected = batchMode,
                onClick = { viewModel.setBatchMode(true) },
                modifier = Modifier.weight(1f).testTag("batch_mode_chip")
            )
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = urlInput,
            onValueChange = viewModel::onUrlChange,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (batchMode) it.height(112.dp) else it }
                .testTag("url_input_field"),
            placeholder = {
                Text(
                    if (batchMode) stringResource(R.string.batch_url_hint)
                    else stringResource(R.string.url_hint)
                )
            },
            singleLine = !batchMode,
            maxLines = if (batchMode) 5 else 1,
            shape = RoundedCornerShape(tokens.smallRadius),
            trailingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    VaIconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) viewModel.onUrlChange(clip)
                        },
                        modifier = Modifier.testTag("paste_url_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.primaryAccent.copy(alpha = 0.16f))
                                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.btn_paste),
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (urlInput.isNotEmpty()) {
                        VaIconButton(
                            onClick = { viewModel.clearAnalysis() },
                            modifier = Modifier.testTag("clear_url_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.danger.copy(alpha = 0.14f))
                                    .border(1.dp, tokens.danger.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.btn_clear),
                                    tint = tokens.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        VaPrimaryButton(
            text = if (batchMode) stringResource(R.string.btn_process_batch) else stringResource(R.string.btn_process_link),
            icon = Icons.Rounded.Download,
            enabled = urlInput.isNotBlank() && analysisState !is UiState.Loading && !isBatchProcessing,
            onClick = {
                if (batchMode) viewModel.processBatchUrls() else viewModel.analyzeSingleLink()
            },
            testTag = "process_link_btn",
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(visible = analysisState !is UiState.Idle) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                AnimatedContent(
                    targetState = analysisState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "analysis_state_transition"
                ) { st ->
                    when (st) {
                        UiState.Loading -> {
                            WaveLineAnalysisLoader(
                                progress = analysisProgress,
                                statusText = analysisStatusText ?: stringResource(R.string.analyzing_link),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                        }
                        is UiState.Error -> {
                            VaCard(
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = tokens.danger)
                                    Spacer(Modifier.width(8.dp))
                                    Text(st.message, color = tokens.danger, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        is UiState.Success -> {
                            AnalyzedMediaPreview(
                                media = st.data,
                                isStarting = isEnqueuing,
                                onDownloadOption = { opt -> viewModel.enqueueAnalyzedOption(st.data, opt, 0L) },
                                onDownloadMultiple = { opts -> viewModel.enqueueMultipleOptions(st.data, opts) },
                                onScheduleOption = { opt -> onScheduleOption(st.data, opt) }
                            )
                        }
                        UiState.Idle -> {}
                    }
                }
            }
        }

    }
}

@Composable
private fun HomeModeTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVaTokens.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !tokens.reduceMotion) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "home_mode_scale"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(if (tokens.reduceMotion) 0 else 160),
        label = "home_mode_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) tokens.tertiaryAccent.copy(alpha = 0.7f) else Color.Transparent,
        animationSpec = tween(if (tokens.reduceMotion) 0 else 160),
        label = "home_mode_border"
    )
    val shape = RoundedCornerShape((tokens.smallRadius - 2.dp).coerceAtLeast(8.dp))

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                if (!tokens.reduceMotion) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .let { m ->
                if (selected) m.shadow(6.dp, shape, spotColor = tokens.primaryAccent) else m
            }
            .clip(shape)
            .background(
                brush = if (selected) tokens.heroGradient else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                shape = shape
            )
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LiveDownloadWaveBanner(
    viewModel: HomeViewModel,
    isEnqueuing: Boolean
) {
    val tokens = LocalVaTokens.current
    val context = LocalContext.current
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val lastPreview by viewModel.lastEnqueuedPreview.collectAsStateWithLifecycle()
    val downloadingItems = remember(activeDownloads) {
        activeDownloads.filter { it.status == "DOWNLOADING" || it.status == "QUEUED" }
    }
    AnimatedVisibility(visible = isEnqueuing || downloadingItems.isNotEmpty()) {
        val primaryItem = downloadingItems.firstOrNull()
        val totalKnown = downloadingItems.filter { it.totalBytes > 0L }
        val aggregateProgress = if (totalKnown.isNotEmpty()) {
            val dlSum = totalKnown.sumOf { it.downloadedBytes.coerceAtLeast(0L) }.toFloat()
            val totSum = totalKnown.sumOf { it.totalBytes }.toFloat().coerceAtLeast(1f)
            (dlSum / totSum).coerceIn(0.04f, 1f)
        } else if (isEnqueuing && downloadingItems.isEmpty()) {
            0.12f
        } else {
            0.25f
        }
        val percentInt = (aggregateProgress * 100f).toInt().coerceIn(0, 100)
        val totalSpeed = downloadingItems.sumOf { it.speedBytesPerSec.coerceAtLeast(0L) }
        val previewThumbUrl = primaryItem?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: lastPreview?.second
        val previewMediaType = primaryItem?.mediaType ?: lastPreview?.third ?: "VIDEO"
        val displayTitle = when {
            isEnqueuing && downloadingItems.isEmpty() ->
                lastPreview?.first?.ifBlank { stringResource(R.string.download_starting_anim) }
                    ?: stringResource(R.string.download_starting_anim)
            downloadingItems.size == 1 && primaryItem != null ->
                FormatUtils.cleanDisplayTitle(primaryItem.title, primaryItem.fileName).take(40)
            else -> stringResource(
                R.string.download_active_banner,
                downloadingItems.size,
                FormatUtils.formatSpeed(totalSpeed)
            )
        }
        val metaLine = when {
            isEnqueuing && downloadingItems.isEmpty() -> stringResource(R.string.download_starting_anim)
            downloadingItems.size == 1 && primaryItem != null -> {
                val sizeStr = if (primaryItem.totalBytes > 0L) {
                    "${FormatUtils.formatBytes(primaryItem.downloadedBytes)} / ${FormatUtils.formatBytes(primaryItem.totalBytes)}"
                } else {
                    FormatUtils.formatBytes(primaryItem.downloadedBytes)
                }
                val speedStr = if (primaryItem.speedBytesPerSec > 0L) " • ${FormatUtils.formatSpeed(primaryItem.speedBytesPerSec)}" else ""
                val etaStr = if (primaryItem.etaSeconds > 0L) " • ${FormatUtils.formatEta(primaryItem.etaSeconds)}" else ""
                "$sizeStr$speedStr$etaStr"
            }
            else -> "${FormatUtils.formatSpeed(totalSpeed)} • $percentInt%"
        }

        VaCard(
            highlighted = true,
            lightweight = true,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("live_download_wave_banner")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.elevatedSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (previewMediaType) {
                            "AUDIO" -> Icons.Rounded.AudioFile
                            "IMAGE" -> Icons.Rounded.Image
                            else -> Icons.Rounded.VideoFile
                        },
                        contentDescription = null,
                        tint = tokens.iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                    if (!previewThumbUrl.isNullOrBlank()) {
                        val req = remember(previewThumbUrl) {
                            ImageRequest.Builder(context)
                                .data(previewThumbUrl)
                                .allowRgb565(true)
                                .size(220)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = req,
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.36f)),
                        contentAlignment = Alignment.Center
                    ) {
                        OrbitalAuroraLoader(size = 38.dp)
                        Text(
                            text = "$percentInt%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.primaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    WaveLineProgressBar(
                        progress = aggregateProgress,
                        animated = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private data class HomeQuickAccessItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val filterCat: MediaCategory? = null,
    val onClick: () -> Unit
)

@Composable
private fun HomeQuickAccessSection(
    viewModel: HomeViewModel,
    onOpenFileManager: () -> Unit,
    onOpenMediaStudio: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val tokens = LocalVaTokens.current
    val filterCategory by viewModel.filterCategory.collectAsStateWithLifecycle()

    val videoLabel = stringResource(R.string.qa_video_dl)
    val audioLabel = stringResource(R.string.qa_audio_dl)
    val imageLabel = stringResource(R.string.qa_image_dl)
    val fmLabel = stringResource(R.string.qa_file_manager)
    val studioLabel = stringResource(R.string.qa_media_studio)
    val vaultLabel = stringResource(R.string.qa_private_vault)
    val storageLabel = stringResource(R.string.qa_storage_analyzer)
    val browserLabel = stringResource(R.string.qa_browser)
    val historyLabel = stringResource(R.string.qa_history)
    val notifsLabel = stringResource(R.string.qa_notifications)

    val quickItems = remember(
        videoLabel, audioLabel, imageLabel, fmLabel, studioLabel,
        vaultLabel, storageLabel, browserLabel, historyLabel, notifsLabel
    ) {
        listOf(
            HomeQuickAccessItem("video", videoLabel, Icons.Rounded.VideoFile, MediaCategory.VIDEO) {
                viewModel.setFilterCategory(if (viewModel.filterCategory.value == MediaCategory.VIDEO) null else MediaCategory.VIDEO)
            },
            HomeQuickAccessItem("audio", audioLabel, Icons.Rounded.AudioFile, MediaCategory.AUDIO) {
                viewModel.setFilterCategory(if (viewModel.filterCategory.value == MediaCategory.AUDIO) null else MediaCategory.AUDIO)
            },
            HomeQuickAccessItem("image", imageLabel, Icons.Rounded.Image, MediaCategory.IMAGE) {
                viewModel.setFilterCategory(if (viewModel.filterCategory.value == MediaCategory.IMAGE) null else MediaCategory.IMAGE)
            },
            HomeQuickAccessItem("fm", fmLabel, Icons.Rounded.Folder, onClick = onOpenFileManager),
            HomeQuickAccessItem("studio", studioLabel, Icons.Rounded.AutoFixHigh, onClick = onOpenMediaStudio),
            HomeQuickAccessItem("vault", vaultLabel, Icons.Rounded.Lock, onClick = onOpenVault),
            HomeQuickAccessItem("storage", storageLabel, Icons.Rounded.Storage, onClick = onOpenStorageAnalyzer),
            HomeQuickAccessItem("browser", browserLabel, Icons.Rounded.Language, onClick = onOpenBrowser),
            HomeQuickAccessItem("history", historyLabel, Icons.Rounded.History, onClick = onOpenHistory),
            HomeQuickAccessItem("notifs", notifsLabel, Icons.Rounded.Notifications, onClick = onOpenNotifications)
        )
    }

    Column {
        VaSectionTitle(title = stringResource(R.string.section_quick_access))
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(quickItems, key = { it.key }, contentType = { "quick_access" }) { item ->
                val isSelectedFilter = item.filterCat != null && filterCategory == item.filterCat
                val accent = when (item.key) {
                    "video" -> tokens.primaryAccent
                    "audio" -> tokens.tertiaryAccent
                    "image" -> tokens.secondaryAccent
                    "vault" -> tokens.warning
                    "studio" -> tokens.success
                    else -> tokens.iconTint
                }
                VaCard(
                    onClick = item.onClick,
                    highlighted = isSelectedFilter,
                    lightweight = !isSelectedFilter,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier.width(92.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = if (isSelectedFilter) 0.28f else 0.14f))
                                .border(
                                    1.dp,
                                    accent.copy(alpha = if (isSelectedFilter) 0.9f else 0.35f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                item.icon,
                                contentDescription = item.label,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelectedFilter) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (isSelectedFilter) accent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeStatsCard(viewModel: HomeViewModel) {
    val tokens = LocalVaTokens.current
    val activeCount by viewModel.activeCount.collectAsStateWithLifecycle()
    val queueCount by viewModel.queueCount.collectAsStateWithLifecycle()
    val completedCount by viewModel.completedCount.collectAsStateWithLifecycle()
    val totalCompletedBytes by viewModel.totalCompletedBytes.collectAsStateWithLifecycle()

    VaCard(lightweight = true) {
        VaSectionTitle(title = stringResource(R.string.section_recent_activity))
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatMiniBlock(stringResource(R.string.stat_active), activeCount.toString(), tokens.primaryAccent, Modifier.weight(1f))
            StatMiniBlock(stringResource(R.string.stat_queued), queueCount.toString(), tokens.warning, Modifier.weight(1f))
            StatMiniBlock(stringResource(R.string.stat_completed), completedCount.toString(), tokens.success, Modifier.weight(1f))
            StatMiniBlock(stringResource(R.string.stat_total_data), FormatUtils.formatBytes(totalCompletedBytes), tokens.tertiaryAccent, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HomeDownloadsTabRow(viewModel: HomeViewModel) {
    val tokens = LocalVaTokens.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeCount by viewModel.activeCount.collectAsStateWithLifecycle()
    val queueCount by viewModel.queueCount.collectAsStateWithLifecycle()
    val completedCount by viewModel.completedCount.collectAsStateWithLifecycle()
    val failedCount by viewModel.failedCount.collectAsStateWithLifecycle()

    val tabs = listOf(
        DownloadManagerTab.ACTIVE to "${stringResource(R.string.tab_active)} ($activeCount)",
        DownloadManagerTab.QUEUE to "${stringResource(R.string.tab_queue)} ($queueCount)",
        DownloadManagerTab.COMPLETED to "${stringResource(R.string.tab_completed)} ($completedCount)",
        DownloadManagerTab.FAILED to "${stringResource(R.string.tab_failed)} ($failedCount)"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.smallRadius))
            .background(tokens.cardSurface)
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(tokens.smallRadius))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (tab, title) ->
            val isSelected = selectedTab == tab
            val tabColor = when (tab) {
                DownloadManagerTab.ACTIVE -> tokens.primaryAccent
                DownloadManagerTab.QUEUE -> tokens.warning
                DownloadManagerTab.COMPLETED -> tokens.success
                DownloadManagerTab.FAILED -> tokens.danger
            }
            val bg by animateColorAsState(
                targetValue = if (isSelected) tabColor.copy(alpha = 0.22f) else Color.Transparent,
                animationSpec = tween(if (tokens.reduceMotion) 0 else 160),
                label = "dm_tab_bg"
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) tabColor.copy(alpha = 0.85f) else Color.Transparent,
                animationSpec = tween(if (tokens.reduceMotion) 0 else 160),
                label = "dm_tab_border"
            )
            val shape = RoundedCornerShape((tokens.smallRadius - 3.dp).coerceAtLeast(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(shape)
                    .background(bg, shape)
                    .border(1.dp, border, shape)
                    .clickable { viewModel.selectTab(tab) }
                    .testTag("dm_tab_${tab.name.lowercase()}")
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) tabColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatMiniBlock(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.12f), shape)
            .border(1.dp, color.copy(alpha = 0.36f), shape)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DownloadItemCard(
    item: DownloadEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onOpen: () -> Unit,
    onDetails: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val tokens = LocalVaTokens.current
    val progress = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else if (item.status == "COMPLETED") 1f else 0f

    val percentInt = (progress * 100).toInt()

    VaCard(lightweight = true, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.elevatedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (item.mediaType) {
                        "VIDEO" -> Icons.Rounded.VideoFile
                        "AUDIO" -> Icons.Rounded.AudioFile
                        "IMAGE" -> Icons.Rounded.Image
                        else -> Icons.Rounded.Download
                    },
                    contentDescription = null,
                    tint = tokens.iconTint
                )
                val itemContext = LocalContext.current
                if (item.status == "COMPLETED" && item.mediaType in setOf("IMAGE", "VIDEO")) {
                    val thumbModel = remember(item.localPath, item.id, item.mediaType) {
                        ImageRequest.Builder(itemContext)
                            .data(
                                FastMediaThumb(
                                    uriString = android.net.Uri.fromFile(File(item.localPath)).toString(),
                                    filePath = item.localPath,
                                    isVideo = item.mediaType == "VIDEO"
                                )
                            )
                            .allowRgb565(true)
                            .size(200)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = thumbModel,
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (!item.thumbnailUrl.isNullOrBlank()) {
                    val remoteThumb = remember(item.thumbnailUrl) {
                        ImageRequest.Builder(itemContext)
                            .data(item.thumbnailUrl)
                            .allowRgb565(true)
                            .size(200)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = remoteThumb,
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (item.status == "DOWNLOADING") {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center
                    ) {
                        OrbitalAuroraLoader(size = 38.dp)
                        Text(
                            text = "$percentInt%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${item.mediaType} • ${FormatUtils.formatBytes(item.downloadedBytes)} / ${if (item.totalBytes > 0) FormatUtils.formatBytes(item.totalBytes) else "?"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val badgeColor = when (item.status) {
                "COMPLETED" -> tokens.success
                "FAILED", "CANCELLED" -> tokens.danger
                "PAUSED" -> tokens.warning
                else -> tokens.primaryAccent
            }
            val statusLabel = when (item.status) {
                "DOWNLOADING" -> "$percentInt%"
                "QUEUED" -> stringResource(R.string.tab_queue)
                "PAUSED" -> stringResource(R.string.status_paused)
                "COMPLETED" -> stringResource(R.string.tab_completed)
                "FAILED" -> stringResource(R.string.tab_failed)
                else -> item.status
            }
            VaStatusChip(label = statusLabel, color = badgeColor)
        }

        if (item.status in setOf("DOWNLOADING", "PAUSED", "QUEUED")) {
            Spacer(Modifier.height(10.dp))
            if (item.status == "DOWNLOADING" || item.status == "QUEUED") {
                WaveLineProgressBar(
                    progress = if (item.status == "QUEUED" && progress <= 0f) 0.08f else progress,
                    animated = item.status == "DOWNLOADING",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = tokens.warning,
                    trackColor = tokens.elevatedSurface
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (item.status == "DOWNLOADING") FormatUtils.formatSpeed(item.speedBytesPerSec) else item.platform,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (item.status == "DOWNLOADING") {
                        stringResource(R.string.eta_prefix, FormatUtils.formatEta(item.etaSeconds))
                    } else {
                        stringResource(R.string.priority_label, item.priority)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item.errorMessage?.let { err ->
            Spacer(Modifier.height(6.dp))
            Text(err, style = MaterialTheme.typography.bodyMedium, color = tokens.danger, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.status == "DOWNLOADING") {
                ActionIconBtn(Icons.Rounded.Pause, stringResource(R.string.action_pause), onPause)
            }
            if (item.status == "PAUSED") {
                ActionIconBtn(Icons.Rounded.PlayArrow, stringResource(R.string.action_resume), onResume)
            }
            if (item.status in setOf("DOWNLOADING", "PAUSED", "QUEUED")) {
                ActionIconBtn(Icons.Rounded.Cancel, stringResource(R.string.action_cancel), onCancel)
            }
            if (item.status == "QUEUED") {
                ActionIconBtn(Icons.Rounded.ArrowUpward, stringResource(R.string.action_move_up), onMoveUp)
                ActionIconBtn(Icons.Rounded.ArrowDownward, stringResource(R.string.action_move_down), onMoveDown)
            }
            if (item.status in setOf("FAILED", "CANCELLED")) {
                ActionIconBtn(Icons.Rounded.Refresh, stringResource(R.string.action_retry), onRetry)
            }
            if (item.status == "COMPLETED") {
                ActionIconBtn(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.action_open), onOpen)
                ActionIconBtn(Icons.Rounded.Share, stringResource(R.string.action_share), onShare)
            }
            ActionIconBtn(Icons.Rounded.DriveFileRenameOutline, stringResource(R.string.action_rename), onRename)
            ActionIconBtn(Icons.Rounded.Info, stringResource(R.string.action_details), onDetails)
            ActionIconBtn(Icons.Rounded.Delete, stringResource(R.string.action_delete), onDelete, tint = tokens.danger)
        }
    }
}

@Composable
private fun ActionIconBtn(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = LocalVaTokens.current.iconTint
) {
    val shape = RoundedCornerShape(10.dp)
    VaIconButton(
        onClick = onClick,
        animatePress = false,
        modifier = Modifier.size(48.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(shape)
                .background(tint.copy(alpha = 0.13f), shape)
                .border(1.dp, tint.copy(alpha = 0.35f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}
