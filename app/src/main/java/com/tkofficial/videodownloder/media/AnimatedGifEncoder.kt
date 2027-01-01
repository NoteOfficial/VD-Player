package com.tkofficial.videodownloder.media

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import java.io.OutputStream

/**
 * Pure-Kotlin Animated GIF89a encoder with 3-3-2 global color table and GIF LZW compression.
 * Produces real looping animated .gif files compatible with Android Gallery, browsers, and social apps
 * without any native/external dependencies.
 */
object AnimatedGifEncoder {

    fun encode(
        frames: List<Bitmap>,
        delayMs: Int = 450,
        out: OutputStream
    ) {
        require(frames.isNotEmpty()) { "At least one frame is required to build a GIF." }
        val width = frames.first().width.coerceIn(16, 720)
        val height = frames.first().height.coerceIn(16, 720)
        val delayCs = (delayMs / 10).coerceIn(2, 600) // centiseconds

        // Header: GIF89a
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // Logical Screen Descriptor (Global Color Table flag = 1, 8-bit color resolution, size = 7 -> 256 colors)
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0xF7) // 1 111 0 111
        out.write(0)    // background color index
        out.write(0)    // pixel aspect ratio

        // Uniform 256-color RGB 3-3-2 Global Color Table
        for (i in 0 until 256) {
            val r = ((i shr 5) and 0x07) * 255 / 7
            val g = ((i shr 2) and 0x07) * 255 / 7
            val b = (i and 0x03) * 255 / 3
            out.write(r)
            out.write(g)
            out.write(b)
        }

        // Netscape 2.0 Application Extension for infinite looping
        out.write(0x21)
        out.write(0xFF)
        out.write(11)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(3)
        out.write(1)
        writeShortLE(out, 0) // loop count 0 = infinite
        out.write(0)

        val pixels = IntArray(width * height)
        val indexed = ByteArray(width * height)

        for (src in frames) {
            val scaled = if (src.width == width && src.height == height) {
                src
            } else {
                Bitmap.createScaledBitmap(src, width, height, true)
            }
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            if (scaled !== src) scaled.recycle()

            for (p in pixels.indices) {
                val c = pixels[p]
                val r = (Color.red(c) shr 5) and 0x07
                val g = (Color.green(c) shr 5) and 0x07
                val b = (Color.blue(c) shr 6) and 0x03
                indexed[p] = ((r shl 5) or (g shl 2) or b).toByte()
            }

            // Graphic Control Extension
            out.write(0x21)
            out.write(0xF9)
            out.write(4)
            out.write(0x04) // disposal: do not dispose
            writeShortLE(out, delayCs)
            out.write(0)    // transparent color index
            out.write(0)    // terminator

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0) // left
            writeShortLE(out, 0) // top
            writeShortLE(out, width)
            writeShortLE(out, height)
            out.write(0) // use global color table

            // LZW Minimum Code Size = 8
            out.write(8)
            val lzwData = lzwEncode(indexed, minCodeSize = 8)
            var offset = 0
            while (offset < lzwData.size) {
                val blockSize = minOf(255, lzwData.size - offset)
                out.write(blockSize)
                out.write(lzwData, offset, blockSize)
                offset += blockSize
            }
            out.write(0) // block terminator
        }

        // GIF Trailer
        out.write(0x3B)
        out.flush()
    }

    private fun writeShortLE(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }

    /** Standard variable-length GIF LZW compressor (max 12-bit codes, 4096 table). */
    private fun lzwEncode(data: ByteArray, minCodeSize: Int): ByteArray {
        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var nextCode = eofCode + 1
        val maxCode = 4096

        val out = ByteArrayOutputStream(data.size / 2 + 64)
        var bitBuf = 0
        var bitCount = 0

        fun emit(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                out.write(bitBuf and 0xFF)
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        val table = HashMap<Int, Int>(4096)
        emit(clearCode)

        if (data.isEmpty()) {
            emit(eofCode)
            if (bitCount > 0) out.write(bitBuf and 0xFF)
            return out.toByteArray()
        }

        var prefix = data[0].toInt() and 0xFF
        for (i in 1 until data.size) {
            val k = data[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val existing = table[key]
            if (existing != null) {
                prefix = existing
            } else {
                emit(prefix)
                if (nextCode < maxCode) {
                    table[key] = nextCode++
                    if (nextCode > (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    emit(clearCode)
                    table.clear()
                    codeSize = minCodeSize + 1
                    nextCode = eofCode + 1
                }
                prefix = k
            }
        }
        emit(prefix)
        emit(eofCode)
        if (bitCount > 0) out.write(bitBuf and 0xFF)
        return out.toByteArray()
    }
}
