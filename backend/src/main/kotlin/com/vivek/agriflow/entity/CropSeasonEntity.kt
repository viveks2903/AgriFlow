package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "crop_seasons")
data class CropSeasonEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(name = "field_id", nullable = false, length = 36)
    val fieldId: String = "",
    @Column(name = "crop_type", nullable = false, length = 50)
    var cropType: String = "",
    @Column(name = "sowing_date", nullable = false)
    var sowingDate: LocalDate = LocalDate.now(),
    @Column(name = "expected_harvest_date")
    var expectedHarvestDate: LocalDate? = null,
    @Column(length = 500)
    var notes: String? = null,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
