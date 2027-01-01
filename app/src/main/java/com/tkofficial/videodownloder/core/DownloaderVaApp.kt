package com.tkofficial.videodownloder.core

import android.app.Application
import android.content.Context
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.tkofficial.videodownloder.data.PreferencesRepository
import com.tkofficial.videodownloder.database.AppDatabase
import com.tkofficial.videodownloder.download.DownloadManagerEngine
import com.tkofficial.videodownloder.engine.CookieVault
import com.tkofficial.videodownloder.engine.DeviceGuardMonitor
import com.tkofficial.videodownloder.engine.HybridExtractionEngine
import com.tkofficial.videodownloder.media.MediaStudioEngine
import com.tkofficial.videodownloder.media.VideoCompressorEngine
import com.tkofficial.videodownloder.models.AppLanguage
import com.tkofficial.videodownloder.network.ApiConfigManager
import com.tkofficial.videodownloder.network.LinkAnalyzer
import com.tkofficial.videodownloder.notifications.NotificationHelper
import com.tkofficial.videodownloder.repositories.BackupRepository
import com.tkofficial.videodownloder.repositories.FileManagerRepository
import com.tkofficial.videodownloder.repositories.MediaLibraryRepository
import com.tkofficial.videodownloder.repositories.VaultRepository
import com.tkofficial.videodownloder.security.SecurityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getInstance(context)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(context)
    val securityManager: SecurityManager = SecurityManager(context)
    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.ENGLISH
    val notificationHelper: NotificationHelper = NotificationHelper(context) { currentLanguage }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val apiConfigManager: ApiConfigManager = ApiConfigManager(context, okHttpClient)

    val linkAnalyzer: LinkAnalyzer = LinkAnalyzer(okHttpClient)

    val cookieVault: CookieVault = CookieVault(context)

    val deviceGuardMonitor: DeviceGuardMonitor = DeviceGuardMonitor(context)

    val hybridExtractionEngine: HybridExtractionEngine = HybridExtractionEngine(
        context = context,
        okHttpClient = okHttpClient,
        cookieVault = cookieVault
    )

    val downloadEngine: DownloadManagerEngine = DownloadManagerEngine(
        context = context,
        okHttpClient = okHttpClient,
        downloadDao = database.downloadDao(),
        galleryDao = database.galleryDao(),
        systemDao = database.systemDao(),
        prefsRepo = preferencesRepository,
        notificationHelper = notificationHelper,
        hybridExtractionEngine = hybridExtractionEngine,
        deviceGuardMonitor = deviceGuardMonitor
    )

    val mediaLibraryRepository: MediaLibraryRepository = MediaLibraryRepository(
        context = context,
        galleryDao = database.galleryDao(),
        playerDao = database.playerLibraryDao()
    )

    val mediaStudioEngine: MediaStudioEngine = MediaStudioEngine(
        context = context,
        galleryDao = database.galleryDao()
    )

    val videoCompressorEngine: VideoCompressorEngine = VideoCompressorEngine(
        context = context,
        galleryDao = database.galleryDao()
    )

    val vaultRepository: VaultRepository = VaultRepository(
        context = context,
        systemDao = database.systemDao(),
        securityManager = securityManager
    )

    val fileManagerRepository: FileManagerRepository = FileManagerRepository(context)

    val backupRepository: BackupRepository = BackupRepository(
        context = context,
        prefsRepo = preferencesRepository,
        downloadDao = database.downloadDao(),
        galleryDao = database.galleryDao(),
        playerDao = database.playerLibraryDao(),
        systemDao = database.systemDao()
    )
}

class DownloaderVaApp : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        DeveloperIdentity.enforceIntegrityOrCrash(this)
        container = AppContainer(this)

        appScope.launch {
            container.notificationHelper.createChannels()
            container.preferencesRepository.settingsFlow
                .map { it.language }
                .distinctUntilChanged()
                .collect { lang ->
                    container.currentLanguage = lang
                    container.notificationHelper.createChannels()
                }
        }

        appScope.launch {
            container.database.downloadDao().pauseInterruptedOnBoot()
            val migPrefs = getSharedPreferences("vd_boot_flags", Context.MODE_PRIVATE)
            if (migPrefs.getBoolean("api_keystore_migration_v2_done", false)) {
                return@launch
            }
            val assetCfg = container.apiConfigManager.loadDefaultAssetConfig()
            val current = container.preferencesRepository.settingsFlow.first()
            val customKey = com.tkofficial.videodownloder.network.CustomApiConfig.effectiveApiKey()
            val currentNorm = ApiConfigManager.normalizeEndpointInput(current.customExtractorEndpoint)
            val secondaryNorm = ApiConfigManager.normalizeEndpointInput(current.secondaryExtractorEndpoint)
            val backupNorm = ApiConfigManager.normalizeEndpointInput(current.backupExtractorEndpoint)

            if (current.customExtractorEndpoint.isBlank() && !current.apiEnabled && assetCfg.enabled && assetCfg.primaryEndpoint.isNotBlank()) {
                val seededKey = if (current.encryptedExtractorApiKey.isBlank() && customKey.isNotBlank()) {
                    runCatching { container.securityManager.encryptSecretString(customKey) }.getOrDefault("")
                } else {
                    current.encryptedExtractorApiKey
                }
                container.preferencesRepository.updateSettings { s ->
                    val nextMap = s.platformApis.toMutableMap()
                    if (nextMap[com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE]?.endpoint.isNullOrBlank()) {
                        nextMap[com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE] =
                            com.tkofficial.videodownloder.models.PlatformApiEntry(
                                slot = com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE.name,
                                enabled = assetCfg.enabled,
                                endpoint = assetCfg.primaryEndpoint,
                                encryptedApiKey = seededKey
                            )
                    }
                    s.copy(
                        apiEnabled = assetCfg.enabled,
                        customExtractorEndpoint = assetCfg.primaryEndpoint,
                        secondaryExtractorEndpoint = assetCfg.secondaryEndpoint,
                        backupExtractorEndpoint = assetCfg.backupEndpoint,
                        apiVersion = assetCfg.apiVersion,
                        requestTimeoutSeconds = assetCfg.requestTimeoutSeconds,
                        connectTimeoutSeconds = assetCfg.connectTimeoutSeconds,
                        retryLimit = assetCfg.retryLimit,
                        encryptedExtractorApiKey = seededKey,
                        platformApis = nextMap,
                        allowCleartextHttp = s.allowCleartextHttp || com.tkofficial.videodownloder.network.CustomApiConfig.ALLOW_CLEARTEXT_HTTP
                    )
                }
            } else {
                val endpointsChanged = currentNorm.baseUrl != current.customExtractorEndpoint.trim() ||
                    secondaryNorm.baseUrl != current.secondaryExtractorEndpoint.trim() ||
                    backupNorm.baseUrl != current.backupExtractorEndpoint.trim()
                val decryptedExisting = if (current.encryptedExtractorApiKey.isNotBlank()) {
                    runCatching {
                        container.securityManager.decryptSecretString(current.encryptedExtractorApiKey)
                    }.getOrDefault("")
                } else {
                    ""
                }
                val cleanedExisting = ApiConfigManager.extractRawApiKey(decryptedExisting)
                val storedKeyNeedsCleanup = decryptedExisting.isNotBlank() && cleanedExisting != decryptedExisting.trim()
                val rawKeyToSeed = when {
                    storedKeyNeedsCleanup -> cleanedExisting
                    current.encryptedExtractorApiKey.isNotBlank() -> ""
                    !currentNorm.extractedApiKey.isNullOrBlank() -> currentNorm.extractedApiKey
                    customKey.isNotBlank() && (
                        currentNorm.baseUrl.trimEnd('/') == assetCfg.primaryEndpoint.trimEnd('/') ||
                            currentNorm.baseUrl.trimEnd('/') == com.tkofficial.videodownloder.network.CustomApiConfig.PRIMARY_ENDPOINT.trimEnd('/')
                        ) -> customKey
                    else -> ""
                }
                val needsAllInOneMigration = currentNorm.baseUrl.isNotBlank() &&
                    current.platformApis[com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE]?.endpoint.isNullOrBlank()
                if (endpointsChanged || storedKeyNeedsCleanup || rawKeyToSeed.isNotBlank() || needsAllInOneMigration) {
                    val encryptedSeed = if (rawKeyToSeed.isNotBlank()) {
                        runCatching { container.securityManager.encryptSecretString(rawKeyToSeed) }.getOrDefault("")
                    } else {
                        current.encryptedExtractorApiKey
                    }
                    container.preferencesRepository.updateSettings { s ->
                        val effectiveKey = when {
                            storedKeyNeedsCleanup && encryptedSeed.isNotBlank() -> encryptedSeed
                            s.encryptedExtractorApiKey.isBlank() && encryptedSeed.isNotBlank() -> encryptedSeed
                            else -> s.encryptedExtractorApiKey
                        }
                        val nextMap = s.platformApis.toMutableMap()
                        if (currentNorm.baseUrl.isNotBlank() &&
                            nextMap[com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE]?.endpoint.isNullOrBlank()
                        ) {
                            nextMap[com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE] =
                                com.tkofficial.videodownloder.models.PlatformApiEntry(
                                    slot = com.tkofficial.videodownloder.models.ApiPlatformSlot.ALL_IN_ONE.name,
                                    enabled = s.apiEnabled,
                                    endpoint = currentNorm.baseUrl,
                                    encryptedApiKey = effectiveKey
                                )
                        }
                        s.copy(
                            customExtractorEndpoint = currentNorm.baseUrl,
                            secondaryExtractorEndpoint = secondaryNorm.baseUrl,
                            backupExtractorEndpoint = backupNorm.baseUrl,
                            encryptedExtractorApiKey = effectiveKey,
                            platformApis = nextMap
                        )
                    }
                }
            }
            migPrefs.edit().putBoolean("api_keystore_migration_v2_done", true).apply()
        }
    }

    override fun newImageLoader(): ImageLoader {
        val fetcherDispatcher = Dispatchers.IO.limitedParallelism(6)
        val decoderDispatcher = Dispatchers.Default.limitedParallelism(3)
        val thumbOkHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val orig = chain.request()
                val urlStr = orig.url.toString()
                val referer = HybridExtractionEngine.inferCdnReferer(urlStr)
                val ua = HybridExtractionEngine.resolveCdnUserAgent(urlStr)
                val reqBuilder = orig.newBuilder()
                    .header("User-Agent", ua)
                    .header("Accept", "image/*,*/*;q=0.8")
                if (!referer.isNullOrBlank()) {
                    reqBuilder.header("Referer", referer)
                }
                val resp = chain.proceed(reqBuilder.build())
                if (resp.code in setOf(400, 403) && !referer.isNullOrBlank()) {
                    resp.close()
                    val retryReq = orig.newBuilder()
                        .removeHeader("Referer")
                        .header("User-Agent", HybridExtractionEngine.DESKTOP_UA)
                        .header("Accept", "image/*,*/*;q=0.8")
                        .build()
                    chain.proceed(retryReq)
                } else {
                    resp
                }
            }
            .build()
        return ImageLoader.Builder(this)
            .okHttpClient(thumbOkHttp)
            .fetcherDispatcher(fetcherDispatcher)
            .decoderDispatcher(decoderDispatcher)
            .bitmapFactoryMaxParallelism(4)
            .allowRgb565(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.30)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(128L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .components {
                add(FastMediaThumbKeyer())
                add(FastMediaThumbFetcher.Factory())
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
                add(VideoFrameDecoder.Factory())
            }
            .build()
    }
}
