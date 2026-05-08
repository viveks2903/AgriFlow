package com.vivek.agriflow.ui.screens.mandi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.network.dto.MandiPriceItemResponse
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MandiPricesScreen(
    onBack: () -> Unit,
    viewModel: MandiPricesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val data = state.data

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mandi Prices") },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.loadPrices() }) {
                        Text("Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading && data == null -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.error != null && data == null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadPrices() }) { Text("Retry") }
                    }
                }
                data != null -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state.isLoading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        if (state.error != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    state.error!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.loadPrices() }) {
                                    Text("Retry")
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text("Nearby Market Snapshot", style = MaterialTheme.typography.titleMedium)
                                        Text(data.locationLabel, style = MaterialTheme.typography.bodyLarge)
                                        Text("Price date: ${data.priceDate}", style = MaterialTheme.typography.bodySmall)
                                        Text(data.sourceLabel, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            data.headlineAlert?.let { alert ->
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text("Today's Signal", style = MaterialTheme.typography.titleSmall)
                                            Text(alert, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }

                            if (data.prices.isEmpty()) {
                                item {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text("No mandi prices available for this farm yet.")
                                        OutlinedButton(onClick = { viewModel.loadPrices() }) {
                                            Text("Refresh")
                                        }
                                    }
                                }
                            } else {
                                items(data.prices, key = { "${it.cropType}-${it.mandiName}-${it.priceDate}" }) { price ->
                                    MandiPriceCard(price = price)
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
private fun MandiPriceCard(price: MandiPriceItemResponse) {
    val trendColor = trendColor(price.trend)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(price.cropLabel, style = MaterialTheme.typography.titleMedium)
                    Text(price.mandiName, style = MaterialTheme.typography.bodyMedium)
                    Text("${price.district}, ${price.state}", style = MaterialTheme.typography.bodySmall)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${formatPrice(price.modalPriceRsPerKg)}/kg",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(price.priceDate, style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Range: ${formatPrice(price.minPriceRsPerKg)} - ${formatPrice(price.maxPriceRsPerKg)}/kg",
                    style = MaterialTheme.typography.bodySmall,
                )
                price.weeklyChangePercent?.let { delta ->
                    Text(
                        weeklyChangeLabel(delta),
                        style = MaterialTheme.typography.labelMedium,
                        color = trendColor,
                    )
                }
            }

            price.arrivalTonnes?.let { arrival ->
                Text("Arrival: ${formatArrival(arrival)} tonnes", style = MaterialTheme.typography.bodySmall)
            }

            Text(
                price.recommendedAction ?: "Track nearby mandis before selling.",
                style = MaterialTheme.typography.bodyMedium,
                color = trendColor,
            )

            price.alertMessage?.let { alert ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Text(
                        alert,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun trendColor(trend: String): Color =
    when (trend) {
        "SPIKE", "UP" -> Color(0xFF2E7D32)
        "DROP", "DOWN" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

private fun weeklyChangeLabel(value: Double): String {
    val rounded = ((abs(value) * 10).roundToInt()) / 10.0
    val prefix = if (value > 0) "+" else ""
    return "$prefix$rounded% vs last week"
}

private fun formatPrice(value: Double): String {
    val rounded = ((value * 10).roundToInt()) / 10.0
    return "Rs $rounded"
}

private fun formatArrival(value: Double): String {
    val rounded = ((value * 10).roundToInt()) / 10.0
    return rounded.toString()
}
