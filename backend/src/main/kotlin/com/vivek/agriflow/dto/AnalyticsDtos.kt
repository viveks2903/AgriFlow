package com.vivek.agriflow.dto

import java.time.LocalDate

data class ExpenseCategoryAnalyticsDto(
    val category: String,
    val currentAmountRs: Double,
    val previousAmountRs: Double,
    val changePercent: Double?,
    val sharePercent: Double,
    val costPerAcreRs: Double?,
)

data class SeasonTrendPointDto(
    val monthKey: String,
    val label: String,
    val expenseRs: Double,
    val incomeRs: Double,
    val profitLoss: Double,
)

data class FinanceAnalyticsDto(
    val farmId: String,
    val seasonKey: String,
    val seasonLabel: String,
    val seasonStart: LocalDate,
    val seasonEnd: LocalDate,
    val previousSeasonKey: String,
    val previousSeasonLabel: String,
    val totalAreaAcres: Double?,
    val totalExpenses: Double,
    val totalIncome: Double,
    val profitLoss: Double,
    val totalCostPerAcreRs: Double?,
    val previousTotalExpenses: Double,
    val previousTotalIncome: Double,
    val previousProfitLoss: Double,
    val expenseChangePercent: Double?,
    val incomeChangePercent: Double?,
    val profitChangePercent: Double?,
    val categoryBreakdown: List<ExpenseCategoryAnalyticsDto>,
    val monthlyTrend: List<SeasonTrendPointDto>,
    val insights: List<String>,
)
