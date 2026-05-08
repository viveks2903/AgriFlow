package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.remote.MandiRemoteDataSource
import com.vivek.agriflow.network.dto.MandiPricesResponse
import com.vivek.agriflow.repository.MandiRepository

class MandiRepositoryImpl(
    private val remote: MandiRemoteDataSource,
) : MandiRepository {
    override suspend fun getPrices(farmId: String): Result<MandiPricesResponse> = runCatching {
        remote.getPrices(farmId)
    }
}
