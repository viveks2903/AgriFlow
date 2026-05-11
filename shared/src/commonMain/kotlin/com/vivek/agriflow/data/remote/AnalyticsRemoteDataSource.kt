package com.vivek.agriflow.data.remote

import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.FinanceAnalyticsApiResponse
import com.vivek.agriflow.network.dto.FinanceAnalyticsResponse
import com.vivek.agriflow.network.dto.toDomain
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class AnalyticsRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getFinanceAnalytics(
        farmId: String,
        season: String? = null,
    ): FinanceAnalyticsResponse =
        client.get(ApiRoutes.Finance.ANALYTICS) {
            parameter("farmId", farmId)
            season?.let { parameter("season", it) }
        }.body<FinanceAnalyticsApiResponse>().toDomain()
}
