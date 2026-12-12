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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.agriflow.advisor.HeatAdvice
import com.vivek.agriflow.advisor.HeatRisk
import com.vivek.agriflow.ui.components.AdviceCard
import com.vivek.agriflow.ui.components.AgriTopBar
import com.vivek.agriflow.ui.components.ContentWidth
import com.vivek.agriflow.ui.components.ErrorState
import com.vivek.agriflow.ui.components.IconBadge
import com.vivek.agriflow.ui.components.LoadingState
import com.vivek.agriflow.ui.components.SectionHeader
import com.vivek.agriflow.ui.components.oneDecimal
import com.vivek.agriflow.ui.theme.AgriTheme
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmPlanScreen(
    onBack: () -> Unit,
    onOpenSprayLog: () -> Unit,
    viewModel: FarmPlanViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AgriTopBar("Today's farm plan", onBack = onBack, subtitle = "Decisions from weather, reminders & spray log") {
                IconButton(onClick = viewModel::load) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val plan = state.plan
            when {
                plan == null && state.isLoading -> LoadingState("Checking weather, tasks and spray log…")
                plan == null && state.error != null -> ErrorState(state.error!!, onRetry = viewModel::load)
                plan != null -> PullToRefreshBox(state.isLoading, onRefresh = viewModel::load, modifier = Modifier.fillMaxSize()) {
                    ContentWidth(maxWidth = 760.dp) {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (state.weatherMissing) {
                                item {
                                    Text(
                                        "Weather couldn't be loaded, so weather-based checks are skipped. Pull to retry.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AgriTheme.colors.warning,
                                    )
                                }
                            }
                            item { SectionHeader("What to do") }
                            items(plan.advice) { AdviceCard(it) }

                            if (plan.heatToday != null || plan.heatWeek.isNotEmpty()) {
                                item { SectionHeader("Worker heat safety", Modifier.padding(top = 8.dp)) }
                                item {
                                    Row(
                                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        plan.heatToday?.let { HeatDayCard("Now", it) }
                                        plan.heatWeek.forEach { h ->
                                            HeatDayCard("${h.date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${h.date.dayOfMonth}", h)
                                        }
                                    }
                                }
                            }

                            item { SectionHeader("Spray safety", Modifier.padding(top = 8.dp)) }
                            item {
                                val restricted = plan.sprayStatuses.count { it.fieldRestricted }
                                val blocked = plan.sprayStatuses.count { it.harvestBlocked }
                                OutlinedCard(onClick = onOpenSprayLog, modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconBadge(
                                            Icons.Default.HealthAndSafety,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            container = MaterialTheme.colorScheme.tertiaryContainer,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                when {
                                                    plan.sprayStatuses.isEmpty() -> "No sprays logged yet"
                                                    restricted + blocked == 0 -> "All sprayed fields are clear"
                                                    else -> "$restricted field(s) closed to workers · $blocked not yet safe to harvest"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(
                                                "Log each spray to get re-entry times and the earliest safe harvest date.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                    }
                                }
                            }

                            item {
                                Row(Modifier.padding(top = 12.dp)) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text(
                                        "Advice uses transparent rules of thumb on the forecast. Always follow the product label and your local agriculture officer.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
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
private fun HeatDayCard(label: String, h: HeatAdvice) {
    val c = AgriTheme.colors
    val (accent, container) = when (h.risk) {
        HeatRisk.Normal -> c.positive to c.positiveContainer
        HeatRisk.Caution -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.surfaceContainerHigh
        HeatRisk.ExtremeCaution -> c.warning to c.warningContainer
        HeatRisk.Danger, HeatRisk.ExtremeDanger -> c.negative to c.negativeContainer
    }
    Surface(color = container, shape = MaterialTheme.shapes.medium, modifier = Modifier.widthIn(min = 132.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("Feels ${h.heatIndexC.oneDecimal()}°C", style = MaterialTheme.typography.titleSmall, color = accent)
            Text(h.risk.label, style = MaterialTheme.typography.labelSmall, color = accent)
            h.workWindows.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            h.breakEveryMinutes?.let { Text("Break every $it min", style = MaterialTheme.typography.labelSmall) }
        }
    }
}
