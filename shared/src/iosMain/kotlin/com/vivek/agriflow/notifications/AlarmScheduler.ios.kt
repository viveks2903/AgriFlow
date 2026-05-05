package com.vivek.agriflow.notifications

import com.vivek.agriflow.domain.models.FieldAlarm
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toNSDate
import kotlinx.datetime.toInstant
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.currentCalendar
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

actual class AlarmScheduler actual constructor() {
    private val center = UNUserNotificationCenter.currentNotificationCenter()

    actual fun schedule(alarm: FieldAlarm) {
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound,
            completionHandler = { _, _ -> },
        )

        val instant = alarm.scheduledAt.toInstant(TimeZone.currentSystemDefault())
        val dateComponents = NSCalendar.currentCalendar.components(
            unitFlags = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or
                NSCalendarUnitHour or NSCalendarUnitMinute,
            fromDate = instant.toNSDate(),
        )

        val content = UNMutableNotificationContent().apply {
            setTitle(alarm.title)
            setBody(alarm.notes ?: "Scheduled farm activity is due.")
        }

        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
            dateComponents = dateComponents,
            repeats = false,
        )
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = alarm.id,
            content = content,
            trigger = trigger,
        )
        center.addNotificationRequest(request, withCompletionHandler = null)
    }

    actual fun cancel(alarmId: String) {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(alarmId))
    }
}
