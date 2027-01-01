package com.tkofficial.videodownloder.ui.browser

import android.app.Application
import android.os.Bundle
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tkofficial.videodownloder.core.DownloaderVaApp
import com.tkofficial.videodownloder.data.AppSettings
import com.tkofficial.videodownloder.database.BrowserBookmarkEntity
import com.tkofficial.videodownloder.database.BrowserHistoryEntity
import com.tkofficial.videodownloder.models.BrowserTab
import com.tkofficial.videodownloder.models.DetectedWebMedia
import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as DownloaderVaApp).container
    private val systemDao = container.database.systemDao()
    private val prefsRepo = container.preferencesRepository

    val localDownloader = BrowserLocalDownloader(application, container.okHttpClient)
    val localDownloads: StateFlow<List<BrowserLocalDownloadItem>> = localDownloader.downloads

    val settings: StateFlow<AppSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val bookmarks: StateFlow<List<BrowserBookmarkEntity>> = systemDao.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<BrowserHistoryEntity>> = systemDao.observeBrowserHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tabs = MutableStateFlow(
        listOf(BrowserTab(id = UUID.randomUUID().toString(), title = "DuckDuckGo", url = "https://duckduckgo.com"))
    )
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabIndex = MutableStateFlow(0)
    val activeTabIndex: StateFlow<Int> = _activeTabIndex.asStateFlow()

    private val _detectedMedia = MutableStateFlow<List<DetectedWebMedia>>(emptyList())
    val detectedMedia: StateFlow<List<DetectedWebMedia>> = _detectedMedia.asStateFlow()

    private val _adBlockEnabled = MutableStateFlow(true)
    val adBlockEnabled: StateFlow<Boolean> = _adBlockEnabled.asStateFlow()

    private val _blockedCount = MutableStateFlow(0)
    val blockedCount: StateFlow<Int> = _blockedCount.asStateFlow()

    private val _desktopMode = MutableStateFlow(false)
    val desktopMode: StateFlow<Boolean> = _desktopMode.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _sessionRestored = MutableStateFlow(false)
    val sessionRestored: StateFlow<Boolean> = _sessionRestored.asStateFlow()

    private val tabWebViewStates = mutableMapOf<String, Bundle>()

    @Volatile
    var snifferEnabledSnapshot: Boolean = true

    @Volatile
    var adBlockEnabledSnapshot: Boolean = true

    @Volatile
    var activeTabTitleSnapshot: String = "DuckDuckGo"

    init {
        viewModelScope.launch {
            val saved = prefsRepo.settingsFlow.first()
            _adBlockEnabled.value = saved.browserAdBlockEnabled
            adBlockEnabledSnapshot = saved.browserAdBlockEnabled
            _recentSearches.value = saved.browserRecentSearches

            val restoredTabs = decodeTabs(saved.browserTabsJson)
            if (restoredTabs.isNotEmpty()) {
                _tabs.value = restoredTabs
                _activeTabIndex.value = 0
                activeTabTitleSnapshot = restoredTabs[0].title
            } else {
                val startUrl = saved.browserLastUrl.takeIf { it.startsWith("http") }
                    ?: saved.browserHomeUrl.trim().takeIf { it.startsWith("http") }
                    ?: "https://duckduckgo.com"
                val resolvedTitle = FormatUtils.extractHost(startUrl).ifBlank { startUrl }
                activeTabTitleSnapshot = resolvedTitle
                _tabs.value = listOf(BrowserTab(id = UUID.randomUUID().toString(), title = resolvedTitle, url = startUrl))
            }
            _sessionRestored.value = true
        }
    }

    fun toggleAdBlock() {
        val next = !_adBlockEnabled.value
        _adBlockEnabled.value = next
        adBlockEnabledSnapshot = next
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(browserAdBlockEnabled = next) }
        }
    }

    fun toggleDesktopMode() {
        _desktopMode.value = !_desktopMode.value
    }

    fun resetBlockedCount() {
        _blockedCount.value = 0
    }

    fun interceptBlockedRequest(url: String, isMainFrame: Boolean): WebResourceResponse? {
        if (!adBlockEnabledSnapshot) return null
        if (!BrowserAdBlocker.shouldBlock(url, isMainFrame)) return null
        _blockedCount.update { it + 1 }
        return BrowserAdBlocker.blockedResponseFor(url)
    }

    fun recordBlockedPopup() {
        _blockedCount.update { it + 1 }
    }

    fun saveTabWebViewState(tabId: String, webView: WebView) {
        val bundle = Bundle()
        if (webView.saveState(bundle) != null) {
            tabWebViewStates[tabId] = bundle
        }
    }

    fun restoreTabWebViewState(tabId: String, webView: WebView): Boolean {
        val bundle = tabWebViewStates[tabId] ?: return false
        return webView.restoreState(bundle) != null
    }

    fun openNewTab(url: String = settings.value.browserHomeUrl.ifBlank { "https://duckduckgo.com" }) {
        val newTab = BrowserTab(id = UUID.randomUUID().toString(), title = "New Tab", url = url)
        _tabs.value = _tabs.value + newTab
        _activeTabIndex.value = _tabs.value.lastIndex
        activeTabTitleSnapshot = newTab.title
        _detectedMedia.value = emptyList()
        _blockedCount.value = 0
        persistSession()
    }

    fun selectTab(index: Int) {
        if (index in _tabs.value.indices) {
            _activeTabIndex.value = index
            activeTabTitleSnapshot = _tabs.value[index].title
            _detectedMedia.value = emptyList()
            persistSession()
        }
    }

    fun closeTab(index: Int) {
        if (_tabs.value.size <= 1) return
        val closed = _tabs.value.getOrNull(index)
        if (closed != null) {
            tabWebViewStates.remove(closed.id)
        }
        val updated = _tabs.value.toMutableList().apply { removeAt(index) }
        _tabs.value = updated
        val nextIdx = _activeTabIndex.value.coerceIn(0, updated.lastIndex)
        _activeTabIndex.value = nextIdx
        activeTabTitleSnapshot = updated.getOrNull(nextIdx)?.title ?: ""
        persistSession()
    }

    fun updateActiveTab(url: String? = null, title: String? = null, isLoading: Boolean? = null, progress: Int? = null) {
        val idx = _activeTabIndex.value
        val list = _tabs.value.toMutableList()
        val current = list.getOrNull(idx) ?: return
        val updatedUrl = url ?: current.url
        val updatedTitle = title ?: current.title
        val urlChanged = updatedUrl != current.url
        activeTabTitleSnapshot = updatedTitle
        list[idx] = current.copy(
            url = updatedUrl,
            title = updatedTitle,
            isLoading = isLoading ?: current.isLoading,
            progress = progress ?: current.progress
        )
        _tabs.value = list
        if (urlChanged) {
            persistSession()
        }
    }

    fun recordSearchQuery(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        val updated = (listOf(trimmed) + _recentSearches.value.filterNot { it.equals(trimmed, ignoreCase = true) }).take(25)
        _recentSearches.value = updated
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(browserRecentSearches = updated) }
            if (settings.value.browserSaveHistory) {
                val dest = normalizeInputToUrl(trimmed, settings.value.browserHomeUrl)
                systemDao.insertBrowserHistory(
                    BrowserHistoryEntity(title = "Search: $trimmed", url = dest)
                )
            }
        }
    }

    fun removeRecentSearch(query: String) {
        val updated = _recentSearches.value.filterNot { it == query }
        _recentSearches.value = updated
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(browserRecentSearches = updated) }
        }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(browserRecentSearches = emptyList()) }
        }
    }

    fun recordVisit(title: String, url: String) {
        if (!url.startsWith("http")) return
        if (!settings.value.browserSaveHistory) return
        viewModelScope.launch {
            systemDao.insertBrowserHistory(BrowserHistoryEntity(title = title.ifBlank { url }, url = url))
        }
    }

    fun toggleBookmark(title: String, url: String) {
        viewModelScope.launch {
            val exists = bookmarks.value.any { it.url == url }
            if (exists) {
                systemDao.deleteBookmarkByUrl(url)
            } else {
                systemDao.insertBookmark(BrowserBookmarkEntity(title = title.ifBlank { url }, url = url))
            }
        }
    }

    fun deleteBookmark(url: String) {
        viewModelScope.launch { systemDao.deleteBookmarkByUrl(url) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            systemDao.clearBrowserHistory()
            _recentSearches.value = emptyList()
            prefsRepo.updateSettings { it.copy(browserRecentSearches = emptyList()) }
        }
    }

    fun clearDetectedMedia() {
        _detectedMedia.value = emptyList()
    }

    fun startLocalDownload(
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        referer: String? = null
    ) {
        localDownloader.enqueueDownload(
            url = url,
            userAgent = userAgent,
            contentDisposition = contentDisposition,
            mimeType = mimeType,
            referer = referer
        )
    }

    fun onMediaUrlSniffed(url: String, mimeType: String, pageTitle: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        if (adBlockEnabledSnapshot && BrowserAdBlocker.shouldBlock(url, false)) return
        val low = url.lowercase()
        if (mimeType.startsWith("image/") &&
            (low.endsWith(".svg") || low.contains("favicon") || low.contains("sprite") ||
                low.contains("1x1") || low.contains("emoji") || low.contains("avatar"))
        ) {
            return
        }
        val category = FormatUtils.classifyMimeType(mimeType, url)
        if (category !in setOf(MediaCategory.VIDEO, MediaCategory.AUDIO, MediaCategory.IMAGE)) return
        _detectedMedia.update { current ->
            if (current.any { it.url == url }) current
            else (current + DetectedWebMedia(url, mimeType, pageTitle, category)).takeLast(40)
        }
    }

    fun normalizeInputToUrl(input: String, homeUrl: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return homeUrl.ifBlank { "https://duckduckgo.com" }
        return if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            trimmed
        } else if (trimmed.contains(".") && !trimmed.contains(" ")) {
            "https://$trimmed"
        } else {
            "https://duckduckgo.com/?q=${java.net.URLEncoder.encode(trimmed, "UTF-8")}"
        }
    }

    private fun persistSession() {
        val snapshotTabs = _tabs.value.take(12)
        val activeUrl = snapshotTabs.getOrNull(_activeTabIndex.value)?.url.orEmpty()
        val encoded = encodeTabs(snapshotTabs)
        viewModelScope.launch {
            prefsRepo.updateSettings {
                it.copy(
                    browserLastUrl = if (activeUrl.startsWith("http")) activeUrl else it.browserLastUrl,
                    browserTabsJson = encoded
                )
            }
        }
    }

    private fun encodeTabs(tabs: List<BrowserTab>): String {
        val arr = JSONArray()
        tabs.forEach { t ->
            if (t.url.startsWith("http")) {
                arr.put(
                    JSONObject()
                        .put("id", t.id)
                        .put("title", t.title)
                        .put("url", t.url)
                )
            }
        }
        return arr.toString()
    }

    private fun decodeTabs(raw: String): List<BrowserTab> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val u = obj.optString("url")
                    if (!u.startsWith("http")) continue
                    add(
                        BrowserTab(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = obj.optString("title").ifBlank { FormatUtils.extractHost(u) },
                            url = u
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
