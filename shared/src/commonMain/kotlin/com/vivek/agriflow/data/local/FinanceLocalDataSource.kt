package com.vivek.agriflow.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class FinanceLocalDataSource(
    localDatabase: LocalDatabase,
) {
    private val expenseQueries = localDatabase.database.farmExpenseQueries
    private val incomeQueries = localDatabase.database.farmIncomeQueries

    fun observeExpenses(
        farmId: String,
        startDate: String? = null,
        endDate: String? = null,
    ): Flow<List<CachedFarmExpense>> =
        expenseQuery(farmId, startDate, endDate).asFlow().mapToList(Dispatchers.Default)

    fun getExpenses(
        farmId: String,
        startDate: String? = null,
        endDate: String? = null,
    ): List<CachedFarmExpense> =
        expenseQuery(farmId, startDate, endDate).executeAsList()

    fun observeIncome(
        farmId: String,
        startDate: String? = null,
        endDate: String? = null,
    ): Flow<List<CachedFarmIncome>> =
        incomeQuery(farmId, startDate, endDate).asFlow().mapToList(Dispatchers.Default)

    fun getIncome(
        farmId: String,
        startDate: String? = null,
        endDate: String? = null,
    ): List<CachedFarmIncome> =
        incomeQuery(farmId, startDate, endDate).executeAsList()

    fun findExpenseByLocalId(localId: String): CachedFarmExpense? =
        expenseQueries.selectExpenseByLocalId(localId, ::mapExpense).executeAsOneOrNull()

    fun findExpenseByRemoteId(remoteId: String): CachedFarmExpense? =
        expenseQueries.selectExpenseByRemoteId(remoteId, ::mapExpense).executeAsOneOrNull()

    fun findIncomeByLocalId(localId: String): CachedFarmIncome? =
        incomeQueries.selectIncomeByLocalId(localId, ::mapIncome).executeAsOneOrNull()

    fun findIncomeByRemoteId(remoteId: String): CachedFarmIncome? =
        incomeQueries.selectIncomeByRemoteId(remoteId, ::mapIncome).executeAsOneOrNull()

    fun upsertExpense(record: CachedFarmExpense) {
        expenseQueries.upsertExpense(
            local_id = record.localId,
            remote_id = record.remoteId,
            farm_id = record.farmId,
            date = record.date,
            category = record.category,
            description = record.description,
            amount_rs = record.amountRs,
            crop_season_id = record.cropSeasonId,
            updated_at_epoch_ms = record.updatedAtEpochMs,
            is_synced = record.isSynced,
            is_deleted = record.isDeleted,
        )
    }

    fun replaceExpenseSnapshot(
        farmId: String,
        startDate: String?,
        endDate: String?,
        expenses: List<CachedFarmExpense>,
    ) {
        expenseQueries.transaction {
            if (startDate != null && endDate != null) {
                expenseQueries.clearSyncedExpensesByFarmAndRange(farmId, startDate, endDate)
            } else {
                expenseQueries.clearSyncedExpensesByFarm(farmId)
            }
            expenses.forEach(::upsertExpense)
        }
    }

    fun markExpenseDeleted(localId: String, updatedAtEpochMs: Long) {
        expenseQueries.markExpenseDeleted(updatedAtEpochMs, localId)
    }

    fun markExpenseSynced(localId: String, remoteId: String?, updatedAtEpochMs: Long, isDeleted: Boolean = false) {
        expenseQueries.markExpenseSynced(
            remote_id = remoteId,
            is_synced = true,
            updated_at_epoch_ms = updatedAtEpochMs,
            is_deleted = isDeleted,
            local_id = localId,
        )
    }

    fun deleteExpense(localId: String) {
        expenseQueries.deleteExpenseByLocalId(localId)
    }

    fun upsertIncome(record: CachedFarmIncome) {
        incomeQueries.upsertIncome(
            local_id = record.localId,
            remote_id = record.remoteId,
            farm_id = record.farmId,
            date = record.date,
            crop_type = record.cropType,
            quantity_kg = record.quantityKg,
            price_per_kg_rs = record.pricePerKgRs,
            total_amount_rs = record.totalAmountRs,
            buyer = record.buyer,
            updated_at_epoch_ms = record.updatedAtEpochMs,
            is_synced = record.isSynced,
            is_deleted = record.isDeleted,
        )
    }

    fun markIncomeDeleted(localId: String, updatedAtEpochMs: Long) {
        incomeQueries.markIncomeDeleted(updatedAtEpochMs, localId)
    }

    fun replaceIncomeSnapshot(
        farmId: String,
        startDate: String?,
        endDate: String?,
        income: List<CachedFarmIncome>,
    ) {
        incomeQueries.transaction {
            if (startDate != null && endDate != null) {
                incomeQueries.clearSyncedIncomeByFarmAndRange(farmId, startDate, endDate)
            } else {
                incomeQueries.clearSyncedIncomeByFarm(farmId)
            }
            income.forEach(::upsertIncome)
        }
    }

    fun markIncomeSynced(localId: String, remoteId: String?, updatedAtEpochMs: Long, isDeleted: Boolean = false) {
        incomeQueries.markIncomeSynced(
            remote_id = remoteId,
            is_synced = true,
            updated_at_epoch_ms = updatedAtEpochMs,
            is_deleted = isDeleted,
            local_id = localId,
        )
    }

    fun deleteIncome(localId: String) {
        incomeQueries.deleteIncomeByLocalId(localId)
    }

    private fun expenseQuery(farmId: String, startDate: String?, endDate: String?) =
        if (startDate != null && endDate != null) {
            expenseQueries.selectExpensesByFarmAndDateRange(farmId, startDate, endDate, ::mapExpense)
        } else {
            expenseQueries.selectExpensesByFarm(farmId, ::mapExpense)
        }

    private fun incomeQuery(farmId: String, startDate: String?, endDate: String?) =
        if (startDate != null && endDate != null) {
            incomeQueries.selectIncomeByFarmAndDateRange(farmId, startDate, endDate, ::mapIncome)
        } else {
            incomeQueries.selectIncomeByFarm(farmId, ::mapIncome)
        }

    private fun mapExpense(
        localId: String,
        remoteId: String?,
        farmId: String,
        date: String,
        category: String,
        description: String,
        amountRs: Double,
        cropSeasonId: String?,
        updatedAtEpochMs: Long,
        isSynced: Boolean,
        isDeleted: Boolean,
    ): CachedFarmExpense =
        CachedFarmExpense(
            localId = localId,
            remoteId = remoteId,
            farmId = farmId,
            date = date,
            category = category,
            description = description,
            amountRs = amountRs,
            cropSeasonId = cropSeasonId,
            updatedAtEpochMs = updatedAtEpochMs,
            isSynced = isSynced,
            isDeleted = isDeleted,
        )

    private fun mapIncome(
        localId: String,
        remoteId: String?,
        farmId: String,
        date: String,
        cropType: String,
        quantityKg: Double,
        pricePerKgRs: Double,
        totalAmountRs: Double,
        buyer: String?,
        updatedAtEpochMs: Long,
        isSynced: Boolean,
        isDeleted: Boolean,
    ): CachedFarmIncome =
        CachedFarmIncome(
            localId = localId,
            remoteId = remoteId,
            farmId = farmId,
            date = date,
            cropType = cropType,
            quantityKg = quantityKg,
            pricePerKgRs = pricePerKgRs,
            totalAmountRs = totalAmountRs,
            buyer = buyer,
            updatedAtEpochMs = updatedAtEpochMs,
            isSynced = isSynced,
            isDeleted = isDeleted,
        )
}
