package com.vivek.agriflow.service

import com.vivek.agriflow.dto.ExpenseCategoryAnalyticsDto
import com.vivek.agriflow.dto.FinanceAnalyticsDto
import com.vivek.agriflow.dto.SeasonTrendPointDto
import com.vivek.agriflow.entity.FarmExpenseEntity
import com.vivek.agriflow.entity.FarmIncomeEntity
import com.vivek.agriflow.repository.FarmExpenseRepository
import com.vivek.agriflow.repository.FarmIncomeRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.FieldRepository
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@Service
class AnalyticsService(
    private val farmRepo: FarmRepository,
    private val fieldRepo: FieldRepository,
    private val expenseRepo: FarmExpenseRepository,
    private val incomeRepo: FarmIncomeRepository,
) {
    fun getFinanceAnalytics(farmId: String, season: String?): FinanceAnalyticsDto {
        val farm = farmRepo.findById(farmId).orElseThrow { IllegalArgumentException("Farm not found") }
        val currentSeason = agricultureSeason(season)
        val previousSeason = agricultureSeason((currentSeason.startYear - 1).toString())

        val currentExpenses = expenseRepo.findByFarmIdAndDateBetween(farmId, currentSeason.startDate, currentSeason.endDate)
        val previousExpenses = expenseRepo.findByFarmIdAndDateBetween(farmId, previousSeason.startDate, previousSeason.endDate)
        val currentIncome = incomeRepo.findByFarmIdAndDateBetween(farmId, currentSeason.startDate, currentSeason.endDate)
        val previousIncome = incomeRepo.findByFarmIdAndDateBetween(farmId, previousSeason.startDate, previousSeason.endDate)

        val resolvedAcres = farm.totalAcres
            ?.takeIf { it > 0.0 }
            ?: fieldRepo.findByFarmId(farmId)
                .sumOf { it.areaAcres ?: 0.0 }
                .takeIf { it > 0.0 }

        val totalExpenses = currentExpenses.sumOf(FarmExpenseEntity::amountRs)
        val totalIncome = currentIncome.sumOf(FarmIncomeEntity::amountRs)
        val previousTotalExpenses = previousExpenses.sumOf(FarmExpenseEntity::amountRs)
        val previousTotalIncome = previousIncome.sumOf(FarmIncomeEntity::amountRs)

        val categoryBreakdown = buildCategoryBreakdown(
            currentExpenses = currentExpenses,
            previousExpenses = previousExpenses,
            totalExpenses = totalExpenses,
            totalAreaAcres = resolvedAcres,
        )

        return FinanceAnalyticsDto(
            farmId = farmId,
            seasonKey = currentSeason.startYear.toString(),
            seasonLabel = currentSeason.label,
            seasonStart = currentSeason.startDate,
            seasonEnd = currentSeason.endDate,
            previousSeasonKey = previousSeason.startYear.toString(),
            previousSeasonLabel = previousSeason.label,
            totalAreaAcres = resolvedAcres,
            totalExpenses = totalExpenses,
            totalIncome = totalIncome,
            profitLoss = totalIncome - totalExpenses,
            totalCostPerAcreRs = resolvedAcres?.let { totalExpenses / it },
            previousTotalExpenses = previousTotalExpenses,
            previousTotalIncome = previousTotalIncome,
            previousProfitLoss = previousTotalIncome - previousTotalExpenses,
            expenseChangePercent = percentageChange(totalExpenses, previousTotalExpenses),
            incomeChangePercent = percentageChange(totalIncome, previousTotalIncome),
            profitChangePercent = percentageChange(
                current = totalIncome - totalExpenses,
                previous = previousTotalIncome - previousTotalExpenses,
            ),
            categoryBreakdown = categoryBreakdown,
            monthlyTrend = buildMonthlyTrend(currentSeason, currentExpenses, currentIncome),
            insights = buildInsights(
                currentSeason = currentSeason,
                previousSeason = previousSeason,
                totalExpenses = totalExpenses,
                previousTotalExpenses = previousTotalExpenses,
                totalIncome = totalIncome,
                previousTotalIncome = previousTotalIncome,
                totalAreaAcres = resolvedAcres,
                categoryBreakdown = categoryBreakdown,
            ),
        )
    }

    private fun buildCategoryBreakdown(
        currentExpenses: List<FarmExpenseEntity>,
        previousExpenses: List<FarmExpenseEntity>,
        totalExpenses: Double,
        totalAreaAcres: Double?,
    ): List<ExpenseCategoryAnalyticsDto> {
        val currentByCategory = currentExpenses
            .groupBy(FarmExpenseEntity::category)
            .mapValues { (_, values) -> values.sumOf(FarmExpenseEntity::amountRs) }
        val previousByCategory = previousExpenses
            .groupBy(FarmExpenseEntity::category)
            .mapValues { (_, values) -> values.sumOf(FarmExpenseEntity::amountRs) }

        return (currentByCategory.keys + previousByCategory.keys)
            .distinct()
            .map { category ->
                val currentAmount = currentByCategory[category] ?: 0.0
                val previousAmount = previousByCategory[category] ?: 0.0
                ExpenseCategoryAnalyticsDto(
                    category = category,
                    currentAmountRs = currentAmount,
                    previousAmountRs = previousAmount,
                    changePercent = percentageChange(currentAmount, previousAmount),
                    sharePercent = if (totalExpenses > 0.0) (currentAmount / totalExpenses) * 100.0 else 0.0,
                    costPerAcreRs = totalAreaAcres?.let { currentAmount / it },
                )
            }
            .sortedWith(
                compareByDescending<ExpenseCategoryAnalyticsDto> { it.currentAmountRs }
                    .thenBy { it.category }
            )
    }

    private fun buildMonthlyTrend(
        season: AgricultureSeason,
        currentExpenses: List<FarmExpenseEntity>,
        currentIncome: List<FarmIncomeEntity>,
    ): List<SeasonTrendPointDto> {
        val expenseByMonth = currentExpenses
            .groupBy { YearMonth.from(it.date) }
            .mapValues { (_, values) -> values.sumOf(FarmExpenseEntity::amountRs) }
        val incomeByMonth = currentIncome
            .groupBy { YearMonth.from(it.date) }
            .mapValues { (_, values) -> values.sumOf(FarmIncomeEntity::amountRs) }
        val startYearMonth = YearMonth.from(season.startDate)

        return (0..11).map { monthOffset ->
            val month = startYearMonth.plusMonths(monthOffset.toLong())
            val expense = expenseByMonth[month] ?: 0.0
            val income = incomeByMonth[month] ?: 0.0
            SeasonTrendPointDto(
                monthKey = month.toString(),
                label = month.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                expenseRs = expense,
                incomeRs = income,
                profitLoss = income - expense,
            )
        }
    }

    private fun buildInsights(
        currentSeason: AgricultureSeason,
        previousSeason: AgricultureSeason,
        totalExpenses: Double,
        previousTotalExpenses: Double,
        totalIncome: Double,
        previousTotalIncome: Double,
        totalAreaAcres: Double?,
        categoryBreakdown: List<ExpenseCategoryAnalyticsDto>,
    ): List<String> {
        val insights = mutableListOf<String>()

        when {
            totalExpenses > 0.0 && previousTotalExpenses > 0.0 -> {
                val change = percentageChange(totalExpenses, previousTotalExpenses) ?: 0.0
                val direction = if (change >= 0) "higher" else "lower"
                insights += "Total spend is ${formatPercent(abs(change))} $direction than ${previousSeason.label}."
            }

            totalExpenses > 0.0 && previousTotalExpenses == 0.0 -> {
                insights += "This is the first recorded spend season in AgriFlow for ${currentSeason.label}."
            }
        }

        categoryBreakdown.firstOrNull { it.currentAmountRs > 0.0 }?.let { topCategory ->
            insights += "${displayCategory(topCategory.category)} is the biggest cost head at Rs ${formatAmount(topCategory.currentAmountRs)} " +
                "(${formatPercent(topCategory.sharePercent)} of spend)."
        }

        val comparativeCategory = categoryBreakdown
            .filter { it.previousAmountRs > 0.0 && it.currentAmountRs > 0.0 && it.changePercent != null }
            .maxByOrNull { abs(it.changePercent ?: 0.0) }
        when {
            comparativeCategory != null -> {
                val change = comparativeCategory.changePercent ?: 0.0
                val direction = if (change >= 0.0) "higher" else "lower"
                insights += "${displayCategory(comparativeCategory.category)} spend is ${formatPercent(abs(change))} $direction than ${previousSeason.label}."
            }

            else -> {
                categoryBreakdown.firstOrNull { it.previousAmountRs == 0.0 && it.currentAmountRs > 0.0 }?.let { newCategory ->
                    insights += "${displayCategory(newCategory.category)} is a new recorded cost head this season."
                }
            }
        }

        totalAreaAcres?.let { acres ->
            insights += "Cost per acre is Rs ${formatAmount(totalExpenses / acres)} across ${formatAmount(acres)} acres."
        }

        if (totalIncome > 0.0 && previousTotalIncome > 0.0) {
            val incomeChange = percentageChange(totalIncome, previousTotalIncome) ?: 0.0
            val direction = if (incomeChange >= 0.0) "up" else "down"
            insights += "Income is ${direction} ${formatPercent(abs(incomeChange))} compared with ${previousSeason.label}."
        }

        return insights.take(4)
    }

    private fun agricultureSeason(season: String?): AgricultureSeason {
        val startYear = season
            ?.takeIf { it.matches(Regex("""\d{4}""")) }
            ?.toInt()
            ?: currentAgricultureSeasonStartYear()
        val nextYear = startYear + 1
        return AgricultureSeason(
            startYear = startYear,
            label = "$startYear-${nextYear.toString().takeLast(2)}",
            startDate = LocalDate.of(startYear, 6, 1),
            endDate = LocalDate.of(nextYear, 5, 31),
        )
    }

    private fun currentAgricultureSeasonStartYear(today: LocalDate = LocalDate.now()): Int =
        if (today.monthValue >= 6) today.year else today.year - 1

    private fun percentageChange(current: Double, previous: Double): Double? =
        if (previous == 0.0) {
            null
        } else {
            ((current - previous) / previous) * 100.0
        }

    private fun formatPercent(value: Double): String =
        String.format(Locale.ENGLISH, "%.1f%%", value)

    private fun formatAmount(value: Double): String =
        String.format(Locale.ENGLISH, "%.1f", value)

    private fun displayCategory(raw: String): String =
        raw.lowercase()
            .split('_')
            .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase(Locale.ENGLISH) } }

    private data class AgricultureSeason(
        val startYear: Int,
        val label: String,
        val startDate: LocalDate,
        val endDate: LocalDate,
    )
}
