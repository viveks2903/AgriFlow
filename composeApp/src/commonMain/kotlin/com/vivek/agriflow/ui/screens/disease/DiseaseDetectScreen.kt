package com.vivek.agriflow.ui.screens.disease

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiseaseDetectScreen(
    onBack: () -> Unit,
    viewModel: DiseaseDetectViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crop Disease Detection") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.imageBase64 != null) {
                        Text("Image selected", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text("Tap to capture or select photo", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { /* Camera capture — platform-specific expect/actual needed */ },
                    modifier = Modifier.weight(1f),
                ) { Text("Camera") }
                OutlinedButton(
                    onClick = { /* Gallery pick — platform-specific expect/actual needed */ },
                    modifier = Modifier.weight(1f),
                ) { Text("Gallery") }
            }

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = { viewModel.onAction(DiseaseDetectAction.Detect) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !state.isLoading,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Analyze Image")
                }
            }

            state.result?.let { result ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Diagnosis Result", style = MaterialTheme.typography.titleMedium)
                        Text("Disease: ${result.diseaseName}", style = MaterialTheme.typography.bodyLarge)
                        Text("Confidence: ${(result.confidence * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                        Text("Severity: ${result.severity}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        HorizontalDivider()
                        Text("Treatments:", style = MaterialTheme.typography.titleSmall)
                        result.treatments.forEach { treatment ->
                            Text("- ${treatment.type}: ${treatment.product} — ${treatment.dosage}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (result.prevention.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Prevention:", style = MaterialTheme.typography.titleSmall)
                            result.prevention.forEach { tip ->
                                Text("- $tip", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
