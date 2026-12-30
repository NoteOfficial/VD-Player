package com.tkofficial.videodownloder.services

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.tkofficial.videodownloder.core.DownloaderVaApp
import com.tkofficial.videodownloder.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var collectorJob: Job? = null
    private var stopDebounceJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastSummaryUpdateMs = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = applicationContext as? DownloaderVaApp ?: return START_NOT_STICKY
        val notifHelper = app.container.notificationHelper
        val count = app.container.downloadEngine.activeCount.value.coerceAtLeast(1)
        val notification = notifHelper.buildForegroundSummaryNotification(count)

        acquireWakeLock()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.FOREGROUND_SERVICE_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NotificationHelper.FOREGROUND_SERVICE_ID, notification)
        }

        if (collectorJob == null || collectorJob?.isActive != true) {
            val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val downloadDao = app.container.database.downloadDao()
            var sawActive = false

            collectorJob = serviceScope.launch {
                combine(
                    app.container.downloadEngine.activeCount,
                    downloadDao.observeActiveDownloads()
                ) { engineActive, dbActiveList ->
                    engineActive to dbActiveList
                }.collect { (engineActive, dbActiveList) ->
                    val downloadingList = dbActiveList.filter { it.status == "DOWNLOADING" || it.status == "QUEUED" }
                    val effectiveCount = maxOf(engineActive, downloadingList.size)
                    if (effectiveCount > 0) {
                        sawActive = true
                        stopDebounceJob?.cancel()
                        acquireWakeLock()
                        val now = System.currentTimeMillis()
                        if (now - lastSummaryUpdateMs >= 2000L || lastSummaryUpdateMs == 0L) {
                            lastSummaryUpdateMs = now
                            if (notifHelper.hasNotificationPermission()) {
                                val topItem = downloadingList.firstOrNull { it.status == "DOWNLOADING" }
                                    ?: downloadingList.firstOrNull()
                                runCatching {
                                    notifManager.notify(
                                        NotificationHelper.FOREGROUND_SERVICE_ID,
                                        notifHelper.buildForegroundSummaryNotification(effectiveCount, topItem)
                                    )
                                }
                            }
                        }
                    } else {
                        stopDebounceJob?.cancel()
                        stopDebounceJob = serviceScope.launch {
                            delay(if (sawActive) 450L else 1200L)
                            val stillIdle = app.container.downloadEngine.activeCount.value <= 0 &&
                                downloadDao.getRunningCount() <= 0
                            if (stillIdle) {
                                releaseWakeLock()
                                stopForeground(STOP_FOREGROUND_REMOVE)
                                stopSelf()
                            }
                        }
                    }
                }
            }
        }

        return START_NOT_STICKY
    }

    /** Android 15+ limits dataSync services; the app crashes unless the service stops here. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        (applicationContext as? DownloaderVaApp)?.container?.downloadEngine?.let {
            it.fgsTimedOut = true
            it.pauseAll()
        }
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep active downloads running even when user swipes the app from Recents.
        super.onTaskRemoved(rootIntent)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopDebounceJob?.cancel()
        collectorJob?.cancel()
        serviceScope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VDPlayer:DownloadWakeLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld != true) {
                // Bounded 15-minute safety timeout so the CPU can never stay pinned indefinitely.
                wakeLock?.acquire(15L * 60L * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
    }
}
