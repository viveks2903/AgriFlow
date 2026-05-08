package com.vivek.agriflow.repository

import com.vivek.agriflow.network.dto.MandiPricesResponse

interface MandiRepository {
    suspend fun getPrices(farmId: String): Result<MandiPricesResponse>
}
