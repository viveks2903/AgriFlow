package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.CropSeason
import com.vivek.agriflow.domain.models.Farm
import com.vivek.agriflow.domain.models.Field
import kotlinx.coroutines.flow.Flow

interface FarmRepository {
    fun observeFields(farmId: String): Flow<List<Field>>
    suspend fun refreshFields(farmId: String): Result<Unit>

    suspend fun getFarm(farmId: String): Result<Farm>
    suspend fun updateFarm(farm: Farm): Result<Farm>
    suspend fun getFields(farmId: String): Result<List<Field>>
    suspend fun addField(field: Field): Result<Field>
    suspend fun updateField(field: Field): Result<Field>
    suspend fun getCropSeasons(fieldId: String): Result<List<CropSeason>>
    suspend fun addCropSeason(season: CropSeason): Result<CropSeason>
}
