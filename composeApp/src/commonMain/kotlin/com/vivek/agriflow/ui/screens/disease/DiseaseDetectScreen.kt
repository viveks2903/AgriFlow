package com.vivek.agriflow.ui.screens.disease

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiseaseDetectScreen(onBack: () -> Unit, onResultReady: () -> Unit = {}) {
    var isAnalyzing by remember { mutableStateOf(false) }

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
                    Text("Tap to capture or select photo", style = MaterialTheme.typography.bodyLarge)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { /* Camera capture — platform-specific */ },
                    modifier = Modifier.weight(1f),
                ) { Text("Camera") }
                OutlinedButton(
                    onClick = { /* Gallery pick — platform-specific */ },
                    modifier = Modifier.weight(1f),
                ) { Text("Gallery") }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { isAnalyzing = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !isAnalyzing,
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Analyze Image")
                }
            }

            if (isAnalyzing) {
                Spacer(Modifier.height(16.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Diagnosis Result", style = MaterialTheme.typography.titleMedium)
                        Text("Disease: Leaf Blight", style = MaterialTheme.typography.bodyLarge)
                        Text("Confidence: 87%", style = MaterialTheme.typography.bodyMedium)
                        Text("Severity: Moderate", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        Divider()
                        Text("Treatment:", style = MaterialTheme.typography.titleSmall)
                        Text("• Chemical: Mancozeb 75% WP — 2g/L, spray at 10-day intervals", style = MaterialTheme.typography.bodySmall)
                        Text("• Organic: Neem oil extract — 5ml/L, apply weekly", style = MaterialTheme.typography.bodySmall)
                        Divider()
                        Text("Prevention:", style = MaterialTheme.typography.titleSmall)
                        Text("• Use disease-resistant varieties", style = MaterialTheme.typography.bodySmall)
                        Text("• Ensure proper spacing for air circulation", style = MaterialTheme.typography.bodySmall)
                        Text("• Remove and destroy infected plant parts", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
