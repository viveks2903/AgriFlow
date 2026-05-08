package com.vivek.agriflow.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.network.dto.CropCalendarMilestoneResponse
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropCalendarScreen(
    onBack: () -> Unit,
    viewModel: CropCalendarViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val data = state.data
    var fieldExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crop Calendar") },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.onAction(CropCalendarAction.Refresh) }) {
                        Text("Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading && data == null && state.fields.isEmpty() -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                state.error != null && data == null && state.fields.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.onAction(CropCalendarAction.Refresh) }) {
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
                                CalendarHeaderCard(
                                    fields = state.fields,
                                    selectedFieldId = state.selectedFieldId,
                                    expanded = fieldExpanded,
                                    onExpandedChange = { fieldExpanded = it },
                                    onSelectField = {
                                        fieldExpanded = false
                                        viewModel.onAction(CropCalendarAction.SelectField(it))
                                    },
                                    onRefresh = { viewModel.onAction(CropCalendarAction.Refresh) },
                                )
                            }

                            state.message?.let { message ->
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(message, modifier = Modifier.weight(1f))
                                            TextButton(onClick = { viewModel.onAction(CropCalendarAction.ClearMessage) }) {
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }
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
                                            TextButton(onClick = { viewModel.onAction(CropCalendarAction.Refresh) }) {
                                                Text("Retry")
                                            }
                                        }
                                    }
                                }
                            }

                            when {
                                state.fields.isEmpty() -> {
                                    item {
                                        EmptyCalendarState(
                                            title = "No fields available yet",
                                            subtitle = "Create a field first so AgriFlow can build a crop calendar for it.",
                                            onRefresh = { viewModel.onAction(CropCalendarAction.Refresh) },
                                        )
                                    }
                                }

                                data == null -> {
                                    item {
                                        EmptyCalendarState(
                                            title = "No crop calendar available yet",
                                            subtitle = "Add an active crop season for the selected field, then refresh to generate its timeline.",
                                            onRefresh = { viewModel.onAction(CropCalendarAction.Refresh) },
                                        )
                                    }
                                }

                                else -> {
                                    item {
                                        CalendarSummaryCard(
                                            data = data,
                                            onRefresh = { viewModel.onAction(CropCalendarAction.Refresh) },
                                        )
                                    }
                                    items(
                                        items = data.milestones,
                                        key = { "${it.activityType}-${it.scheduledDate}" },
                                    ) { milestone ->
                                        MilestoneCard(milestone = milestone)
                                    }
                                }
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
private fun CalendarHeaderCard(
    fields: List<Field>,
    selectedFieldId: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectField: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val selectedField = fields.find { it.id == selectedFieldId }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("AI Crop Calendar", style = MaterialTheme.typography.titleLarge)
            Text(
                "AgriFlow turns your sowing date, soil type, region, and past seasons into a working field timeline.",
                style = MaterialTheme.typography.bodyMedium,
            )

            if (fields.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = onExpandedChange,
                ) {
                    OutlinedTextField(
                        value = selectedField?.name ?: "Select field",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Field") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { onExpandedChange(false) },
                    ) {
                        fields.forEach { field ->
                            DropdownMenuItem(
                                text = { Text(field.name) },
                                onClick = { onSelectField(field.id) },
                            )
                        }
                    }
                }
            }

            selectedField?.let { field ->
                Text(
                    "${field.areaAcres} acres • ${field.soilType.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            OutlinedButton(onClick = onRefresh) {
                Text("Regenerate Plan")
            }
        }
    }
}

@Composable
private fun CalendarSummaryCard(
    data: com.vivek.agriflow.network.dto.CropCalendarResponse,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(data.fieldName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${data.cropLabel} • ${data.locationLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = {},
                    enabled = false,
                    label = { Text("${data.seasonLengthDays} days") },
                )
            }

            Text(data.sourceSummary, style = MaterialTheme.typography.bodyMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CalendarFact(label = "Sowing", value = data.sowingDate.toString())
                CalendarFact(label = "Harvest", value = data.expectedHarvestDate.toString())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CalendarFact(label = "Soil", value = data.soilType?.replace('_', ' ') ?: "Unknown")
                CalendarFact(
                    label = "AI Alarms",
                    value = data.syncedAiAlarmCount.toString(),
                )
            }

            data.basedOnYear?.let { year ->
                Text(
                    "Latest comparison year: $year",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            OutlinedButton(onClick = onRefresh) {
                Text("Sync AI Reminders")
            }
        }
    }
}

@Composable
private fun CalendarFact(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun MilestoneCard(milestone: CropCalendarMilestoneResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(milestone.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatActivityLabel(milestone.activityType),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusBadge(status = milestone.status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CalendarFact(label = "Scheduled", value = milestone.scheduledDate.toString())
                CalendarFact(label = "Crop Day", value = "Day ${milestone.dayOffset}")
            }

            Text(
                "Window: ${milestone.windowStartDate} to ${milestone.windowEndDate}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(milestone.rationale, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val containerColor = when (status) {
        "TODAY" -> MaterialTheme.colorScheme.tertiaryContainer
        "DUE_SOON" -> MaterialTheme.colorScheme.primaryContainer
        "OVERDUE" -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when (status) {
        "OVERDUE" -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .background(containerColor, shape = MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(status.replace('_', ' '), color = contentColor, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun EmptyCalendarState(
    title: String,
    subtitle: String,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onRefresh) {
                Text("Refresh")
            }
        }
    }
}

private fun formatActivityLabel(activityType: String): String =
    activityType
        .lowercase()
        .split('_')
        .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
