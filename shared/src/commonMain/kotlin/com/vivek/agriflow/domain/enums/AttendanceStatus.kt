package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    HALF_DAY,
    LEAVE,
}
