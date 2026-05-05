package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.local.CachedFarmExpense
import com.vivek.agriflow.data.local.CachedFarmIncome
import com.vivek.agriflow.data.local.FinanceLocalDataSource
import com.vivek.agriflow.data.local.generateLocalId
import com.vivek.agriflow.data.local.monthRange
import com.vivek.agriflow.data.remote.FinanceRemoteDataSource
import com.vivek.agriflow.data.sync.ExpenseSyncPayload
import com.vivek.agriflow.data.sync.IncomeSyncPayload
import com.vivek.agriflow.data.sync.SyncManager
import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.domain.models.FarmIncome
import com.vivek.agriflow.network.dto.CreateExpenseRequest
import com.vivek.agriflow.network.dto.CreateIncomeRequest
import com.vivek.agriflow.network.dto.FinanceSummaryResponse
import com.vivek.agriflow.repository.FinanceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FinanceRepositoryImpl(
    private val appScope: CoroutineScope,
    private val json: Json,
    private val local: FinanceLocalDataSource,
    private val remote: FinanceRemoteDataSource,
    private val syncManager: SyncManager,
) : FinanceRepository {

    override fun observeExpenses(farmId: String, month: String?): Flow<List<FarmExpense>> =
        local.observeExpenses(farmId, monthRangeOrNull(month)?.start, monthRangeOrNull(month)?.end)
            .map { expenses -> expenses.map(CachedFarmExpense::toDomain) }

    override fun observeIncome(farmId: String, month: String?): Flow<List<FarmIncome>> =
        local.observeIncome(farmId, monthRangeOrNull(month)?.start, monthRangeOrNull(month)?.end)
            .map { income -> income.map(CachedFarmIncome::toDomain) }

    override fun observeSummary(farmId: String, month: String?): Flow<FinanceSummaryResponse> =
        combine(
            observeExpenses(farmId, month),
            observeIncome(farmId, month),
        ) { expenses, income ->
            val totalExpenses = expenses.sumOf { it.amountRs }
            val totalIncome = income.sumOf { it.totalAmountRs }
            FinanceSummaryResponse(
                farmId = farmId,
                totalExpenses = totalExpenses,
                totalIncome = totalIncome,
                profitLoss = totalIncome - totalExpenses,
                expensesByCategory = expenses
                    .groupBy { it.category }
                    .mapValues { (_, values) -> values.sumOf { it.amountRs } },
            )
        }

    override suspend fun refreshExpenses(farmId: String, month: String?): Result<Unit> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val range = monthRangeOrNull(month)
        val remoteExpenses = remote.getExpenses(farmId, month)
        val cached = remoteExpenses.map { expense ->
            val existing = local.findExpenseByRemoteId(expense.id)
            CachedFarmExpense(
                localId = existing?.localId ?: expense.id,
                remoteId = expense.id,
                farmId = expense.farmId,
                date = expense.date.toString(),
                category = expense.category.name,
                description = expense.description,
                amountRs = expense.amountRs,
                cropSeasonId = expense.cropSeasonId,
                updatedAtEpochMs = now,
                isSynced = true,
                isDeleted = false,
            )
        }
        local.replaceExpenseSnapshot(farmId, range?.start, range?.end, cached)
    }

    override suspend fun refreshIncome(farmId: String, month: String?): Result<Unit> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val range = monthRangeOrNull(month)
        val remoteIncome = remote.getIncome(farmId, month)
        val cached = remoteIncome.map { income ->
            val existing = local.findIncomeByRemoteId(income.id)
            CachedFarmIncome(
                localId = existing?.localId ?: income.id,
                remoteId = income.id,
                farmId = income.farmId,
                date = income.date.toString(),
                cropType = income.cropType.name,
                quantityKg = income.quantityKg,
                pricePerKgRs = income.pricePerKgRs,
                totalAmountRs = income.totalAmountRs,
                buyer = income.buyer,
                updatedAtEpochMs = now,
                isSynced = true,
                isDeleted = false,
            )
        }
        local.replaceIncomeSnapshot(farmId, range?.start, range?.end, cached)
    }

    override suspend fun getExpenses(farmId: String, month: String?): Result<List<FarmExpense>> = runCatching {
        val range = monthRangeOrNull(month)
        val localExpenses = local.getExpenses(farmId, range?.start, range?.end).map(CachedFarmExpense::toDomain)
        if (localExpenses.isNotEmpty()) {
            appScope.launch { refreshExpenses(farmId, month) }
            localExpenses
        } else {
            refreshExpenses(farmId, month).getOrThrow()
            local.getExpenses(farmId, range?.start, range?.end).map(CachedFarmExpense::toDomain)
        }
    }

    override suspend fun addExpense(farmId: String, request: CreateExpenseRequest): Result<FarmExpense> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val localId = generateLocalId("expense")
        val cached = CachedFarmExpense(
            localId = localId,
            remoteId = null,
            farmId = farmId,
            date = request.date,
            category = request.category.name,
            description = request.description,
            amountRs = request.amountRs,
            cropSeasonId = request.cropSeasonId,
            updatedAtEpochMs = now,
            isSynced = false,
            isDeleted = false,
        )
        local.upsertExpense(cached)
        syncManager.enqueue(
            entityType = com.vivek.agriflow.data.local.SyncEntityType.EXPENSE,
            entityId = localId,
            operation = com.vivek.agriflow.data.local.SyncOperation.CREATE,
            payload = json.encodeToString(
                ExpenseSyncPayload(
                    localId = localId,
                    farmId = farmId,
                    date = request.date,
                    category = request.category.name,
                    description = request.description,
                    amountRs = request.amountRs,
                    cropSeasonId = request.cropSeasonId,
                    updatedAtEpochMs = now,
                )
            ),
        )
        cached.toDomain()
    }

    override suspend fun deleteExpense(id: String): Result<Unit> = runCatching {
        val existing = local.findExpenseByRemoteId(id) ?: local.findExpenseByLocalId(id)
            ?: error("Expense not found in local cache")
        if (existing.remoteId == null) {
            local.deleteExpense(existing.localId)
            syncManager.remove(com.vivek.agriflow.data.local.SyncEntityType.EXPENSE, existing.localId)
        } else {
            val now = Clock.System.now().toEpochMilliseconds()
            local.markExpenseDeleted(existing.localId, now)
            syncManager.enqueue(
                entityType = com.vivek.agriflow.data.local.SyncEntityType.EXPENSE,
                entityId = existing.localId,
                operation = com.vivek.agriflow.data.local.SyncOperation.DELETE,
                payload = json.encodeToString(
                    ExpenseSyncPayload(
                        localId = existing.localId,
                        remoteId = existing.remoteId,
                        farmId = existing.farmId,
                        date = existing.date,
                        category = existing.category,
                        description = existing.description,
                        amountRs = existing.amountRs,
                        cropSeasonId = existing.cropSeasonId,
                        updatedAtEpochMs = now,
                    )
                ),
            )
        }
    }

    override suspend fun getIncome(farmId: String, month: String?): Result<List<FarmIncome>> = runCatching {
        val range = monthRangeOrNull(month)
        val localIncome = local.getIncome(farmId, range?.start, range?.end).map(CachedFarmIncome::toDomain)
        if (localIncome.isNotEmpty()) {
            appScope.launch { refreshIncome(farmId, month) }
            localIncome
        } else {
            refreshIncome(farmId, month).getOrThrow()
            local.getIncome(farmId, range?.start, range?.end).map(CachedFarmIncome::toDomain)
        }
    }

    override suspend fun addIncome(farmId: String, request: CreateIncomeRequest): Result<FarmIncome> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val localId = generateLocalId("income")
        val total = request.quantityKg * request.pricePerKgRs
        val cached = CachedFarmIncome(
            localId = localId,
            remoteId = null,
            farmId = farmId,
            date = request.date,
            cropType = request.cropType.name,
            quantityKg = request.quantityKg,
            pricePerKgRs = request.pricePerKgRs,
            totalAmountRs = total,
            buyer = request.buyer,
            updatedAtEpochMs = now,
            isSynced = false,
            isDeleted = false,
        )
        local.upsertIncome(cached)
        syncManager.enqueue(
            entityType = com.vivek.agriflow.data.local.SyncEntityType.INCOME,
            entityId = localId,
            operation = com.vivek.agriflow.data.local.SyncOperation.CREATE,
            payload = json.encodeToString(
                IncomeSyncPayload(
                    localId = localId,
                    farmId = farmId,
                    date = request.date,
                    cropType = request.cropType.name,
                    quantityKg = request.quantityKg,
                    pricePerKgRs = request.pricePerKgRs,
                    totalAmountRs = total,
                    buyer = request.buyer,
                    updatedAtEpochMs = now,
                )
            ),
        )
        cached.toDomain()
    }

    override suspend fun deleteIncome(id: String): Result<Unit> = runCatching {
        val existing = local.findIncomeByRemoteId(id) ?: local.findIncomeByLocalId(id)
            ?: error("Income not found in local cache")
        if (existing.remoteId == null) {
            local.deleteIncome(existing.localId)
            syncManager.remove(com.vivek.agriflow.data.local.SyncEntityType.INCOME, existing.localId)
        } else {
            val now = Clock.System.now().toEpochMilliseconds()
            local.markIncomeDeleted(existing.localId, now)
            syncManager.enqueue(
                entityType = com.vivek.agriflow.data.local.SyncEntityType.INCOME,
                entityId = existing.localId,
                operation = com.vivek.agriflow.data.local.SyncOperation.DELETE,
                payload = json.encodeToString(
                    IncomeSyncPayload(
                        localId = existing.localId,
                        remoteId = existing.remoteId,
                        farmId = existing.farmId,
                        date = existing.date,
                        cropType = existing.cropType,
                        quantityKg = existing.quantityKg,
                        pricePerKgRs = existing.pricePerKgRs,
                        totalAmountRs = existing.totalAmountRs,
                        buyer = existing.buyer,
                        updatedAtEpochMs = now,
                    )
                ),
            )
        }
    }

    override suspend fun getSummary(farmId: String, month: String?): Result<FinanceSummaryResponse> = runCatching {
        appScope.launch {
            refreshExpenses(farmId, month)
            refreshIncome(farmId, month)
        }
        val expenses = getExpenses(farmId, month).getOrThrow()
        val income = getIncome(farmId, month).getOrThrow()
        val totalExpenses = expenses.sumOf { it.amountRs }
        val totalIncome = income.sumOf { it.totalAmountRs }
        FinanceSummaryResponse(
            farmId = farmId,
            totalExpenses = totalExpenses,
            totalIncome = totalIncome,
            profitLoss = totalIncome - totalExpenses,
            expensesByCategory = expenses.groupBy { it.category }.mapValues { (_, values) -> values.sumOf { it.amountRs } },
        )
    }

    private fun monthRangeOrNull(month: String?) =
        month?.takeIf(String::isNotBlank)?.let(::monthRange)
}
