package com.vivek.agriflow.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanReportScreen(
    onBack: () -> Unit,
    viewModel: LoanReportViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var seasonExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Loan Report") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading && state.farmId == null -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                state.error != null && state.farmId == null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.onAction(LoanReportAction.Refresh) }) {
                            Text("Retry")
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.isGenerating) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Bank-ready PDF generated from AgriFlow records", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "The report includes farm profile, income, expenses by category, crop seasons, and labour attendance for the selected agriculture season.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )

                                ExposedDropdownMenuBox(
                                    expanded = seasonExpanded,
                                    onExpandedChange = { seasonExpanded = it },
                                ) {
                                    OutlinedTextField(
                                        value = state.seasons.find { it.key == state.selectedSeasonKey }?.label
                                            ?: state.selectedSeasonKey,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Season") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = seasonExpanded) },
                                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                                    )
                                    ExposedDropdownMenu(
                                        expanded = seasonExpanded,
                                        onDismissRequest = { seasonExpanded = false },
                                    ) {
                                        state.seasons.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option.label) },
                                                onClick = {
                                                    seasonExpanded = false
                                                    viewModel.onAction(LoanReportAction.SelectSeason(option.key))
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        state.success?.let { success ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(success, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { viewModel.onAction(LoanReportAction.ClearMessage) }) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }

                        state.error?.let { error ->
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
                                    TextButton(onClick = { viewModel.onAction(LoanReportAction.Refresh) }) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Included Sections", style = MaterialTheme.typography.titleMedium)
                                Text("1. Farm identity and acreage", style = MaterialTheme.typography.bodyMedium)
                                Text("2. Season financial summary", style = MaterialTheme.typography.bodyMedium)
                                Text("3. Expenses by category", style = MaterialTheme.typography.bodyMedium)
                                Text("4. Income records and crop seasons", style = MaterialTheme.typography.bodyMedium)
                                Text("5. Labour attendance and wage snapshot", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.onAction(LoanReportAction.GenerateAndShare) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isGenerating,
                        ) {
                            if (state.isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.height(20.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                Text("Generate And Share PDF")
                            }
                        }

                        state.lastFileName?.let { fileName ->
                            Text(
                                "Last file: $fileName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Text(
                            "Android opens the share sheet and keeps the PDF in app cache. Other platforms currently generate the report server-side but do not yet support in-app sharing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
