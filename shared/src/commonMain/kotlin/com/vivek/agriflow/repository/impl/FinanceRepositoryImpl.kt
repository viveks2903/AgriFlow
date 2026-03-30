package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.domain.models.FarmIncome
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.CreateExpenseRequest
import com.vivek.agriflow.network.dto.CreateIncomeRequest
import com.vivek.agriflow.network.dto.FinanceSummaryResponse
import com.vivek.agriflow.repository.FinanceRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody

class FinanceRepositoryImpl(
    private val client: HttpClient,
) : FinanceRepository {

    override suspend fun getExpenses(farmId: String, month: String?): Result<List<FarmExpense>> =
        runCatching {
            client.get(ApiRoutes.Finance.EXPENSES) {
                parameter("farmId", farmId)
                month?.let { parameter("month", it) }
            }.body()
        }

    override suspend fun addExpense(farmId: String, request: CreateExpenseRequest): Result<FarmExpense> =
        runCatching {
            client.post(ApiRoutes.Finance.EXPENSES) {
                parameter("farmId", farmId)
                setBody(request)
            }.body()
        }

    override suspend fun deleteExpense(id: String): Result<Unit> = runCatching {
        client.delete("${ApiRoutes.Finance.EXPENSES}/$id")
    }

    override suspend fun getIncome(farmId: String, month: String?): Result<List<FarmIncome>> =
        runCatching {
            client.get(ApiRoutes.Finance.INCOME) {
                parameter("farmId", farmId)
                month?.let { parameter("month", it) }
            }.body()
        }

    override suspend fun addIncome(farmId: String, request: CreateIncomeRequest): Result<FarmIncome> =
        runCatching {
            client.post(ApiRoutes.Finance.INCOME) {
                parameter("farmId", farmId)
                setBody(request)
            }.body()
        }

    override suspend fun deleteIncome(id: String): Result<Unit> = runCatching {
        client.delete("${ApiRoutes.Finance.INCOME}/$id")
    }

    override suspend fun getSummary(farmId: String, month: String?): Result<FinanceSummaryResponse> =
        runCatching {
            client.get(ApiRoutes.Finance.SUMMARY) {
                parameter("farmId", farmId)
                month?.let { parameter("month", it) }
            }.body()
        }
}
