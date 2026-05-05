package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.local.CachedField
import com.vivek.agriflow.data.local.FieldLocalDataSource
import com.vivek.agriflow.data.remote.FarmRemoteDataSource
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

class FarmRepositoryImpl(
    private val appScope: CoroutineScope,
    private val fieldLocal: FieldLocalDataSource,
    private val fieldRemote: FarmRemoteDataSource,
    private val client: HttpClient,
) : FarmRepository {

    override fun observeFields(farmId: String): Flow<List<Field>> =
        fieldLocal.observeFields(farmId).map { fields -> fields.map(CachedField::toDomain) }

    override suspend fun refreshFields(farmId: String): Result<Unit> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val remoteFields = fieldRemote.getFields(farmId)
        val cached = remoteFields.map { field ->
            val existing = fieldLocal.findByRemoteId(field.id)
            CachedField(
                localId = existing?.localId ?: field.id,
                remoteId = field.id,
                farmId = field.farmId,
                name = field.name,
                areaAcres = field.areaAcres,
                soilType = field.soilType.name,
                gpsPolygon = field.gpsPolygon,
                updatedAtEpochMs = now,
                isSynced = true,
                isDeleted = false,
            )
        }
        fieldLocal.replaceFarmSnapshot(farmId, cached)
    }

    override suspend fun getFarm(farmId: String): Result<Farm> = runCatching {
        client.get("${ApiRoutes.BASE}/farms/$farmId").body()
    }

    override suspend fun updateFarm(farm: Farm): Result<Farm> = runCatching {
        client.put("${ApiRoutes.BASE}/farms/${farm.id}") { setBody(farm) }.body()
    }

    override suspend fun getFields(farmId: String): Result<List<Field>> = runCatching {
        val cachedFields = fieldLocal.getFields(farmId).map(CachedField::toDomain)
        if (cachedFields.isNotEmpty()) {
            appScope.launch { refreshFields(farmId) }
            cachedFields
        } else {
            refreshFields(farmId).getOrThrow()
            fieldLocal.getFields(farmId).map(CachedField::toDomain)
        }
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
