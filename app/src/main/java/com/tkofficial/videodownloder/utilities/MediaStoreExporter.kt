package com.tkofficial.videodownloder.utilities

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.tkofficial.videodownloder.models.MediaCategory
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class ExportedMediaResult(
    val contentUriString: String,
    val publicFilePath: String?
)

/**
 * Exports completed downloaded media files into the device's public MediaStore collections
 * (Movies/VD Player, Pictures/VD Player, Music/VD Player, Downloads/VD Player) so they appear
 * immediately in the system Gallery, Photos, and Music apps without broad storage permissions.
 */
object MediaStoreExporter {

    private const val ALBUM_FOLDER = "VD Player"

    fun exportToPublicGallery(
        context: Context,
        sourceFile: File,
        category: MediaCategory,
        mimeType: String,
        displayName: String = sourceFile.name
    ): ExportedMediaResult? {
        if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() <= 0L) return null
        val safeMime = mimeType.ifBlank {
            when (category) {
                MediaCategory.VIDEO -> "video/mp4"
                MediaCategory.IMAGE -> "image/jpeg"
                MediaCategory.AUDIO -> "audio/mpeg"
                else -> "application/octet-stream"
            }
        }
        val safeName = FormatUtils.sanitizeFileName(displayName, FormatUtils.extensionFromMime(safeMime))

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            exportApi29Plus(context, sourceFile, category, safeMime, safeName)
        } else {
            exportLegacy(context, sourceFile, category, safeMime, safeName)
        }
    }

    private fun exportApi29Plus(
        context: Context,
        sourceFile: File,
        category: MediaCategory,
        mimeType: String,
        displayName: String
    ): ExportedMediaResult? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val (collectionUri, relativePath) = when (category) {
            MediaCategory.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_MOVIES}/$ALBUM_FOLDER"
            MediaCategory.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_PICTURES}/$ALBUM_FOLDER"
            MediaCategory.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_MUSIC}/$ALBUM_FOLDER"
            else -> MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_DOWNLOADS}/$ALBUM_FOLDER"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
            when (category) {
                MediaCategory.VIDEO -> put(MediaStore.Video.Media.TITLE, displayName.substringBeforeLast('.'))
                MediaCategory.IMAGE -> put(MediaStore.Images.Media.TITLE, displayName.substringBeforeLast('.'))
                MediaCategory.AUDIO -> {
                    put(MediaStore.Audio.Media.TITLE, displayName.substringBeforeLast('.'))
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                }
                else -> {}
            }
        }

        val insertedUri: Uri = runCatching { resolver.insert(collectionUri, values) }.getOrNull() ?: return null
        val copied = runCatching {
            val out = resolver.openOutputStream(insertedUri, "w") ?: error("Failed to open MediaStore stream")
            out.use { os ->
                FileInputStream(sourceFile).use { fis ->
                    val buf = ByteArray(64 * 1024)
                    var read: Int
                    while (fis.read(buf).also { read = it } != -1) {
                        os.write(buf, 0, read)
                    }
                    os.flush()
                }
            }
        }.isSuccess

        if (!copied) {
            runCatching { resolver.delete(insertedUri, null, null) }
            return null
        }

        runCatching {
            val readyValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(insertedUri, readyValues, null, null)
        }

        var publicPath: String? = null
        runCatching {
            resolver.query(
                insertedUri,
                arrayOf(MediaStore.MediaColumns.DATA),
                null,
                null,
                null
            )?.use { cursor ->
                val dataIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                if (dataIdx >= 0 && cursor.moveToFirst()) {
                    publicPath = cursor.getString(dataIdx)?.takeIf { it.isNotBlank() }
                }
            }
        }

        if (!publicPath.isNullOrBlank()) {
            runCatching {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(publicPath),
                    arrayOf(mimeType),
                    null
                )
            }
        }

        return ExportedMediaResult(
            contentUriString = insertedUri.toString(),
            publicFilePath = publicPath
        )
    }

    @Suppress("DEPRECATION")
    private fun exportLegacy(
        context: Context,
        sourceFile: File,
        category: MediaCategory,
        mimeType: String,
        displayName: String
    ): ExportedMediaResult? {
        return runCatching {
            val baseType = when (category) {
                MediaCategory.VIDEO -> Environment.DIRECTORY_MOVIES
                MediaCategory.IMAGE -> Environment.DIRECTORY_PICTURES
                MediaCategory.AUDIO -> Environment.DIRECTORY_MUSIC
                else -> Environment.DIRECTORY_DOWNLOADS
            }
            val pubDir = File(Environment.getExternalStoragePublicDirectory(baseType), ALBUM_FOLDER)
            if (!pubDir.exists()) pubDir.mkdirs()
            val destFile = FormatUtils.resolveUniqueFile(pubDir, displayName)
            FileInputStream(sourceFile).use { fis ->
                FileOutputStream(destFile).use { fos ->
                    val buf = ByteArray(64 * 1024)
                    var read: Int
                    while (fis.read(buf).also { read = it } != -1) {
                        fos.write(buf, 0, read)
                    }
                    fos.flush()
                }
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf(mimeType),
                null
            )
            ExportedMediaResult(
                contentUriString = Uri.fromFile(destFile).toString(),
                publicFilePath = destFile.absolutePath
            )
        }.getOrNull()
    }

    /** Deletes a previously exported MediaStore entry cleanly when user deletes the download. */
    fun deleteExportedUri(context: Context, contentUriString: String?) {
        if (contentUriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(contentUriString)
            if (uri.scheme == "content" && uri.authority == "media") {
                context.contentResolver.delete(uri, null, null)
            } else if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                File(uri.path!!).delete()
            }
        }
    }
}
