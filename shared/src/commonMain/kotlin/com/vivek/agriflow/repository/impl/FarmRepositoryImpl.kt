package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.domain.models.CropSeason
import com.vivek.agriflow.domain.models.Farm
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.repository.FarmRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class FarmRepositoryImpl(
    private val client: HttpClient,
) : FarmRepository {

    override suspend fun getFarm(farmId: String): Result<Farm> = runCatching {
        client.get("${ApiRoutes.BASE}/farms/$farmId").body()
    }

    override suspend fun updateFarm(farm: Farm): Result<Farm> = runCatching {
        client.put("${ApiRoutes.BASE}/farms/${farm.id}") { setBody(farm) }.body()
    }

    override suspend fun getFields(farmId: String): Result<List<Field>> = runCatching {
        client.get("${ApiRoutes.BASE}/farms/$farmId/fields").body()
    }

    override suspend fun addField(field: Field): Result<Field> = runCatching {
        client.post("${ApiRoutes.BASE}/farms/${field.farmId}/fields") { setBody(field) }.body()
    }

    override suspend fun updateField(field: Field): Result<Field> = runCatching {
        client.put("${ApiRoutes.BASE}/fields/${field.id}") { setBody(field) }.body()
    }

    override suspend fun getCropSeasons(fieldId: String): Result<List<CropSeason>> = runCatching {
        client.get("${ApiRoutes.BASE}/farms/fields/$fieldId/crop-seasons").body()
    }

    override suspend fun addCropSeason(season: CropSeason): Result<CropSeason> = runCatching {
        client.post("${ApiRoutes.BASE}/farms/fields/${season.fieldId}/crop-seasons") {
            setBody(season)
        }.body()
    }
}
