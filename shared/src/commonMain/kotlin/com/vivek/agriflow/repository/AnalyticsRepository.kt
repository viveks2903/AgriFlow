package com.vivek.agriflow.repository

import com.vivek.agriflow.network.dto.FinanceAnalyticsResponse

interface AnalyticsRepository {
    suspend fun getFinanceAnalytics(
        farmId: String,
        season: String? = null,
    ): Result<FinanceAnalyticsResponse>
}
