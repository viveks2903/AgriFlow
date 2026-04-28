package com.vivek.agriflow.ui.screens.weather

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
fun WeatherScreen(
    onBack: () -> Unit,
    viewModel: WeatherViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Weather") },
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
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.error != null && state.current == null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadWeather() }) { Text("Retry") }
                    }
                }
                state.current != null -> {
                    val current = state.current!!
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // ─── Current Weather ───
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${current.temperatureCelsius.toInt()}°C", style = MaterialTheme.typography.displayMedium)
                                    Text(current.description, style = MaterialTheme.typography.titleMedium)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        WeatherStat("Humidity", "${current.humidity}%")
                                        WeatherStat("Wind", "${current.windSpeedKmh} km/h")
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        WeatherStat("UV Index", "${current.uvIndex}")
                                        WeatherStat("Rain", "${current.rainfallMm} mm")
                                    }
                                }
                            }
                        }

                        // ─── Pesticide Spray Window ───
                        state.sprayWindow?.let { spray ->
                            item {
                                Text("Pesticide Spray Window", style = MaterialTheme.typography.titleMedium)
                            }
                            item {
                                val containerColor = if (spray.canSprayNow)
                                    MaterialTheme.colorScheme.tertiaryContainer
                                else
                                    MaterialTheme.colorScheme.errorContainer
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = containerColor),
                                ) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            if (spray.canSprayNow) "Safe to Spray" else "Do Not Spray",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(spray.reason, style = MaterialTheme.typography.bodyMedium)
                                        spray.nextSafeWindow?.let {
                                            Text("Next window: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        // ─── Alerts ───
                        if (state.alerts.isNotEmpty()) {
                            item {
                                Text("Alerts", style = MaterialTheme.typography.titleMedium)
                            }
                            items(state.alerts) { alert ->
                                val containerColor = when (alert.severity) {
                                    "CRITICAL", "HIGH" -> MaterialTheme.colorScheme.errorContainer
                                    "MEDIUM" -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = containerColor),
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(alert.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            Text(alert.severity, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(alert.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        // ─── Forecast ───
                        if (state.forecasts.isNotEmpty()) {
                            item {
                                Text("7-Day Forecast", style = MaterialTheme.typography.titleMedium)
                            }
                            items(state.forecasts) { day ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.padding(12.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(day.date.toString(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(0.3f))
                                        Column(Modifier.weight(0.4f)) {
                                            Text(day.description, style = MaterialTheme.typography.bodyMedium)
                                            if (day.rainfallMm > 0) {
                                                Text("${day.rainfallMm}mm rain", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        Text(
                                            "${day.maxTempCelsius.toInt()}° / ${day.minTempCelsius.toInt()}°",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                }
                            }
                        }

                        // ─── Weather History ───
                        if (state.history.isNotEmpty()) {
                            item {
                                Text("Recent History", style = MaterialTheme.typography.titleMedium)
                            }
                            items(state.history.take(10)) { day ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.padding(12.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(day.date, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.3f))
                                        Column(Modifier.weight(0.4f)) {
                                            val tempRange = buildString {
                                                day.minTemp?.let { append("${it.toInt()}°") }
                                                append(" / ")
                                                day.maxTemp?.let { append("${it.toInt()}°") }
                                            }
                                            Text(tempRange, style = MaterialTheme.typography.bodyMedium)
                                            day.humidity?.let {
                                                Text("Humidity: $it%", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        day.rainfallMm?.let {
                                            Text("${it}mm", style = MaterialTheme.typography.bodySmall)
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
}

@Composable
private fun WeatherStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
