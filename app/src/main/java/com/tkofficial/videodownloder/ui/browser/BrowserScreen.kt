package com.tkofficial.videodownloder.ui.browser

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.tkofficial.videodownloder.core.LocaleHelper
import com.tkofficial.videodownloder.engine.HybridExtractionEngine
import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.ui.components.PulsingRippleLoader
import com.tkofficial.videodownloder.ui.components.VaButton
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.VaIconButton
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaStatusChip
import com.tkofficial.videodownloder.ui.components.VaTextButton
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens
import com.tkofficial.videodownloder.utilities.FormatUtils
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONTokener

private val SPEED_DIAL_SITES = listOf(
    "YouTube" to "https://m.youtube.com",
    "TikTok" to "https://www.tiktok.com",
    "Instagram" to "https://www.instagram.com",
    "Facebook" to "https://m.facebook.com",
    "DuckDuckGo" to "https://duckduckgo.com",
    "Wikipedia" to "https://en.m.wikipedia.org"
)

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    snackbarHostState: SnackbarHostState,
    onSendToDownloader: (String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tokens = LocalVaTokens.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeIdx by viewModel.activeTabIndex.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val detectedMedia by viewModel.detectedMedia.collectAsStateWithLifecycle()
    val localDownloads by viewModel.localDownloads.collectAsStateWithLifecycle()
    val adBlockEnabled by viewModel.adBlockEnabled.collectAsStateWithLifecycle()
    val blockedCount by viewModel.blockedCount.collectAsStateWithLifecycle()
    val desktopMode by viewModel.desktopMode.collectAsStateWithLifecycle()
    val sessionRestored by viewModel.sessionRestored.collectAsStateWithLifecycle()

    val currentTab = tabs.getOrElse(activeIdx) { tabs.first() }
    var addressText by remember(currentTab.id, currentTab.url) { mutableStateOf(currentTab.url) }
    var isAddressFocused by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewInitError by remember { mutableStateOf<String?>(null) }
    var webCanGoBack by remember { mutableStateOf(false) }

    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var showSpeedDial by remember { mutableStateOf(true) }

    val latestTabId by rememberUpdatedState(currentTab.id)
    val latestAllowHttp by rememberUpdatedState(settings.allowCleartextHttp)
    val latestJsEnabled by rememberUpdatedState(settings.browserJavaScriptEnabled)
    val latestDesktopMode by rememberUpdatedState(desktopMode)

    LaunchedEffect(settings.browserMediaSnifferEnabled) {
        viewModel.snifferEnabledSnapshot = settings.browserMediaSnifferEnabled
    }

    BackHandler(enabled = showFindBar || isAddressFocused || webCanGoBack) {
        when {
            showFindBar -> {
                showFindBar = false
                findQuery = ""
                webViewRef?.clearMatches()
            }
            isAddressFocused -> {
                focusManager.clearFocus()
                addressText = currentTab.url
            }
            else -> webViewRef?.goBack()
        }
    }

    var showMenu by remember { mutableStateOf(false) }
    var showTabsDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showDetectedSheet by remember { mutableStateOf(false) }
    var showDownloadsSheet by remember { mutableStateOf(false) }
    var detectedFilter by remember { mutableStateOf<MediaCategory?>(null) }

    val isBookmarked = bookmarks.any { it.url == currentTab.url }
    val isHttps = currentTab.url.startsWith("https://", ignoreCase = true)
    val activeLocalCount = localDownloads.count { it.status == BrowserDownloadStatus.DOWNLOADING }

    fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isNotBlank() && !trimmed.startsWith("http", true)) {
            viewModel.recordSearchQuery(trimmed)
        }
        val normalized = viewModel.normalizeInputToUrl(trimmed, settings.browserHomeUrl)
        focusManager.clearFocus()
        isAddressFocused = false
        viewModel.updateActiveTab(url = normalized)
        showSpeedDial = false
        webViewRef?.loadUrl(normalized)
    }

    LaunchedEffect(currentTab.id, sessionRestored) {
        if (!sessionRestored) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        val restored = viewModel.restoreTabWebViewState(currentTab.id, wv)
        if (!restored && wv.url != currentTab.url) {
            wv.loadUrl(currentTab.url)
        }
        webCanGoBack = wv.canGoBack()
    }

    DisposableEffect(currentTab.id) {
        onDispose {
            webViewRef?.let { wv -> viewModel.saveTabWebViewState(currentTab.id, wv) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                viewModel.saveTabWebViewState(latestTabId, wv)
                wv.stopLoading()
                wv.destroy()
            }
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        // Address Bar Row with HTTPS Lock + Clear + Bookmark + Downloads + Tabs + Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.cardSurface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = addressText,
                onValueChange = { addressText = it },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { isAddressFocused = it.isFocused }
                    .testTag("browser_url_input"),
                placeholder = { Text(stringResource(R.string.browser_url_hint)) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.WarningAmber,
                        contentDescription = if (isHttps) "Secure HTTPS" else "Insecure HTTP",
                        tint = if (isHttps) tokens.success else tokens.warning,
                        modifier = Modifier.size(18.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigateTo(addressText) }),
                shape = RoundedCornerShape(tokens.smallRadius),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAddressFocused && addressText.isNotEmpty()) {
                            VaIconButton(onClick = { addressText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear URL", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            VaIconButton(onClick = { viewModel.toggleBookmark(currentTab.title, currentTab.url) }) {
                                Icon(
                                    if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = stringResource(R.string.browser_bookmarks),
                                    tint = if (isBookmarked) tokens.primaryAccent else tokens.iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            )
            Spacer(Modifier.width(2.dp))
            VaIconButton(onClick = { showTabsDialog = true }) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Tab, contentDescription = stringResource(R.string.browser_tabs), tint = tokens.iconTint)
                    Text(tabs.size.toString(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
            Box {
                VaIconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.browser_more), tint = tokens.iconTint)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (activeLocalCount > 0) "Local Downloads ($activeLocalCount active)"
                                else "Local Downloads (${localDownloads.size})"
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            showDownloadsSheet = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.browser_send_to_dl)) },
                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onSendToDownloader(currentTab.url)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (desktopMode) "Mobile Site" else "Desktop Site") },
                        leadingIcon = {
                            Icon(if (desktopMode) Icons.Rounded.PhoneAndroid else Icons.Rounded.DesktopWindows, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            viewModel.toggleDesktopMode()
                            webViewRef?.let { wv ->
                                wv.settings.userAgentString = if (!desktopMode) HybridExtractionEngine.DESKTOP_UA else HybridExtractionEngine.MOBILE_UA
                                wv.reload()
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("VD Ad Shield: ${if (adBlockEnabled) "ON ($blockedCount)" else "OFF"}") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (adBlockEnabled) tokens.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = {
                            viewModel.toggleAdBlock()
                            showMenu = false
                            webViewRef?.reload()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Find in Page") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            showFindBar = !showFindBar
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.browser_bookmarks)) },
                        leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            showBookmarksDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.browser_history)) },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            showHistoryDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.browser_copy_link)) },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("URL", currentTab.url))
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    LocaleHelper.getLocalizedString(context, settings.language, R.string.browser_copied_link)
                                )
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_share)) },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, currentTab.url)
                            }
                            context.startActivity(Intent.createChooser(share, currentTab.title))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.browser_open_external)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentTab.url))) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear Browsing Data") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = tokens.danger) },
                        onClick = {
                            showMenu = false
                            viewModel.clearHistory()
                            viewModel.resetBlockedCount()
                            runCatching {
                                webViewRef?.clearCache(true)
                                webViewRef?.clearHistory()
                                CookieManager.getInstance().removeAllCookies(null)
                            }
                            scope.launch { snackbarHostState.showSnackbar("Cleared browsing data") }
                        }
                    )
                }
            }
        }

        // Persistent Recent Searches strip when user focuses address bar
        AnimatedVisibility(visible = isAddressFocused && recentSearches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.elevatedSurface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.primaryAccent)
                val filteredSearches = remember(recentSearches, addressText) {
                    if (addressText.isBlank() || addressText == currentTab.url) recentSearches.take(10)
                    else recentSearches.filter { it.contains(addressText, ignoreCase = true) }.take(10)
                }
                filteredSearches.forEach { q ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.cardSurface,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                            addressText = q
                            navigateTo(q)
                        }
                    ) {
                        Text(
                            text = q,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Quick-Access Speed Dial Strip + live Ad Block Shield count badge
        AnimatedVisibility(visible = showSpeedDial || blockedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.cardSurface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (adBlockEnabled) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.success.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.toggleAdBlock()
                                webViewRef?.reload()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = tokens.success, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (blockedCount > 0) "$blockedCount blocked" else "Shield ON",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.success
                            )
                        }
                    }
                }
                SPEED_DIAL_SITES.forEach { (label, siteUrl) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.elevatedSurface,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { navigateTo(siteUrl) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Real Find-in-Page Bar
        AnimatedVisibility(visible = showFindBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.elevatedSurface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = { q ->
                        findQuery = q
                        if (q.isNotBlank()) webViewRef?.findAllAsync(q) else webViewRef?.clearMatches()
                    },
                    placeholder = { Text("Find in page…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                VaIconButton(onClick = { webViewRef?.findNext(false) }) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
                }
                VaIconButton(onClick = { webViewRef?.findNext(true) }) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
                }
                VaIconButton(onClick = {
                    showFindBar = false
                    findQuery = ""
                    webViewRef?.clearMatches()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close find bar")
                }
            }
        }

        if (currentTab.isLoading && currentTab.progress in 1..99) {
            Row(
                modifier = Modifier.fillMaxWidth().background(tokens.cardSurface).padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PulsingRippleLoader(size = 20.dp)
                LinearProgressIndicator(
                    progress = { currentTab.progress / 100f },
                    modifier = Modifier.weight(1f).height(3.dp),
                    color = tokens.primaryAccent
                )
                Text("${currentTab.progress}%", style = MaterialTheme.typography.labelSmall, color = tokens.primaryAccent)
            }
        }

        // WebView Viewport
        Box(modifier = Modifier.weight(1f)) {
            val wvErr = webViewInitError
            if (wvErr != null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(wvErr, style = MaterialTheme.typography.bodyMedium, color = tokens.danger)
                    Spacer(Modifier.height(12.dp))
                    VaButton(onClick = { onSendToDownloader(currentTab.url) }) {
                        Text(stringResource(R.string.browser_send_to_dl))
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        runCatching {
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                this.settings.apply {
                                    javaScriptEnabled = latestJsEnabled
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    @Suppress("DEPRECATION")
                                    allowFileAccessFromFileURLs = false
                                    @Suppress("DEPRECATION")
                                    allowUniversalAccessFromFileURLs = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    javaScriptCanOpenWindowsAutomatically = false
                                    setSupportMultipleWindows(true)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        safeBrowsingEnabled = true
                                    }
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    setSupportZoom(true)
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    userAgentString = if (latestDesktopMode) HybridExtractionEngine.DESKTOP_UA else HybridExtractionEngine.MOBILE_UA
                                }
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, !viewModel.adBlockEnabledSnapshot)

                                // Real local-storage download listener for ANY file tapped in the browser
                                setDownloadListener { dlUrl, userAgent, contentDisposition, mimetype, _ ->
                                    if (!dlUrl.isNullOrBlank()) {
                                        viewModel.startLocalDownload(
                                            url = dlUrl,
                                            userAgent = userAgent,
                                            contentDisposition = contentDisposition,
                                            mimeType = mimetype,
                                            referer = url
                                        )
                                        showDownloadsSheet = true
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Downloading to Downloads/VDPlayer…")
                                        }
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    private var lastProgress = -1
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        if (newProgress == 0 || newProgress == 100 || kotlin.math.abs(newProgress - lastProgress) >= 5) {
                                            lastProgress = newProgress
                                            viewModel.updateActiveTab(progress = newProgress, isLoading = newProgress < 100)
                                        }
                                        if (newProgress >= 10 && viewModel.adBlockEnabledSnapshot) {
                                            view?.evaluateJavascript(BrowserAdBlocker.COSMETIC_AND_POPUP_SHIELD_JS, null)
                                        }
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        if (!title.isNullOrBlank()) viewModel.updateActiveTab(title = title)
                                    }

                                    // Block unwanted ad popups & popunders cleanly
                                    override fun onCreateWindow(
                                        view: WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: Message?
                                    ): Boolean {
                                        if (!isUserGesture && viewModel.adBlockEnabledSnapshot) {
                                            viewModel.recordBlockedPopup()
                                            return false
                                        }
                                        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                        val temp = WebView(ctx)
                                        temp.webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(v: WebView?, req: WebResourceRequest?): Boolean {
                                                val target = req?.url?.toString().orEmpty()
                                                if (target.isNotBlank()) {
                                                    if (viewModel.adBlockEnabledSnapshot && BrowserAdBlocker.shouldBlock(target, false)) {
                                                        viewModel.recordBlockedPopup()
                                                    } else {
                                                        view?.loadUrl(target)
                                                    }
                                                }
                                                temp.destroy()
                                                return true
                                            }
                                        }
                                        transport.webView = temp
                                        resultMsg.sendToTarget()
                                        return true
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        viewModel.clearDetectedMedia()
                                        viewModel.resetBlockedCount()
                                        webCanGoBack = view?.canGoBack() == true
                                        if (viewModel.adBlockEnabledSnapshot) {
                                            view?.evaluateJavascript(BrowserAdBlocker.COSMETIC_AND_POPUP_SHIELD_JS, null)
                                        }
                                    }

                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val reqUri = request?.url ?: return false
                                        val fullUrl = reqUri.toString()
                                        val scheme = reqUri.scheme?.lowercase().orEmpty()
                                        if (viewModel.adBlockEnabledSnapshot && BrowserAdBlocker.shouldBlockNavigation(fullUrl)) {
                                            viewModel.recordBlockedPopup()
                                            return true
                                        }
                                        return when {
                                            scheme == "https" -> false
                                            scheme == "http" -> !latestAllowHttp
                                            scheme in setOf("javascript", "file", "content", "data", "about") -> true
                                            else -> {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, reqUri)) }
                                                true
                                            }
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        webCanGoBack = view?.canGoBack() == true
                                        val resolvedUrl = url ?: return
                                        val pageTitle = view?.title ?: resolvedUrl
                                        viewModel.updateActiveTab(url = resolvedUrl, title = pageTitle, isLoading = false, progress = 100)
                                        viewModel.recordVisit(pageTitle, resolvedUrl)

                                        if (viewModel.adBlockEnabledSnapshot) {
                                            view?.evaluateJavascript(BrowserAdBlocker.COSMETIC_AND_POPUP_SHIELD_JS, null)
                                        }

                                        if (viewModel.snifferEnabledSnapshot) {
                                            view?.evaluateJavascript(
                                                """
                                                (function() {
                                                    var out = [];
                                                    document.querySelectorAll('video,video source,audio,audio source').forEach(function(el) {
                                                        var s = el.currentSrc || el.src;
                                                        if (s && s.indexOf('http') === 0) out.push({u:s, k:el.tagName==='AUDIO'?'a':'v'});
                                                    });
                                                    document.querySelectorAll('img').forEach(function(img) {
                                                        var s = img.currentSrc || img.src;
                                                        if (s && s.indexOf('http') === 0 && img.naturalWidth >= 240 && img.naturalHeight >= 240) {
                                                            out.push({u:s, k:'i'});
                                                        }
                                                    });
                                                    return JSON.stringify(out.slice(0, 40));
                                                })();
                                                """.trimIndent()
                                            ) { raw ->
                                                runCatching {
                                                    val unwrapped = JSONTokener(raw ?: return@runCatching).nextValue() as? String
                                                        ?: return@runCatching
                                                    val arr = JSONArray(unwrapped)
                                                    for (i in 0 until arr.length()) {
                                                        val obj = arr.optJSONObject(i) ?: continue
                                                        val foundUrl = obj.optString("u").trim()
                                                        val kind = obj.optString("k")
                                                        if (foundUrl.startsWith("http", ignoreCase = true)) {
                                                            val mime = when (kind) {
                                                                "a" -> "audio/mpeg"
                                                                "i" -> "image/jpeg"
                                                                else -> if (foundUrl.contains(".mp3", true) || foundUrl.contains(".m4a", true)) {
                                                                    "audio/mpeg"
                                                                } else {
                                                                    "video/mp4"
                                                                }
                                                            }
                                                            viewModel.onMediaUrlSniffed(foundUrl, mime, pageTitle)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                        val reqUrl = request?.url?.toString().orEmpty()
                                        val isMain = request?.isForMainFrame == true
                                        if (reqUrl.isNotBlank()) {
                                            viewModel.interceptBlockedRequest(reqUrl, isMain)?.let { return it }
                                        }
                                        runCatching {
                                            if (viewModel.snifferEnabledSnapshot && reqUrl.isNotBlank()) {
                                                val qIdx = reqUrl.indexOf('?')
                                                val cleanEnd = if (qIdx >= 0) qIdx else reqUrl.length
                                                val detectedMime = when {
                                                    cleanEnd > 4 && (reqUrl.regionMatches(cleanEnd - 4, ".mp4", 0, 4, true) ||
                                                        reqUrl.regionMatches(cleanEnd - 4, ".m4v", 0, 4, true)) -> "video/mp4"
                                                    cleanEnd > 5 && reqUrl.regionMatches(cleanEnd - 5, ".webm", 0, 5, true) -> "video/webm"
                                                    cleanEnd > 4 && reqUrl.regionMatches(cleanEnd - 4, ".mp3", 0, 4, true) -> "audio/mpeg"
                                                    cleanEnd > 4 && reqUrl.regionMatches(cleanEnd - 4, ".m4a", 0, 4, true) -> "audio/mp4"
                                                    cleanEnd > 4 && reqUrl.regionMatches(cleanEnd - 4, ".ogg", 0, 4, true) -> "audio/ogg"
                                                    else -> null
                                                }
                                                if (detectedMime != null) {
                                                    viewModel.onMediaUrlSniffed(reqUrl, detectedMime, viewModel.activeTabTitleSnapshot)
                                                }
                                            }
                                        }
                                        return super.shouldInterceptRequest(view, request)
                                    }
                                }

                                val restored = viewModel.restoreTabWebViewState(currentTab.id, this)
                                if (!restored) loadUrl(currentTab.url)
                                webViewRef = this
                            }
                        }.getOrElse { ex ->
                            webViewInitError = "Browser WebView is unavailable on this device."
                            android.view.View(ctx)
                        }
                    },
                    update = { wv ->
                        if (wv is WebView) {
                            if (wv.settings.javaScriptEnabled != latestJsEnabled) {
                                wv.settings.javaScriptEnabled = latestJsEnabled
                            }
                            val desiredUa = if (latestDesktopMode) HybridExtractionEngine.DESKTOP_UA else HybridExtractionEngine.MOBILE_UA
                            if (wv.settings.userAgentString != desiredUa) {
                                wv.settings.userAgentString = desiredUa
                            }
                            runCatching {
                                CookieManager.getInstance().setAcceptThirdPartyCookies(wv, !adBlockEnabled)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Media Detected Floating Action Pill
            androidx.compose.animation.AnimatedVisibility(
                visible = detectedMedia.isNotEmpty(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = { showDetectedSheet = true },
                    icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    text = { Text(stringResource(R.string.browser_media_found, detectedMedia.size)) },
                    containerColor = tokens.primaryAccent,
                    contentColor = Color.White
                )
            }
        }

        // Bottom Browser Navigation Toolbar (48.dp touch targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.cardSurface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VaIconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = tokens.iconTint)
            }
            VaIconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = stringResource(R.string.browser_forward), tint = tokens.iconTint)
            }
            VaIconButton(onClick = {
                if (currentTab.isLoading) webViewRef?.stopLoading() else webViewRef?.reload()
            }) {
                Icon(
                    if (currentTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = if (currentTab.isLoading) "Stop loading" else stringResource(R.string.browser_refresh),
                    tint = tokens.iconTint
                )
            }
            VaIconButton(onClick = {
                showSpeedDial = !showSpeedDial
                navigateTo(settings.browserHomeUrl)
            }) {
                Icon(Icons.Rounded.Home, contentDescription = stringResource(R.string.browser_home), tint = tokens.iconTint)
            }
            VaIconButton(onClick = { showDownloadsSheet = true }) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = "Local Downloads",
                        tint = if (activeLocalCount > 0) tokens.success else tokens.iconTint
                    )
                }
            }
            VaIconButton(onClick = { onSendToDownloader(currentTab.url) }) {
                Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.browser_send_to_dl), tint = tokens.primaryAccent)
            }
        }
    }

    // Local Storage Browser Downloads Bottom Sheet
    if (showDownloadsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDownloadsSheet = false },
            containerColor = tokens.cardSurface
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Local Downloads (Downloads/VDPlayer)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    VaTextButton(onClick = { showDownloadsSheet = false }) {
                        Text(stringResource(R.string.btn_close))
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (localDownloads.isEmpty()) {
                    Text(
                        "Any file downloaded inside the Browser (ZIP, PDF, APK, video, audio, photo) saves straight to your phone's Downloads/VDPlayer folder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(300.dp)
                    ) {
                        items(localDownloads, key = { it.id }) { item ->
                            VaCard(contentPadding = PaddingValues(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val sizeLabel = if (item.totalBytes > 0) {
                                                "${FormatUtils.formatBytes(item.downloadedBytes)} / ${FormatUtils.formatBytes(item.totalBytes)}"
                                            } else {
                                                FormatUtils.formatBytes(item.downloadedBytes)
                                            }
                                            Text(
                                                text = when (item.status) {
                                                    BrowserDownloadStatus.DOWNLOADING -> "Downloading • $sizeLabel"
                                                    BrowserDownloadStatus.COMPLETED -> "Saved • $sizeLabel • ${item.savedPathLabel}"
                                                    BrowserDownloadStatus.FAILED -> "Failed: ${item.error ?: "Error"}"
                                                    BrowserDownloadStatus.CANCELLED -> "Cancelled"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (item.status) {
                                                    BrowserDownloadStatus.COMPLETED -> tokens.success
                                                    BrowserDownloadStatus.FAILED -> tokens.danger
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (item.status == BrowserDownloadStatus.DOWNLOADING) {
                                            VaIconButton(onClick = { viewModel.localDownloader.cancelDownload(item.id) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                                            }
                                        } else {
                                            VaIconButton(onClick = { viewModel.localDownloader.removeRecord(item.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Remove")
                                            }
                                        }
                                    }
                                    if (item.status == BrowserDownloadStatus.DOWNLOADING) {
                                        if (item.totalBytes > 0) {
                                            LinearProgressIndicator(
                                                progress = { item.progressPercent / 100f },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        }
                                    } else if (item.status == BrowserDownloadStatus.COMPLETED) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            VaButton(
                                                onClick = { viewModel.localDownloader.openDownloadedFile(item) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Open")
                                            }
                                            VaOutlinedButton(
                                                onClick = { viewModel.localDownloader.shareDownloadedFile(item) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(stringResource(R.string.action_share))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Upgraded Detected Media Sheet (Save Local OR Send to Smart Downloader!)
    if (showDetectedSheet) {
        val displayed = remember(detectedMedia, detectedFilter) {
            if (detectedFilter == null) detectedMedia else detectedMedia.filter { it.category == detectedFilter }
        }
        ModalBottomSheet(
            onDismissRequest = { showDetectedSheet = false },
            containerColor = tokens.cardSurface
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(stringResource(R.string.browser_detected_media_title, detectedMedia.size), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = detectedFilter == null, onClick = { detectedFilter = null }, label = { Text("All (${detectedMedia.size})") })
                    FilterChip(
                        selected = detectedFilter == MediaCategory.VIDEO,
                        onClick = { detectedFilter = MediaCategory.VIDEO },
                        label = { Text("Video (${detectedMedia.count { it.category == MediaCategory.VIDEO }})") }
                    )
                    FilterChip(
                        selected = detectedFilter == MediaCategory.AUDIO,
                        onClick = { detectedFilter = MediaCategory.AUDIO },
                        label = { Text("Audio (${detectedMedia.count { it.category == MediaCategory.AUDIO }})") }
                    )
                    FilterChip(
                        selected = detectedFilter == MediaCategory.IMAGE,
                        onClick = { detectedFilter = MediaCategory.IMAGE },
                        label = { Text("Photos (${detectedMedia.count { it.category == MediaCategory.IMAGE }})") }
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(320.dp)) {
                    items(displayed, key = { it.url }, contentType = { "detected_media" }) { media ->
                        VaCard(contentPadding = PaddingValues(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (media.category == MediaCategory.IMAGE) {
                                        AsyncImage(
                                            model = media.url,
                                            contentDescription = media.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(tokens.elevatedSurface)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(media.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(media.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        VaStatusChip(media.mimeType, tokens.tertiaryAccent)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VaOutlinedButton(
                                        onClick = {
                                            viewModel.startLocalDownload(
                                                url = media.url,
                                                mimeType = media.mimeType,
                                                referer = currentTab.url
                                            )
                                            showDetectedSheet = false
                                            showDownloadsSheet = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Save Local")
                                    }
                                    VaButton(
                                        onClick = {
                                            showDetectedSheet = false
                                            onSendToDownloader(media.url)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(stringResource(R.string.browser_download_btn))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Tabs Dialog
    if (showTabsDialog) {
        AlertDialog(
            onDismissRequest = { showTabsDialog = false },
            title = { Text(stringResource(R.string.browser_tabs_title, tabs.size)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaButton(
                        onClick = {
                            viewModel.openNewTab(settings.browserHomeUrl)
                            showTabsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.browser_new_tab))
                    }
                    tabs.forEachIndexed { idx, tab ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectTab(idx)
                                    showTabsDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${idx + 1}. ${tab.title}",
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (idx == activeIdx) tokens.primaryAccent else MaterialTheme.colorScheme.onSurface
                            )
                            if (tabs.size > 1) {
                                VaIconButton(onClick = { viewModel.closeTab(idx) }, animatePress = false) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.browser_close_tab))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { VaTextButton(onClick = { showTabsDialog = false }) { Text(stringResource(R.string.btn_close)) } }
        )
    }

    // Bookmarks Dialog with search + delete
    if (showBookmarksDialog) {
        var bmSearch by remember { mutableStateOf("") }
        val filteredBm = bookmarks.filter { bmSearch.isBlank() || it.title.contains(bmSearch, true) || it.url.contains(bmSearch, true) }
        AlertDialog(
            onDismissRequest = { showBookmarksDialog = false },
            title = { Text(stringResource(R.string.browser_bookmarks)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = bmSearch,
                        onValueChange = { bmSearch = it },
                        placeholder = { Text("Search bookmarks…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        if (filteredBm.isEmpty()) {
                            item { Text(stringResource(R.string.browser_no_bookmarks)) }
                        } else {
                            items(filteredBm, key = { it.id }, contentType = { "bookmark" }) { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navigateTo(bm.url)
                                            showBookmarksDialog = false
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(bm.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    VaIconButton(onClick = { viewModel.deleteBookmark(bm.url) }, animatePress = false) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete bookmark", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { VaTextButton(onClick = { showBookmarksDialog = false }) { Text(stringResource(R.string.btn_close)) } }
        )
    }

    // History Dialog with search + recent searches tab
    if (showHistoryDialog) {
        var histSearch by remember { mutableStateOf("") }
        val filteredHist = history.filter { histSearch.isBlank() || it.title.contains(histSearch, true) || it.url.contains(histSearch, true) }
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text(stringResource(R.string.browser_history)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = histSearch,
                        onValueChange = { histSearch = it },
                        placeholder = { Text("Search history…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        if (filteredHist.isEmpty()) {
                            item { Text(stringResource(R.string.browser_no_history)) }
                        } else {
                            items(filteredHist, key = { it.id }, contentType = { "history" }) { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navigateTo(entry.url)
                                            showHistoryDialog = false
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { VaTextButton(onClick = { showHistoryDialog = false }) { Text(stringResource(R.string.btn_close)) } },
            dismissButton = {
                VaTextButton(onClick = { viewModel.clearHistory() }) {
                    Text(stringResource(R.string.btn_clear), color = tokens.danger)
                }
            }
        )
    }
}
