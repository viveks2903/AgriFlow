package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "farm_income")
data class FarmIncomeEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(name = "crop_season_id", length = 36)
    val cropSeasonId: String? = null,
    @Column(nullable = false)
    val date: LocalDate = LocalDate.now(),
    @Column(name = "crop_type", length = 50)
    val cropType: String? = null,
    @Column(name = "quantity_kg")
    val quantityKg: Double? = null,
    @Column(name = "price_per_kg_rs")
    val pricePerKgRs: Double? = null,
    @Column(name = "amount_rs", nullable = false)
    val amountRs: Double = 0.0,
    @Column(length = 200)
    val buyer: String? = null,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
