package com.vivek.agriflow.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import com.vivek.agriflow.data.local.AndroidPlatformContext
import com.vivek.agriflow.domain.models.FieldAlarm
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

actual class AlarmScheduler actual constructor() {
    private val context = AndroidPlatformContext.requireContext()
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    actual fun schedule(alarm: FieldAlarm) {
        val triggerAtMillis = alarm.scheduledAt
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds()

        if (triggerAtMillis <= System.currentTimeMillis()) {
            return
        }

        val pendingIntent = pendingIntentFor(alarm.id, alarm.title, alarm.notes)
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT ->
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            else ->
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    actual fun cancel(alarmId: String) {
        val pendingIntent = pendingIntentFor(alarmId, null, null)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun pendingIntentFor(alarmId: String, title: String?, notes: String?): PendingIntent {
        val intent = Intent(context, AlarmReminderReceiver::class.java).apply {
            putExtra(AlarmReminderReceiver.EXTRA_TITLE, title ?: "Field Reminder")
            putExtra(AlarmReminderReceiver.EXTRA_BODY, notes ?: "Scheduled farm activity is due.")
            putExtra(AlarmReminderReceiver.EXTRA_NOTIFICATION_ID, alarmId.hashCode())
        }

        return PendingIntent.getBroadcast(
            context,
            alarmId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
