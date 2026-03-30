package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "disease_diagnoses")
data class DiseaseDiagnosisEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(name = "field_id", length = 36)
    val fieldId: String? = null,
    @Column(name = "crop_type", length = 50)
    val cropType: String? = null,
    @Column(name = "image_url", length = 500)
    val imageUrl: String? = null,
    @Column(name = "disease_name", length = 200)
    val diseaseName: String? = null,
    @Column
    val confidence: Double? = null,
    @Column(length = 20)
    val severity: String? = null,
    @Column(name = "treatments_json")
    val treatmentsJson: String? = null,
    @Column(name = "diagnosed_at")
    val diagnosedAt: LocalDateTime = LocalDateTime.now(),
)
