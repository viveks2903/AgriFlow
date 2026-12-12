package com.vivek.agriflow.ui.screens.disease

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.ui.components.ImagePicker
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiseaseDetectScreen(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit = {},
    viewModel: DiseaseDetectViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var cropExpanded by remember { mutableStateOf(false) }
    var selectedCrop by remember { mutableStateOf(CropType.RICE) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crop Disease Detection") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Default.History, contentDescription = "Scan history")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Image preview
            Card(
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.imageBase64 != null) {
                        Text("Image selected", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text("Take a photo of the affected leaf/plant", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            // Camera / Gallery buttons via platform image picker
            ImagePicker(
                onImagePicked = { base64 ->
                    viewModel.onAction(DiseaseDetectAction.SetImage(base64))
                },
            ) { onCameraClick, onGalleryClick ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onCameraClick,
                        modifier = Modifier.weight(1f),
                    ) { Text("Camera") }
                    OutlinedButton(
                        onClick = onGalleryClick,
                        modifier = Modifier.weight(1f),
                    ) { Text("Gallery") }
                }
            }

            // Crop type selector
            ExposedDropdownMenuBox(
                expanded = cropExpanded,
                onExpandedChange = { cropExpanded = it },
            ) {
                OutlinedTextField(
                    value = selectedCrop.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Crop Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cropExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = cropExpanded,
                    onDismissRequest = { cropExpanded = false },
                ) {
                    CropType.entries.forEach { crop ->
                        DropdownMenuItem(
                            text = { Text(crop.displayName) },
                            onClick = {
                                selectedCrop = crop
                                viewModel.onAction(DiseaseDetectAction.UpdateCropType(crop.name))
                                cropExpanded = false
                            },
                        )
                    }
                }
            }

            // Error message
            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            // Analyze button
            Button(
                onClick = {
                    if (state.cropType.isBlank()) {
                        viewModel.onAction(DiseaseDetectAction.UpdateCropType(selectedCrop.name))
                    }
                    viewModel.onAction(DiseaseDetectAction.Detect)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !state.isLoading && state.imageBase64 != null,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Analyze Image")
                }
            }

            // Results
            state.result?.let { result ->
                HorizontalDivider()

                // Disease info card
                val severityColor = when (result.severity.name) {
                    "SEVERE" -> MaterialTheme.colorScheme.errorContainer
                    "MODERATE" -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.tertiaryContainer
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = severityColor),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Diagnosis Result", style = MaterialTheme.typography.titleMedium)
                        Text(result.diseaseName, style = MaterialTheme.typography.headlineSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Confidence: ${(result.confidence * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                            Text("Severity: ${result.severity}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(result.description, style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Treatments
                if (result.treatments.isNotEmpty()) {
                    Text("Recommended Treatments", style = MaterialTheme.typography.titleMedium)
                    result.treatments.forEach { treatment ->
                        val treatmentColor = if (treatment.type.name == "ORGANIC")
                            MaterialTheme.colorScheme.tertiaryContainer
                        else
                            MaterialTheme.colorScheme.surfaceVariant
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = treatmentColor),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(treatment.product, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        treatment.type.name,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                Text("Dosage: ${treatment.dosage}", style = MaterialTheme.typography.bodyMedium)
                                Text(treatment.instructions, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Prevention
                if (result.prevention.isNotEmpty()) {
                    Text("Prevention Tips", style = MaterialTheme.typography.titleMedium)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
