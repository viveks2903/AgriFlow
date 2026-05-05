package com.vivek.agriflow.notifications

import com.vivek.agriflow.domain.models.FieldAlarm

expect class AlarmScheduler() {
    fun schedule(alarm: FieldAlarm)
    fun cancel(alarmId: String)
}
