package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.remote.AnalyticsRemoteDataSource
import com.vivek.agriflow.network.dto.FinanceAnalyticsResponse
import com.vivek.agriflow.repository.AnalyticsRepository

class AnalyticsRepositoryImpl(
    private val remote: AnalyticsRemoteDataSource,
) : AnalyticsRepository {
    override suspend fun getFinanceAnalytics(
        farmId: String,
        season: String?,
    ): Result<FinanceAnalyticsResponse> = runCatching {
        remote.getFinanceAnalytics(farmId, season)
    }
}
