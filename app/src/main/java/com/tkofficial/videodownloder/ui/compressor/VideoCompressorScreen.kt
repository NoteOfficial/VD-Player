package com.tkofficial.videodownloder.ui.compressor

import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.tkofficial.videodownloder.media.CompressionPreset
import com.tkofficial.videodownloder.media.CompressionState
import com.tkofficial.videodownloder.media.VideoCodecChoice
import com.tkofficial.videodownloder.media.VideoCompressionRequest
import com.tkofficial.videodownloder.media.VideoCompressionResult
import com.tkofficial.videodownloder.media.VideoCompressorEngine
import com.tkofficial.videodownloder.media.VideoMetadataSnapshot
import com.tkofficial.videodownloder.ui.components.VaButton
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaSectionTitle
import com.tkofficial.videodownloder.ui.components.VaStatusChip
import com.tkofficial.videodownloder.ui.components.VaTextButton
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideoCompressorScreen(
    engine: VideoCompressorEngine,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVaTokens.current
    val scope = rememberCoroutineScope()
    val state by engine.state.collectAsStateWithLifecycle()

    val hevcSupported = remember { engine.isHevcSupported() }

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var meta by remember { mutableStateOf<VideoMetadataSnapshot?>(null) }
    var selectedPreset by remember { mutableStateOf(CompressionPreset.ULTRA_SAVE) }
    var selectedCodec by remember { mutableStateOf(if (hevcSupported) VideoCodecChoice.HEVC else VideoCodecChoice.H264) }
    var targetShortSide by remember { mutableIntStateOf(CompressionPreset.ULTRA_SAVE.defaultShortSide) }
    var customQuality by remember { mutableFloatStateOf(CompressionPreset.ULTRA_SAVE.qualityFactor) }
    var selectedTargetMb by remember { mutableFloatStateOf(25f) }
    var muteAudio by remember { mutableStateOf(false) }

    var showFullPath by remember { mutableStateOf(false) }
    var showCompareDialog by remember { mutableStateOf(false) }
    var savingToGallery by remember { mutableStateOf(false) }
    var gallerySavedMessage by remember { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            showFullPath = false
            gallerySavedMessage = null
            engine.resetState()
        }
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        meta = engine.inspectVideo(uri)
    }

    val currentMeta = meta
    val effectiveMaxMb = if (selectedPreset == CompressionPreset.SOCIAL_25MB) selectedTargetMb else null
    val estimatedOut = remember(currentMeta, selectedPreset, selectedCodec, targetShortSide, customQuality, effectiveMaxMb, muteAudio) {
        if (currentMeta == null || currentMeta.durationMs <= 0L) {
            null
        } else {
            val (outW, outH) = VideoCompressorEngine.computeScaledDimensions(
                currentMeta.width,
                currentMeta.height,
                targetShortSide
            )
            val baseBps = VideoCompressorEngine.calculateTargetVideoBitrateBps(
                preset = selectedPreset,
                width = outW.coerceAtLeast(320),
                height = outH.coerceAtLeast(320),
                durationMs = currentMeta.durationMs,
                sourceBitrateBps = currentMeta.bitrateBps,
                customQualityFactor = customQuality,
                targetMaxMb = effectiveMaxMb,
                muteAudio = muteAudio || !currentMeta.hasAudio
            )
            val effectiveVideoBps = if (selectedCodec == VideoCodecChoice.HEVC && hevcSupported) {
                (baseBps * 0.72f).roundToInt().coerceAtLeast(VideoCompressorEngine.MIN_VIDEO_BITRATE_BPS)
            } else {
                baseBps
            }
            val audioBps = if (muteAudio || !currentMeta.hasAudio) 0 else VideoCompressorEngine.DEFAULT_AUDIO_BITRATE_BPS
            val estBytes = VideoCompressorEngine.estimateCompressedBytes(effectiveVideoBps, audioBps, currentMeta.durationMs)
            val pct = VideoCompressorEngine.computeSavedPercent(currentMeta.sizeBytes, estBytes)
            Pair(Triple(estBytes, pct, outW to outH), effectiveVideoBps)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Video Compressor", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Shrink size while keeping sharp HD quality",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("compressor_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tokens.background)
            )
        },
        containerColor = tokens.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Completed Results Card (shown prominently right at top when finished!)
            val completed = state as? CompressionState.Completed
            if (completed != null) {
                CompressionResultCard(
                    result = completed.result,
                    showFullPath = showFullPath,
                    onToggleFullPath = { showFullPath = !showFullPath },
                    savingToGallery = savingToGallery,
                    gallerySavedMessage = gallerySavedMessage,
                    onSaveToGallery = {
                        if (!savingToGallery) {
                            savingToGallery = true
                            scope.launch {
                                val res = engine.saveToPublicGallery(completed.result.compressedPath)
                                savingToGallery = false
                                res.onSuccess { msg ->
                                    gallerySavedMessage = msg
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.localizedMessage ?: "Failed to save", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    onCompare = { showCompareDialog = true },
                    onPlay = { engine.openVideo(completed.result.compressedPath) },
                    onShare = { engine.shareVideo(completed.result.compressedPath) },
                    onCompressAnother = {
                        gallerySavedMessage = null
                        showFullPath = false
                        engine.resetState()
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                )
            }

            // 2. Progress Card
            val compressing = state as? CompressionState.Compressing
            if (compressing != null) {
                VaCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(compressing.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            val etaText = compressing.etaSeconds?.let { " • ETA ${it}s" } ?: ""
                            Text(
                                "Elapsed ${compressing.elapsedSeconds}s$etaText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!compressing.indeterminate) {
                            VaStatusChip(
                                label = "${compressing.progressPercent}%",
                                color = tokens.primaryAccent
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (compressing.indeterminate) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = tokens.primaryAccent,
                            trackColor = tokens.borderSubtle
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { compressing.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = tokens.primaryAccent,
                            trackColor = tokens.borderSubtle
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    VaOutlinedButton(
                        onClick = { engine.cancelCompression() },
                        modifier = Modifier.fillMaxWidth().testTag("compressor_cancel_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel")
                    }
                }
            }

            // 3. Error Card
            val failed = state as? CompressionState.Failed
            if (failed != null) {
                VaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Compression stopped", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                            Text(failed.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 4. Video Picker / Selected Source Card
            if (currentMeta == null) {
                VaCard(highlighted = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.primaryAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Compress,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Compress Any Video",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Full 10%–100% quality control — shrink aggressively for sharing or preserve full HD clarity.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        VaButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            modifier = Modifier.fillMaxWidth().testTag("compressor_pick_video_btn")
                        ) {
                            Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Select Video from Device")
                        }
                    }
                }
            } else {
                // Selected Video Metadata Card
                VaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(currentMeta.uri)
                                .videoFrameMillis(1000)
                                .crossfade(true)
                                .build(),
                            contentDescription = currentMeta.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.elevatedSurface)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                currentMeta.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                buildString {
                                    append(FormatUtils.formatBytes(currentMeta.sizeBytes))
                                    if (currentMeta.width > 0 && currentMeta.height > 0) {
                                        append(" • ${currentMeta.width}×${currentMeta.height}")
                                    }
                                    if (currentMeta.durationMs > 0L) {
                                        append(" • ${FormatUtils.formatDuration(currentMeta.durationMs)}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (currentMeta.bitrateBps > 0L) {
                                    VaStatusChip(
                                        label = "${String.format(Locale.US, "%.1f", currentMeta.bitrateBps / 1_000_000.0)} Mbps",
                                        color = tokens.secondaryAccent
                                    )
                                }
                                VaStatusChip(
                                    label = if (currentMeta.hasAudio) "Audio" else "Silent",
                                    color = if (currentMeta.hasAudio) tokens.tertiaryAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    VaOutlinedButton(
                        onClick = {
                            gallerySavedMessage = null
                            showFullPath = false
                            engine.resetState()
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("compressor_change_video_btn")
                    ) {
                        Text("Change Video")
                    }
                }

                // 5. Presets & Controls Card
                VaCard {
                    VaSectionTitle("Compression Profile")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompressionPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = {
                                    selectedPreset = preset
                                    if (preset != CompressionPreset.CUSTOM) {
                                        targetShortSide = preset.defaultShortSide
                                        customQuality = preset.qualityFactor
                                        if (preset.preferHevc && hevcSupported) {
                                            selectedCodec = VideoCodecChoice.HEVC
                                        } else if (!preset.preferHevc) {
                                            selectedCodec = VideoCodecChoice.H264
                                        }
                                    }
                                },
                                label = { Text(preset.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.primaryAccent.copy(alpha = 0.16f),
                                    selectedLabelColor = tokens.primaryAccent
                                ),
                                modifier = Modifier.testTag("compressor_preset_${preset.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        selectedPreset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = tokens.borderSubtle)
                    Spacer(Modifier.height(12.dp))

                    // Resolution Picker
                    Text("Output Resolution", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options = listOf(0 to "Original", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")
                        options.forEach { (value, label) ->
                            FilterChip(
                                selected = targetShortSide == value,
                                onClick = {
                                    targetShortSide = value
                                    if (selectedPreset != CompressionPreset.CUSTOM && value != selectedPreset.defaultShortSide) {
                                        selectedPreset = CompressionPreset.CUSTOM
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Codec Picker
                    Text("Video Codec", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoCodecChoice.entries.forEach { codec ->
                            val enabled = codec == VideoCodecChoice.H264 || hevcSupported
                            FilterChip(
                                selected = selectedCodec == codec,
                                enabled = enabled,
                                onClick = {
                                    selectedCodec = codec
                                    if (selectedPreset != CompressionPreset.CUSTOM) {
                                        selectedPreset = CompressionPreset.CUSTOM
                                    }
                                },
                                label = {
                                    Text(
                                        if (codec == VideoCodecChoice.HEVC && !hevcSupported) "H.265 (N/A)" else codec.label,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }

                    // Always-visible Full 10%–100% Quality Control
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Video Quality (10%–100%)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        VaStatusChip(
                            label = "${(customQuality * 100).roundToInt()}%",
                            color = tokens.primaryAccent
                        )
                    }
                    Slider(
                        value = customQuality,
                        onValueChange = {
                            customQuality = it
                            if (selectedPreset != CompressionPreset.CUSTOM && selectedPreset != CompressionPreset.SOCIAL_25MB) {
                                selectedPreset = CompressionPreset.CUSTOM
                            }
                        },
                        valueRange = 0.10f..1.00f,
                        modifier = Modifier.testTag("compressor_quality_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.20f to "20%", 0.40f to "40%", 0.60f to "60%", 0.80f to "80%", 1.00f to "100%").forEach { (q, lbl) ->
                            val isActive = kotlin.math.abs(customQuality - q) < 0.025f
                            FilterChip(
                                selected = isActive,
                                onClick = {
                                    customQuality = q
                                    selectedPreset = when {
                                        q >= 0.98f -> CompressionPreset.ORIGINAL_100
                                        kotlin.math.abs(q - 0.80f) < 0.02f -> CompressionPreset.HIGH_QUALITY
                                        else -> CompressionPreset.CUSTOM
                                    }
                                },
                                label = { Text(lbl, maxLines = 1) },
                                modifier = Modifier.testTag("compressor_q_${lbl.removeSuffix("%")}")
                            )
                        }
                    }

                    // Dynamic Target Size Selector (shown when Target Size preset is active)
                    AnimatedVisibility(visible = selectedPreset == CompressionPreset.SOCIAL_25MB) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text("Target File Size Limit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10f, 15f, 25f, 50f, 100f).forEach { mb ->
                                    FilterChip(
                                        selected = kotlin.math.abs(selectedTargetMb - mb) < 0.5f,
                                        onClick = { selectedTargetMb = mb },
                                        label = { Text("${mb.toInt()} MB") }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Mute Audio Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (muteAudio) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = tokens.iconTint
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Remove Audio", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    if (muteAudio) "Output will be silent for maximum savings" else "Keep clear AAC audio track",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = muteAudio,
                            onCheckedChange = { muteAudio = it },
                            enabled = currentMeta.hasAudio,
                            modifier = Modifier.testTag("compressor_mute_switch")
                        )
                    }

                    // Live Estimate Banner
                    if (estimatedOut != null) {
                        val (triple, estVideoBps) = estimatedOut
                        val (estBytes, estSavedPct, estDims) = triple
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.primaryAccent.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().border(1.dp, tokens.primaryAccent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Estimated Output • ${String.format(Locale.US, "%.1f", estVideoBps / 1_000_000.0)} Mbps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "~${FormatUtils.formatBytes(estBytes)} • ${estDims.first}×${estDims.second}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.primaryAccent
                                    )
                                }
                                VaStatusChip(
                                    label = if (estSavedPct > 0) "~$estSavedPct% smaller" else "Full Quality",
                                    color = if (estSavedPct > 0) Color(0xFF16A34A) else tokens.primaryAccent
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    VaButton(
                        onClick = {
                            gallerySavedMessage = null
                            showFullPath = false
                            engine.startCompression(
                                meta = currentMeta,
                                request = VideoCompressionRequest(
                                    preset = selectedPreset,
                                    codec = selectedCodec,
                                    targetShortSide = targetShortSide,
                                    qualityFactor = customQuality,
                                    muteAudio = muteAudio,
                                    targetMaxMb = effectiveMaxMb
                                )
                            )
                        },
                        enabled = compressing == null,
                        modifier = Modifier.fillMaxWidth().testTag("compressor_start_btn")
                    ) {
                        Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (compressing != null) "Compressing…" else "Compress Video")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCompareDialog && completedResultOrNull(state) != null) {
        val result = completedResultOrNull(state)!!
        VideoCompareDialog(
            result = result,
            onDismiss = { showCompareDialog = false }
        )
    }
}

private fun completedResultOrNull(state: CompressionState): VideoCompressionResult? =
    (state as? CompressionState.Completed)?.result

@Composable
private fun CompressionResultCard(
    result: VideoCompressionResult,
    showFullPath: Boolean,
    onToggleFullPath: () -> Unit,
    savingToGallery: Boolean,
    gallerySavedMessage: String?,
    onSaveToGallery: () -> Unit,
    onCompare: () -> Unit,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onCompressAnother: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVaTokens.current
    val savedColor = Color(0xFF16A34A)

    VaCard(highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = savedColor, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Compression Successful",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = savedColor
                )
            }
            if (result.savedPercent > 0) {
                VaStatusChip(label = "-${result.savedPercent}%", color = savedColor)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.elevatedSurface)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(result.compressedPath))
                        .videoFrameMillis(800)
                        .build(),
                    contentDescription = result.compressedFileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Compressed File Name", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    result.compressedFileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (showFullPath) "Hide full path" else "View full path",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.primaryAccent,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(onClick = onToggleFullPath).padding(vertical = 4.dp)
                )
            }
        }

        AnimatedVisibility(visible = showFullPath) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.elevatedSurface,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(
                    text = result.compressedPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (!result.fallbackNote.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                result.fallbackNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(14.dp))

        // Side-by-side Original vs Compressed Stats (VD Player palette!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Original", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        FormatUtils.formatBytes(result.originalSizeBytes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${result.originalWidth}×${result.originalHeight}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = savedColor.copy(alpha = 0.10f),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, savedColor.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Compressed", style = MaterialTheme.typography.labelMedium, color = savedColor)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        FormatUtils.formatBytes(result.compressedSizeBytes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = savedColor
                    )
                    Text(
                        "${result.compressedWidth}×${result.compressedHeight}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "${result.codecUsed} • Done in ${result.elapsedSeconds}s" + if (result.audioRemoved) " • Audio muted" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!gallerySavedMessage.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(gallerySavedMessage, style = MaterialTheme.typography.bodySmall, color = savedColor, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(12.dp))

        // Action Row 1: Share + Compare
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VaOutlinedButton(
                onClick = onShare,
                modifier = Modifier.weight(1f).testTag("compressor_share_btn")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
            VaOutlinedButton(
                onClick = onCompare,
                modifier = Modifier.weight(1f).testTag("compressor_compare_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Compare")
            }
        }

        Spacer(Modifier.height(8.dp))

        // Action Row 2: Save to Gallery + Play
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VaButton(
                onClick = onSaveToGallery,
                enabled = !savingToGallery,
                modifier = Modifier.weight(1f).testTag("compressor_save_gallery_btn")
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (savingToGallery) "Saving…" else "Save to Gallery", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            VaOutlinedButton(
                onClick = onPlay,
                modifier = Modifier.testTag("compressor_play_btn")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Play")
            }
        }

        Spacer(Modifier.height(4.dp))
        VaTextButton(onClick = onCompressAnother, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Compress Another Video")
        }
    }
}

@Composable
private fun VideoCompareDialog(
    result: VideoCompressionResult,
    onDismiss: () -> Unit
) {
    val tokens = LocalVaTokens.current
    var showCompressed by remember { mutableStateOf(true) }
    val activeUri = remember(showCompressed, result) {
        if (showCompressed) Uri.fromFile(File(result.compressedPath)) else result.originalUri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Compare Videos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showCompressed,
                        onClick = { showCompressed = false },
                        label = { Text("Original (${FormatUtils.formatBytes(result.originalSizeBytes)})", maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = showCompressed,
                        onClick = { showCompressed = true },
                        label = { Text("New (${FormatUtils.formatBytes(result.compressedSizeBytes)})", maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                                videoViewRef = this
                            }
                        },
                        update = { vv ->
                            vv.setVideoURI(activeUri)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    DisposableEffect(Unit) {
                        onDispose {
                            runCatching { videoViewRef?.stopPlayback() }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.elevatedSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (showCompressed) "Compressed • ${result.compressedWidth}×${result.compressedHeight} • ${result.codecUsed}"
                            else "Original • ${result.originalWidth}×${result.originalHeight}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Size reduced by ${result.savedPercent}% (${FormatUtils.formatBytes(result.originalSizeBytes)} → ${FormatUtils.formatBytes(result.compressedSizeBytes)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            VaButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
