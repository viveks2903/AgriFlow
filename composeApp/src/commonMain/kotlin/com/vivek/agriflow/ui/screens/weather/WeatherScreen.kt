package com.vivek.agriflow.ui.screens.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.agriflow.domain.models.WeatherForecast
import com.vivek.agriflow.ui.components.AgriTopBar
import com.vivek.agriflow.ui.components.ContentWidth
import com.vivek.agriflow.ui.components.ErrorState
import com.vivek.agriflow.ui.components.LoadingState
import com.vivek.agriflow.ui.components.SectionHeader
import com.vivek.agriflow.ui.components.StatusChip
import com.vivek.agriflow.ui.components.oneDecimal
import com.vivek.agriflow.ui.components.weatherIcon
import com.vivek.agriflow.ui.theme.AgriTheme
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    onBack: () -> Unit,
    viewModel: WeatherViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AgriTopBar(title = "Weather", subtitle = "Forecast, alerts & spray window", onBack = onBack) {
                IconButton(onClick = { viewModel.loadWeather() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val current = state.current
            when {
                state.isLoading && current == null -> LoadingState("Fetching the forecast…")
                current == null -> ErrorState(
                    message = state.error ?: "Weather data is not available right now.",
                    onRetry = { viewModel.loadWeather() },
                )
                else -> PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = { viewModel.loadWeather() },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    ContentWidth(maxWidth = 760.dp) {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item(key = "now") { CurrentCard(state) }

                            state.sprayWindow?.let { spray ->
                                item(key = "spray") {
                                    val colors = AgriTheme.colors
                                    val safe = spray.canSprayNow
                                    Surface(
                                        color = if (safe) colors.positiveContainer else colors.negativeContainer,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                if (safe) Icons.Default.CheckCircle else Icons.Default.Block,
                                                contentDescription = null,
                                                tint = if (safe) colors.positive else colors.negative,
                                                modifier = Modifier.size(28.dp),
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    if (safe) "Safe to spray pesticide" else "Do not spray now",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (safe) colors.positive else colors.negative,
                                                )
                                                Text(spray.reason, style = MaterialTheme.typography.bodyMedium)
                                                spray.nextSafeWindow?.let {
                                                    Text(
                                                        "Next safe window: $it",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.alerts.isNotEmpty()) {
                                item(key = "alerts-h") { SectionHeader("Alerts") }
                                items(state.alerts, key = { "alert-${it.title}-${it.type}" }) { alert ->
                                    val (tint, container) = when (alert.severity.uppercase()) {
                                        "CRITICAL", "HIGH" -> AgriTheme.colors.negative to AgriTheme.colors.negativeContainer
                                        "MEDIUM" -> AgriTheme.colors.warning to AgriTheme.colors.warningContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                    Surface(color = container, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                                        Row(Modifier.padding(14.dp)) {
                                            Icon(Icons.Default.Warning, contentDescription = null, tint = tint)
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(alert.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                    StatusChip(alert.severity.lowercase().replaceFirstChar { it.uppercase() }, container = tint.copy(alpha = 0.15f), content = tint)
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                Text(alert.description, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.forecasts.isNotEmpty()) {
                                item(key = "fc-h") { SectionHeader("${state.forecasts.size}-day forecast") }
                                item(key = "fc") { ForecastCard(state.forecasts) }
                            }

                            if (state.history.isNotEmpty()) {
                                item(key = "hist-h") { SectionHeader("Last ${state.history.size} days") }
                                item(key = "hist") {
                                    val rainTotal = state.history.sumOf { it.rainfallMm ?: 0.0 }
                                    val rainyDays = state.history.count { (it.rainfallMm ?: 0.0) > 1.0 }
                                    val maxes = state.history.mapNotNull { it.maxTemp }
                                    OutlinedCard(Modifier.fillMaxWidth()) {
                                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceAround) {
                                            HistoryStat("Total rain", "${rainTotal.oneDecimal()} mm")
                                            HistoryStat("Rainy days", "$rainyDays")
                                            if (maxes.isNotEmpty()) HistoryStat("Hottest", "${maxes.max().toInt()}°C")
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
private fun CurrentCard(state: WeatherState) {
    val current = state.current ?: return
    val colors = AgriTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = Color.White),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)))
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Right now", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                    Text("${current.temperatureCelsius.toInt()}°C", style = MaterialTheme.typography.displayMedium)
                    Text(
                        current.description.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
                Icon(weatherIcon(current.description), contentDescription = null, modifier = Modifier.size(72.dp))
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                NowStat(Icons.Default.WaterDrop, "Humidity", "${current.humidity}%")
                NowStat(Icons.Default.Air, "Wind", "${current.windSpeedKmh.oneDecimal()} km/h")
                NowStat(Icons.Default.WbSunny, "UV", "${current.uvIndex}")
                NowStat(Icons.Default.Umbrella, "Rain", "${current.rainfallMm.oneDecimal()} mm")
            }
        }
    }
}

@Composable
private fun NowStat(icon: ImageVector, label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White.copy(alpha = 0.85f))
        Text(value, style = MaterialTheme.typography.titleSmall)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
    }
}

/** One row per day with a temperature range bar scaled across the whole week. */
@Composable
private fun ForecastCard(days: List<WeatherForecast>) {
    val weekMin = days.minOf { it.minTempCelsius }
    val weekMax = days.maxOf { it.maxTempCelsius }
    val span = (weekMax - weekMin).takeIf { it > 0 } ?: 1.0
    val today = kotlinx.datetime.Clock.System.now()
        .toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 4.dp)) {
            days.forEachIndexed { index, day ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(64.dp)) {
                        Text(
                            when (day.date.toEpochDays() - today.toEpochDays()) {
                                0L -> "Today"
                                1L -> "Tmrw"
                                else -> day.date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                            },
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text("${day.date.dayOfMonth}/${day.date.monthNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(weatherIcon(day.description), contentDescription = day.description, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(day.description.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (day.rainfallMm > 0) {
                            Text("${day.rainfallMm.oneDecimal()} mm rain", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text("${day.minTempCelsius.toInt()}°", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    // Temperature range bar
                    Box(Modifier.width(64.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        val start = ((day.minTempCelsius - weekMin) / span).toFloat()
                        val end = ((day.maxTempCelsius - weekMin) / span).toFloat()
                        Row(Modifier.fillMaxSize()) {
                            if (start > 0f) Spacer(Modifier.weight(start))
                            Box(
                                Modifier.weight((end - start).coerceAtLeast(0.05f)).fillMaxHeight().clip(RoundedCornerShape(3.dp))
                                    .background(Brush.horizontalGradient(listOf(AgriTheme.colors.warning.copy(alpha = 0.6f), AgriTheme.colors.negative))),
                            )
                            if (end < 1f) Spacer(Modifier.weight(1f - end))
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("${day.maxTempCelsius.toInt()}°", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun HistoryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
