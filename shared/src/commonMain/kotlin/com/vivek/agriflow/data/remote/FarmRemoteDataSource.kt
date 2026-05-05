package com.vivek.agriflow.data.remote

import com.vivek.agriflow.domain.enums.SoilType
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.FieldResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

class FarmRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getFields(farmId: String): List<Field> =
        client.get(ApiRoutes.Farms.fields(farmId))
            .body<List<FieldResponse>>()
            .map { it.toDomain() }
}

private fun FieldResponse.toDomain(): Field =
    Field(
        id = id,
        farmId = farmId,
        name = name,
        areaAcres = areaAcres ?: 0.0,
        soilType = enumValues<SoilType>().firstOrNull { it.name == soilType } ?: SoilType.LOAMY,
        gpsPolygon = gpsPolygon,
    )
