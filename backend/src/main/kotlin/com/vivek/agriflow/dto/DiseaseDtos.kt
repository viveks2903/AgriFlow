package com.vivek.agriflow.dto

import java.time.LocalDateTime

data class DiseaseDetectRequest(
    val imageBase64: String,
    val cropType: String,
    val farmId: String,
)

data class TreatmentDto(
    val type: String,
    val product: String,
    val dosage: String,
    val instructions: String,
)

data class DiseaseResultDto(
    val diagnosisId: String,
    val diseaseName: String,
    val confidence: Double,
    val severity: String,
    val description: String,
    val treatments: List<TreatmentDto>,
    val prevention: List<String>,
    val imageUrl: String?,
    val cropType: String? = null,
    val diagnosedAt: LocalDateTime?,
)
