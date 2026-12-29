package com.example.busalert13

import android.app.Notification
import android.app.Notification.Action
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon

class BusNotificationHelper(private val context: Context) {
    companion object {
        const val FOREGROUND_NOTIFICATION_ID = 1301

        private const val MONITORING_CHANNEL_ID = "bus_monitoring_channel"
        private const val ALARM_CHANNEL_ID = "bus_alarm_channel"
    }

    private val notificationManager: NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    fun createChannels() {
        val monitoringChannel = NotificationChannel(
            MONITORING_CHANNEL_ID,
            "버스 감시 상태",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "버스 감시 중 표시"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        val alarmChannel = NotificationChannel(
            ALARM_CHANNEL_ID,
            "버스 알람",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "버스가 선택한 정류장에 정차하거나 통과했을 때 표시"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(true)
        }

        notificationManager.createNotificationChannel(monitoringChannel)
        notificationManager.createNotificationChannel(alarmChannel)
    }

    fun buildMonitoringNotification(station: Int): Notification {
        return Notification.Builder(context, MONITORING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bus_notification)
            .setContentTitle("${BusConfig.BUS_LABEL} 감시 중")
            .setContentText("대방역 방면 · ${BusConfig.stopName(station)} 도착 알림")
            .setContentIntent(openAppPendingIntent())
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(stopAction("감시 중지"))
            .build()
    }

    fun buildAlarmNotification(result: BusDetectionResult): Notification {
        return Notification.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bus_notification)
            .setContentTitle("버스 알람")
            .setContentText(result.locationText)
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(result.toAlarmMessage())
            )
            .setContentIntent(openAppPendingIntent())
            .setOngoing(true)
            .setAutoCancel(false)
            .setShowWhen(true)
            .setCategory(Notification.CATEGORY_ALARM)
            .addAction(stopAction("알람 끄기"))
            .build()
    }

    fun cancelForegroundNotification() {
        notificationManager.cancel(FOREGROUND_NOTIFICATION_ID)
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        return PendingIntent.getActivity(
            context,
            2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopAction(title: String): Action {
        return Action.Builder(
            Icon.createWithResource(
                context,
                android.R.drawable.ic_menu_close_clear_cancel
            ),
            title,
            stopServicePendingIntent()
        ).build()
    }

    private fun stopServicePendingIntent(): PendingIntent {
        val intent = Intent(context, BusMonitorService::class.java).apply {
            action = BusActions.ACTION_STOP
        }

        return PendingIntent.getService(
            context,
            2002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}




