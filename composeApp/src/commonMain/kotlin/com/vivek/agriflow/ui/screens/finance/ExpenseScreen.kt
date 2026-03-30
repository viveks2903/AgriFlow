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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.domain.enums.ExpenseCategory
import kotlin.math.pow
import kotlin.math.round

private data class ExpenseRow(
    val date: String,
    val category: ExpenseCategory,
    val description: String,
    val amount: Double,
)

private fun enumTitleCase(e: Enum<*>): String =
    e.name.split('_').joinToString(" ") { word ->
        word.lowercase().replaceFirstChar { it.titlecase() }
    }

private fun fmtAmount(n: Double): String {
    val f = 10.0.pow(2)
    val r = round(n * f) / f
    return r.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseScreen(onBack: () -> Unit) {
    var categoryExpanded by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf("2026-04-08") }
    var category by remember { mutableStateOf(ExpenseCategory.OTHER) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var expenses by remember {
        mutableStateOf(
            listOf(
                ExpenseRow("2026-04-01", ExpenseCategory.SEEDS, "Wheat seed — 40 kg", 5200.0),
                ExpenseRow("2026-04-03", ExpenseCategory.LABOR, "Field prep labor", 3500.0),
                ExpenseRow("2026-04-05", ExpenseCategory.FERTILIZER, "DAP + urea", 8900.0),
            ),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expenses") },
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
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it },
            ) {
                OutlinedTextField(
                    value = enumTitleCase(category),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false },
                ) {
                    ExpenseCategory.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(enumTitleCase(option)) },
                            onClick = {
                                category = option
                                categoryExpanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt != null && amt > 0.0 && description.isNotBlank()) {
                        val newRow = ExpenseRow(dateText, category, description.trim(), amt)
                        expenses = listOf(newRow) + expenses
                        description = ""
                        amountText = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add expense")
            }

            HorizontalDivider()
            Text("Recent expenses", style = MaterialTheme.typography.titleMedium)

            expenses.forEach { row ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(row.date, style = MaterialTheme.typography.labelMedium)
                            Text(row.description, style = MaterialTheme.typography.bodyMedium)
                            Text(enumTitleCase(row.category), style = MaterialTheme.typography.bodySmall)
                        }
                        Text("₹${fmtAmount(row.amount)}", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}
