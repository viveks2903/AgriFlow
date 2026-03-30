package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.DiseaseResult

interface DiseaseRepository {
    suspend fun detectDisease(imageBase64: String, cropType: String, farmId: String): Result<DiseaseResult>
    suspend fun getDiagnosisHistory(farmId: String): Result<List<DiseaseResult>>
}
