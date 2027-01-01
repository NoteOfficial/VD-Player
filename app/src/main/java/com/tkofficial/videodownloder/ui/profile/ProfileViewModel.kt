package com.tkofficial.videodownloder.ui.profile

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.FileProvider
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.tkofficial.videodownloder.core.DownloaderVaApp
import com.tkofficial.videodownloder.core.LocaleHelper
import com.tkofficial.videodownloder.data.AppSettings
import com.tkofficial.videodownloder.database.AppNotificationEntity
import com.tkofficial.videodownloder.database.BackupRecordEntity
import com.tkofficial.videodownloder.database.VaultMetadataEntity
import com.tkofficial.videodownloder.engine.CookieHealthReport
import com.tkofficial.videodownloder.engine.CookieVault
import com.tkofficial.videodownloder.engine.LogSanitizer
import com.tkofficial.videodownloder.engine.StoragePreflight
import com.tkofficial.videodownloder.models.ApiPlatformSlot
import com.tkofficial.videodownloder.models.AppLanguage
import com.tkofficial.videodownloder.models.DownloaderEngineMode
import com.tkofficial.videodownloder.models.FileEntry
import com.tkofficial.videodownloder.models.IntegrityReport
import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.models.PlatformApiCheckStatus
import com.tkofficial.videodownloder.models.PlatformApiEntry
import com.tkofficial.videodownloder.models.StorageSummary
import com.tkofficial.videodownloder.models.ThemeConfig
import com.tkofficial.videodownloder.network.ApiConfigManager
import com.tkofficial.videodownloder.network.ApiConfigStatus
import com.tkofficial.videodownloder.network.ApiTestResult
import com.tkofficial.videodownloder.network.CustomApiConfig
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DownloaderVaApp
    private val container = app.container
    private val prefsRepo = container.preferencesRepository
    private val securityManager = container.securityManager
    private val vaultRepo = container.vaultRepository
    private val fileRepo = container.fileManagerRepository
    private val backupRepo = container.backupRepository
    private val apiConfigManager = container.apiConfigManager
    private val cookieVault = container.cookieVault
    private val systemDao = container.database.systemDao()

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val settings: StateFlow<AppSettings> = prefsRepo.settingsFlow
        .onEach { loaded ->
            container.currentLanguage = loaded.language
            _isSettingsLoaded.value = true
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AppSettings(themeConfig = prefsRepo.readCachedThemeConfigSync())
        )

    val pinState = prefsRepo.pinStateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, Triple<String?, String?, Pair<Int, Long>>(null, null, 0 to 0L))

    val vaultItems: StateFlow<List<VaultMetadataEntity>> = vaultRepo.vaultItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = systemDao.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backupRecords: StateFlow<List<BackupRecordEntity>> = systemDao.observeBackups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritesCount = container.database.playerLibraryDao().observeAllFavorites()
    val playlistsCount = container.database.playerLibraryDao().observePlaylists()
    val completedDownloadsCount = container.database.downloadDao().observeCompletedCount()
    val totalDownloadedBytes = container.database.downloadDao().observeTotalCompletedBytes()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _decryptedPreviewBytes = MutableStateFlow<Pair<VaultMetadataEntity, ByteArray>?>(null)
    val decryptedPreviewBytes: StateFlow<Pair<VaultMetadataEntity, ByteArray>?> = _decryptedPreviewBytes.asStateFlow()

    private val _decryptedVideoFile = MutableStateFlow<Pair<VaultMetadataEntity, File>?>(null)
    val decryptedVideoFile: StateFlow<Pair<VaultMetadataEntity, File>?> = _decryptedVideoFile.asStateFlow()

    private val _integrityReport = MutableStateFlow<IntegrityReport?>(null)
    val integrityReport: StateFlow<IntegrityReport?> = _integrityReport.asStateFlow()

    private val _currentDir = MutableStateFlow(File(app.filesDir, "VDPlayer"))
    val currentDir: StateFlow<File> = _currentDir.asStateFlow()

    private val _fileEntries = MutableStateFlow<List<FileEntry>>(emptyList())
    val fileEntries: StateFlow<List<FileEntry>> = _fileEntries.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(false)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    private var hasResolvedInitialRoot = false
    private var loadDirJob: Job? = null

    private val _storageSummary = MutableStateFlow<StorageSummary?>(null)
    val storageSummary: StateFlow<StorageSummary?> = _storageSummary.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _apiTestResult = MutableStateFlow<ApiTestResult?>(null)
    val apiTestResult: StateFlow<ApiTestResult?> = _apiTestResult.asStateFlow()

    private val _isTestingApi = MutableStateFlow(false)
    val isTestingApi: StateFlow<Boolean> = _isTestingApi.asStateFlow()

    private val _platformTestStates = MutableStateFlow<Map<ApiPlatformSlot, Boolean>>(emptyMap())
    val platformTestStates: StateFlow<Map<ApiPlatformSlot, Boolean>> = _platformTestStates.asStateFlow()

    private val _isTestingAllApis = MutableStateFlow(false)
    val isTestingAllApis: StateFlow<Boolean> = _isTestingAllApis.asStateFlow()

    private val _backupInProgress = MutableStateFlow(false)
    val backupInProgress: StateFlow<Boolean> = _backupInProgress.asStateFlow()

    private val _cookieHealth = MutableStateFlow(
        CookieHealthReport(0, 0, 0, false, false, false, false, "No active cookies stored")
    )
    val cookieHealth: StateFlow<CookieHealthReport> = _cookieHealth.asStateFlow()

    private val _vaultProfileLabel = MutableStateFlow(CookieVault.DEFAULT_PROFILE_LABEL)
    val vaultProfileLabel: StateFlow<String> = _vaultProfileLabel.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _vaultProfileLabel.value = cookieVault.profileLabel
            _cookieHealth.value = cookieVault.getHealthReport()
        }
    }

    private suspend fun locString(@StringRes resId: Int, vararg args: Any): String {
        val lang = prefsRepo.settingsFlow.first().language
        return LocaleHelper.getLocalizedString(app, lang, resId, *args)
    }

    private fun locStringSync(@StringRes resId: Int, vararg args: Any): String {
        return LocaleHelper.getLocalizedString(app, settings.value.language, resId, *args)
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { prefsRepo.updateSettings(transform) }
    }

    fun saveThemeConfig(config: ThemeConfig, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(themeConfig = config) }
            _statusMessage.value = locString(R.string.msg_theme_saved)
            onDone?.invoke()
        }
    }

    fun resetThemeConfig() {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(themeConfig = ThemeConfig()) }
            _statusMessage.value = locString(R.string.msg_theme_reset)
        }
    }

    fun saveApiConfig(endpoint: String, rawApiKey: String) {
        saveFullApiConfig(
            enabled = endpoint.isNotBlank(),
            primary = endpoint,
            secondary = settings.value.secondaryExtractorEndpoint,
            backup = settings.value.backupExtractorEndpoint,
            version = settings.value.apiVersion,
            rawApiKey = rawApiKey,
            clearStoredKey = false,
            connectTimeoutSec = settings.value.connectTimeoutSeconds,
            requestTimeoutSec = settings.value.requestTimeoutSeconds,
            retryLimit = settings.value.retryLimit
        )
    }

    fun saveFullApiConfig(
        enabled: Boolean,
        primary: String,
        secondary: String,
        backup: String,
        version: String,
        rawApiKey: String,
        clearStoredKey: Boolean,
        connectTimeoutSec: Int,
        requestTimeoutSec: Int,
        retryLimit: Int
    ) {
        viewModelScope.launch {
            val primaryNorm = ApiConfigManager.normalizeEndpointInput(primary)
            val secondaryNorm = ApiConfigManager.normalizeEndpointInput(secondary)
            val backupNorm = ApiConfigManager.normalizeEndpointInput(backup)
            val cleanPrimary = primaryNorm.baseUrl
            val cleanSecondary = secondaryNorm.baseUrl
            val cleanBackup = backupNorm.baseUrl
            val allowHttp = settings.value.allowCleartextHttp
            val nonEmpty = listOf(cleanPrimary, cleanSecondary, cleanBackup).filter { it.isNotBlank() }
            if (nonEmpty.any { !ApiConfigManager.isValidEndpointUrl(it, allowHttp = allowHttp) }) {
                _apiTestResult.value = ApiTestResult(
                    status = ApiConfigStatus.INVALID_CONFIG,
                    message = locString(R.string.api_invalid_url_error)
                )
                _statusMessage.value = locString(R.string.api_invalid_url_error)
                return@launch
            }
            val effectiveRawKey = ApiConfigManager.extractRawApiKey(rawApiKey)
                .ifBlank { primaryNorm.extractedApiKey.orEmpty() }
            val encrypted = withContext(Dispatchers.IO) {
                when {
                    clearStoredKey -> ""
                    effectiveRawKey.isNotBlank() -> securityManager.encryptSecretString(effectiveRawKey)
                    else -> settings.value.encryptedExtractorApiKey
                }
            }
            prefsRepo.updateSettings {
                it.copy(
                    apiEnabled = enabled,
                    customExtractorEndpoint = cleanPrimary,
                    secondaryExtractorEndpoint = cleanSecondary,
                    backupExtractorEndpoint = cleanBackup,
                    apiVersion = version.trim().ifBlank { "v1" },
                    encryptedExtractorApiKey = encrypted,
                    connectTimeoutSeconds = connectTimeoutSec.coerceIn(5, 60),
                    requestTimeoutSeconds = requestTimeoutSec.coerceIn(10, 120),
                    retryLimit = retryLimit.coerceIn(0, 5)
                )
            }
            _apiTestResult.value = null
            _statusMessage.value = locString(R.string.msg_api_saved)
        }
    }

    fun testApiConnection(
        enabled: Boolean,
        primary: String,
        secondary: String,
        backup: String,
        version: String,
        rawApiKey: String,
        connectTimeoutSec: Int,
        requestTimeoutSec: Int,
        retryLimit: Int
    ) {
        viewModelScope.launch {
            _isTestingApi.value = true
            try {
                val primaryNorm = ApiConfigManager.normalizeEndpointInput(primary)
                val secondaryNorm = ApiConfigManager.normalizeEndpointInput(secondary)
                val backupNorm = ApiConfigManager.normalizeEndpointInput(backup)
                val candidate = settings.value.copy(
                    apiEnabled = enabled,
                    customExtractorEndpoint = primaryNorm.baseUrl,
                    secondaryExtractorEndpoint = secondaryNorm.baseUrl,
                    backupExtractorEndpoint = backupNorm.baseUrl,
                    apiVersion = version.trim().ifBlank { "v1" },
                    connectTimeoutSeconds = connectTimeoutSec.coerceIn(5, 60),
                    requestTimeoutSeconds = requestTimeoutSec.coerceIn(10, 120),
                    retryLimit = retryLimit.coerceIn(0, 5)
                )
                val key = withContext(Dispatchers.IO) {
                    ApiConfigManager.extractRawApiKey(rawApiKey)
                        .ifBlank { primaryNorm.extractedApiKey.orEmpty() }
                        .ifBlank {
                            ApiConfigManager.extractRawApiKey(
                                securityManager.decryptSecretString(candidate.encryptedExtractorApiKey)
                            )
                        }
                        .ifBlank {
                            val normDefault = com.tkofficial.videodownloder.network.CustomApiConfig.PRIMARY_ENDPOINT.trimEnd('/')
                            if (primaryNorm.baseUrl.trimEnd('/') == normDefault) {
                                com.tkofficial.videodownloder.network.CustomApiConfig.effectiveApiKey()
                            } else {
                                ""
                            }
                        }
                }
                val result = apiConfigManager.testConnection(candidate, key)
                val safeResult = result.copy(message = ApiConfigManager.maskSecretsInText(result.message))
                _apiTestResult.value = safeResult
                _statusMessage.value = safeResult.message
            } finally {
                _isTestingApi.value = false
            }
        }
    }

    fun savePlatformApi(slot: ApiPlatformSlot, rawInput: String) {
        viewModelScope.launch {
            val trimmed = rawInput.trim()
            if (trimmed.isBlank()) {
                _statusMessage.value = locString(R.string.api_invalid_url_error)
                return@launch
            }
            val currentSettings = prefsRepo.settingsFlow.first()
            val existing = currentSettings.platformApis[slot]
            val looksLikeUrl = trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true)
            val norm = if (looksLikeUrl) ApiConfigManager.normalizeEndpointInput(trimmed) else null
            val targetEndpoint = norm?.baseUrl?.ifBlank { "" } ?: existing?.endpoint.orEmpty()

            if (targetEndpoint.isBlank() ||
                !ApiConfigManager.isValidEndpointUrl(targetEndpoint, allowHttp = currentSettings.allowCleartextHttp)
            ) {
                _statusMessage.value = locString(R.string.api_invalid_url_error)
                return@launch
            }

            val rawKey = if (looksLikeUrl) {
                norm?.extractedApiKey.orEmpty()
            } else {
                ApiConfigManager.extractRawApiKey(trimmed)
            }
            val encryptedKey = withContext(Dispatchers.IO) {
                when {
                    rawKey.isNotBlank() -> runCatching { securityManager.encryptSecretString(rawKey) }.getOrDefault("")
                    else -> existing?.encryptedApiKey.orEmpty()
                }
            }

            val updatedEntry = PlatformApiEntry(
                slot = slot.name,
                enabled = true,
                endpoint = targetEndpoint,
                encryptedApiKey = encryptedKey,
                checkStatus = PlatformApiCheckStatus.UNKNOWN.name,
                lastCheckedAtMs = 0L
            )
            prefsRepo.updateSettings { s ->
                val nextMap = s.platformApis.toMutableMap().apply { put(slot, updatedEntry) }
                if (slot == ApiPlatformSlot.ALL_IN_ONE) {
                    s.copy(
                        apiEnabled = true,
                        customExtractorEndpoint = targetEndpoint,
                        encryptedExtractorApiKey = encryptedKey,
                        platformApis = nextMap
                    )
                } else {
                    s.copy(platformApis = nextMap)
                }
            }
            _statusMessage.value = locString(R.string.api_saved_toast)
        }
    }

    fun clearPlatformApi(slot: ApiPlatformSlot) {
        viewModelScope.launch {
            prefsRepo.updateSettings { s ->
                val nextMap = s.platformApis.toMutableMap().apply { remove(slot) }
                if (slot == ApiPlatformSlot.ALL_IN_ONE) {
                    s.copy(
                        apiEnabled = false,
                        customExtractorEndpoint = "",
                        encryptedExtractorApiKey = "",
                        platformApis = nextMap
                    )
                } else {
                    s.copy(platformApis = nextMap)
                }
            }
            _statusMessage.value = locString(R.string.api_removed_toast)
        }
    }

    fun testPlatformApi(slot: ApiPlatformSlot) {
        viewModelScope.launch {
            if (_platformTestStates.value[slot] == true) return@launch
            _platformTestStates.value = _platformTestStates.value + (slot to true)
            try {
                val ok = runSinglePlatformApiCheck(slot)
                _statusMessage.value = if (ok) {
                    locString(R.string.api_indicator_connected)
                } else {
                    locString(R.string.api_indicator_not_connected)
                }
            } finally {
                _platformTestStates.value = _platformTestStates.value - slot
            }
        }
    }

    fun testAllPlatformApis() {
        viewModelScope.launch {
            if (_isTestingAllApis.value) return@launch
            _isTestingAllApis.value = true
            try {
                val current = prefsRepo.settingsFlow.first()
                val configuredSlots = ApiPlatformSlot.entries.filter { slot ->
                    val entry = current.platformApis[slot]
                    !entry?.endpoint.isNullOrBlank() ||
                        (slot == ApiPlatformSlot.ALL_IN_ONE && current.customExtractorEndpoint.isNotBlank())
                }
                if (configuredSlots.isEmpty()) {
                    _statusMessage.value = locString(R.string.api_indicator_not_connected)
                    return@launch
                }
                var connectedCount = 0
                for (slot in configuredSlots) {
                    _platformTestStates.value = _platformTestStates.value + (slot to true)
                    try {
                        if (runSinglePlatformApiCheck(slot)) connectedCount++
                    } finally {
                        _platformTestStates.value = _platformTestStates.value - slot
                    }
                }
                _statusMessage.value = if (connectedCount > 0) {
                    "${locString(R.string.api_indicator_connected)}: $connectedCount/${configuredSlots.size}"
                } else {
                    locString(R.string.api_indicator_not_connected)
                }
            } finally {
                _isTestingAllApis.value = false
            }
        }
    }

    private suspend fun runSinglePlatformApiCheck(slot: ApiPlatformSlot): Boolean {
        val current = prefsRepo.settingsFlow.first()
        val entry = current.platformApis[slot]
        val endpoint = entry?.endpoint?.takeIf { it.isNotBlank() }
            ?: if (slot == ApiPlatformSlot.ALL_IN_ONE) current.customExtractorEndpoint else ""
        if (endpoint.isBlank()) {
            return false
        }
        val encryptedKey = entry?.encryptedApiKey?.takeIf { it.isNotBlank() }
            ?: if (slot == ApiPlatformSlot.ALL_IN_ONE) current.encryptedExtractorApiKey else ""
        val key = withContext(Dispatchers.IO) {
            val stored = ApiConfigManager.extractRawApiKey(
                runCatching { securityManager.decryptSecretString(encryptedKey) }.getOrDefault("")
            )
            if (stored.isNotBlank()) {
                stored
            } else if (slot == ApiPlatformSlot.ALL_IN_ONE &&
                ApiConfigManager.normalizeEndpointInput(endpoint).baseUrl.trimEnd('/') ==
                CustomApiConfig.PRIMARY_ENDPOINT.trimEnd('/')
            ) {
                CustomApiConfig.effectiveApiKey()
            } else {
                ""
            }
        }
        val candidate = current.copy(
            apiEnabled = true,
            customExtractorEndpoint = endpoint,
            secondaryExtractorEndpoint = "",
            backupExtractorEndpoint = ""
        )
        val result = apiConfigManager.testConnection(candidate, key)
        val connected = result.status == ApiConfigStatus.CONNECTED
        val now = System.currentTimeMillis()
        prefsRepo.updateSettings { s ->
            val prev = s.platformApis[slot] ?: PlatformApiEntry(slot = slot.name, endpoint = endpoint, encryptedApiKey = encryptedKey)
            val nextEntry = prev.copy(
                slot = slot.name,
                enabled = true,
                endpoint = endpoint,
                encryptedApiKey = prev.encryptedApiKey.ifBlank { encryptedKey },
                checkStatus = if (connected) PlatformApiCheckStatus.CONNECTED.name else PlatformApiCheckStatus.FAILED.name,
                lastCheckedAtMs = now
            )
            s.copy(platformApis = s.platformApis + (slot to nextEntry))
        }
        return connected
    }

    fun resetApiConfigToDefaults() {
        viewModelScope.launch {
            val defaults = withContext(Dispatchers.IO) { apiConfigManager.loadDefaultAssetConfig() }
            val defaultEncryptedKey = withContext(Dispatchers.IO) {
                val rawKey = com.tkofficial.videodownloder.network.CustomApiConfig.effectiveApiKey()
                if (rawKey.isNotBlank() && defaults.primaryEndpoint.trimEnd('/') == com.tkofficial.videodownloder.network.CustomApiConfig.PRIMARY_ENDPOINT.trimEnd('/')) {
                    runCatching { securityManager.encryptSecretString(rawKey) }.getOrDefault("")
                } else {
                    ""
                }
            }
            prefsRepo.updateSettings {
                it.copy(
                    apiEnabled = defaults.enabled,
                    customExtractorEndpoint = defaults.primaryEndpoint,
                    secondaryExtractorEndpoint = defaults.secondaryEndpoint,
                    backupExtractorEndpoint = defaults.backupEndpoint,
                    apiVersion = defaults.apiVersion,
                    connectTimeoutSeconds = defaults.connectTimeoutSeconds,
                    requestTimeoutSeconds = defaults.requestTimeoutSeconds,
                    retryLimit = defaults.retryLimit,
                    encryptedExtractorApiKey = defaultEncryptedKey,
                    allowCleartextHttp = it.allowCleartextHttp || com.tkofficial.videodownloder.network.CustomApiConfig.ALLOW_CLEARTEXT_HTTP
                )
            }
            _apiTestResult.value = null
            _statusMessage.value = locString(R.string.api_reset_done)
        }
    }

    fun importApiConfig(uri: Uri) {
        viewModelScope.launch {
            apiConfigManager.importConfigFromUri(uri)
                .onSuccess { cfg ->
                    prefsRepo.updateSettings {
                        it.copy(
                            apiEnabled = cfg.enabled,
                            customExtractorEndpoint = cfg.primaryEndpoint,
                            secondaryExtractorEndpoint = cfg.secondaryEndpoint,
                            backupExtractorEndpoint = cfg.backupEndpoint,
                            apiVersion = cfg.apiVersion,
                            connectTimeoutSeconds = cfg.connectTimeoutSeconds,
                            requestTimeoutSeconds = cfg.requestTimeoutSeconds,
                            retryLimit = cfg.retryLimit
                        )
                    }
                    _apiTestResult.value = null
                    _statusMessage.value = locString(R.string.api_imported_ok)
                }
                .onFailure {
                    _apiTestResult.value = ApiTestResult(
                        status = ApiConfigStatus.INVALID_CONFIG,
                        message = it.localizedMessage ?: locString(R.string.api_import_failed)
                    )
                    _statusMessage.value = it.localizedMessage ?: locString(R.string.api_import_failed)
                }
        }
    }

    fun exportApiConfig(uri: Uri) {
        viewModelScope.launch {
            apiConfigManager.exportConfigToUri(uri, settings.value)
                .onSuccess { _statusMessage.value = locString(R.string.api_exported_ok) }
                .onFailure { _statusMessage.value = it.localizedMessage ?: locString(R.string.api_export_failed) }
        }
    }

    // Dual Downloader Engine Mode & Authorized Cookie Vault
    fun setDownloaderEngineMode(mode: DownloaderEngineMode) {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(downloaderEngineMode = mode) }
            _statusMessage.value = if (mode == DownloaderEngineMode.LOCAL_ENGINE) {
                locString(R.string.engine_switched_local)
            } else {
                locString(R.string.engine_switched_api)
            }
        }
    }

    fun updateVaultProfileLabel(label: String) {
        val clean = label.trim().ifBlank { CookieVault.DEFAULT_PROFILE_LABEL }.take(40)
        viewModelScope.launch(Dispatchers.IO) {
            cookieVault.profileLabel = clean
            _vaultProfileLabel.value = clean
        }
    }

    fun refreshCookieHealth() {
        viewModelScope.launch(Dispatchers.IO) {
            _cookieHealth.value = cookieVault.getHealthReport()
        }
    }

    fun importCookiesRaw(raw: String, defaultDomain: String = "") {
        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                cookieVault.mergeFromRaw(raw, defaultDomain)
            }
            _cookieHealth.value = report
            _statusMessage.value = if (report.activeCount > 0) {
                locString(R.string.cookie_vault_saved, report.activeCount)
            } else {
                locString(R.string.cookie_vault_empty_err)
            }
        }
    }

    fun importCookiesFromUri(uri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
            }
            if (raw.isBlank()) {
                _statusMessage.value = locString(R.string.cookie_vault_empty_err)
            } else {
                importCookiesRaw(raw, "")
            }
        }
    }

    fun clearCookieVault() {
        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                cookieVault.clear()
                cookieVault.getHealthReport()
            }
            _cookieHealth.value = report
            _statusMessage.value = locString(R.string.cookie_vault_cleared)
        }
    }

    fun cleanEngineStagingCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { StoragePreflight.cleanStagingCache(app) }
            _statusMessage.value = locString(R.string.engine_cache_cleaned, FormatUtils.formatBytes(freed))
        }
    }

    fun exportSanitizedDiagnostics(destUri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val s = settings.value
                    val health = cookieVault.getHealthReport()
                    val pyReady = container.hybridExtractionEngine.isPythonRuntimeAvailable()
                    val report = buildString {
                        appendLine("VD Player Sanitized Diagnostics")
                        appendLine("engineMode=${s.downloaderEngineMode.name}")
                        appendLine("localEngineReady=$pyReady")
                        appendLine("cookieVaultProfile=${cookieVault.profileLabel}")
                        appendLine("cookieHealth=${health.maskedSummary}")
                        appendLine("maxConcurrent=${s.maxConcurrentDownloads}")
                        appendLine("wifiOnly=${s.wifiOnlyDownloads}")
                        appendLine("thermalThrottled=${container.deviceGuardMonitor.isThermalThrottled()}")
                        appendLine("allowHttp=${s.allowCleartextHttp}")
                    }
                    app.contentResolver.openOutputStream(destUri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(LogSanitizer.sanitize(report))
                    }
                    true
                }.getOrDefault(false)
            }
            _statusMessage.value = if (ok) {
                locString(R.string.cookie_vault_diag_ok)
            } else {
                locString(R.string.cookie_vault_diag_fail)
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            Locale.setDefault(Locale.forLanguageTag(language.tag))
            container.currentLanguage = language
            prefsRepo.updateSettings { it.copy(language = language) }
            container.notificationHelper.createChannels()
        }
    }

    // Security & Vault
    fun setOrChangePin(pin: String) {
        if (pin.length !in 4..8 || !pin.all { it.isDigit() }) {
            _statusMessage.value = locStringSync(R.string.msg_pin_digits_err)
            return
        }
        viewModelScope.launch {
            val (hash, salt) = withContext(Dispatchers.Default) {
                securityManager.hashPin(pin)
            }
            prefsRepo.savePinHash(hash, salt)
            prefsRepo.updateSettings { it.copy(appLockEnabled = true) }
            _vaultUnlocked.value = true
            _statusMessage.value = locString(R.string.msg_pin_saved)
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            prefsRepo.clearPin()
            _vaultUnlocked.value = false
            _statusMessage.value = locString(R.string.msg_pin_disabled)
        }
    }

    suspend fun attemptPinUnlockAsync(pin: String): Boolean {
        val (hash, salt, attemptInfo) = pinState.value
        val (failedCount, lockoutUntil) = attemptInfo
        val now = System.currentTimeMillis()
        if (lockoutUntil > now) {
            val sec = ((lockoutUntil - now) / 1000L).coerceAtLeast(1)
            _statusMessage.value = locString(R.string.msg_too_many_attempts, sec.toInt())
            return false
        }
        if (hash == null || salt == null) {
            _vaultUnlocked.value = true
            return true
        }
        val ok = withContext(Dispatchers.Default) {
            securityManager.verifyPin(pin, hash, salt)
        }
        if (ok) {
            prefsRepo.recordUnlockAttempt(true)
            _vaultUnlocked.value = true
        } else {
            val newCount = failedCount + 1
            val lockMs = if (newCount >= 5) now + 30_000L * (newCount - 4) else 0L
            prefsRepo.recordUnlockAttempt(false, lockMs)
            if (lockMs > 0L) {
                systemDao.insertNotification(
                    AppNotificationEntity(
                        category = "SECURITY",
                        title = "Failed Unlock Protection Triggered",
                        message = "$newCount failed PIN attempts recorded."
                    )
                )
            }
            _statusMessage.value = locString(R.string.msg_incorrect_pin)
        }
        return ok
    }

    fun attemptPinUnlock(pin: String): Boolean {
        val (hash, salt, attemptInfo) = pinState.value
        val (failedCount, lockoutUntil) = attemptInfo
        val now = System.currentTimeMillis()
        if (lockoutUntil > now) {
            val sec = ((lockoutUntil - now) / 1000L).coerceAtLeast(1)
            _statusMessage.value = locStringSync(R.string.msg_too_many_attempts, sec.toInt())
            return false
        }
        if (hash == null || salt == null) {
            _vaultUnlocked.value = true
            return true
        }
        val ok = securityManager.verifyPin(pin, hash, salt)
        viewModelScope.launch {
            if (ok) {
                prefsRepo.recordUnlockAttempt(true)
            } else {
                val newCount = failedCount + 1
                val lockMs = if (newCount >= 5) now + 30_000L * (newCount - 4) else 0L
                prefsRepo.recordUnlockAttempt(false, lockMs)
                if (lockMs > 0L) {
                    systemDao.insertNotification(
                        AppNotificationEntity(
                            category = "SECURITY",
                            title = "Failed Unlock Protection Triggered",
                            message = "$newCount failed PIN attempts recorded."
                        )
                    )
                }
            }
        }
        if (ok) _vaultUnlocked.value = true
        else _statusMessage.value = locStringSync(R.string.msg_incorrect_pin)
        return ok
    }

    fun unlockWithBiometricSuccess() {
        _vaultUnlocked.value = true
    }

    fun lockVault() {
        _vaultUnlocked.value = false
        _decryptedPreviewBytes.value = null
        _decryptedVideoFile.value = null
        viewModelScope.launch(Dispatchers.IO) {
            cleanupVaultTempFiles()
        }
    }

    fun importToVault(uri: Uri) {
        viewModelScope.launch {
            val res = vaultRepo.importUriToVault(uri)
            res.onSuccess {
                _statusMessage.value = locString(R.string.msg_encrypted_vault_item, it.originalName)
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: locString(R.string.msg_vault_import_fail)
            }
        }
    }

    fun recoverOrphanVaultFiles() {
        viewModelScope.launch {
            val found = vaultRepo.recoverOrphanVaultBlobs()
            if (found > 0) {
                _statusMessage.value = "$found unindexed vault file(s) detected. Restore a backup to relink."
            }
        }
    }

    fun openVaultItem(item: VaultMetadataEntity) {
        viewModelScope.launch {
            if (item.mediaType == "VIDEO") {
                val safeExt = item.originalName
                    .substringAfterLast('.', "mp4")
                    .lowercase(Locale.US)
                    .filter { it.isLetterOrDigit() }
                    .take(6)
                    .ifBlank { "mp4" }
                val dest = File(app.cacheDir, "vault_play_${item.id}.$safeExt")
                val res = vaultRepo.decryptVaultToFile(item, dest)
                res.onSuccess { file ->
                    _decryptedVideoFile.value = item to file
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: locString(R.string.msg_decrypt_fail)
                }
            } else {
                val res = vaultRepo.decryptVaultBytes(item)
                res.onSuccess { bytes ->
                    _decryptedPreviewBytes.value = item to bytes
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: locString(R.string.msg_decrypt_fail)
                }
            }
        }
    }

    suspend fun decryptVaultPhotoBytesForPager(item: VaultMetadataEntity): ByteArray? {
        return vaultRepo.decryptVaultBytes(item).getOrNull()
    }

    fun closeVaultPreview() {
        _decryptedPreviewBytes.value = null
        _decryptedVideoFile.value = null
    }

    private fun cleanupVaultTempFiles() {
        app.cacheDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("vault_play_")) {
                file.delete()
            }
        }
    }

    fun deleteVaultItem(item: VaultMetadataEntity) {
        viewModelScope.launch {
            vaultRepo.deleteVaultItem(item)
            _statusMessage.value = locString(R.string.msg_deleted_vault_item, item.originalName)
        }
    }

    fun verifyVaultIntegrity() {
        viewModelScope.launch {
            val (valid, total) = vaultRepo.verifyAllVaultIntegrity()
            _statusMessage.value = locString(R.string.msg_vault_integrity, valid, total)
        }
    }

    fun runIntegrityAudit() {
        viewModelScope.launch(Dispatchers.IO) {
            _integrityReport.value = securityManager.runIntegrityCheck()
        }
    }

    // File Manager
    private var activeFileCategory: MediaCategory? = null

    private fun refreshActiveFileView() {
        val cat = activeFileCategory
        if (cat != null) {
            loadCategoryFiles(cat)
        } else {
            loadDirectory(_currentDir.value)
        }
    }

    fun loadDirectory(dir: File? = null) {
        activeFileCategory = null
        loadDirJob?.cancel()
        loadDirJob = viewModelScope.launch {
            val targetDir = when {
                dir != null -> {
                    hasResolvedInitialRoot = true
                    dir
                }
                !hasResolvedInitialRoot -> {
                    hasResolvedInitialRoot = true
                    withContext(Dispatchers.IO) { fileRepo.getRootDirectory() }
                }
                else -> _currentDir.value
            }
            val loaded = fileRepo.listDirectory(targetDir, _showHiddenFiles.value)
            _currentDir.value = targetDir
            _fileEntries.value = loaded
        }
    }

    fun loadCategoryFiles(category: MediaCategory?) {
        activeFileCategory = category
        loadDirJob?.cancel()
        loadDirJob = viewModelScope.launch {
            _fileEntries.value = fileRepo.listByCategory(category, _showHiddenFiles.value)
        }
    }

    fun toggleHiddenFiles() {
        _showHiddenFiles.value = !_showHiddenFiles.value
        refreshActiveFileView()
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            if (fileRepo.createFolder(_currentDir.value, name)) {
                loadDirectory()
                _statusMessage.value = locString(R.string.msg_folder_created)
            }
        }
    }

    fun renameFileEntry(entry: FileEntry, newName: String) {
        viewModelScope.launch {
            if (fileRepo.renameFile(File(entry.path), newName)) {
                refreshActiveFileView()
                _statusMessage.value = locString(R.string.msg_renamed_ok)
            }
        }
    }

    fun deleteFileEntries(entries: List<FileEntry>) {
        viewModelScope.launch {
            val count = fileRepo.deleteFiles(entries.map { File(it.path) })
            refreshActiveFileView()
            _statusMessage.value = locString(R.string.msg_deleted_count, count)
        }
    }

    fun copyOrMoveEntries(entries: List<FileEntry>, move: Boolean) {
        viewModelScope.launch {
            val dest = _currentDir.value
            val count = fileRepo.copyOrMove(entries.map { File(it.path) }, dest, move)
            activeFileCategory = null
            loadDirectory(dest)
            _statusMessage.value = if (move) "Moved $count item(s)" else "Copied $count item(s)"
        }
    }

    fun importFileToCurrentDir(uri: Uri) {
        viewModelScope.launch {
            val dest = _currentDir.value
            fileRepo.importUriToDirectory(uri, dest)
                .onSuccess {
                    activeFileCategory = null
                    loadDirectory(dest)
                    _statusMessage.value = "Imported ${it.name}"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Import failed" }
        }
    }

    fun zipFileEntries(entries: List<FileEntry>, zipName: String) {
        viewModelScope.launch {
            val safe = FormatUtils.sanitizeFileName(zipName, "zip")
            val outZip = FormatUtils.resolveUniqueFile(_currentDir.value, safe)
            fileRepo.createZip(entries.map { File(it.path) }, outZip)
                .onSuccess {
                    refreshActiveFileView()
                    _statusMessage.value = locString(R.string.msg_created_archive, it.name)
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun extractZipEntry(entry: FileEntry) {
        viewModelScope.launch {
            val dest = File(_currentDir.value, File(entry.path).nameWithoutExtension)
            fileRepo.extractZip(File(entry.path), dest)
                .onSuccess {
                    refreshActiveFileView()
                    _statusMessage.value = locString(R.string.msg_extracted_files, it, dest.name)
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun batchRenameEntries(entries: List<FileEntry>, prefix: String) {
        viewModelScope.launch {
            val count = fileRepo.batchRename(entries.map { File(it.path) }, prefix)
            refreshActiveFileView()
            _statusMessage.value = locString(R.string.msg_batch_renamed, count)
        }
    }

    fun openFileEntry(entry: FileEntry) {
        val file = File(entry.path)
        if (!file.exists() || file.isDirectory) return
        runCatching {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val mime = fileRepo.getFileMimeType(file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(Intent.createChooser(intent, entry.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            _statusMessage.value = "No app found to open ${entry.name}"
        }
    }

    fun shareFileEntry(entry: FileEntry) {
        val file = File(entry.path)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val mime = fileRepo.getFileMimeType(file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(Intent.createChooser(intent, entry.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // Storage Analyzer
    fun refreshStorageAnalysis() {
        viewModelScope.launch {
            _storageSummary.value = fileRepo.analyzeStorage()
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            val freed = fileRepo.clearAppCache()
            refreshStorageAnalysis()
            _statusMessage.value = locString(R.string.msg_cleared_cache, FormatUtils.formatBytes(freed))
        }
    }

    // Notifications
    fun markAllNotificationsRead() {
        viewModelScope.launch { systemDao.markAllNotificationsRead() }
    }

    fun clearNotifications() {
        viewModelScope.launch { systemDao.clearNotifications() }
    }

    // Backup & Restore
    fun exportBackup(destUri: Uri) {
        if (_backupInProgress.value) return
        viewModelScope.launch {
            _backupInProgress.value = true
            try {
                backupRepo.exportBackupToUri(destUri)
                    .onSuccess { _statusMessage.value = locString(R.string.msg_backup_saved, it.itemCount) }
                    .onFailure { _statusMessage.value = it.localizedMessage ?: locString(R.string.msg_backup_fail) }
            } finally {
                _backupInProgress.value = false
            }
        }
    }

    fun restoreBackup(sourceUri: Uri) {
        if (_backupInProgress.value) return
        viewModelScope.launch {
            _backupInProgress.value = true
            try {
                backupRepo.validateAndRestoreBackup(sourceUri)
                    .onSuccess { count -> _statusMessage.value = locString(R.string.backup_restored_summary, count) }
                    .onFailure { _statusMessage.value = it.localizedMessage ?: locString(R.string.msg_restore_fail) }
            } finally {
                _backupInProgress.value = false
            }
        }
    }
}
