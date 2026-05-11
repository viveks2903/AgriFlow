package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.enums.ExpenseCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class ExpenseCategoryAnalyticsResponse(
    val category: ExpenseCategory,
    val currentAmountRs: Double,
    val previousAmountRs: Double,
    val changePercent: Double? = null,
    val sharePercent: Double,
    val costPerAcreRs: Double? = null,
)

@Serializable
data class SeasonTrendPointResponse(
    val monthKey: String,
    val label: String,
    val expenseRs: Double,
    val incomeRs: Double,
    val profitLoss: Double,
)

@Serializable
data class FinanceAnalyticsResponse(
    val farmId: String,
    val seasonKey: String,
    val seasonLabel: String,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val seasonStart: LocalDate,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val seasonEnd: LocalDate,
    val previousSeasonKey: String,
    val previousSeasonLabel: String,
    val totalAreaAcres: Double? = null,
    val totalExpenses: Double,
    val totalIncome: Double,
    val profitLoss: Double,
    val totalCostPerAcreRs: Double? = null,
    val previousTotalExpenses: Double,
    val previousTotalIncome: Double,
    val previousProfitLoss: Double,
    val expenseChangePercent: Double? = null,
    val incomeChangePercent: Double? = null,
    val profitChangePercent: Double? = null,
    val categoryBreakdown: List<ExpenseCategoryAnalyticsResponse> = emptyList(),
    val monthlyTrend: List<SeasonTrendPointResponse> = emptyList(),
    val insights: List<String> = emptyList(),
)

@Serializable
data class ExpenseCategoryAnalyticsApiResponse(
    val category: String,
    val currentAmountRs: Double,
    val previousAmountRs: Double,
    val changePercent: Double? = null,
    val sharePercent: Double,
    val costPerAcreRs: Double? = null,
)

@Serializable
data class SeasonTrendPointApiResponse(
    val monthKey: String,
    val label: String,
    val expenseRs: Double,
    val incomeRs: Double,
    val profitLoss: Double,
)

@Serializable
data class FinanceAnalyticsApiResponse(
    val farmId: String,
    val seasonKey: String,
    val seasonLabel: String,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val seasonStart: LocalDate,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val seasonEnd: LocalDate,
    val previousSeasonKey: String,
    val previousSeasonLabel: String,
    val totalAreaAcres: Double? = null,
    val totalExpenses: Double,
    val totalIncome: Double,
    val profitLoss: Double,
    val totalCostPerAcreRs: Double? = null,
    val previousTotalExpenses: Double,
    val previousTotalIncome: Double,
    val previousProfitLoss: Double,
    val expenseChangePercent: Double? = null,
    val incomeChangePercent: Double? = null,
    val profitChangePercent: Double? = null,
    val categoryBreakdown: List<ExpenseCategoryAnalyticsApiResponse> = emptyList(),
    val monthlyTrend: List<SeasonTrendPointApiResponse> = emptyList(),
    val insights: List<String> = emptyList(),
)

fun FinanceAnalyticsApiResponse.toDomain(): FinanceAnalyticsResponse =
    FinanceAnalyticsResponse(
        farmId = farmId,
        seasonKey = seasonKey,
        seasonLabel = seasonLabel,
        seasonStart = seasonStart,
        seasonEnd = seasonEnd,
        previousSeasonKey = previousSeasonKey,
        previousSeasonLabel = previousSeasonLabel,
        totalAreaAcres = totalAreaAcres,
        totalExpenses = totalExpenses,
        totalIncome = totalIncome,
        profitLoss = profitLoss,
        totalCostPerAcreRs = totalCostPerAcreRs,
        previousTotalExpenses = previousTotalExpenses,
        previousTotalIncome = previousTotalIncome,
        previousProfitLoss = previousProfitLoss,
        expenseChangePercent = expenseChangePercent,
        incomeChangePercent = incomeChangePercent,
        profitChangePercent = profitChangePercent,
        categoryBreakdown = categoryBreakdown.map { it.toDomain() },
        monthlyTrend = monthlyTrend.map { it.toDomain() },
        insights = insights,
    )

private fun ExpenseCategoryAnalyticsApiResponse.toDomain(): ExpenseCategoryAnalyticsResponse =
    ExpenseCategoryAnalyticsResponse(
        category = enumValues<ExpenseCategory>().firstOrNull { it.name == category } ?: ExpenseCategory.OTHER,
        currentAmountRs = currentAmountRs,
        previousAmountRs = previousAmountRs,
        changePercent = changePercent,
        sharePercent = sharePercent,
        costPerAcreRs = costPerAcreRs,
    )

private fun SeasonTrendPointApiResponse.toDomain(): SeasonTrendPointResponse =
    SeasonTrendPointResponse(
        monthKey = monthKey,
        label = label,
        expenseRs = expenseRs,
        incomeRs = incomeRs,
        profitLoss = profitLoss,
    )
