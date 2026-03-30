package com.vivek.agriflow.ui.screens.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.calculator.SeedSpacingCalculator
import com.vivek.agriflow.calculator.SeedSpacingResult
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.PlantingMethod
import kotlin.math.pow
import kotlin.math.round

private fun enumTitleCase(e: Enum<*>): String =
    e.name.split('_').joinToString(" ") { word ->
        word.lowercase().replaceFirstChar { it.titlecase() }
    }

private fun fmtDouble(n: Double, decimals: Int = 2): String {
    val f = 10.0.pow(decimals)
    val r = round(n * f) / f
    return r.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeedSpacingScreen(onBack: () -> Unit) {
    var cropExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }
    var cropType by remember { mutableStateOf(CropType.entries.first()) }
    var plantingMethod by remember { mutableStateOf(PlantingMethod.entries.first()) }
    var areaText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<SeedSpacingResult?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Seed Spacing") },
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
            ExposedDropdownMenuBox(
                expanded = cropExpanded,
                onExpandedChange = { cropExpanded = it },
            ) {
                OutlinedTextField(
                    value = cropType.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Crop type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = cropExpanded,
                    onDismissRequest = { cropExpanded = false },
                ) {
                    CropType.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.displayName) },
                            onClick = {
                                cropType = option
                                cropExpanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = areaText,
                onValueChange = { areaText = it },
                label = { Text("Field area (acres)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            ExposedDropdownMenuBox(
                expanded = methodExpanded,
                onExpandedChange = { methodExpanded = it },
            ) {
                OutlinedTextField(
                    value = enumTitleCase(plantingMethod),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Planting method") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = methodExpanded,
                    onDismissRequest = { methodExpanded = false },
                ) {
                    PlantingMethod.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(enumTitleCase(option)) },
                            onClick = {
                                plantingMethod = option
                                methodExpanded = false
                            },
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val acres = areaText.toDoubleOrNull()
                    result = if (acres != null && acres > 0.0) {
                        SeedSpacingCalculator.calculate(cropType, acres, plantingMethod)
                    } else {
                        null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Calculate")
            }

            result?.let { r ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Results", style = MaterialTheme.typography.titleMedium)
                        Text("Row spacing: ${fmtDouble(r.rowSpacingCm)} cm")
                        Text("Plant spacing: ${fmtDouble(r.plantSpacingCm)} cm")
                        Text("Seeds required: ${r.totalSeedsRequired}")
                        Text("Seed weight: ${fmtDouble(r.seedWeightKg)} kg")
                        Text("Estimated cost: ₹${fmtDouble(r.estimatedCostRs)}")
                    }
                }
            }
        }
    }
}
