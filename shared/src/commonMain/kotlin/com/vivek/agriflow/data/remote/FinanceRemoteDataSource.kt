package com.vivek.agriflow.data.remote

import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.domain.models.FarmIncome
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.CreateExpenseRequest
import com.vivek.agriflow.network.dto.CreateIncomeRequest
import com.vivek.agriflow.network.dto.ExpenseResponse
import com.vivek.agriflow.network.dto.FinanceSummaryResponse
import com.vivek.agriflow.network.dto.FinanceSummaryApiResponse
import com.vivek.agriflow.network.dto.IncomeResponse
import com.vivek.agriflow.network.dto.toDomain
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody

class FinanceRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getExpenses(farmId: String, month: String? = null): List<FarmExpense> =
        client.get(ApiRoutes.Finance.EXPENSES) {
            parameter("farmId", farmId)
            month?.let { parameter("month", it) }
        }.body<List<ExpenseResponse>>().map(ExpenseResponse::toDomain)

    suspend fun addExpense(farmId: String, request: CreateExpenseRequest): FarmExpense =
        client.post(ApiRoutes.Finance.EXPENSES) {
            parameter("farmId", farmId)
            setBody(request)
        }.body<ExpenseResponse>().toDomain()

    suspend fun deleteExpense(remoteId: String) {
        client.delete("${ApiRoutes.Finance.EXPENSES}/$remoteId")
    }

    suspend fun getIncome(farmId: String, month: String? = null): List<FarmIncome> =
        client.get(ApiRoutes.Finance.INCOME) {
            parameter("farmId", farmId)
            month?.let { parameter("month", it) }
        }.body<List<IncomeResponse>>().map(IncomeResponse::toDomain)

    suspend fun addIncome(farmId: String, request: CreateIncomeRequest): FarmIncome =
        client.post(ApiRoutes.Finance.INCOME) {
            parameter("farmId", farmId)
            setBody(request)
        }.body<IncomeResponse>().toDomain()

    suspend fun deleteIncome(remoteId: String) {
        client.delete("${ApiRoutes.Finance.INCOME}/$remoteId")
    }

    suspend fun getSummary(farmId: String, month: String? = null): FinanceSummaryResponse =
        client.get(ApiRoutes.Finance.SUMMARY) {
            parameter("farmId", farmId)
            month?.let { parameter("month", it) }
        }.body<FinanceSummaryApiResponse>().toDomain()
}
