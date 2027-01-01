package com.tkofficial.videodownloder.engine

import android.content.Context
import android.os.StatFs
import java.io.File

/**
 * Storage preflight helper enforcing safe free-space headroom before downloads
 * and providing app-private staging storage for the VIP API pipeline.
 */
object StoragePreflight {

    private const val HEADROOM_MULTIPLIER = 1.15
    private const val MIN_BUFFER_BYTES = 20L * 1024L * 1024L
    private const val MAX_EXTRA_HEADROOM_BYTES = 500L * 1024L * 1024L

    fun getStagingDir(context: Context): File =
        File(context.cacheDir, "engine_staging").apply { if (!exists()) mkdirs() }

    fun getAvailableBytes(dir: File): Long = runCatching {
        if (!dir.exists()) dir.mkdirs()
        StatFs(dir.absolutePath).availableBytes
    }.getOrDefault(Long.MAX_VALUE)

    fun requiredBytesWithHeadroom(estimatedBytes: Long): Long {
        if (estimatedBytes <= 0L) return MIN_BUFFER_BYTES
        val extra = (estimatedBytes * (HEADROOM_MULTIPLIER - 1.0)).toLong()
            .coerceIn(MIN_BUFFER_BYTES, MAX_EXTRA_HEADROOM_BYTES)
        return estimatedBytes + extra
    }

    fun hasEnoughSpace(dir: File, estimatedBytes: Long): Boolean {
        val available = getAvailableBytes(dir)
        return available >= requiredBytesWithHeadroom(estimatedBytes)
    }

    fun cleanStagingCache(context: Context): Long {
        val dir = File(context.cacheDir, "engine_staging")
        if (!dir.exists()) return 0L
        var freed = 0L
        dir.walkBottomUp().forEach { f ->
            if (f != dir) {
                val sz = if (f.isFile) f.length() else 0L
                if (f.delete()) freed += sz
            }
        }
        return freed
    }
}
