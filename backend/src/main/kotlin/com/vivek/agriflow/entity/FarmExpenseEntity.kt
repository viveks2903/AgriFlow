package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "farm_expenses")
data class FarmExpenseEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(name = "crop_season_id", length = 36)
    val cropSeasonId: String? = null,
    @Column(nullable = false)
    val date: LocalDate = LocalDate.now(),
    @Column(nullable = false, length = 30)
    val category: String = "",
    @Column(length = 500)
    val description: String? = null,
    @Column(name = "amount_rs", nullable = false)
    val amountRs: Double = 0.0,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
