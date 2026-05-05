package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.models.DiseaseResult
import kotlinx.serialization.Serializable

@Serializable
data class DiseaseDetectRequest(
    val imageBase64: String,
    val cropType: String,
    val farmId: String,
)

typealias DiseaseDetectResponse = DiseaseResult

typealias DiseaseHistoryResponse = List<DiseaseResult>
