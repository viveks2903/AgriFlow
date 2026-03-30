package com.vivek.agriflow.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.domain.enums.ExpenseCategory
import kotlin.math.pow
import kotlin.math.round

private fun enumTitleCase(e: Enum<*>): String =
    e.name.split('_').joinToString(" ") { word ->
        word.lowercase().replaceFirstChar { it.titlecase() }
    }

private fun fmtDouble(n: Double): String {
    val f = 10.0.pow(2)
    val r = round(n * f) / f
    return r.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfitLossScreen(onBack: () -> Unit) {
    val totalIncome = 425_000.0
    val expensesByCategory = mapOf(
        ExpenseCategory.SEEDS to 48_000.0,
        ExpenseCategory.FERTILIZER to 62_000.0,
        ExpenseCategory.PESTICIDE to 18_500.0,
        ExpenseCategory.LABOR to 95_000.0,
        ExpenseCategory.WATER to 12_000.0,
        ExpenseCategory.EQUIPMENT to 22_000.0,
        ExpenseCategory.FUEL to 14_200.0,
        ExpenseCategory.OTHER to 8_900.0,
    )
    val totalExpenses = expensesByCategory.values.sum()
    val profit = totalIncome - totalExpenses

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profit / Loss") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Season summary (placeholder)", style = MaterialTheme.typography.labelMedium)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCard(
                    title = "Total income",
                    value = "₹${fmtDouble(totalIncome)}",
                    container = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                )
                SummaryCard(
                    title = "Total expenses",
                    value = "₹${fmtDouble(totalExpenses)}",
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            val profitColor =
                if (profit >= 0.0) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.errorContainer
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = profitColor),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        if (profit >= 0.0) "Net profit" else "Net loss",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text("₹${fmtDouble(kotlin.math.abs(profit))}", style = MaterialTheme.typography.headlineSmall)
                }
            }

            HorizontalDivider()
            Text("Expenses by category", style = MaterialTheme.typography.titleMedium)

            expensesByCategory.entries
                .sortedByDescending { it.value }
                .forEach { (cat, amount) ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(enumTitleCase(cat), style = MaterialTheme.typography.bodyLarge)
                            Text("₹${fmtDouble(amount)}", style = MaterialTheme.typography.titleSmall)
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
