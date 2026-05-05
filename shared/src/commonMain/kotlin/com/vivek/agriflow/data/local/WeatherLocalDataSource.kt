package com.vivek.agriflow.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class WeatherLocalDataSource(
    localDatabase: LocalDatabase,
) {
    private val queries = localDatabase.database.weatherHistoryQueries

    fun observeHistory(farmId: String, startDate: String, endDate: String): Flow<List<CachedWeatherHistory>> =
        queries.selectWeatherHistoryByFarmAndDateRange(farmId, startDate, endDate, ::mapHistory)
            .asFlow()
            .mapToList(Dispatchers.Default)

    fun getHistory(farmId: String, startDate: String, endDate: String): List<CachedWeatherHistory> =
        queries.selectWeatherHistoryByFarmAndDateRange(farmId, startDate, endDate, ::mapHistory)
            .executeAsList()

    fun replaceHistory(farmId: String, history: List<CachedWeatherHistory>) {
        queries.transaction {
            queries.clearWeatherHistoryByFarm(farmId)
            history.forEach(::upsert)
        }
    }

    fun upsert(record: CachedWeatherHistory) {
        queries.upsertWeatherHistory(
            local_id = record.localId,
            farm_id = record.farmId,
            date = record.date,
            min_temp = record.minTemp,
            max_temp = record.maxTemp,
            rainfall_mm = record.rainfallMm,
            humidity = record.humidity,
            fetched_at_epoch_ms = record.fetchedAtEpochMs,
        )
    }

    private fun mapHistory(
        localId: String,
        farmId: String,
        date: String,
        minTemp: Double?,
        maxTemp: Double?,
        rainfallMm: Double?,
        humidity: Long?,
        fetchedAtEpochMs: Long,
    ): CachedWeatherHistory =
        CachedWeatherHistory(
            localId = localId,
            farmId = farmId,
            date = date,
            minTemp = minTemp,
            maxTemp = maxTemp,
            rainfallMm = rainfallMm,
            humidity = humidity,
            fetchedAtEpochMs = fetchedAtEpochMs,
        )
}
