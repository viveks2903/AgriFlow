package com.vivek.agriflow.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        createChannel(notificationManager)

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Field Reminder"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "Scheduled farm activity is due."
        val notification = buildNotification(context, title, body)
        notificationManager.notify(intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0), notification)
    }

    private fun buildNotification(context: Context, title: String, body: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            Notification.Builder(context)
        }

        return builder
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()
    }

    private fun createChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Field Alarms",
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "agriflow-field-alarms"
        const val EXTRA_TITLE = "agriflow_alarm_title"
        const val EXTRA_BODY = "agriflow_alarm_body"
        const val EXTRA_NOTIFICATION_ID = "agriflow_alarm_notification_id"
    }
}
