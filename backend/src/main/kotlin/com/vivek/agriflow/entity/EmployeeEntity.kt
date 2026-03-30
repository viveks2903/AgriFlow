package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "employees")
data class EmployeeEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(nullable = false, length = 200)
    var name: String = "",
    @Column(length = 15)
    var phone: String? = null,
    @Column(length = 50)
    var role: String = "field_worker",
    @Column(name = "daily_wage", nullable = false)
    var dailyWage: Double = 0.0,
    @Column(name = "join_date", nullable = false)
    var joinDate: LocalDate = LocalDate.now(),
    @Column(name = "is_active")
    var isActive: Boolean = true,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
