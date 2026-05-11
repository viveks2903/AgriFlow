package com.vivek.agriflow.ui.screens.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

private fun enumTitleCase(e: Enum<*>): String =
    e.name.split('_').joinToString(" ") { word ->
        word.lowercase().replaceFirstChar { it.titlecase() }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfitLossScreen(
    onBack: () -> Unit,
    onOpenAnalytics: () -> Unit = {},
    onOpenLoanReport: () -> Unit = {},
    viewModel: ProfitLossViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val summary = state.summary
    val hasSummaryData = summary != null && (
        summary.totalExpenses > 0.0 ||
            summary.totalIncome > 0.0 ||
            summary.expensesByCategory.isNotEmpty()
        )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profit / Loss") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onOpenAnalytics) {
                        Text("Analytics")
                    }
                    TextButton(onClick = onOpenLoanReport) {
                        Text("Report")
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading && !hasSummaryData -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.error != null && !hasSummaryData -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadSummary() }) { Text("Retry") }
                    }
                }
                hasSummaryData -> {
                    val resolvedSummary = summary
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state.isLoading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (state.error != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        state.error!!,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { viewModel.loadSummary() }) {
                                        Text("Retry")
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { viewModel.loadSummary() }) {
                                    Text("Refresh")
                                }
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SummaryCard(
                                    title = "Total Income",
                                    value = "Rs ${resolvedSummary.totalIncome}",
                                    container = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                SummaryCard(
                                    title = "Total Expenses",
                                    value = "Rs ${resolvedSummary.totalExpenses}",
                                    container = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            val profitColor =
                                if (resolvedSummary.profitLoss >= 0.0) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.errorContainer
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = profitColor),
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        if (resolvedSummary.profitLoss >= 0.0) "Net Profit" else "Net Loss",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        "Rs ${abs(resolvedSummary.profitLoss)}",
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                }
                            }

                            if (resolvedSummary.expensesByCategory.isNotEmpty()) {
                                HorizontalDivider()
                                Text("Expenses by Category", style = MaterialTheme.typography.titleMedium)

                                resolvedSummary.expensesByCategory.entries
                                    .sortedByDescending { it.value }
                                    .forEach { (cat, amount) ->
                                        Card(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                Modifier.padding(12.dp).fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(enumTitleCase(cat), style = MaterialTheme.typography.bodyLarge)
                                                Text("Rs $amount", style = MaterialTheme.typography.titleSmall)
                                            }
                                        }
                                    }
                            }
                        }
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "No finance records yet",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        OutlinedButton(onClick = { viewModel.loadSummary() }) {
                            Text("Refresh")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    container: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}
