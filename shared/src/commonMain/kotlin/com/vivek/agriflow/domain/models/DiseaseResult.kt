package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.DiseaseSeverity
import com.vivek.agriflow.domain.enums.TreatmentType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.serializers.LocalDateTimeIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class DiseaseResult(
    val diagnosisId: String,
    val diseaseName: String,
    val confidence: Double,
    val severity: DiseaseSeverity,
    val description: String,
    val treatments: List<Treatment>,
    val prevention: List<String>,
    val imageUrl: String? = null,
    val cropType: CropType? = null,
    @Serializable(with = LocalDateTimeIso8601Serializer::class)
    val diagnosedAt: LocalDateTime? = null,
)

@Serializable
data class Treatment(
    val type: TreatmentType,
    val product: String,
    val dosage: String,
    val instructions: String,
)
