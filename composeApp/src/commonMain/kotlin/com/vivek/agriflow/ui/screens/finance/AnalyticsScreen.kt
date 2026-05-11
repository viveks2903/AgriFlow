package com.vivek.agriflow.ui.screens.finance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.domain.enums.ExpenseCategory
import com.vivek.agriflow.network.dto.ExpenseCategoryAnalyticsResponse
import com.vivek.agriflow.network.dto.FinanceAnalyticsResponse
import com.vivek.agriflow.network.dto.SeasonTrendPointResponse
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val analytics = state.analytics
    val hasData = analytics != null && (
        analytics.totalExpenses > 0.0 ||
            analytics.totalIncome > 0.0 ||
            analytics.previousTotalExpenses > 0.0 ||
            analytics.previousTotalIncome > 0.0 ||
            analytics.categoryBreakdown.any { it.currentAmountRs > 0.0 || it.previousAmountRs > 0.0 }
        )
    var seasonExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expense Analytics") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.onAction(AnalyticsAction.Refresh) }) {
                        Text("Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading && analytics == null -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                state.error != null && analytics == null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.onAction(AnalyticsAction.Refresh) }) {
                            Text("Retry")
                        }
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state.isLoading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                AnalyticsHeaderCard(
                                    seasons = state.seasons,
                                    selectedSeasonKey = state.selectedSeasonKey,
                                    expanded = seasonExpanded,
                                    onExpandedChange = { seasonExpanded = it },
                                    onSelectSeason = {
                                        seasonExpanded = false
                                        viewModel.onAction(AnalyticsAction.SelectSeason(it))
                                    },
                                )
                            }

                            state.error?.let { error ->
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                error,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(onClick = { viewModel.onAction(AnalyticsAction.Refresh) }) {
                                                Text("Retry")
                                            }
                                        }
                                    }
                                }
                            }

                            if (!hasData) {
                                item {
                                    EmptyAnalyticsState(onRefresh = { viewModel.onAction(AnalyticsAction.Refresh) })
                                }
                            } else {
                                item { AnalyticsOverviewSection(analytics) }
                                item { SeasonComparisonCard(analytics) }

                                if (analytics.insights.isNotEmpty()) {
                                    item { InsightsCard(analytics.insights) }
                                }

                                if (analytics.categoryBreakdown.any { it.currentAmountRs > 0.0 }) {
                                    item { ExpenseShareCard(analytics.categoryBreakdown) }
                                }

                                if (analytics.monthlyTrend.any { it.expenseRs > 0.0 || it.incomeRs > 0.0 }) {
                                    item { SeasonTrendCard(analytics.monthlyTrend) }
                                }

                                item { CategoryBreakdownCard(analytics.categoryBreakdown) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnalyticsHeaderCard(
    seasons: List<SeasonOption>,
    selectedSeasonKey: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectSeason: (String) -> Unit,
) {
    val selectedSeason = seasons.find { it.key == selectedSeasonKey }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Season-over-season spend intelligence", style = MaterialTheme.typography.titleLarge)
            Text(
                "AgriFlow uses a June to May agriculture season so Kharif and Rabi costs are compared on the same baseline.",
                style = MaterialTheme.typography.bodyMedium,
            )

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = onExpandedChange,
            ) {
                OutlinedTextField(
                    value = selectedSeason?.label ?: selectedSeasonKey,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Season") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) },
                ) {
                    seasons.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = { onSelectSeason(option.key) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsOverviewSection(analytics: FinanceAnalyticsResponse) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnalyticsStatCard(
                title = "Expenses",
                value = rupee(analytics.totalExpenses),
                subtitle = analytics.seasonLabel,
                container = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.weight(1f),
            )
            AnalyticsStatCard(
                title = "Income",
                value = rupee(analytics.totalIncome),
                subtitle = analytics.seasonLabel,
                container = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnalyticsStatCard(
                title = "Net ${if (analytics.profitLoss >= 0.0) "Profit" else "Loss"}",
                value = rupee(abs(analytics.profitLoss)),
                subtitle = if (analytics.profitLoss >= 0.0) "Positive margin" else "Season deficit",
                container = if (analytics.profitLoss >= 0.0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.weight(1f),
            )
            AnalyticsStatCard(
                title = "Cost / Acre",
                value = analytics.totalCostPerAcreRs?.let(::rupee) ?: "Not enough area data",
                subtitle = analytics.totalAreaAcres?.let { "${formatNumber(it)} acres" } ?: "Area unavailable",
                container = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AnalyticsStatCard(
    title: String,
    value: String,
    subtitle: String,
    container: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SeasonComparisonCard(analytics: FinanceAnalyticsResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Comparison With ${analytics.previousSeasonLabel}", style = MaterialTheme.typography.titleMedium)

            ComparisonRow(
                label = "Expenses",
                currentAmount = analytics.totalExpenses,
                previousAmount = analytics.previousTotalExpenses,
                changePercent = analytics.expenseChangePercent,
                higherIsGood = false,
            )
            ComparisonRow(
                label = "Income",
                currentAmount = analytics.totalIncome,
                previousAmount = analytics.previousTotalIncome,
                changePercent = analytics.incomeChangePercent,
                higherIsGood = true,
            )
            ComparisonRow(
                label = if (analytics.profitLoss >= 0.0) "Profit" else "Loss",
                currentAmount = abs(analytics.profitLoss),
                previousAmount = abs(analytics.previousProfitLoss),
                changePercent = analytics.profitChangePercent,
                higherIsGood = true,
            )
        }
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    currentAmount: Double,
    previousAmount: Double,
    changePercent: Double?,
    higherIsGood: Boolean,
) {
    val tone = comparisonTone(changePercent = changePercent, higherIsGood = higherIsGood)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text("${rupee(currentAmount)} now", style = MaterialTheme.typography.bodyMedium)
            Text("${rupee(previousAmount)} previous", style = MaterialTheme.typography.bodySmall)
        }
        Text(
            formatChangeLabel(
                changePercent = changePercent,
                currentAmount = currentAmount,
                previousAmount = previousAmount,
            ),
            style = MaterialTheme.typography.titleSmall,
            color = tone,
        )
    }
}

@Composable
private fun InsightsCard(insights: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("What Changed", style = MaterialTheme.typography.titleMedium)
            insights.forEach { insight ->
                Text("• $insight", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ExpenseShareCard(categories: List<ExpenseCategoryAnalyticsResponse>) {
    val activeCategories = categories.filter { it.currentAmountRs > 0.0 }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Expense Mix", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DonutChart(
                    categories = activeCategories,
                    modifier = Modifier.size(180.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    activeCategories.take(5).forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(chartColor(index), shape = CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(enumTitleCase(item.category), style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "${formatPercent(item.sharePercent)}",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutChart(
    categories: List<ExpenseCategoryAnalyticsResponse>,
    modifier: Modifier = Modifier,
) {
    val total = categories.sumOf { it.currentAmountRs }.takeIf { it > 0.0 } ?: 1.0
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            var startAngle = -90f
            categories.forEachIndexed { index, item ->
                val sweepAngle = ((item.currentAmountRs / total) * 360.0).toFloat()
                drawArc(
                    color = chartColor(index),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(width = 34f, cap = StrokeCap.Butt),
                    size = Size(size.width, size.height),
                )
                startAngle += sweepAngle
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Total", style = MaterialTheme.typography.labelMedium)
            Text(rupee(categories.sumOf { it.currentAmountRs }), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun SeasonTrendCard(monthlyTrend: List<SeasonTrendPointResponse>) {
    val maxValue = monthlyTrend
        .flatMap { listOf(it.expenseRs, it.incomeRs) }
        .maxOrNull()
        ?.takeIf { it > 0.0 }
        ?: 1.0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Season Trend", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendPill("Expenses", MaterialTheme.colorScheme.secondary)
                LegendPill("Income", MaterialTheme.colorScheme.primary)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                monthlyTrend.forEach { point ->
                    TrendBarGroup(
                        point = point,
                        maxValue = maxValue,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, shape = CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TrendBarGroup(
    point: SeasonTrendPointResponse,
    maxValue: Double,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.height(150.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ChartBar(
                value = point.expenseRs,
                maxValue = maxValue,
                color = MaterialTheme.colorScheme.secondary,
            )
            ChartBar(
                value = point.incomeRs,
                maxValue = maxValue,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(point.label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ChartBar(
    value: Double,
    maxValue: Double,
    color: Color,
) {
    val fraction = ((value / maxValue).toFloat()).coerceIn(0f, 1f)
    val height = if (value <= 0.0) 0.dp else (fraction * 140f).dp.coerceAtLeast(6.dp)
    Box(
        modifier = Modifier
            .width(12.dp)
            .height(height)
            .background(color, shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
    )
}

@Composable
private fun CategoryBreakdownCard(categories: List<ExpenseCategoryAnalyticsResponse>) {
    if (categories.isEmpty()) return

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Category Breakdown", style = MaterialTheme.typography.titleMedium)

            categories.forEachIndexed { index, item ->
                val progressFraction = (item.sharePercent / 100.0).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(enumTitleCase(item.category), style = MaterialTheme.typography.titleSmall)
                        Text(rupee(item.currentAmountRs), style = MaterialTheme.typography.titleSmall)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "Prev ${rupee(item.previousAmountRs)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            formatChangeLabel(
                                changePercent = item.changePercent,
                                currentAmount = item.currentAmountRs,
                                previousAmount = item.previousAmountRs,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = comparisonTone(item.changePercent, higherIsGood = false),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${formatPercent(item.sharePercent)} of spend",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            item.costPerAcreRs?.let { "${rupee(it)} / acre" } ?: "Area unavailable",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(999.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(8.dp)
                                .background(chartColor(index), shape = RoundedCornerShape(999.dp))
                        )
                    }
                }

                if (index != categories.lastIndex) {
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun EmptyAnalyticsState(onRefresh: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("No seasonal finance data yet", style = MaterialTheme.typography.titleMedium)
            Text(
                "Track expenses and income across a season to unlock cost-per-acre and season-over-season analytics.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onRefresh) {
                Text("Refresh")
            }
        }
    }
}

private fun formatChangeLabel(
    changePercent: Double?,
    currentAmount: Double,
    previousAmount: Double,
): String =
    when {
        previousAmount == 0.0 && currentAmount > 0.0 -> "New this season"
        previousAmount == 0.0 && currentAmount == 0.0 -> "No data"
        changePercent == null -> "No base"
        changePercent > 0.0 -> "+${formatPercent(changePercent)}"
        changePercent < 0.0 -> "-${formatPercent(abs(changePercent))}"
        else -> "Flat"
    }

@Composable
private fun comparisonTone(
    changePercent: Double?,
    higherIsGood: Boolean,
): Color =
    when {
        changePercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
        changePercent > 0.0 && higherIsGood -> Color(0xFF2E7D32)
        changePercent > 0.0 && !higherIsGood -> MaterialTheme.colorScheme.error
        changePercent < 0.0 && higherIsGood -> MaterialTheme.colorScheme.error
        changePercent < 0.0 && !higherIsGood -> Color(0xFF2E7D32)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

private fun rupee(value: Double): String =
    "Rs ${formatNumber(value)}"

private fun formatPercent(value: Double): String =
    "${((value * 10).roundToInt()) / 10.0}%"

private fun formatNumber(value: Double): String =
    ((value * 10).roundToInt() / 10.0).toString()

private fun enumTitleCase(category: ExpenseCategory): String =
    category.name
        .lowercase()
        .split('_')
        .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase() } }

private fun chartColor(index: Int): Color =
    chartPalette[index % chartPalette.size]

private val chartPalette = listOf(
    Color(0xFF2E7D32),
    Color(0xFF1565C0),
    Color(0xFFF57C00),
    Color(0xFF6A1B9A),
    Color(0xFF00838F),
    Color(0xFFC62828),
    Color(0xFF5D4037),
)
