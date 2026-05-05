package com.vivek.agriflow.notifications

import com.vivek.agriflow.domain.models.FieldAlarm

actual class AlarmScheduler actual constructor() {
    actual fun schedule(alarm: FieldAlarm) = Unit
    actual fun cancel(alarmId: String) = Unit
}
