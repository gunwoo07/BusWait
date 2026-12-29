package com.example.busalert13

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BusMonitorService : Service() {
    companion object {
        private const val TAG = "BusMonitorService"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var alarmPlayer: AlarmPlayer
    private lateinit var notificationHelper: BusNotificationHelper

    private var monitoringJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        BusStateStore.loadStop(this)

        alarmPlayer = AlarmPlayer(applicationContext)
        notificationHelper = BusNotificationHelper(applicationContext)
        notificationHelper.createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            BusActions.ACTION_START -> startMonitoring(intent)
            BusActions.ACTION_STOP -> stopEverythingAndSelf()
            else -> stopEverythingAndSelf()
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startMonitoring(intent: Intent) {
        val id = intent.getStringExtra(BusActions.EXTRA_ID) ?: return stopEverythingAndSelf()
        val detector = PassageDetector(id, BusStateStore.fleet.value.positions)
        val watch = Watch(BusWatchMode.MONITORING, id,
            intent.getStringExtra(BusActions.EXTRA_PLATE))
        BusStateStore.watch.value = watch
        alarmPlayer.stop()
        monitoringJob?.cancel()

        var notifiedStop = BusStateStore.stopOrder.value
        val notification = notificationHelper.buildMonitoringNotification(notifiedStop)
        startAsForeground(
            notification = notification,
            type = foregroundTypeDataSync()
        )

        monitoringJob = serviceScope.launch {
            while (isActive) {
                val snapshot = BusStateStore.refresh()
                val station = BusStateStore.stopOrder.value
                if (station != notifiedStop) {
                    startAsForeground(notificationHelper.buildMonitoringNotification(station), foregroundTypeDataSync())
                    notifiedStop = station
                }
                val detectionResult = detector.observe(snapshot.positions, station)
                if (detectionResult != null) {
                    onBusDetected(detectionResult)
                    break
                }

                BusStateStore.waitForRefresh(BusConfig.POLLING_INTERVAL_MS)
            }
        }
    }

    private fun onBusDetected(result: BusDetectionResult) {
        Log.d(TAG, "버스 감지됨")
        Log.d(TAG, "감지 위치=${result.locationText}")
        Log.d(TAG, "알림 메시지=${result.toAlarmMessage()}")

        monitoringJob = null

        BusStateStore.watch.value = BusStateStore.watch.value.copy(
            mode = BusWatchMode.ALARM, alarm = result.toAlarmMessage()
        )

        val alarmNotification = notificationHelper.buildAlarmNotification(result)
        startAsForeground(
            notification = alarmNotification,
            type = foregroundTypeDataSyncAndMediaPlayback()
        )

        alarmPlayer.playLoop()
    }

    private fun stopEverythingAndSelf() {
        monitoringJob?.cancel()
        monitoringJob = null

        alarmPlayer.stop()

        BusStateStore.watch.value = Watch()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        notificationHelper.cancelForegroundNotification()
        stopSelf()
    }

    private fun startAsForeground(notification: Notification, type: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                BusNotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification,
                type
            )
        } else {
            startForeground(
                BusNotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification
            )
        }
    }

    private fun foregroundTypeDataSync(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
    }

    private fun foregroundTypeDataSyncAndMediaPlayback(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
    }

    override fun onDestroy() {
        monitoringJob?.cancel()
        alarmPlayer.stop()
        serviceScope.cancel()
        BusStateStore.watch.value = Watch()
        super.onDestroy()
    }
}





