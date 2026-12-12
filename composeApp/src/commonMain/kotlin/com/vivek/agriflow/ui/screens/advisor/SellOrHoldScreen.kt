package com.vivek.agriflow.ui.screens.advisor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.agriflow.advisor.HoldAnalysis
import com.vivek.agriflow.advisor.HoldVerdict
import com.vivek.agriflow.ui.components.AgriTopBar
import com.vivek.agriflow.ui.components.ContentWidth
import com.vivek.agriflow.ui.components.ErrorState
import com.vivek.agriflow.ui.components.LoadingState
import com.vivek.agriflow.ui.components.SectionHeader
import com.vivek.agriflow.ui.components.formatRupees
import com.vivek.agriflow.ui.components.oneDecimal
import com.vivek.agriflow.ui.theme.AgriTheme
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellOrHoldScreen(
    onBack: () -> Unit,
    viewModel: SellOrHoldViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { AgriTopBar("Sell or hold?", onBack = onBack, subtitle = "Is waiting worth it after all costs?") }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> LoadingState("Loading mandi prices…")
                state.prices.isEmpty() -> ErrorState(state.error ?: "No mandi prices for your crops yet.", onRetry = viewModel::load)
                else -> ContentWidth(maxWidth = 760.dp) {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SectionHeader("Your crop")
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.prices.forEach { p ->
                                FilterChip(
                                    selected = state.selected == p,
                                    onClick = { viewModel.select(p) },
                                    label = { Text("${p.cropLabel} · ${p.mandiName}") },
                                )
                            }
                        }
                        state.selected?.let { p ->
                            val change = p.weeklyChangePercent
                            Text(
                                "Today ₹${p.modalPriceRsPerKg.oneDecimal()}/kg at ${p.mandiName}" +
                                    (change?.let { " · ${if (it > 0) "+" else ""}${it.oneDecimal()}% this week" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        state.storageNote?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = AgriTheme.colors.warning)
                        }

                        SectionHeader("Your stock & costs")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberField("Quantity (quintal)", state.quantityQuintals, viewModel::setQuantity, Modifier.weight(1f))
                            NumberField("Storage ₹/qtl/month", state.storageRsPerQuintalMonth, viewModel::setStorage, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberField("Weight loss %/month", state.lossPercentPerMonth, viewModel::setLoss, Modifier.weight(1f))
                            NumberField("Interest %/year", state.interestPercentYear, viewModel::setInterest, Modifier.weight(1f))
                        }

                        state.analysis?.let { Result(it) }

                        Row {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
                            Text(
                                "Projection assumes this week's price move slows by half every week. It's a guide, not a guarantee — " +
                                    "compare the break-even price with what you hear at the mandi.",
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

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier,
    )
}

@Composable
private fun Result(a: HoldAnalysis) {
    val c = AgriTheme.colors
    val sell = a.verdict == HoldVerdict.SellNow
    Surface(
        color = if (sell) c.warningContainer else c.positiveContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (sell) Icons.Default.Sell else Icons.Default.Inventory,
                    contentDescription = null,
                    tint = if (sell) c.warning else c.positive,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    when (a.verdict) {
                        HoldVerdict.SellNow -> "Sell now"
                        HoldVerdict.HoldBriefly -> "Hold for ${a.best!!.weeks} week(s)"
                        HoldVerdict.Hold -> "Hold for ~${a.best!!.weeks} weeks"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (sell) c.warning else c.positive,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(a.summary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Text("Selling today: ${formatRupees(a.sellTodayRs)}", style = MaterialTheme.typography.titleSmall)
        }
    }

    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Header("Wait", Modifier.weight(0.8f))
                Header("Expected ₹/kg", Modifier.weight(1.2f))
                Header("Break-even", Modifier.weight(1.2f))
                Header("Gain vs today", Modifier.weight(1.4f))
            }
            HorizontalDivider()
            a.options.forEach { o ->
                val best = o == a.best
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val weight = if (best) FontWeight.Bold else FontWeight.Normal
                    Text("${o.weeks} wk", Modifier.weight(0.8f), fontWeight = weight, style = MaterialTheme.typography.bodyMedium)
                    Text(o.projectedPriceRsPerKg.oneDecimal(), Modifier.weight(1.2f), fontWeight = weight, style = MaterialTheme.typography.bodyMedium)
                    Text(o.breakEvenPriceRsPerKg.oneDecimal(), Modifier.weight(1.2f), fontWeight = weight, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        formatRupees(o.gainVsTodayRs, showSign = true),
                        Modifier.weight(1.4f),
                        fontWeight = weight,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (o.gainVsTodayRs >= 0) c.positive else c.negative,
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(text: String, modifier: Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
