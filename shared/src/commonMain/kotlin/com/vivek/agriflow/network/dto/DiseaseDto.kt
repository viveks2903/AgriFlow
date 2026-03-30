package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.models.DiseaseResult
import kotlinx.serialization.Serializable

@Serializable
data class DiseaseDetectRequest(
    val imageBase64: String,
    val cropType: String,
    val farmId: String,
)

@Serializable
data class DiseaseDetectResponse(
    val result: DiseaseResult,
)

@Serializable
data class DiseaseHistoryResponse(
    val diagnoses: List<DiseaseResult>,
)
