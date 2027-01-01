package com.tkofficial.videodownloder.repositories

import android.content.Context
import android.net.Uri
import com.tkofficial.videodownloder.data.PreferencesRepository
import com.tkofficial.videodownloder.database.AlbumEntity
import com.tkofficial.videodownloder.database.BackupRecordEntity
import com.tkofficial.videodownloder.database.DownloadDao
import com.tkofficial.videodownloder.database.DownloadHistoryEntity
import com.tkofficial.videodownloder.database.FavoriteEntity
import com.tkofficial.videodownloder.database.GalleryDao
import com.tkofficial.videodownloder.database.PlayerLibraryDao
import com.tkofficial.videodownloder.database.PlaylistEntity
import com.tkofficial.videodownloder.database.SystemDao
import com.tkofficial.videodownloder.models.ThemeConfig
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

import com.tkofficial.videodownloder.database.VaultMetadataEntity
import java.io.File

@Serializable
data class BackupDataPayload(
    val formatVersion: Int = 2,
    val exportedAtMillis: Long,
    val userDisplayName: String,
    val languageTag: String,
    val maxConcurrentDownloads: Int,
    val wifiOnlyDownloads: Boolean,
    val speedLimitKbps: Int,
    val themeConfig: ThemeConfig,
    val historyUrls: List<BackupHistoryDto>,
    val favorites: List<BackupFavoriteDto>,
    val playlists: List<BackupPlaylistDto>,
    val albums: List<String>,
    val vaultManifest: List<BackupVaultMetaDto> = emptyList()
)

@Serializable
data class BackupVaultMetaDto(
    val originalName: String,
    val encryptedFileName: String,
    val mediaType: String,
    val mimeType: String,
    val originalSizeBytes: Long,
    val encryptedSizeBytes: Long,
    val sha256Checksum: String,
    val ivHex: String
)

@Serializable
data class BackupHistoryDto(
    val url: String,
    val title: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
    val platform: String,
    val status: String,
    val timestamp: Long
)

@Serializable
data class BackupFavoriteDto(
    val itemKey: String,
    val itemType: String,
    val title: String,
    val uriOrPath: String
)

@Serializable
data class BackupPlaylistDto(
    val name: String,
    val mediaCategory: String
)

@Serializable
data class BackupEnvelope(
    val payloadJson: String,
    val sha256Checksum: String
)

class BackupRepository(
    private val context: Context,
    private val prefsRepo: PreferencesRepository,
    private val downloadDao: DownloadDao,
    private val galleryDao: GalleryDao,
    private val playerDao: PlayerLibraryDao,
    private val systemDao: SystemDao
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    /**
     * Exports settings, theme, history, favorites, playlists, and album metadata.
     * Raw vault keys, PIN hashes, and API keys are strictly excluded.
     */
    suspend fun exportBackupToUri(destUri: Uri): Result<BackupRecordEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = prefsRepo.settingsFlow.first()
            val history = downloadDao.observeHistory().first().map {
                BackupHistoryDto(it.url, it.title, it.fileName, it.fileSize, it.mimeType, it.platform, it.status, it.timestamp)
            }
            val favorites = playerDao.observeAllFavorites().first().map {
                BackupFavoriteDto(it.itemKey, it.itemType, it.title, it.uriOrPath)
            }
            val playlists = playerDao.observePlaylists().first().map {
                BackupPlaylistDto(it.name, it.mediaCategory)
            }
            val albums = galleryDao.observeAlbums().first().map { it.name }
            val vaultManifest = systemDao.getVaultItemsOnce().map {
                BackupVaultMetaDto(
                    originalName = it.originalName,
                    encryptedFileName = it.encryptedFileName,
                    mediaType = it.mediaType,
                    mimeType = it.mimeType,
                    originalSizeBytes = it.originalSizeBytes,
                    encryptedSizeBytes = it.encryptedSizeBytes,
                    sha256Checksum = it.sha256Checksum,
                    ivHex = it.ivHex
                )
            }

            val payload = BackupDataPayload(
                formatVersion = 2,
                exportedAtMillis = System.currentTimeMillis(),
                userDisplayName = settings.userDisplayName,
                languageTag = settings.language.tag,
                maxConcurrentDownloads = settings.maxConcurrentDownloads,
                wifiOnlyDownloads = settings.wifiOnlyDownloads,
                speedLimitKbps = settings.speedLimitKbps,
                themeConfig = settings.themeConfig,
                historyUrls = history,
                favorites = favorites,
                playlists = playlists,
                albums = albums,
                vaultManifest = vaultManifest
            )

            val payloadJson = json.encodeToString(payload)
            val checksum = FormatUtils.computeBytesSha256(payloadJson.toByteArray(Charsets.UTF_8))
            val envelopeJson = json.encodeToString(BackupEnvelope(payloadJson, checksum))

            context.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(envelopeJson.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open backup destination.")

            val fileName = FormatUtils.getFileNameFromUri(context, destUri)
            val record = BackupRecordEntity(
                fileName = fileName,
                filePath = destUri.toString(),
                itemCount = history.size + favorites.size + playlists.size + albums.size + vaultManifest.size,
                sha256Integrity = checksum
            )
            systemDao.insertBackupRecord(record)
            record
        }
    }

    suspend fun validateAndRestoreBackup(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val maxBytes = 10 * 1024 * 1024
            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        error("Backup file exceeds the 10 MB safety limit.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: error("Unable to read backup file.")

            if (rawBytes.isEmpty()) {
                error("Backup file is empty.")
            }

            val raw = rawBytes.toString(Charsets.UTF_8)
            val envelope = json.decodeFromString<BackupEnvelope>(raw)
            val actualHash = FormatUtils.computeBytesSha256(envelope.payloadJson.toByteArray(Charsets.UTF_8))
            val hashesMatch = java.security.MessageDigest.isEqual(
                actualHash.lowercase().toByteArray(Charsets.UTF_8),
                envelope.sha256Checksum.lowercase().toByteArray(Charsets.UTF_8)
            )
            if (!hashesMatch) {
                error("Backup integrity verification failed (SHA-256 mismatch).")
            }

            val payload = json.decodeFromString<BackupDataPayload>(envelope.payloadJson)
            if (payload.formatVersion !in 1..2) {
                error("Unsupported backup format version (${payload.formatVersion}).")
            }

            prefsRepo.updateSettings { current ->
                current.copy(
                    userDisplayName = payload.userDisplayName,
                    maxConcurrentDownloads = payload.maxConcurrentDownloads.coerceIn(1, 5),
                    wifiOnlyDownloads = payload.wifiOnlyDownloads,
                    speedLimitKbps = payload.speedLimitKbps,
                    themeConfig = payload.themeConfig
                )
            }

            val existingAlbums = galleryDao.observeAlbums().first()
                .map { it.name.trim().lowercase() }
                .toMutableSet()
            var restoredCount = 0

            payload.albums.forEach { rawName ->
                val clean = rawName.trim()
                if (clean.isNotEmpty() && existingAlbums.add(clean.lowercase())) {
                    galleryDao.insertAlbum(AlbumEntity(name = clean))
                    restoredCount++
                }
            }

            payload.favorites.forEach { fav ->
                playerDao.upsertFavorite(
                    FavoriteEntity(
                        itemKey = fav.itemKey,
                        itemType = fav.itemType,
                        title = fav.title,
                        uriOrPath = fav.uriOrPath
                    )
                )
                restoredCount++
            }

            val existingPlaylists = playerDao.observePlaylists().first()
                .map { "${it.name.trim().lowercase()}|${it.mediaCategory.trim().lowercase()}" }
                .toMutableSet()
            payload.playlists.forEach { pl ->
                val key = "${pl.name.trim().lowercase()}|${pl.mediaCategory.trim().lowercase()}"
                if (pl.name.isNotBlank() && existingPlaylists.add(key)) {
                    playerDao.insertPlaylist(PlaylistEntity(name = pl.name.trim(), mediaCategory = pl.mediaCategory))
                    restoredCount++
                }
            }

            val existingHistory = downloadDao.observeHistory().first()
                .map { "${it.url}|${it.timestamp}" }
                .toMutableSet()
            payload.historyUrls.forEach { h ->
                val key = "${h.url}|${h.timestamp}"
                if (h.url.isNotBlank() && existingHistory.add(key)) {
                    downloadDao.insertHistory(
                        DownloadHistoryEntity(
                            url = h.url,
                            title = h.title,
                            fileName = h.fileName,
                            fileSize = h.fileSize,
                            mimeType = h.mimeType,
                            platform = h.platform,
                            status = h.status,
                            timestamp = h.timestamp
                        )
                    )
                    restoredCount++
                }
            }
            val existingVaultNames = systemDao.getVaultItemsOnce()
                .map { it.encryptedFileName }
                .toMutableSet()
            val vaultDir = FormatUtils.getVaultDir(context)
            payload.vaultManifest.forEach { vm ->
                val blob = File(vaultDir, vm.encryptedFileName)
                if (vm.encryptedFileName.endsWith(".vlt") &&
                    !vm.encryptedFileName.contains("..") &&
                    blob.exists() &&
                    blob.length() > 16L &&
                    existingVaultNames.add(vm.encryptedFileName)
                ) {
                    systemDao.insertVaultItem(
                        VaultMetadataEntity(
                            originalName = vm.originalName,
                            encryptedFileName = vm.encryptedFileName,
                            mediaType = vm.mediaType,
                            mimeType = vm.mimeType,
                            originalSizeBytes = vm.originalSizeBytes,
                            encryptedSizeBytes = blob.length(),
                            sha256Checksum = vm.sha256Checksum,
                            ivHex = vm.ivHex
                        )
                    )
                    restoredCount++
                }
            }
            restoredCount
        }
    }
}
