package com.tkofficial.videodownloder.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.media.MediaCodecList
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.webkit.MimeTypeMap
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
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger

data class MediaInfoSnapshot(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L,
    val bitrate: Int = 0
)

sealed interface StudioJobState {
    data object Idle : StudioJobState
    data class Processing(val label: String, val progressPercent: Int, val indeterminate: Boolean = false) : StudioJobState
    data class Completed(val outputPath: String, val outputSizeBytes: Long, val message: String) : StudioJobState
    data class Failed(val error: String) : StudioJobState
}

@OptIn(UnstableApi::class)
class MediaStudioEngine(
    private val context: Context,
    private val galleryDao: GalleryDao
) {
    private val _jobState = MutableStateFlow<StudioJobState>(StudioJobState.Idle)
    val jobState: StateFlow<StudioJobState> = _jobState.asStateFlow()

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeTransformer: Transformer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null
    private val jobGeneration = AtomicInteger(0)

    fun resetState() {
        jobGeneration.incrementAndGet()
        cancelTransformerSilently()
        _jobState.value = StudioJobState.Idle
    }

    suspend fun inspectMedia(uri: Uri): MediaInfoSnapshot = withContext(Dispatchers.IO) {
        val name = FormatUtils.getFileNameFromUri(context, uri)
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        var size = 0L
        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                size = afd.length.coerceAtLeast(0L)
            }
        }
        if (size <= 0L) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)
                    ?.use { c ->
                        if (c.moveToFirst()) size = c.getLong(0).coerceAtLeast(0L)
                    }
            }
        }

        if (mime.startsWith("image/")) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            }
            val exif = readExifRotationDegrees(uri)
            val w = if (exif == 90f || exif == 270f) opts.outHeight else opts.outWidth
            val h = if (exif == 90f || exif == 270f) opts.outWidth else opts.outHeight
            return@withContext MediaInfoSnapshot(
                fileName = name,
                mimeType = mime,
                sizeBytes = size,
                width = w.coerceAtLeast(0),
                height = h.coerceAtLeast(0)
            )
        }

        var w = 0
        var h = 0
        var rot = 0
        var dur = 0L
        var bitrate = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        val displayW = if (rot == 90 || rot == 270) h else w
        val displayH = if (rot == 90 || rot == 270) w else h
        MediaInfoSnapshot(name, mime, size, displayW, displayH, dur, bitrate)
    }

    suspend fun processImage(
        uri: Uri,
        targetFormat: String, // JPEG, PNG, WEBP
        quality: Int,
        targetWidth: Int?,
        targetHeight: Int?,
        rotateDegrees: Float = 0f,
        flipHorizontal: Boolean = false,
        grayscale: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val gen = jobGeneration.incrementAndGet()
        _jobState.value = StudioJobState.Processing("Decoding & orienting image…", 20)
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxDim = maxOf(targetWidth ?: 4096, targetHeight ?: 4096).coerceIn(512, 8192)
            var inSample = 1
            if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
                while ((boundsOpts.outWidth / inSample) > maxDim * 2 || (boundsOpts.outHeight / inSample) > maxDim * 2) {
                    inSample *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = inSample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            var current = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: error("Unable to decode selected image.")

            // Apply EXIF orientation + user flip & rotate cleanly
            val exifRot = readExifRotationDegrees(uri)
            val totalRot = (exifRot + rotateDegrees) % 360f
            if (totalRot != 0f || flipHorizontal) {
                val matrix = Matrix().apply {
                    if (flipHorizontal) postScale(-1f, 1f, current.width / 2f, current.height / 2f)
                    if (totalRot != 0f) postRotate(totalRot)
                }
                val transformed = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
                if (transformed !== current) {
                    current.recycle()
                    current = transformed
                }
            }

            // Aspect-preserving resize when only one dimension is provided
            val outW: Int
            val outH: Int
            if (targetWidth != null && targetWidth > 0 && targetHeight != null && targetHeight > 0) {
                outW = targetWidth.coerceAtMost(8192)
                outH = targetHeight.coerceAtMost(8192)
            } else if (targetWidth != null && targetWidth > 0 && current.width > 0) {
                outW = targetWidth.coerceAtMost(8192)
                outH = ((current.height.toFloat() / current.width.toFloat()) * outW).toInt().coerceAtLeast(1)
            } else if (targetHeight != null && targetHeight > 0 && current.height > 0) {
                outH = targetHeight.coerceAtMost(8192)
                outW = ((current.width.toFloat() / current.height.toFloat()) * outH).toInt().coerceAtLeast(1)
            } else {
                outW = current.width
                outH = current.height
            }

            if (outW != current.width || outH != current.height) {
                val scaled = Bitmap.createScaledBitmap(current, outW, outH, true)
                if (scaled !== current) {
                    current.recycle()
                    current = scaled
                }
            }

            // Grayscale filter
            if (grayscale) {
                val grayBmp = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(grayBmp)
                val paint = Paint().apply {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                }
                canvas.drawBitmap(current, 0f, 0f, paint)
                current.recycle()
                current = grayBmp
            }

            if (gen != jobGeneration.get()) {
                current.recycle()
                return@withContext
            }

            _jobState.value = StudioJobState.Processing("Encoding $targetFormat…", 72)

            val ext = when (targetFormat.uppercase()) {
                "PNG" -> "png"
                "WEBP" -> "webp"
                else -> "jpg"
            }
            val compressFormat = when (targetFormat.uppercase()) {
                "PNG" -> Bitmap.CompressFormat.PNG
                "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                else -> Bitmap.CompressFormat.JPEG
            }

            val baseName = FormatUtils.getFileNameFromUri(context, uri).substringBeforeLast('.').ifBlank { "image" }
            val outDir = FormatUtils.getAppSubDir(context, MediaCategory.IMAGE)
            val outFile = FormatUtils.resolveUniqueFile(outDir, FormatUtils.sanitizeFileName("${baseName}_studio.$ext", ext))

            FileOutputStream(outFile).use { fos ->
                current.compress(compressFormat, quality.coerceIn(10, 100), fos)
                fos.flush()
            }
            current.recycle()

            val mime = when (ext) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }
            registerOutputInGallery(outFile, "PHOTO", mime, 0L)
            if (gen == jobGeneration.get()) {
                _jobState.value = StudioJobState.Completed(
                    outputPath = outFile.absolutePath,
                    outputSizeBytes = outFile.length(),
                    message = "Saved ${outFile.name} (${outW}×${outH}, ${FormatUtils.formatBytes(outFile.length())})"
                )
            }
        }.onFailure { err ->
            if (gen == jobGeneration.get()) {
                _jobState.value = StudioJobState.Failed(err.localizedMessage ?: "Image processing failed.")
            }
        }
    }

    suspend fun extractVideoFrame(uri: Uri, positionMs: Long = 1000L) = withContext(Dispatchers.IO) {
        val gen = jobGeneration.incrementAndGet()
        _jobState.value = StudioJobState.Processing("Capturing video frame…", 35)
        val retriever = MediaMetadataRetriever()
        runCatching {
            try {
                retriever.setDataSource(context, uri)
                val frame = retriever.getFrameAtTime(positionMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                    ?: retriever.getFrameAtTime(positionMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                checkNotNull(frame) { "Could not capture frame from this video." }

                val baseName = FormatUtils.getFileNameFromUri(context, uri).substringBeforeLast('.').ifBlank { "video" }
                val outDir = FormatUtils.getAppSubDir(context, MediaCategory.IMAGE)
                val outFile = FormatUtils.resolveUniqueFile(outDir, FormatUtils.sanitizeFileName("${baseName}_frame.png", "png"))
                FileOutputStream(outFile).use { fos ->
                    frame.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    fos.flush()
                }
                val w = frame.width
                val h = frame.height
                frame.recycle()

                registerOutputInGallery(outFile, "PHOTO", "image/png", 0L)
                if (gen == jobGeneration.get()) {
                    _jobState.value = StudioJobState.Completed(
                        outputPath = outFile.absolutePath,
                        outputSizeBytes = outFile.length(),
                        message = "Captured ${outFile.name} (${w}×${h}, ${FormatUtils.formatBytes(outFile.length())})"
                    )
                }
            } finally {
                runCatching { retriever.release() }
            }
        }.onFailure { err ->
            if (gen == jobGeneration.get()) {
                _jobState.value = StudioJobState.Failed(err.localizedMessage ?: "Frame capture failed.")
            }
        }
    }

    suspend fun createGifFromImages(uris: List<Uri>, delayMs: Int = 450, maxSidePx: Int = 480) = withContext(Dispatchers.IO) {
        if (uris.size < 2) {
            _jobState.value = StudioJobState.Failed("Select at least 2 photos to create an animated GIF.")
            return@withContext
        }
        val gen = jobGeneration.incrementAndGet()
        _jobState.value = StudioJobState.Processing("Loading ${uris.size} frames…", 15)
        val decoded = mutableListOf<Bitmap>()
        runCatching {
            val capped = uris.take(16)
            capped.forEachIndexed { idx, uri ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    while ((bounds.outWidth / sample) > maxSidePx * 2 || (bounds.outHeight / sample) > maxSidePx * 2) {
                        sample *= 2
                    }
                }
                var bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: error("Failed to decode image #${idx + 1}")

                // Respect EXIF rotation in GIF frames too
                val exifRot = readExifRotationDegrees(uri)
                if (exifRot != 0f) {
                    val m = Matrix().apply { postRotate(exifRot) }
                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                    if (rotated !== bmp) {
                        bmp.recycle()
                        bmp = rotated
                    }
                }

                val scale = minOf(maxSidePx.toFloat() / maxOf(1, bmp.width), maxSidePx.toFloat() / maxOf(1, bmp.height), 1f)
                val tw = (bmp.width * scale).toInt().coerceAtLeast(32)
                val th = (bmp.height * scale).toInt().coerceAtLeast(32)
                val resized = Bitmap.createScaledBitmap(bmp, tw, th, true)
                if (resized !== bmp) bmp.recycle()
                decoded.add(resized)
                if (gen == jobGeneration.get()) {
                    _jobState.value = StudioJobState.Processing(
                        "Preparing frame ${idx + 1}/${capped.size}…",
                        15 + ((idx + 1) * 45 / capped.size)
                    )
                }
            }

            if (gen != jobGeneration.get()) return@runCatching
            _jobState.value = StudioJobState.Processing("Encoding animated GIF…", 70)
            val outDir = FormatUtils.getAppSubDir(context, MediaCategory.IMAGE)
            val outFile = FormatUtils.resolveUniqueFile(outDir, "vd_anim_${System.currentTimeMillis()}.gif")
            FileOutputStream(outFile).use { fos ->
                AnimatedGifEncoder.encode(decoded, delayMs = delayMs, out = fos)
                fos.flush()
            }
            registerOutputInGallery(outFile, "PHOTO", "image/gif", 0L)
            if (gen == jobGeneration.get()) {
                _jobState.value = StudioJobState.Completed(
                    outputPath = outFile.absolutePath,
                    outputSizeBytes = outFile.length(),
                    message = "Created GIF ${outFile.name} (${decoded.size} frames, ${FormatUtils.formatBytes(outFile.length())})"
                )
            }
        }.onFailure { err ->
            if (gen == jobGeneration.get()) {
                _jobState.value = StudioJobState.Failed(err.localizedMessage ?: "GIF encoding failed.")
            }
        }
        decoded.forEach { if (!it.isRecycled) it.recycle() }
    }

    @OptIn(UnstableApi::class)
    fun transformMedia(
        uri: Uri,
        mode: String, // VIDEO_COMPRESS, VIDEO_HEVC, VIDEO_TRIM, VIDEO_MUTE, EXTRACT_AUDIO, AUDIO_CONVERT
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        targetHeight: Int = 720,
        sourceDurationMs: Long = 0L
    ) {
        val gen = jobGeneration.incrementAndGet()
        cancelTransformerSilently()
        _jobState.value = StudioJobState.Processing("Initializing Media3 engine…", 5, indeterminate = true)

        val isAudioOnly = mode == "EXTRACT_AUDIO" || mode == "AUDIO_CONVERT"
        val outCat = if (isAudioOnly) MediaCategory.AUDIO else MediaCategory.VIDEO
        val ext = if (isAudioOnly) "m4a" else "mp4"
        val baseName = FormatUtils.getFileNameFromUri(context, uri).substringBeforeLast('.').ifBlank { "media" }
        val outDir = FormatUtils.getAppSubDir(context, outCat)
        val outFile = FormatUtils.resolveUniqueFile(outDir, FormatUtils.sanitizeFileName("${baseName}_${mode.lowercase()}.$ext", ext))

        val effectiveTrimEnd = if (sourceDurationMs > 0L && trimEndMs > sourceDurationMs) {
            sourceDurationMs
        } else {
            trimEndMs
        }

        val mediaItemBuilder = MediaItem.Builder().setUri(uri)
        if (effectiveTrimEnd > trimStartMs && trimStartMs >= 0L) {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(trimStartMs)
                    .setEndPositionMs(effectiveTrimEnd)
                    .build()
            )
        }

        val editedBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
        when {
            isAudioOnly -> editedBuilder.setRemoveVideo(true)
            mode == "VIDEO_MUTE" -> editedBuilder.setRemoveAudio(true)
            mode == "VIDEO_COMPRESS" -> editedBuilder.setEffects(
                Effects(emptyList(), listOf(Presentation.createForHeight(targetHeight.coerceIn(360, 1080))))
            )
        }

        val wantsHevc = mode == "VIDEO_HEVC"
        val hevcSupported = wantsHevc && hasHardwareEncoder(MimeTypes.VIDEO_H265)
        val actualVideoMime = when {
            hevcSupported -> MimeTypes.VIDEO_H265
            wantsHevc || mode == "VIDEO_COMPRESS" -> MimeTypes.VIDEO_H264
            else -> null
        }

        val transformerBuilder = Transformer.Builder(context)
        if (actualVideoMime != null) {
            transformerBuilder.setVideoMimeType(actualVideoMime)
            if (mode == "VIDEO_COMPRESS" || wantsHevc) {
                val targetBps = when (targetHeight) {
                    in 0..480 -> 900_000
                    in 481..720 -> 1_800_000
                    else -> 3_500_000
                }
                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(targetBps)
                            .build()
                    )
                    .setEnableFallback(true)
                    .build()
                transformerBuilder.setEncoderFactory(encoderFactory)
            }
        }
        if (isAudioOnly) {
            transformerBuilder.setAudioMimeType(MimeTypes.AUDIO_AAC)
        }

        val startMs = System.currentTimeMillis()
        transformerBuilder.addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                if (gen != jobGeneration.get()) return
                stopProgressPolling()
                activeTransformer = null
                val galleryType = if (isAudioOnly) "AUDIO" else "VIDEO"
                val mime = if (isAudioOnly) "audio/mp4" else "video/mp4"
                val note = if (wantsHevc && !hevcSupported) " (saved as H.264 — device lacks HEVC encoder)" else ""
                engineScope.launch {
                    registerOutputInGallery(outFile, galleryType, mime, exportResult.durationMs.coerceAtLeast(0L))
                    if (gen == jobGeneration.get()) {
                        _jobState.value = StudioJobState.Completed(
                            outputPath = outFile.absolutePath,
                            outputSizeBytes = outFile.length(),
                            message = "Exported ${outFile.name} (${FormatUtils.formatBytes(outFile.length())})$note"
                        )
                    }
                }
            }

            override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                if (gen != jobGeneration.get()) return
                stopProgressPolling()
                activeTransformer = null
                outFile.delete()
                _jobState.value = StudioJobState.Failed(
                    exportException.localizedMessage ?: "Transformation failed (${exportException.errorCodeName})"
                )
            }
        })

        mainHandler.post {
            if (gen != jobGeneration.get()) return@post
            runCatching {
                val transformer = transformerBuilder.build()
                activeTransformer = transformer
                transformer.start(editedBuilder.build(), outFile.absolutePath)
                startProgressPolling(transformer, mode, gen, startMs)
            }.onFailure { err ->
                if (gen == jobGeneration.get()) {
                    _jobState.value = StudioJobState.Failed(err.localizedMessage ?: "Failed to start Media3 Transformer")
                }
            }
        }
    }

    fun openOutputFile(path: String) {
        val file = File(path)
        if (!file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareOutputFile(path: String) {
        val file = File(path)
        if (!file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    @OptIn(UnstableApi::class)
    private fun startProgressPolling(transformer: Transformer, label: String, gen: Int, startedAtMs: Long) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                if (gen != jobGeneration.get() || activeTransformer !== transformer) return
                val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)
                val state = transformer.getProgress(holder)
                when (state) {
                    Transformer.PROGRESS_STATE_AVAILABLE -> {
                        val pct = holder.progress.coerceIn(1, 99)
                        _jobState.value = StudioJobState.Processing(
                            label = "Processing $label • $pct% (${elapsedSec}s)",
                            progressPercent = pct,
                            indeterminate = false
                        )
                    }
                    Transformer.PROGRESS_STATE_WAITING_FOR_AVAILABILITY,
                    Transformer.PROGRESS_STATE_UNAVAILABLE -> {
                        _jobState.value = StudioJobState.Processing(
                            label = "Encoding $label… (${elapsedSec}s)",
                            progressPercent = 0,
                            indeterminate = true
                        )
                    }
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED && activeTransformer === transformer) {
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
            mainHandler.post {
                runCatching { old.cancel() }
            }
        }
    }

    fun cancelTransformation() {
        jobGeneration.incrementAndGet()
        cancelTransformerSilently()
        _jobState.value = StudioJobState.Failed("Cancelled by user")
    }

    private fun readExifRotationDegrees(uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private fun hasHardwareEncoder(mimeType: String): Boolean {
        return runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            }
        }.getOrDefault(false)
    }

    private suspend fun registerOutputInGallery(file: File, mediaType: String, mimeType: String, durationMs: Long) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
        galleryDao.insertMedia(
            DownloadedMediaEntity(
                title = file.nameWithoutExtension,
                fileName = file.name,
                filePath = file.absolutePath,
                contentUri = uri,
                mediaType = mediaType,
                mimeType = mimeType,
                sizeBytes = file.length(),
                durationMs = durationMs
            )
        )
    }
}
