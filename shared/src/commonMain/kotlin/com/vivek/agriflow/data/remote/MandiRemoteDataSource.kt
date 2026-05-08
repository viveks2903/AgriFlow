package com.vivek.agriflow.data.remote

import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.MandiPricesResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class MandiRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getPrices(farmId: String): MandiPricesResponse =
        client.get(ApiRoutes.Mandi.PRICES) {
            parameter("farmId", farmId)
        }.body()
}
