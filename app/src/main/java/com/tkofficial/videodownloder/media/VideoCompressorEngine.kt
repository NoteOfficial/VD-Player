package com.tkofficial.videodownloder.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodecList
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.tkofficial.videodownloder.database.DownloadedMediaEntity
import com.tkofficial.videodownloder.database.GalleryDao
import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

enum class CompressionPreset(
    val label: String,
    val subtitle: String,
    val defaultShortSide: Int, // 0 = keep original resolution
    val qualityFactor: Float,
    val targetMaxMb: Float? = null,
    val preferHevc: Boolean = false
) {
    ULTRA_SAVE(
        label = "Ultra Save",
        subtitle = "Max shrink • crisp FHD/HD (75%–92% smaller)",
        defaultShortSide = 1080,
        qualityFactor = 0.22f,
        preferHevc = true
    ),
    BALANCED_HD(
        label = "Balanced HD",
        subtitle = "Sharp HD • strong compression (60%–85% smaller)",
        defaultShortSide = 720,
        qualityFactor = 0.35f,
        preferHevc = true
    ),
    HIGH_QUALITY(
        label = "High Quality",
        subtitle = "Crisp 1080p detail • balanced shrink",
        defaultShortSide = 1080,
        qualityFactor = 0.65f,
        preferHevc = true
    ),
    ORIGINAL_100(
        label = "100% Quality",
        subtitle = "Full clarity • keeps original resolution & detail",
        defaultShortSide = 0,
        qualityFactor = 1.00f
    ),
    SOCIAL_25MB(
        label = "Target Size",
        subtitle = "Fit an exact MB limit (10–100 MB) for sharing",
        defaultShortSide = 720,
        qualityFactor = 0.30f,
        targetMaxMb = 25f,
        preferHevc = true
    ),
    CUSTOM(
        label = "Custom",
        subtitle = "Fine-tune quality (10%–100%), resolution & codec",
        defaultShortSide = 0,
        qualityFactor = 0.35f,
        preferHevc = true
    )
}

enum class VideoCodecChoice(val label: String) {
    H264("H.264 (MP4)"),
    HEVC("H.265 (HEVC)")
}

data class VideoMetadataSnapshot(
    val uri: Uri,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val durationMs: Long,
    val bitrateBps: Long,
    val frameRate: Float,
    val hasAudio: Boolean
)

data class VideoCompressionRequest(
    val preset: CompressionPreset,
    val codec: VideoCodecChoice,
    val targetShortSide: Int, // 0 = keep original
    val qualityFactor: Float, // 0.10f .. 1.00f
    val muteAudio: Boolean,
    val targetMaxMb: Float? = null
)

data class VideoCompressionResult(
    val originalUri: Uri,
    val originalSizeBytes: Long,
    val originalWidth: Int,
    val originalHeight: Int,
    val originalDurationMs: Long,
    val compressedPath: String,
    val compressedFileName: String,
    val compressedSizeBytes: Long,
    val compressedWidth: Int,
    val compressedHeight: Int,
    val compressedDurationMs: Long,
    val codecUsed: String,
    val savedPercent: Int,
    val elapsedSeconds: Long,
    val audioRemoved: Boolean,
    val fallbackNote: String? = null
)

sealed interface CompressionState {
    data object Idle : CompressionState
    data class Compressing(
        val label: String,
        val progressPercent: Int,
        val elapsedSeconds: Long,
        val etaSeconds: Long?,
        val indeterminate: Boolean = false
    ) : CompressionState
    data class Completed(val result: VideoCompressionResult) : CompressionState
    data class Failed(val error: String) : CompressionState
}

@OptIn(UnstableApi::class)
class VideoCompressorEngine(
    private val context: Context,
    private val galleryDao: GalleryDao
) {
    private val _state = MutableStateFlow<CompressionState>(CompressionState.Idle)
    val state: StateFlow<CompressionState> = _state.asStateFlow()

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val jobGeneration = AtomicInteger(0)
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    fun isHevcSupported(): Boolean = hasHardwareEncoder(MimeTypes.VIDEO_H265)

    fun resetState() {
        jobGeneration.incrementAndGet()
        cancelTransformerSilently()
        _state.value = CompressionState.Idle
    }

    suspend fun inspectVideo(uri: Uri): VideoMetadataSnapshot = withContext(Dispatchers.IO) {
        val fileName = FormatUtils.getFileNameFromUri(context, uri).ifBlank { "video.mp4" }
        val mimeType = context.contentResolver.getType(uri) ?: "video/mp4"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                sizeBytes = afd.length.coerceAtLeast(0L)
            }
        }
        if (sizeBytes <= 0L) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) sizeBytes = c.getLong(0).coerceAtLeast(0L)
                }
            }
        }

        var rawW = 0
        var rawH = 0
        var rotation = 0
        var durationMs = 0L
        var bitrate = 0L
        var hasAudio = true
        var fps = 30f

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            val audioMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
            hasAudio = audioMeta == null || audioMeta.equals("yes", ignoreCase = true)
            val captureFps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull()
            if (captureFps != null && captureFps in 10f..120f) {
                fps = captureFps
            }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        val displayW = if (rotation == 90 || rotation == 270) rawH else rawW
        val displayH = if (rotation == 90 || rotation == 270) rawW else rawH
        val effectiveBitrate = if (bitrate > 0L) {
            bitrate
        } else if (sizeBytes > 0L && durationMs > 0L) {
            (sizeBytes * 8L * 1000L) / durationMs
        } else {
            2_500_000L
        }

        VideoMetadataSnapshot(
            uri = uri,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            width = displayW,
            height = displayH,
            rotationDegrees = rotation,
            durationMs = durationMs,
            bitrateBps = effectiveBitrate,
            frameRate = fps,
            hasAudio = hasAudio
        )
    }

    fun startCompression(
        meta: VideoMetadataSnapshot,
        request: VideoCompressionRequest
    ) {
        val gen = jobGeneration.incrementAndGet()
        cancelTransformerSilently()
        val startedAtMs = System.currentTimeMillis()
        val wantsHevc = request.codec == VideoCodecChoice.HEVC
        val hevcAvailable = wantsHevc && isHevcSupported()
        val fallbackNote = if (wantsHevc && !hevcAvailable) {
            "Saved as H.264 because this device has no hardware H.265 encoder."
        } else {
            null
        }
        startCompressionInternal(
            gen = gen,
            meta = meta,
            request = request,
            useHevc = hevcAvailable,
            allowHevcFallback = hevcAvailable,
            startedAtMs = startedAtMs,
            fallbackNote = fallbackNote
        )
    }

    private fun startCompressionInternal(
        gen: Int,
        meta: VideoMetadataSnapshot,
        request: VideoCompressionRequest,
        useHevc: Boolean,
        allowHevcFallback: Boolean,
        startedAtMs: Long,
        fallbackNote: String?
    ) {
        val (outW, outH) = computeScaledDimensions(meta.width, meta.height, request.targetShortSide)
        val audioBps = if (request.muteAudio || !meta.hasAudio) 0 else DEFAULT_AUDIO_BITRATE_BPS
        val targetVideoBps = calculateTargetVideoBitrateBps(
            preset = request.preset,
            width = outW.coerceAtLeast(320),
            height = outH.coerceAtLeast(320),
            durationMs = meta.durationMs,
            sourceBitrateBps = meta.bitrateBps,
            customQualityFactor = request.qualityFactor,
            targetMaxMb = request.targetMaxMb ?: request.preset.targetMaxMb,
            muteAudio = request.muteAudio || !meta.hasAudio
        )
        // HEVC achieves equivalent perceptual sharpness at ~42-48% lower bitrate than H.264.
        val effectiveVideoBps = if (useHevc) {
            (targetVideoBps * 0.58f).roundToInt().coerceAtLeast(MIN_VIDEO_BITRATE_BPS)
        } else {
            targetVideoBps
        }

        val codecLabel = if (useHevc) "H.265 (HEVC)" else "H.264 (MP4)"
        _state.value = CompressionState.Compressing(
            label = "Preparing $codecLabel (${outW}×${outH})…",
            progressPercent = 0,
            elapsedSeconds = 0L,
            etaSeconds = null,
            indeterminate = true
        )

        val baseName = meta.fileName.substringBeforeLast('.').ifBlank { "video" }
        val outDir = FormatUtils.getAppSubDir(context, MediaCategory.VIDEO)
        val outFile = FormatUtils.resolveUniqueFile(
            outDir,
            FormatUtils.sanitizeFileName("${baseName}_compressed.mp4", "mp4")
        )

        val mediaItem = MediaItem.fromUri(meta.uri)
        val editedBuilder = EditedMediaItem.Builder(mediaItem)
        if (request.muteAudio) {
            editedBuilder.setRemoveAudio(true)
        }
        val shouldScale = meta.width > 0 && meta.height > 0 && (outW < meta.width || outH < meta.height)
        if (shouldScale) {
            editedBuilder.setEffects(
                Effects(emptyList(), listOf(Presentation.createForWidthAndHeight(outW, outH, Presentation.LAYOUT_SCALE_TO_FIT)))
            )
        }

        val videoMime = if (useHevc) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(effectiveVideoBps)
                    .build()
            )
            .setEnableFallback(true)
            .build()

        val transformerBuilder = Transformer.Builder(context)
            .setVideoMimeType(videoMime)
            .setEncoderFactory(encoderFactory)

        if (!request.muteAudio && meta.hasAudio) {
            transformerBuilder.setAudioMimeType(MimeTypes.AUDIO_AAC)
        }

        transformerBuilder.addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                if (gen != jobGeneration.get()) return
                stopProgressPolling()
                activeTransformer = null
                val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(1L)
                engineScope.launch {
                    val outSize = outFile.length().coerceAtLeast(0L)
                    val outMeta = inspectOutputDimensions(outFile)
                    val finalW = if (outMeta.first > 0) outMeta.first else outW
                    val finalH = if (outMeta.second > 0) outMeta.second else outH
                    val finalDur = if (exportResult.durationMs > 0L) exportResult.durationMs else meta.durationMs
                    registerOutputInGallery(outFile, finalDur)

                    if (gen == jobGeneration.get()) {
                        _state.value = CompressionState.Completed(
                            VideoCompressionResult(
                                originalUri = meta.uri,
                                originalSizeBytes = meta.sizeBytes,
                                originalWidth = meta.width,
                                originalHeight = meta.height,
                                originalDurationMs = meta.durationMs,
                                compressedPath = outFile.absolutePath,
                                compressedFileName = outFile.name,
                                compressedSizeBytes = outSize,
                                compressedWidth = finalW,
                                compressedHeight = finalH,
                                compressedDurationMs = finalDur,
                                codecUsed = codecLabel,
                                savedPercent = computeSavedPercent(meta.sizeBytes, outSize),
                                elapsedSeconds = elapsedSec,
                                audioRemoved = request.muteAudio || !meta.hasAudio,
                                fallbackNote = fallbackNote
                            )
                        )
                    }
                }
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                if (gen != jobGeneration.get()) return
                stopProgressPolling()
                activeTransformer = null
                outFile.delete()

                if (useHevc && allowHevcFallback) {
                    mainHandler.post {
                        if (gen != jobGeneration.get()) return@post
                        startCompressionInternal(
                            gen = gen,
                            meta = meta,
                            request = request,
                            useHevc = false,
                            allowHevcFallback = false,
                            startedAtMs = startedAtMs,
                            fallbackNote = "HEVC encoder failed on this device, automatically saved as H.264."
                        )
                    }
                    return
                }

                _state.value = CompressionState.Failed(
                    exportException.localizedMessage ?: "Compression failed (${exportException.errorCodeName})"
                )
            }
        })

        mainHandler.post {
            if (gen != jobGeneration.get()) return@post
            runCatching {
                val transformer = transformerBuilder.build()
                activeTransformer = transformer
                transformer.start(editedBuilder.build(), outFile.absolutePath)
                startProgressPolling(transformer, codecLabel, gen, startedAtMs, audioBps)
            }.onFailure { err ->
                outFile.delete()
                if (useHevc && allowHevcFallback) {
                    startCompressionInternal(
                        gen = gen,
                        meta = meta,
                        request = request,
                        useHevc = false,
                        allowHevcFallback = false,
                        startedAtMs = startedAtMs,
                        fallbackNote = "HEVC unavailable, automatically saved as H.264."
                    )
                } else if (gen == jobGeneration.get()) {
                    _state.value = CompressionState.Failed(err.localizedMessage ?: "Could not start video compressor.")
                }
            }
        }
    }

    fun cancelCompression() {
        jobGeneration.incrementAndGet()
        cancelTransformerSilently()
        _state.value = CompressionState.Failed("Compression cancelled.")
    }

    suspend fun saveToPublicGallery(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            check(file.exists() && file.length() > 0L) { "Compressed file not found." }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VDPlayer")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val destUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create gallery entry.")
                try {
                    resolver.openOutputStream(destUri)?.use { out ->
                        file.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Could not open gallery output stream.")
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(destUri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(destUri, null, null)
                    throw e
                }
                "Saved to Movies/VDPlayer/${file.name}"
            } else {
                "Saved at ${file.absolutePath}"
            }
        }
    }

    fun openVideo(path: String) {
        val file = File(path)
        if (!file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/mp4")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareVideo(path: String) {
        val file = File(path)
        if (!file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun startProgressPolling(
        transformer: Transformer,
        codecLabel: String,
        gen: Int,
        startedAtMs: Long,
        @Suppress("UNUSED_PARAMETER") audioBps: Int
    ) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                if (gen != jobGeneration.get() || activeTransformer !== transformer) return
                val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)
                val progressState = transformer.getProgress(holder)
                when (progressState) {
                    Transformer.PROGRESS_STATE_AVAILABLE -> {
                        val pct = holder.progress.coerceIn(1, 99)
                        val eta = if (pct >= 3 && elapsedSec >= 1L) {
                            ((elapsedSec * (100 - pct)) / pct).coerceAtLeast(1L)
                        } else {
                            null
                        }
                        _state.value = CompressionState.Compressing(
                            label = "Compressing with $codecLabel…",
                            progressPercent = pct,
                            elapsedSeconds = elapsedSec,
                            etaSeconds = eta,
                            indeterminate = false
                        )
                    }
                    Transformer.PROGRESS_STATE_WAITING_FOR_AVAILABILITY,
                    Transformer.PROGRESS_STATE_UNAVAILABLE -> {
                        _state.value = CompressionState.Compressing(
                            label = "Encoding with $codecLabel…",
                            progressPercent = 0,
                            elapsedSeconds = elapsedSec,
                            etaSeconds = null,
                            indeterminate = true
                        )
                    }
                }
                if (progressState != Transformer.PROGRESS_STATE_NOT_STARTED && activeTransformer === transformer) {
                    mainHandler.postDelayed(this, 350L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 350L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun cancelTransformerSilently() {
        stopProgressPolling()
        val old = activeTransformer
        activeTransformer = null
        if (old != null) {
            mainHandler.post { runCatching { old.cancel() } }
        }
    }

    private fun inspectOutputDimensions(file: File): Pair<Int, Int> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) h to w else w to h
        } catch (_: Exception) {
            0 to 0
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun hasHardwareEncoder(mimeType: String): Boolean {
        return runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            }
        }.getOrDefault(false)
    }

    private suspend fun registerOutputInGallery(file: File, durationMs: Long) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
        galleryDao.insertMedia(
            DownloadedMediaEntity(
                title = file.nameWithoutExtension,
                fileName = file.name,
                filePath = file.absolutePath,
                contentUri = uri,
                mediaType = "VIDEO",
                mimeType = "video/mp4",
                sizeBytes = file.length(),
                durationMs = durationMs
            )
        )
    }

    companion object {
        const val DEFAULT_AUDIO_BITRATE_BPS = 96_000
        const val MIN_VIDEO_BITRATE_BPS = 150_000
        const val MAX_VIDEO_BITRATE_BPS = 16_000_000

        /**
         * Scales dimensions proportionally so the shorter edge never exceeds [targetShortSide].
         * If [targetShortSide] <= 0 or the video is already smaller, returns original even dimensions.
         * Handles portrait videos like 720x1612 cleanly (keeps 720x1612 for 720p target!).
         */
        fun computeScaledDimensions(origW: Int, origH: Int, targetShortSide: Int): Pair<Int, Int> {
            if (origW <= 0 || origH <= 0) return 0 to 0
            val evenOrigW = (origW / 2) * 2
            val evenOrigH = (origH / 2) * 2
            if (targetShortSide <= 0) return evenOrigW.coerceAtLeast(2) to evenOrigH.coerceAtLeast(2)

            val shortSide = minOf(origW, origH)
            if (shortSide <= targetShortSide) {
                return evenOrigW.coerceAtLeast(2) to evenOrigH.coerceAtLeast(2)
            }
            val scale = targetShortSide.toDouble() / shortSide.toDouble()
            val scaledW = ((origW * scale).roundToInt() / 2) * 2
            val scaledH = ((origH * scale).roundToInt() / 2) * 2
            return scaledW.coerceAtLeast(2) to scaledH.coerceAtLeast(2)
        }

        /**
         * Computes a realistic target H.264 bitrate (bps) based on pixel count, quality factor,
         * source bitrate ceiling, and optional target file size limit.
         */
        fun calculateTargetVideoBitrateBps(
            preset: CompressionPreset,
            width: Int,
            height: Int,
            durationMs: Long,
            sourceBitrateBps: Long,
            customQualityFactor: Float,
            targetMaxMb: Float?,
            muteAudio: Boolean
        ): Int {
            val factor = customQualityFactor.coerceIn(0.10f, 1.00f)
            val pixels = (width.toLong() * height.toLong()).coerceAtLeast(320L * 240L)
            // Tuned bits-per-pixel curve for modern encoders:
            // factor 0.10 -> 0.017 bpp (~0.33 Mbps 720p HEVC), 0.22 -> 0.027 bpp (~0.98 Mbps 1080p HEVC),
            // 0.35 -> 0.039 bpp, 0.65 -> 0.065 bpp, 1.00 -> 0.096 bpp.
            val bpp = 0.008 + (factor * 0.088)
            val pixelBasedBps = (pixels * 30.0 * bpp).toLong()

            val effectiveMaxMb = targetMaxMb ?: if (preset == CompressionPreset.SOCIAL_25MB) preset.targetMaxMb else null
            val sizeCapBps = if (effectiveMaxMb != null && effectiveMaxMb > 1f && durationMs > 1000L) {
                val totalTargetBits = (effectiveMaxMb * 0.90f * 1024f * 1024f * 8f).toLong()
                val totalBps = (totalTargetBits * 1000L) / durationMs
                val audioBps = if (muteAudio) 0L else DEFAULT_AUDIO_BITRATE_BPS.toLong()
                (totalBps - audioBps).coerceAtLeast(MIN_VIDEO_BITRATE_BPS.toLong())
            } else {
                Long.MAX_VALUE
            }

            // Full 100% quality preserves up to 98% of source bitrate; lower qualities compress aggressively.
            val sourceCapBps = if (sourceBitrateBps > 400_000L) {
                val ratio = when {
                    factor >= 0.95f -> 0.98
                    factor >= 0.65f -> 0.72
                    factor >= 0.35f -> 0.48
                    factor >= 0.20f -> 0.28
                    else -> 0.18
                }
                (sourceBitrateBps * ratio).toLong()
            } else {
                MAX_VIDEO_BITRATE_BPS.toLong()
            }

            val raw = minOf(pixelBasedBps, sizeCapBps, sourceCapBps)
            return raw.coerceIn(MIN_VIDEO_BITRATE_BPS.toLong(), MAX_VIDEO_BITRATE_BPS.toLong()).toInt()
        }

        fun estimateCompressedBytes(
            videoBitrateBps: Int,
            audioBitrateBps: Int,
            durationMs: Long
        ): Long {
            if (durationMs <= 0L) return 0L
            val totalBps = (videoBitrateBps.coerceAtLeast(0) + audioBitrateBps.coerceAtLeast(0)).toLong()
            // +3% container overhead for MP4 atoms/moov box.
            val bytes = ((totalBps * durationMs) / 8000L) * 103L / 100L
            return bytes.coerceAtLeast(0L)
        }

        fun computeSavedPercent(originalBytes: Long, compressedBytes: Long): Int {
            if (originalBytes <= 0L || compressedBytes <= 0L || compressedBytes >= originalBytes) return 0
            return (((originalBytes - compressedBytes) * 100L) / originalBytes).toInt().coerceIn(0, 99)
        }
    }
}
