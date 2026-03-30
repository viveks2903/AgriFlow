package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.domain.models.DiseaseResult
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.DiseaseDetectRequest
import com.vivek.agriflow.network.dto.DiseaseDetectResponse
import com.vivek.agriflow.network.dto.DiseaseHistoryResponse
import com.vivek.agriflow.repository.DiseaseRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody

class DiseaseRepositoryImpl(
    private val client: HttpClient,
) : DiseaseRepository {

    override suspend fun detectDisease(
        imageBase64: String,
        cropType: String,
        farmId: String,
    ): Result<DiseaseResult> = runCatching {
        client.post(ApiRoutes.Disease.DETECT) {
            setBody(DiseaseDetectRequest(imageBase64, cropType, farmId))
        }.body<DiseaseDetectResponse>().result
    }

    override suspend fun getDiagnosisHistory(farmId: String): Result<List<DiseaseResult>> =
        runCatching {
            client.get(ApiRoutes.Disease.HISTORY) {
                parameter("farmId", farmId)
            }.body<DiseaseHistoryResponse>().diagnoses
        }
}
