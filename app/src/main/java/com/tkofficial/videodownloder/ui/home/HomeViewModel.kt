package com.tkofficial.videodownloder.ui.home

import android.app.Application
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.tkofficial.videodownloder.core.DownloaderVaApp
import com.tkofficial.videodownloder.core.LocaleHelper
import com.tkofficial.videodownloder.data.AppSettings
import com.tkofficial.videodownloder.database.DownloadEntity
import com.tkofficial.videodownloder.database.DownloadHistoryEntity
import com.tkofficial.videodownloder.engine.HybridExtractionEngine
import com.tkofficial.videodownloder.engine.LogSanitizer
import com.tkofficial.videodownloder.models.AnalyzedMedia
import com.tkofficial.videodownloder.models.DownloaderEngineMode
import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.models.MediaFormatOption
import com.tkofficial.videodownloder.models.UiState
import com.tkofficial.videodownloder.network.ApiConfigManager
import com.tkofficial.videodownloder.network.CustomApiConfig
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class DownloadManagerTab { ACTIVE, QUEUE, COMPLETED, FAILED }

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DownloaderVaApp
    private val container = app.container
    private val downloadDao = container.database.downloadDao()
    private val prefsRepo = container.preferencesRepository
    private val linkAnalyzer = container.linkAnalyzer
    private val downloadEngine = container.downloadEngine
    private val securityManager = container.securityManager

    val settings: StateFlow<AppSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val activeDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeActiveDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queuedDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeQueuedDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeCompletedDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val failedDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeFailedDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyList: StateFlow<List<DownloadHistoryEntity>> = downloadDao.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCompletedBytes: StateFlow<Long> = downloadDao.observeTotalCompletedBytes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val completedCount: StateFlow<Int> = downloadDao.observeCompletedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeCount: StateFlow<Int> = activeDownloads
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val queueCount: StateFlow<Int> = queuedDownloads
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val failedCount: StateFlow<Int> = failedDownloads
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val unreadNotifications: StateFlow<Int> = container.database.systemDao().observeUnreadNotificationCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _batchMode = MutableStateFlow(false)
    val batchMode: StateFlow<Boolean> = _batchMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(DownloadManagerTab.ACTIVE)
    val selectedTab: StateFlow<DownloadManagerTab> = _selectedTab.asStateFlow()

    private val _filterCategory = MutableStateFlow<MediaCategory?>(null)
    val filterCategory: StateFlow<MediaCategory?> = _filterCategory.asStateFlow()

    private val tabListFlow = combine(
        _selectedTab,
        activeDownloads,
        queuedDownloads,
        completedDownloads,
        failedDownloads
    ) { tab, active, queue, completed, failed ->
        when (tab) {
            DownloadManagerTab.ACTIVE -> active
            DownloadManagerTab.QUEUE -> queue
            DownloadManagerTab.COMPLETED -> completed
            DownloadManagerTab.FAILED -> failed
        }
    }

    val displayedDownloads: StateFlow<List<DownloadEntity>> = combine(
        tabListFlow,
        _searchQuery,
        _filterCategory
    ) { list, query, category ->
        if (query.isBlank() && category == null) {
            list
        } else {
            list.filter { item ->
                val matchesSearch = query.isBlank() ||
                    item.fileName.contains(query, true) ||
                    item.platform.contains(query, true)
                val matchesCategory = category == null || item.mediaType == category.name
                matchesSearch && matchesCategory
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _analysisState = MutableStateFlow<UiState<AnalyzedMedia>>(UiState.Idle)
    val analysisState: StateFlow<UiState<AnalyzedMedia>> = _analysisState.asStateFlow()

    private val _analysisProgress = MutableStateFlow(0f)
    val analysisProgress: StateFlow<Float> = _analysisProgress.asStateFlow()

    private val _analysisStatusText = MutableStateFlow<String?>(null)
    val analysisStatusText: StateFlow<String?> = _analysisStatusText.asStateFlow()

    private val _isBatchProcessing = MutableStateFlow(false)
    val isBatchProcessing: StateFlow<Boolean> = _isBatchProcessing.asStateFlow()

    private val _isEnqueuing = MutableStateFlow(false)
    val isEnqueuing: StateFlow<Boolean> = _isEnqueuing.asStateFlow()

    private val _lastEnqueuedPreview = MutableStateFlow<Triple<String, String?, String>?>(null)
    val lastEnqueuedPreview: StateFlow<Triple<String, String?, String>?> = _lastEnqueuedPreview.asStateFlow()

    private var analyzeJob: Job? = null
    private var batchJob: Job? = null

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private suspend fun locString(@StringRes resId: Int, vararg args: Any): String {
        val lang = prefsRepo.settingsFlow.first().language
        return LocaleHelper.getLocalizedString(app, lang, resId, *args)
    }

    private fun locStringSync(@StringRes resId: Int, vararg args: Any): String {
        return LocaleHelper.getLocalizedString(app, settings.value.language, resId, *args)
    }

    fun onUrlChange(value: String) {
        _urlInput.value = value
    }

    fun setBatchMode(enabled: Boolean) {
        _batchMode.value = enabled
        _analysisState.value = UiState.Idle
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun selectTab(tab: DownloadManagerTab) {
        _selectedTab.value = tab
    }

    fun openCompletedTab() {
        _selectedTab.value = DownloadManagerTab.COMPLETED
    }

    fun setFilterCategory(category: MediaCategory?) {
        _filterCategory.value = category
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearAnalysis() {
        analyzeJob?.cancel()
        _urlInput.value = ""
        _analysisProgress.value = 0f
        _analysisStatusText.value = null
        _analysisState.value = UiState.Idle
    }

    private fun resolveEffectiveApiKey(s: AppSettings): String {
        val stored = ApiConfigManager.extractRawApiKey(
            securityManager.decryptSecretString(s.encryptedExtractorApiKey)
        )
        if (stored.isNotBlank()) return stored
        val normSaved = ApiConfigManager.normalizeEndpointInput(s.customExtractorEndpoint).baseUrl.trimEnd('/')
        val normDefault = CustomApiConfig.PRIMARY_ENDPOINT.trimEnd('/')
        return if (normSaved.isBlank() || normSaved == normDefault) {
            CustomApiConfig.effectiveApiKey()
        } else {
            ""
        }
    }

    private fun buildEndpointCandidates(s: AppSettings, targetUrl: String): List<Pair<String, String>> {
        val detectedSlot = ApiConfigManager.detectPlatformSlot(targetUrl)
        val candidates = mutableListOf<Pair<String, String>>()

        fun decryptForSlot(endpoint: String, encryptedKey: String, allowDefaultKey: Boolean): String {
            val stored = ApiConfigManager.extractRawApiKey(
                runCatching { securityManager.decryptSecretString(encryptedKey) }.getOrDefault("")
            )
            if (stored.isNotBlank()) return stored
            if (allowDefaultKey) {
                val normSaved = ApiConfigManager.normalizeEndpointInput(endpoint).baseUrl.trimEnd('/')
                val normDefault = CustomApiConfig.PRIMARY_ENDPOINT.trimEnd('/')
                if (normSaved.isBlank() || normSaved == normDefault) {
                    return CustomApiConfig.effectiveApiKey()
                }
            }
            return ""
        }

        // 1. Dedicated platform API slot takes top priority (TikTok / YouTube / Instagram / Facebook / Snapchat)
        if (detectedSlot != com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE) {
            val slotEntry = s.platformApis[detectedSlot]
            if (slotEntry != null && slotEntry.enabled && slotEntry.endpoint.isNotBlank()) {
                val slotKey = decryptForSlot(slotEntry.endpoint, slotEntry.encryptedApiKey, allowDefaultKey = false)
                candidates.add(slotEntry.endpoint to slotKey)
            }
        }

        // 2. All-in-One platform slot
        val allInOneEntry = s.platformApis[com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE]
        if (allInOneEntry != null && allInOneEntry.enabled && allInOneEntry.endpoint.isNotBlank()) {
            val allKey = decryptForSlot(allInOneEntry.endpoint, allInOneEntry.encryptedApiKey, allowDefaultKey = true)
            candidates.add(allInOneEntry.endpoint to allKey)
        }

        // 3. Legacy primary/secondary/backup endpoints fallback
        val legacyPrimary = s.customExtractorEndpoint.ifBlank {
            if (CustomApiConfig.isConfigured()) CustomApiConfig.PRIMARY_ENDPOINT else ""
        }
        val legacyKey = resolveEffectiveApiKey(s)
        if (legacyPrimary.isNotBlank()) candidates.add(legacyPrimary to legacyKey)
        if (s.secondaryExtractorEndpoint.isNotBlank()) candidates.add(s.secondaryExtractorEndpoint to legacyKey)
        if (s.backupExtractorEndpoint.isNotBlank()) candidates.add(s.backupExtractorEndpoint to legacyKey)

        return candidates.distinctBy { "${it.first.trim()}|${it.second.trim()}" }
    }

    fun analyzeSingleLink(customUrl: String? = null) {
        val target = (customUrl ?: _urlInput.value).trim()
        if (customUrl != null) _urlInput.value = target
        if (target.isBlank()) return
        if (batchJob?.isActive == true) return

        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            _analysisProgress.value = 0.08f
            _analysisStatusText.value = locString(R.string.analysis_stage_validating)
            _analysisState.value = UiState.Loading

            val s = prefsRepo.settingsFlow.first()
            _analysisProgress.value = 0.26f
            _analysisStatusText.value = locString(R.string.analysis_stage_connecting)

            _analysisProgress.value = 0.42f
            _analysisStatusText.value = locString(R.string.analysis_stage_extracting)

            // Smooth progressive tick while waiting on network so user always sees real live motion & %
            val tickerJob = launch {
                var p = 0.42f
                while (p < 0.88f) {
                    delay(280L)
                    p = (p + 0.045f).coerceAtMost(0.88f)
                    _analysisProgress.value = p
                }
            }

            val result = try {
                if (s.downloaderEngineMode == DownloaderEngineMode.LOCAL_ENGINE) {
                    container.hybridExtractionEngine.analyze(target)
                } else {
                    val candidates = buildEndpointCandidates(s, target)
                    val apiKey = candidates.firstOrNull()?.second ?: resolveEffectiveApiKey(s)
                    val endpoint = candidates.firstOrNull()?.first ?: s.customExtractorEndpoint.ifBlank {
                        if (CustomApiConfig.isConfigured()) CustomApiConfig.PRIMARY_ENDPOINT else ""
                    }
                    linkAnalyzer.analyze(
                        rawUrl = target,
                        allowHttp = s.allowCleartextHttp,
                        timeoutSeconds = s.requestTimeoutSeconds,
                        customEndpoint = endpoint,
                        decryptedApiKey = apiKey,
                        secondaryEndpoint = s.secondaryExtractorEndpoint,
                        backupEndpoint = s.backupExtractorEndpoint,
                        apiVersion = s.apiVersion,
                        connectTimeoutSeconds = s.connectTimeoutSeconds,
                        retryLimit = s.retryLimit,
                        apiEnabled = candidates.isNotEmpty() || s.apiEnabled || (s.customExtractorEndpoint.isBlank() && CustomApiConfig.isConfigured()),
                        endpointCandidates = candidates
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            } finally {
                tickerJob.cancel()
            }

            val failMsg = locString(R.string.msg_failed_analyze)
            result.fold(
                onSuccess = {
                    _analysisProgress.value = 1f
                    _analysisStatusText.value = null
                    _analysisState.value = UiState.Success(it)
                },
                onFailure = {
                    _analysisProgress.value = 0f
                    _analysisStatusText.value = null
                    val sanitized = LogSanitizer.sanitize(
                        ApiConfigManager.maskSecretsInText(it.localizedMessage ?: failMsg)
                    )
                    _analysisState.value = UiState.Error(sanitized)
                }
            )
        }
    }

    fun enqueueAnalyzedOption(analyzed: AnalyzedMedia, option: MediaFormatOption, scheduleMinutes: Long = 0L) {
        if (_isEnqueuing.value) return
        viewModelScope.launch {
            _lastEnqueuedPreview.value = Triple(
                FormatUtils.cleanDisplayTitle(analyzed.title).take(48),
                analyzed.thumbnailUrl,
                FormatUtils.classifyMimeType(option.mimeType, analyzed.title).name
            )
            _isEnqueuing.value = true
            try {
                val res = downloadEngine.enqueueMedia(analyzed, option, priority = 0, scheduledDelayMinutes = scheduleMinutes)
                val displayTitle = FormatUtils.cleanDisplayTitle(analyzed.title).take(48)
                res.onSuccess {
                    _analysisState.value = UiState.Idle
                    _analysisProgress.value = 0f
                    _analysisStatusText.value = null
                    _urlInput.value = ""
                    _selectedTab.value = if (scheduleMinutes > 0) DownloadManagerTab.QUEUE else DownloadManagerTab.ACTIVE
                    _statusMessage.value = if (scheduleMinutes > 0) {
                        locString(R.string.msg_scheduled_in, displayTitle, scheduleMinutes.toInt())
                    } else {
                        locString(R.string.msg_queued_item, displayTitle)
                    }
                }.onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: locString(R.string.msg_failed_enqueue)
                }
            } finally {
                delay(400L)
                _isEnqueuing.value = false
            }
        }
    }

    fun enqueueMultipleOptions(analyzed: AnalyzedMedia, options: List<MediaFormatOption>) {
        if (_isEnqueuing.value || options.isEmpty()) return
        if (options.size == 1) {
            enqueueAnalyzedOption(analyzed, options.first(), 0L)
            return
        }
        viewModelScope.launch {
            val first = options.first()
            _lastEnqueuedPreview.value = Triple(
                FormatUtils.cleanDisplayTitle(analyzed.title).take(48),
                analyzed.thumbnailUrl,
                FormatUtils.classifyMimeType(first.mimeType, analyzed.title).name
            )
            _isEnqueuing.value = true
            var queued = 0
            var failed = 0
            try {
                options.forEachIndexed { idx, opt ->
                    val uniqueTitle = if (options.size > 1) {
                        "${FormatUtils.cleanDisplayTitle(analyzed.title)}_${idx + 1}"
                    } else {
                        analyzed.title
                    }
                    val itemMedia = analyzed.copy(title = uniqueTitle)
                    val res = downloadEngine.enqueueMedia(itemMedia, opt, priority = 0, scheduledDelayMinutes = 0L)
                    if (res.isSuccess) queued++ else failed++
                }
                if (queued > 0) {
                    _analysisState.value = UiState.Idle
                    _analysisProgress.value = 0f
                    _analysisStatusText.value = null
                    _urlInput.value = ""
                    _selectedTab.value = DownloadManagerTab.ACTIVE
                }
                _statusMessage.value = locString(R.string.msg_multi_queued, queued, failed)
            } finally {
                delay(400L)
                _isEnqueuing.value = false
            }
        }
    }

    fun processBatchUrls() {
        if (batchJob?.isActive == true) return
        val lines = _urlInput.value
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { FormatUtils.normalizeComparableUrl(it).ifBlank { it } }

        if (lines.isEmpty()) {
            _statusMessage.value = locStringSync(R.string.msg_batch_enter_url)
            return
        }

        batchJob = viewModelScope.launch {
            _isBatchProcessing.value = true
            _analysisProgress.value = 0.05f
            _analysisStatusText.value = locString(R.string.analysis_batch_progress, 1, lines.size)
            _analysisState.value = UiState.Loading

            var queuedCount = 0
            var failedCount = 0

            try {
                val s = prefsRepo.settingsFlow.first()
                val existingUrls = if (s.duplicateCheckEnabled) {
                    downloadDao.getExistingActiveOrCompleted()
                        .flatMap { item ->
                            val resolvedNorm = if (item.resolvedUrl.startsWith(HybridExtractionEngine.LOCAL_URI_PREFIX)) {
                                ""
                            } else {
                                FormatUtils.normalizeComparableUrl(item.resolvedUrl)
                            }
                            listOf(FormatUtils.normalizeComparableUrl(item.url), resolvedNorm)
                        }
                        .filter { it.isNotBlank() }
                        .toMutableSet()
                } else {
                    mutableSetOf()
                }

                for ((index, line) in lines.withIndex()) {
                    _analysisStatusText.value = locString(R.string.analysis_batch_progress, index + 1, lines.size)
                    _analysisProgress.value = ((index.toFloat() + 0.15f) / lines.size.toFloat()).coerceIn(0.05f, 0.96f)

                    val allowLineHttp = if (s.downloaderEngineMode == DownloaderEngineMode.LOCAL_ENGINE) false else s.allowCleartextHttp
                    if (!FormatUtils.isValidDownloadUrl(line, allowLineHttp)) {
                        failedCount++
                        _analysisProgress.value = ((index + 1).toFloat() / lines.size.toFloat()).coerceIn(0f, 1f)
                        continue
                    }

                    val normLine = FormatUtils.normalizeComparableUrl(line)
                    if (s.duplicateCheckEnabled && normLine.isNotBlank() && existingUrls.contains(normLine)) {
                        failedCount++
                        _analysisProgress.value = ((index + 1).toFloat() / lines.size.toFloat()).coerceIn(0f, 1f)
                        continue
                    }

                    val analyzed = try {
                        if (s.downloaderEngineMode == DownloaderEngineMode.LOCAL_ENGINE) {
                            container.hybridExtractionEngine.analyze(line).getOrNull()
                        } else {
                            val candidates = buildEndpointCandidates(s, line)
                            val apiKey = candidates.firstOrNull()?.second ?: resolveEffectiveApiKey(s)
                            val endpoint = candidates.firstOrNull()?.first ?: s.customExtractorEndpoint.ifBlank {
                                if (CustomApiConfig.isConfigured()) CustomApiConfig.PRIMARY_ENDPOINT else ""
                            }
                            val effectiveApiEnabled = candidates.isNotEmpty() || s.apiEnabled || (s.customExtractorEndpoint.isBlank() && CustomApiConfig.isConfigured())
                            linkAnalyzer.analyze(
                                rawUrl = line,
                                allowHttp = s.allowCleartextHttp,
                                timeoutSeconds = s.requestTimeoutSeconds,
                                customEndpoint = endpoint,
                                decryptedApiKey = apiKey,
                                secondaryEndpoint = s.secondaryExtractorEndpoint,
                                backupEndpoint = s.backupExtractorEndpoint,
                                apiVersion = s.apiVersion,
                                connectTimeoutSeconds = s.connectTimeoutSeconds,
                                retryLimit = s.retryLimit,
                                apiEnabled = effectiveApiEnabled,
                                endpointCandidates = candidates
                            ).getOrNull()
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        null
                    }

                    if (analyzed != null && analyzed.options.isNotEmpty()) {
                        val firstOpt = analyzed.options.first()
                        val res = downloadEngine.enqueueMedia(analyzed, firstOpt)
                        if (res.isSuccess) {
                            queuedCount++
                            if (normLine.isNotBlank()) existingUrls.add(normLine)
                            val normRes = if (firstOpt.downloadUrl.startsWith(HybridExtractionEngine.LOCAL_URI_PREFIX)) {
                                ""
                            } else {
                                FormatUtils.normalizeComparableUrl(firstOpt.downloadUrl)
                            }
                            if (normRes.isNotBlank()) existingUrls.add(normRes)
                        } else {
                            failedCount++
                        }
                    } else {
                        failedCount++
                    }
                    _analysisProgress.value = ((index + 1).toFloat() / lines.size.toFloat()).coerceIn(0f, 1f)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                failedCount = (lines.size - queuedCount).coerceAtLeast(failedCount)
            } finally {
                _isBatchProcessing.value = false
                _analysisProgress.value = 0f
                _analysisStatusText.value = null
                _analysisState.value = UiState.Idle
            }

            _urlInput.value = ""
            _selectedTab.value = if (queuedCount > 0) DownloadManagerTab.ACTIVE else _selectedTab.value
            _statusMessage.value = locString(R.string.msg_batch_processed, queuedCount, failedCount)
        }
    }

    fun pauseDownload(id: Long) = downloadEngine.pauseDownload(id)
    fun resumeDownload(id: Long) = downloadEngine.resumeDownload(id)
    fun cancelDownload(id: Long) = downloadEngine.cancelDownload(id)
    fun retryDownload(id: Long) = downloadEngine.retryDownload(id)
    fun renameDownload(id: Long, newName: String) = downloadEngine.renameDownload(id, newName)
    fun deleteDownload(id: Long, deleteFile: Boolean) = downloadEngine.deleteDownload(id, deleteFile)
    fun movePriority(id: Long, delta: Int) = downloadEngine.adjustPriority(id, delta)

    fun clearDownloadHistory() {
        viewModelScope.launch { downloadDao.clearHistory() }
    }

    fun shareDownload(entity: DownloadEntity) {
        val file = File(entity.localPath)
        if (!file.exists()) {
            _statusMessage.value = locStringSync(R.string.msg_file_not_found)
            return
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = entity.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(Intent.createChooser(shareIntent, entity.fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openExternal(entity: DownloadEntity) {
        val file = File(entity.localPath)
        if (!file.exists()) {
            _statusMessage.value = locStringSync(R.string.msg_file_missing)
            return
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, entity.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(intent) }.onFailure {
            _statusMessage.value = locStringSync(R.string.msg_no_external_app, entity.mimeType)
        }
    }
}
