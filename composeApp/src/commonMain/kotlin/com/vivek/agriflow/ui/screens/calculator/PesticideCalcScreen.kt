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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.vivek.agriflow.calculator.PesticideCalcResult
import com.vivek.agriflow.calculator.PesticideCalculator
import kotlin.math.pow
import kotlin.math.round

private fun fmtDouble(n: Double, decimals: Int = 2): String {
    val f = 10.0.pow(decimals)
    val r = round(n * f) / f
    return r.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PesticideCalcScreen(onBack: () -> Unit) {
    var concentrationText by remember { mutableStateOf("") }
    var areaText by remember { mutableStateOf("") }
    var waterPerAcreText by remember { mutableStateOf("200") }
    var reiText by remember { mutableStateOf("24") }
    var phiText by remember { mutableStateOf("14") }
    var result by remember { mutableStateOf<PesticideCalcResult?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pesticide Calculator") },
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
                value = concentrationText,
                onValueChange = { concentrationText = it },
                label = { Text("Concentration (ml/L)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = areaText,
                onValueChange = { areaText = it },
                label = { Text("Field area (acres)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = waterPerAcreText,
                onValueChange = { waterPerAcreText = it },
                label = { Text("Water volume per acre (L)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = reiText,
                onValueChange = { reiText = it },
                label = { Text("REI (hours)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = phiText,
                onValueChange = { phiText = it },
                label = { Text("PHI (days)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Button(
                onClick = {
                    val conc = concentrationText.toDoubleOrNull()
                    val acres = areaText.toDoubleOrNull()
                    val waterPerAcre = waterPerAcreText.toDoubleOrNull() ?: 200.0
                    val rei = reiText.toIntOrNull() ?: 24
                    val phi = phiText.toIntOrNull() ?: 14
                    result = if (conc != null && conc >= 0.0 && acres != null && acres > 0.0 && waterPerAcre > 0.0) {
                        PesticideCalculator.calculate(
                            concentrationMlPerLiter = conc,
                            fieldAreaAcres = acres,
                            waterVolumePerAcre = waterPerAcre,
                            reEntryIntervalHours = rei,
                            preHarvestIntervalDays = phi,
                        )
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
                        Text("Total pesticide: ${fmtDouble(r.totalPesticideMl)} ml")
                        Text("Total water: ${fmtDouble(r.totalWaterLiters)} L")
                        Text(
                            "REI: ${r.reEntryIntervalHours} h · PHI: ${r.preHarvestIntervalDays} days",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text("Safety notes", style = MaterialTheme.typography.titleSmall)
                        Text(r.safetyNotes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
