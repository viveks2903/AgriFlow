package com.vivek.agriflow.ui.screens.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class DayForecast(
    val dayLabel: String,
    val highC: Int,
    val lowC: Int,
    val condition: String,
    val rainChancePercent: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(onBack: () -> Unit) {
    val forecast = listOf(
        DayForecast("Wed", 32, 24, "Partly cloudy", 20),
        DayForecast("Thu", 31, 23, "Hazy sunshine", 10),
        DayForecast("Fri", 30, 22, "Thunderstorms", 65),
        DayForecast("Sat", 29, 22, "Light rain", 45),
        DayForecast("Sun", 30, 23, "Mostly sunny", 5),
    )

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
        LazyColumn(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Punjab — Ludhiana (stub)", style = MaterialTheme.typography.labelMedium)
                        Text("28°C", style = MaterialTheme.typography.displayMedium)
                        Text("Partly cloudy", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WeatherStat("Humidity", "62%")
                            WeatherStat("Wind", "12 km/h NE")
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WeatherStat("UV index", "7 (high)")
                            WeatherStat("Rain (24h)", "0 mm")
                        }
                    }
                }
            }
            item {
                Text("5-day forecast", style = MaterialTheme.typography.titleMedium)
            }
            items(forecast) { day ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(day.dayLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(0.2f))
                        Column(Modifier.weight(0.5f)) {
                            Text(day.condition, style = MaterialTheme.typography.bodyMedium)
                            Text("${day.rainChancePercent}% rain", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "${day.highC}° / ${day.lowC}°",
                            style = MaterialTheme.typography.titleSmall,
                        )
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
