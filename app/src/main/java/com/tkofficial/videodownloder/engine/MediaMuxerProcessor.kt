package com.tkofficial.videodownloder.engine

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import java.io.File
import java.nio.ByteBuffer

/**
 * Native Android MediaExtractor + MediaMuxer remuxer for MP4-compatible streams
 * (H.264/AVC, HEVC/H.265, MPEG-4 video + AAC/mp4a audio) without needing FFmpeg.
 */
object MediaMuxerProcessor {

    private const val DEFAULT_BUFFER_BYTES = 4 * 1024 * 1024
    private const val MAX_BUFFER_BYTES = 8 * 1024 * 1024

    private val compatibleVideoMimes = setOf("video/avc", "video/hevc", "video/mp4v-es")
    private val compatibleAudioMimes = setOf("audio/mp4a-latm")

    fun isCompatibleVideoMime(mime: String?): Boolean =
        !mime.isNullOrBlank() && mime.lowercase() in compatibleVideoMimes

    fun isCompatibleAudioMime(mime: String?): Boolean =
        !mime.isNullOrBlank() && mime.lowercase() in compatibleAudioMimes

    fun muxVideoAndAudio(
        videoFile: File,
        audioFile: File,
        outputFile: File
    ): Result<File> = runCatching {
        require(videoFile.exists() && videoFile.length() > 0L) { "Missing video track" }
        require(audioFile.exists() && audioFile.length() > 0L) { "Missing audio track" }
        outputFile.parentFile?.mkdirs()

        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            val vIdx = findTrack(videoExtractor, "video/")
                ?: error("FORMAT_UNAVAILABLE: No video track found")
            val aIdx = findTrack(audioExtractor, "audio/")
                ?: error("FORMAT_UNAVAILABLE: No audio track found")

            val vFormat = videoExtractor.getTrackFormat(vIdx)
            val aFormat = audioExtractor.getTrackFormat(aIdx)
            val vMime = vFormat.getString(MediaFormat.KEY_MIME)
            val aMime = aFormat.getString(MediaFormat.KEY_MIME)

            if (!isCompatibleVideoMime(vMime)) {
                error("FORMAT_UNAVAILABLE: Unsupported video codec ($vMime)")
            }
            if (!isCompatibleAudioMime(aMime)) {
                error("FORMAT_UNAVAILABLE: Unsupported audio codec ($aMime)")
            }

            videoExtractor.selectTrack(vIdx)
            audioExtractor.selectTrack(aIdx)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxVideoTrack = muxer.addTrack(vFormat)
            val muxAudioTrack = muxer.addTrack(aFormat)
            muxer.start()

            val maxInput = maxOf(
                vFormat.safeMaxInputSize(),
                aFormat.safeMaxInputSize(),
                DEFAULT_BUFFER_BYTES
            ).coerceAtMost(MAX_BUFFER_BYTES)

            val buffer = ByteBuffer.allocateDirect(maxInput)
            val videoSamples = copyTrack(videoExtractor, muxer, muxVideoTrack, buffer)
            val audioSamples = copyTrack(audioExtractor, muxer, muxAudioTrack, buffer)
            if (videoSamples <= 0) error("FORMAT_UNAVAILABLE: Video track was empty")
            if (audioSamples <= 0) error("FORMAT_UNAVAILABLE: Audio track was empty")

            muxer.stop()
            outputFile
        } catch (t: Throwable) {
            runCatching { if (outputFile.exists()) outputFile.delete() }
            throw t
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun findTrack(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private fun MediaFormat.safeMaxInputSize(): Int =
        runCatching {
            if (containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            else DEFAULT_BUFFER_BYTES
        }.getOrDefault(DEFAULT_BUFFER_BYTES)

    internal fun mapExtractorFlagsToMuxerFlags(sampleFlags: Int): Int {
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED) != 0) {
            error("DRM_PROTECTED: Encrypted media samples cannot be remuxed")
        }
        var muxFlags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            muxFlags = muxFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
        ) {
            muxFlags = muxFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return muxFlags
    }

    private fun copyTrack(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        trackIndex: Int,
        buffer: ByteBuffer
    ): Int {
        val info = MediaCodec.BufferInfo()
        var basePtsUs = -1L
        var lastPtsUs = -1L
        var count = 0
        while (true) {
            buffer.clear()
            val sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) break
            val rawPts = extractor.sampleTime
            var pts = if (rawPts >= 0L) {
                if (basePtsUs < 0L) basePtsUs = rawPts
                (rawPts - basePtsUs).coerceAtLeast(0L)
            } else {
                (lastPtsUs + 1L).coerceAtLeast(0L)
            }
            if (lastPtsUs >= 0L && pts <= lastPtsUs) {
                pts = lastPtsUs + 1L
            }
            lastPtsUs = pts

            info.offset = 0
            info.size = sampleSize
            info.presentationTimeUs = pts
            info.flags = mapExtractorFlagsToMuxerFlags(extractor.sampleFlags)
            muxer.writeSampleData(trackIndex, buffer, info)
            count++
            extractor.advance()
        }
        return count
    }
}
