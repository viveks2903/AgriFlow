package com.vivek.agriflow.service

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.entity.FarmExpenseEntity
import com.vivek.agriflow.entity.FarmIncomeEntity
import com.vivek.agriflow.repository.FarmExpenseRepository
import com.vivek.agriflow.repository.FarmIncomeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

@Service
class FinanceService(
    private val expenseRepo: FarmExpenseRepository,
    private val incomeRepo: FarmIncomeRepository,
) {
    fun getExpenses(farmId: String, month: String?): List<ExpenseDto> {
        val expenses = if (month != null) {
            val (start, end) = monthRange(month)
            expenseRepo.findByFarmIdAndDateBetween(farmId, start, end)
        } else {
            expenseRepo.findByFarmId(farmId)
        }
        return expenses.map { it.toDto() }
    }

    @Transactional
    fun addExpense(farmId: String, request: CreateExpenseRequest): ExpenseDto {
        val entity = FarmExpenseEntity(
            id = UUID.randomUUID().toString(),
            farmId = farmId,
            date = request.date,
            category = request.category,
            description = request.description,
            amountRs = request.amountRs,
            cropSeasonId = request.cropSeasonId,
        )
        return expenseRepo.save(entity).toDto()
    }

    @Transactional
    fun deleteExpense(id: String) {
        expenseRepo.deleteById(id)
    }

    fun getIncome(farmId: String, month: String?): List<IncomeDto> {
        val income = if (month != null) {
            val (start, end) = monthRange(month)
            incomeRepo.findByFarmIdAndDateBetween(farmId, start, end)
        } else {
            incomeRepo.findByFarmId(farmId)
        }
        return income.map { it.toDto() }
    }

    @Transactional
    fun addIncome(farmId: String, request: CreateIncomeRequest): IncomeDto {
        val entity = FarmIncomeEntity(
            id = UUID.randomUUID().toString(),
            farmId = farmId,
            date = request.date,
            cropType = request.cropType,
            quantityKg = request.quantityKg,
            pricePerKgRs = request.pricePerKgRs,
            amountRs = request.quantityKg * request.pricePerKgRs,
            buyer = request.buyer,
        )
        return incomeRepo.save(entity).toDto()
    }

    @Transactional
    fun deleteIncome(id: String) {
        incomeRepo.deleteById(id)
    }

    fun getSummary(farmId: String, month: String?): FinanceSummaryDto {
        val expenses = getExpenses(farmId, month)
        val income = getIncome(farmId, month)
        val totalExpenses = expenses.sumOf { it.amountRs }
        val totalIncome = income.sumOf { it.amountRs }
        val byCategory = expenses.groupBy { it.category }.mapValues { (_, v) -> v.sumOf { it.amountRs } }
        return FinanceSummaryDto(
            farmId = farmId,
            totalExpenses = totalExpenses,
            totalIncome = totalIncome,
            profitLoss = totalIncome - totalExpenses,
            expensesByCategory = byCategory,
        )
    }

    private fun monthRange(month: String): Pair<LocalDate, LocalDate> {
        val ym = YearMonth.parse(month)
        return ym.atDay(1) to ym.atEndOfMonth()
    }
}
