package com.vivek.agriflow.ui.screens.alarm

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.domain.enums.ActivityType
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAlarmScreen(
    onBack: () -> Unit,
    viewModel: CreateAlarmViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var activityExpanded by remember { mutableStateOf(false) }
    var fieldExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Alarm") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = { viewModel.onAction(CreateAlarmAction.UpdateTitle(it)) },
                label = { Text("Alarm Title") },
                modifier = Modifier.fillMaxWidth(),
            )

            ExposedDropdownMenuBox(expanded = activityExpanded, onExpandedChange = { activityExpanded = it }) {
                OutlinedTextField(
                    value = state.activityType.name.replace('_', ' '),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Activity Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(activityExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(expanded = activityExpanded, onDismissRequest = { activityExpanded = false }) {
                    ActivityType.entries.forEach { activity ->
                        DropdownMenuItem(
                            text = { Text(activity.name.replace('_', ' ')) },
                            onClick = {
                                viewModel.onAction(CreateAlarmAction.UpdateActivityType(activity))
                                activityExpanded = false
                            },
                        )
                    }
                }
            }

            if (state.fields.isNotEmpty()) {
                val selectedField = state.fields.find { it.id == state.selectedFieldId }
                ExposedDropdownMenuBox(expanded = fieldExpanded, onExpandedChange = { fieldExpanded = it }) {
                    OutlinedTextField(
                        value = selectedField?.name ?: "Select field",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Field") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(fieldExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = fieldExpanded, onDismissRequest = { fieldExpanded = false }) {
                        state.fields.forEach { field ->
                            DropdownMenuItem(
                                text = { Text(field.name) },
                                onClick = {
                                    viewModel.onAction(CreateAlarmAction.UpdateFieldId(field.id))
                                    fieldExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.recurrenceDays,
                onValueChange = { viewModel.onAction(CreateAlarmAction.UpdateRecurrence(it.filter { c -> c.isDigit() })) },
                label = { Text("Repeat every N days (empty = one-time)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = { viewModel.onAction(CreateAlarmAction.UpdateNotes(it)) },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { viewModel.onAction(CreateAlarmAction.Save) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !state.isSaving,
            ) {
                if (state.isSaving) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text("Create Alarm")
            }
        }
    }
}
