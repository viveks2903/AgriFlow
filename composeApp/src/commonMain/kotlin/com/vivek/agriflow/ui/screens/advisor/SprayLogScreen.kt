package com.vivek.agriflow.ui.screens.advisor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.agriflow.advisor.SprayStatus
import com.vivek.agriflow.ui.components.AgriTopBar
import com.vivek.agriflow.ui.components.ContentWidth
import com.vivek.agriflow.ui.components.EmptyState
import com.vivek.agriflow.ui.components.StatusChip
import com.vivek.agriflow.ui.theme.AgriTheme
import kotlinx.datetime.LocalDateTime
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SprayLogScreen(
    onBack: () -> Unit,
    viewModel: SprayLogViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    state.form?.let { form ->
        SprayFormDialog(
            form = form,
            fields = state.fields.map { it.id to it.name },
            onChange = viewModel::updateForm,
            onSave = viewModel::save,
            onDismiss = viewModel::closeForm,
        )
    }

    Scaffold(
        topBar = { AgriTopBar("Spray safety log", onBack = onBack, subtitle = "Re-entry times & safe harvest dates") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::openForm,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Log a spray") },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (state.statuses.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.HealthAndSafety,
                    title = "Protect your workers and your buyers",
                    message = "Log every pesticide spray. AgriFlow will tell you when workers can safely re-enter the field " +
                        "and the earliest day you can harvest without residue problems, and warn you if a harvest reminder is too early.",
                    actionLabel = "Log first spray",
                    onAction = viewModel::openForm,
                )
            } else {
                ContentWidth(maxWidth = 760.dp) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.statuses, key = { it.record.id }) { status ->
                            SprayStatusCard(status, onDelete = { viewModel.delete(status.record.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SprayStatusCard(status: SprayStatus, onDelete: () -> Unit) {
    val c = AgriTheme.colors
    val r = status.record
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.fieldName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${r.productName} · sprayed ${fmt(r.sprayedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, contentDescription = "Delete spray record") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 12.dp)) {
                StatusLine(
                    icon = Icons.Default.DirectionsWalk,
                    ok = !status.fieldRestricted,
                    okText = "Workers may enter",
                    blockedText = "No entry until ${fmt(status.reEntryAt)}",
                    modifier = Modifier.weight(1f),
                )
                StatusLine(
                    icon = Icons.Default.Agriculture,
                    ok = !status.harvestBlocked,
                    okText = "Safe to harvest",
                    blockedText = "Harvest from ${status.safeHarvestDate.dayOfMonth} ${monthShort(status.safeHarvestDate.monthNumber)}",
                    modifier = Modifier.weight(1f),
                )
            }
            r.notes?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StatusLine(icon: ImageVector, ok: Boolean, okText: String, blockedText: String, modifier: Modifier = Modifier) {
    val c = AgriTheme.colors
    StatusChip(
        text = if (ok) okText else blockedText,
        icon = if (ok) Icons.Default.CheckCircle else Icons.Default.Block,
        container = if (ok) c.positiveContainer else c.negativeContainer,
        content = if (ok) c.positive else c.negative,
        modifier = modifier,
    )
}

@Composable
private fun SprayFormDialog(
    form: SprayForm,
    fields: List<Pair<String, String>>,
    onChange: ((SprayForm) -> SprayForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log a spray") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (fields.isNotEmpty()) {
                    Text("Field", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fields.forEach { (id, name) ->
                            FilterChip(
                                selected = form.fieldId == id,
                                onClick = { onChange { it.copy(fieldId = id, fieldName = name) } },
                                label = { Text(name) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = form.fieldName,
                    onValueChange = { v -> onChange { it.copy(fieldName = v, fieldId = null) } },
                    label = { Text(if (fields.isEmpty()) "Field name" else "…or type a field name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.product,
                    onValueChange = { v -> onChange { it.copy(product = v) } },
                    label = { Text("Pesticide / product") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = form.phiDays,
                        onValueChange = { v -> onChange { it.copy(phiDays = v.filter(Char::isDigit).take(3)) } },
                        label = { Text("PHI (days)") },
                        supportingText = { Text("Pre-harvest interval") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = form.reiHours,
                        onValueChange = { v -> onChange { it.copy(reiHours = v.filter(Char::isDigit).take(3)) } },
                        label = { Text("REI (hours)") },
                        supportingText = { Text("Re-entry interval") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("When was it sprayed?", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Just now", 3 to "3 h ago", 6 to "6 h ago", 24 to "Yesterday").forEach { (h, label) ->
                        FilterChip(
                            selected = form.hoursAgo == h,
                            onClick = { onChange { it.copy(hoursAgo = h) } },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = form.notes,
                    onValueChange = { v -> onChange { it.copy(notes = v) } },
                    label = { Text("Notes (dose, sprayer, target pest)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave, enabled = form.isValid) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun monthShort(m: Int) = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[m - 1]

private fun fmt(dt: LocalDateTime) =
    "${dt.dayOfMonth} ${monthShort(dt.monthNumber)}, ${dt.hour}:${dt.minute.toString().padStart(2, '0')}"
