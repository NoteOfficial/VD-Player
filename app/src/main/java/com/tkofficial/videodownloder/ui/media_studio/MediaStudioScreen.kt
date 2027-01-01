package com.tkofficial.videodownloder.ui.media_studio

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.tkofficial.videodownloder.core.DownloaderVaApp
import com.tkofficial.videodownloder.core.LocaleHelper
import com.tkofficial.videodownloder.core.openAppDetailsSettings
import com.tkofficial.videodownloder.media.MediaInfoSnapshot
import com.tkofficial.videodownloder.media.StudioJobState
import com.tkofficial.videodownloder.ui.components.VaButton
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.VaIconButton
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaPrimaryButton
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

private enum class StudioToolTab(@StringRes val labelRes: Int) {
    IMAGE(R.string.studio_tab_image),
    VIDEO(R.string.studio_tab_video),
    AUDIO(R.string.studio_tab_audio),
    GIF(R.string.studio_tab_gif),
    QR(R.string.studio_tab_qr)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaStudioScreen(
    onSendUrlToDownloader: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVaTokens.current
    val scope = rememberCoroutineScope()
    val engine = (context.applicationContext as DownloaderVaApp).container.mediaStudioEngine
    val jobState by engine.jobState.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(StudioToolTab.IMAGE) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var inspectedInfo by remember { mutableStateOf<MediaInfoSnapshot?>(null) }

    // Image tool controls
    var imageFormat by remember { mutableStateOf("JPEG") }
    var imageQuality by remember { mutableFloatStateOf(85f) }
    var resizeWidth by remember { mutableStateOf("") }
    var resizeHeight by remember { mutableStateOf("") }
    var rotateDegrees by remember { mutableFloatStateOf(0f) }
    var flipHorizontal by remember { mutableStateOf(false) }
    var grayscale by remember { mutableStateOf(false) }

    // Video controls (isolated from Audio!)
    var targetVideoHeight by remember { mutableIntStateOf(720) }
    var videoTrimStartSec by remember { mutableStateOf("0") }
    var videoTrimEndSec by remember { mutableStateOf("10") }
    var videoTrimError by remember { mutableStateOf<String?>(null) }
    var frameCaptureSec by remember { mutableFloatStateOf(1f) }

    // Audio controls (isolated from Video!)
    var audioTrimStartSec by remember { mutableStateOf("0") }
    var audioTrimEndSec by remember { mutableStateOf("10") }
    var audioTrimError by remember { mutableStateOf<String?>(null) }

    // GIF maker & viewer controls
    var gifUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var gifDelayMs by remember { mutableFloatStateOf(450f) }
    var gifViewerUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            if (activeTab == StudioToolTab.GIF) {
                gifViewerUri = uri
            } else {
                selectedUri = uri
                rotateDegrees = 0f
                flipHorizontal = false
                grayscale = false
                resizeWidth = ""
                resizeHeight = ""
                engine.resetState()
                scope.launch { inspectedInfo = engine.inspectMedia(uri) }
            }
        }
    }
    val multiGifPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(16)) { uris ->
        if (uris.isNotEmpty()) {
            gifUris = uris
            engine.resetState()
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            videoTrimError = null
            engine.resetState()
            scope.launch {
                val info = engine.inspectMedia(uri)
                inspectedInfo = info
                val durSec = (info.durationMs / 1000L).coerceAtLeast(1L)
                videoTrimStartSec = "0"
                videoTrimEndSec = durSec.coerceAtMost(30L).toString()
                frameCaptureSec = (durSec / 2f).coerceAtLeast(0f).coerceAtMost(durSec.toFloat())
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            audioTrimError = null
            engine.resetState()
            scope.launch {
                val info = engine.inspectMedia(uri)
                inspectedInfo = info
                val durSec = (info.durationMs / 1000L).coerceAtLeast(1L)
                audioTrimStartSec = "0"
                audioTrimEndSec = durSec.coerceAtMost(30L).toString()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.menu_media_studio)) },
                navigationIcon = {
                    VaIconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tokens.background)
            )
        },
        containerColor = tokens.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioToolTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = {
                                if (activeTab != tab) {
                                    activeTab = tab
                                    selectedUri = null
                                    inspectedInfo = null
                                    videoTrimError = null
                                    audioTrimError = null
                                    engine.resetState()
                                }
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }

            // Progress / Result Card with real Open & Share buttons
            if (jobState !is StudioJobState.Idle) {
                item {
                    VaCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                        when (val st = jobState) {
                            is StudioJobState.Processing -> {
                                Text(st.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Spacer(Modifier.height(8.dp))
                                if (st.indeterminate) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                } else {
                                    LinearProgressIndicator(
                                        progress = { st.progressPercent / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                VaOutlinedButton(onClick = engine::cancelTransformation) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                            }
                            is StudioJobState.Completed -> {
                                Text(
                                    stringResource(R.string.studio_processing_complete),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.success
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(st.message, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    stringResource(R.string.studio_saved_to, st.outputPath),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VaButton(onClick = { engine.openOutputFile(st.outputPath) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Open")
                                    }
                                    VaOutlinedButton(onClick = { engine.shareOutputFile(st.outputPath) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.action_share))
                                    }
                                }
                            }
                            is StudioJobState.Failed -> {
                                Text(
                                    stringResource(R.string.studio_error_prefix, st.error),
                                    color = tokens.danger,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            StudioJobState.Idle -> {}
                        }
                    }
                }
            }

            item {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "studio_tab_content"
                ) { tabState ->
                    when (tabState) {
                        StudioToolTab.IMAGE -> {
                            VaCard(modifier = Modifier.fillMaxWidth()) {
                                StudioIntroHeader(
                                    title = "Image Editor & Converter",
                                    subtitle = "Compress, resize, rotate, flip, apply grayscale & export JPEG / PNG / WEBP with EXIF auto-fix."
                                )
                                Spacer(Modifier.height(12.dp))
                                VaPrimaryButton(
                                    text = stringResource(R.string.studio_pick_image),
                                    icon = Icons.Rounded.Image,
                                    onClick = {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                )
                                selectedUri?.let { uri ->
                                    Spacer(Modifier.height(12.dp))
                                    val grayMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(210.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.elevatedSurface)
                                            .clipToBounds(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = "Selected image preview",
                                            contentScale = ContentScale.Fit,
                                            colorFilter = if (grayscale) ColorFilter.colorMatrix(grayMatrix) else null,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp)
                                                .graphicsLayer {
                                                    rotationZ = rotateDegrees
                                                    scaleX = if (flipHorizontal) -1f else 1f
                                                }
                                        )
                                    }
                                    inspectedInfo?.let { info ->
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "${info.fileName} • ${info.width}×${info.height} • ${FormatUtils.formatBytes(info.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        VaOutlinedButton(
                                            onClick = { rotateDegrees = (rotateDegrees + 90f) % 360f },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Rotate ${rotateDegrees.toInt()}°")
                                        }
                                        VaOutlinedButton(
                                            onClick = { flipHorizontal = !flipHorizontal },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (flipHorizontal) "Flipped" else "Flip")
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Black & White (Grayscale)", style = MaterialTheme.typography.bodySmall)
                                        Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(stringResource(R.string.studio_output_format), style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("JPEG", "PNG", "WEBP").forEach { fmt ->
                                            FilterChip(selected = imageFormat == fmt, onClick = { imageFormat = fmt }, label = { Text(fmt) })
                                        }
                                    }
                                    if (imageFormat != "PNG") {
                                        Text(stringResource(R.string.studio_compression_quality, imageQuality.toInt()), style = MaterialTheme.typography.labelLarge)
                                        Slider(value = imageQuality, valueRange = 10f..100f, onValueChange = { imageQuality = it })
                                    } else {
                                        Text("PNG is lossless (quality slider not required).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = resizeWidth,
                                            onValueChange = { resizeWidth = it.filter(Char::isDigit) },
                                            label = { Text(stringResource(R.string.studio_width_px)) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = resizeHeight,
                                            onValueChange = { resizeHeight = it.filter(Char::isDigit) },
                                            label = { Text(stringResource(R.string.studio_height_px)) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    VaButton(
                                        onClick = {
                                            scope.launch {
                                                engine.processImage(
                                                    uri = uri,
                                                    targetFormat = imageFormat,
                                                    quality = imageQuality.toInt(),
                                                    targetWidth = resizeWidth.toIntOrNull(),
                                                    targetHeight = resizeHeight.toIntOrNull(),
                                                    rotateDegrees = rotateDegrees,
                                                    flipHorizontal = flipHorizontal,
                                                    grayscale = grayscale
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(stringResource(R.string.studio_export_image))
                                    }
                                }
                            }
                        }

                        StudioToolTab.VIDEO -> {
                            VaCard(modifier = Modifier.fillMaxWidth()) {
                                StudioIntroHeader(
                                    title = "Video Studio Tools",
                                    subtitle = "Resize/compress MP4, convert H.265/HEVC (with safe fallback), trim clips, mute audio, capture PNG frames, or extract M4A audio."
                                )
                                Spacer(Modifier.height(12.dp))
                                VaPrimaryButton(
                                    text = stringResource(R.string.studio_pick_video),
                                    icon = Icons.Rounded.VideoFile,
                                    onClick = {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    }
                                )
                                inspectedInfo?.let { info ->
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        "${info.fileName} • ${info.width}×${info.height} • ${FormatUtils.formatDuration(info.durationMs)} • ${FormatUtils.formatBytes(info.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (selectedUri != null) {
                                    val durationSec = ((inspectedInfo?.durationMs ?: 0L) / 1000f).coerceAtLeast(1f)
                                    Spacer(Modifier.height(10.dp))
                                    Text("Target Resolution", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(1080, 720, 480).forEach { h ->
                                            FilterChip(
                                                selected = targetVideoHeight == h,
                                                onClick = { targetVideoHeight = h },
                                                label = { Text("${h}p") }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = videoTrimStartSec,
                                            onValueChange = { videoTrimStartSec = it.filter(Char::isDigit); videoTrimError = null },
                                            label = { Text(stringResource(R.string.studio_trim_start_s)) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = videoTrimEndSec,
                                            onValueChange = { videoTrimEndSec = it.filter(Char::isDigit); videoTrimError = null },
                                            label = { Text(stringResource(R.string.studio_trim_end_s)) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                    }
                                    videoTrimError?.let { err ->
                                        Spacer(Modifier.height(4.dp))
                                        Text(err, color = tokens.danger, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text("Frame Capture Time: ${frameCaptureSec.toInt()}s / ${durationSec.toInt()}s", style = MaterialTheme.typography.labelLarge)
                                    Slider(
                                        value = frameCaptureSec.coerceIn(0f, durationSec),
                                        valueRange = 0f..durationSec,
                                        onValueChange = { frameCaptureSec = it }
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    val invalidRangeMsg = stringResource(R.string.studio_invalid_trim_range)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VaButton(
                                            onClick = {
                                                engine.transformMedia(
                                                    uri = selectedUri!!,
                                                    mode = "VIDEO_COMPRESS",
                                                    targetHeight = targetVideoHeight,
                                                    sourceDurationMs = inspectedInfo?.durationMs ?: 0L
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("${stringResource(R.string.studio_compress_mp4)} (${targetVideoHeight}p)")
                                        }
                                        VaButton(
                                            onClick = {
                                                engine.transformMedia(
                                                    uri = selectedUri!!,
                                                    mode = "VIDEO_HEVC",
                                                    targetHeight = targetVideoHeight,
                                                    sourceDurationMs = inspectedInfo?.durationMs ?: 0L
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.studio_convert_hevc))
                                        }
                                        VaButton(
                                            onClick = {
                                                val s = videoTrimStartSec.toLongOrNull()
                                                val e = videoTrimEndSec.toLongOrNull()
                                                val maxSec = ((inspectedInfo?.durationMs ?: 0L) / 1000L).takeIf { it > 0L }
                                                if (s == null || e == null || e <= s || (maxSec != null && s >= maxSec)) {
                                                    videoTrimError = invalidRangeMsg
                                                } else {
                                                    videoTrimError = null
                                                    engine.transformMedia(
                                                        uri = selectedUri!!,
                                                        mode = "VIDEO_TRIM",
                                                        trimStartMs = s * 1000L,
                                                        trimEndMs = e * 1000L,
                                                        sourceDurationMs = inspectedInfo?.durationMs ?: 0L
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.studio_trim_clip))
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            VaOutlinedButton(
                                                onClick = {
                                                    engine.transformMedia(
                                                        uri = selectedUri!!,
                                                        mode = "VIDEO_MUTE",
                                                        sourceDurationMs = inspectedInfo?.durationMs ?: 0L
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Mute")
                                            }
                                            VaOutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        engine.extractVideoFrame(selectedUri!!, (frameCaptureSec * 1000f).toLong())
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Frame PNG")
                                            }
                                        }
                                        VaOutlinedButton(
                                            onClick = {
                                                engine.transformMedia(
                                                    uri = selectedUri!!,
                                                    mode = "EXTRACT_AUDIO",
                                                    sourceDurationMs = inspectedInfo?.durationMs ?: 0L
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.studio_extract_audio))
                                        }
                                    }
                                }
                            }
                        }

                        StudioToolTab.AUDIO -> {
                            VaCard(modifier = Modifier.fillMaxWidth()) {
                                StudioIntroHeader(
                                    title = "Audio Cutter & M4A Converter",
                                    subtitle = "Pick any MP3, WAV, AAC, M4A, or OGG file, trim precisely within its duration, and export clean AAC/M4A."
                                )
                                Spacer(Modifier.height(12.dp))
                                VaPrimaryButton(
                                    text = stringResource(R.string.studio_pick_audio),
                                    icon = Icons.Rounded.AudioFile,
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) }
                                )
                                inspectedInfo?.let { info ->
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        "${info.fileName} • ${FormatUtils.formatDuration(info.durationMs)} • ${FormatUtils.formatBytes(info.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (selectedUri != null) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = audioTrimStartSec,
                                            onValueChange = { audioTrimStartSec = it.filter(Char::isDigit); audioTrimError = null },
                                            label = { Text(stringResource(R.string.studio_cut_start_s)) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = audioTrimEndSec,
                                            onValueChange = { audioTrimEndSec = it.filter(Char::isDigit); audioTrimError = null },
                                            label = { Text(stringResource(R.string.studio_cut_end_s)) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                    }
                                    audioTrimError?.let { err ->
                                        Spacer(Modifier.height(4.dp))
                                        Text(err, color = tokens.danger, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    val invalidRangeMsg = stringResource(R.string.studio_invalid_trim_range)
                                    VaButton(
                                        onClick = {
                                            val s = audioTrimStartSec.toLongOrNull()
                                            val e = audioTrimEndSec.toLongOrNull()
                                            val maxSec = ((inspectedInfo?.durationMs ?: 0L) / 1000L).takeIf { it > 0L }
                                            if (s == null || e == null || e <= s || (maxSec != null && s >= maxSec)) {
                                                audioTrimError = invalidRangeMsg
                                            } else {
                                                audioTrimError = null
                                                engine.transformMedia(
                                                    uri = selectedUri!!,
                                                    mode = "AUDIO_CONVERT",
                                                    trimStartMs = s * 1000L,
                                                    trimEndMs = e * 1000L,
                                                    sourceDurationMs = inspectedInfo?.durationMs ?: 0L
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(stringResource(R.string.studio_cut_convert_audio))
                                    }
                                }
                            }
                        }

                        StudioToolTab.GIF -> {
                            VaCard(modifier = Modifier.fillMaxWidth()) {
                                StudioIntroHeader(
                                    title = "Animated GIF Creator & Viewer",
                                    subtitle = "Select 2–16 photos to build a real looping GIF89a animation, or open any GIF file to preview."
                                )
                                Spacer(Modifier.height(12.dp))
                                VaPrimaryButton(
                                    text = "Pick Photos for GIF (${gifUris.size})",
                                    icon = Icons.Rounded.PhotoLibrary,
                                    onClick = {
                                        multiGifPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                )
                                if (gifUris.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        gifUris.forEachIndexed { idx, uri ->
                                            Box(modifier = Modifier.size(68.dp)) {
                                                AsyncImage(
                                                    model = uri,
                                                    contentDescription = "GIF Frame ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                                )
                                                Surface(
                                                    onClick = {
                                                        gifUris = gifUris.filterIndexed { i, _ -> i != idx }
                                                    },
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.65f),
                                                    modifier = Modifier.align(Alignment.TopEnd).size(24.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Remove frame", tint = Color.White, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text("Frame Delay: ${gifDelayMs.toInt()} ms", style = MaterialTheme.typography.labelLarge)
                                    Slider(value = gifDelayMs, valueRange = 120f..1500f, onValueChange = { gifDelayMs = it })
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VaOutlinedButton(onClick = { gifUris = emptyList() }, modifier = Modifier.weight(0.8f)) {
                                            Text("Clear")
                                        }
                                        VaButton(
                                            onClick = {
                                                scope.launch { engine.createGifFromImages(gifUris, delayMs = gifDelayMs.toInt()) }
                                            },
                                            modifier = Modifier.weight(1.4f),
                                            enabled = gifUris.size >= 2
                                        ) {
                                            Text("Export Animated GIF")
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                VaOutlinedButton(
                                    onClick = {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.GifBox, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.studio_open_gif))
                                }
                                gifViewerUri?.let { uri ->
                                    Spacer(Modifier.height(10.dp))
                                    val gifRequest = remember(uri) {
                                        ImageRequest.Builder(context).data(uri).size(720).crossfade(false).build()
                                    }
                                    AsyncImage(
                                        model = gifRequest,
                                        contentDescription = stringResource(R.string.studio_tab_gif),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(14.dp)).background(tokens.elevatedSurface)
                                    )
                                }
                            }
                        }

                        StudioToolTab.QR -> {
                            QrScannerCard(onSendUrlToDownloader = onSendUrlToDownloader)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioIntroHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun QrScannerCard(onSendUrlToDownloader: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalVaTokens.current

    val deviceHasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    var hasCameraPerm by remember {
        mutableStateOf(LocaleHelper.hasCameraPermission(context))
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var scannedValue by remember { mutableStateOf<String?>(null) }
    var galleryError by remember { mutableStateOf<String?>(null) }
    var isDisposed by remember { mutableStateOf(false) }

    val scanner = remember { BarcodeScanning.getClient() }
    val galleryQrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            galleryError = null
            runCatching {
                val inputImg = InputImage.fromFilePath(context, uri)
                scanner.process(inputImg)
                    .addOnSuccessListener { barcodes ->
                        val found = barcodes.firstOrNull()?.rawValue
                        if (found != null) {
                            scannedValue = found
                        } else {
                            galleryError = "No QR code detected in that image."
                        }
                    }
                    .addOnFailureListener {
                        galleryError = it.localizedMessage ?: "Failed to scan image."
                    }
            }.onFailure {
                galleryError = it.localizedMessage ?: "Unable to read selected image."
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPerm = LocaleHelper.hasCameraPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isDisposed = true
            runCatching { activeCamera?.cameraControl?.enableTorch(false) }
            torchEnabled = false
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { scanner.close() }
        }
    }
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCameraPerm = it
    }

    VaCard(modifier = Modifier.fillMaxWidth()) {
        StudioIntroHeader(
            title = "QR & Barcode Scanner",
            subtitle = "Scan QR codes live with camera + flashlight, or decode any QR image from your gallery."
        )
        Spacer(Modifier.height(10.dp))
        VaOutlinedButton(
            onClick = { galleryQrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Scan QR from Gallery")
        }
        galleryError?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = tokens.danger, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(10.dp))

        if (!deviceHasCamera) {
            Text(
                "No camera detected on this device (PC/Desktop mode). Use 'Scan QR from Gallery' above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (!hasCameraPerm) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = tokens.iconTint, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.studio_camera_perm_desc), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaButton(onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text(stringResource(R.string.studio_grant_camera))
                    }
                    VaOutlinedButton(onClick = { context.openAppDetailsSettings() }) {
                        Text(stringResource(R.string.perm_open_settings))
                    }
                }
            }
        } else {
            val executor = remember { Executors.newSingleThreadExecutor() }
            DisposableEffect(Unit) { onDispose { executor.shutdown() } }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.elevatedSurface)
            ) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            if (isDisposed) return@addListener
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { ia ->
                                        ia.setAnalyzer(executor) { imageProxy ->
                                            val mediaImage = imageProxy.image
                                            if (mediaImage != null && !isDisposed) {
                                                val img = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                                scanner.process(img)
                                                    .addOnSuccessListener { barcodes ->
                                                        if (!isDisposed) {
                                                            barcodes.firstOrNull()?.rawValue?.let { v -> scannedValue = v }
                                                        }
                                                    }
                                                    .addOnCompleteListener { imageProxy.close() }
                                            } else {
                                                imageProxy.close()
                                            }
                                        }
                                    }
                                provider.unbindAll()
                                activeCamera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    VaIconButton(
                        onClick = {
                            torchEnabled = !torchEnabled
                            activeCamera?.cameraControl?.enableTorch(torchEnabled)
                        }
                    ) {
                        Icon(
                            if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Toggle flashlight",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        scannedValue?.let { value ->
            Spacer(Modifier.height(12.dp))
            VaCard(highlighted = true, contentPadding = PaddingValues(12.dp)) {
                Text("Scanned Result", style = MaterialTheme.typography.labelLarge, color = tokens.success)
                Spacer(Modifier.height(4.dp))
                Text(value, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaOutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("QR", value))
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    if (value.startsWith("http://", true) || value.startsWith("https://", true)) {
                        VaButton(
                            onClick = { onSendUrlToDownloader(value) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Download")
                        }
                    }
                }
                if (value.startsWith("http://", true) || value.startsWith("https://", true)) {
                    Spacer(Modifier.height(6.dp))
                    VaOutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(value))) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open Link")
                    }
                }
            }
        }
    }
}
