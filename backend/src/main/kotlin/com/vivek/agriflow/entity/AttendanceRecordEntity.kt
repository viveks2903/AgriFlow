package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
    name = "attendance_records",
    uniqueConstraints = [UniqueConstraint(columnNames = ["employee_id", "date"])],
)
data class AttendanceRecordEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "employee_id", nullable = false, length = 36)
    val employeeId: String = "",
    @Column(nullable = false)
    val date: LocalDate = LocalDate.now(),
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    @Column(name = "marked_by", nullable = false, length = 36)
    val markedBy: String = "",
    @Column(length = 500)
    val notes: String? = null,
    @Column(name = "synced_at")
    val syncedAt: LocalDateTime? = null,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)

enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    HALF_DAY,
    LEAVE,
}
