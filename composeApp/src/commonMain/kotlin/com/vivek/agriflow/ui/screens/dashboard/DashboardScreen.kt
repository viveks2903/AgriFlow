package com.vivek.agriflow.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PestControl
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.network.dto.MandiPriceItemResponse
import com.vivek.agriflow.ui.components.AdviceCard
import com.vivek.agriflow.ui.components.ContentWidth
import com.vivek.agriflow.ui.components.EmptyState
import com.vivek.agriflow.ui.components.ErrorState
import com.vivek.agriflow.ui.components.IconBadge
import com.vivek.agriflow.ui.components.LoadingState
import com.vivek.agriflow.ui.components.SectionHeader
import com.vivek.agriflow.ui.components.StatusChip
import com.vivek.agriflow.ui.components.formatRupees
import com.vivek.agriflow.ui.components.formatRupeesCompact
import com.vivek.agriflow.ui.components.oneDecimal
import com.vivek.agriflow.ui.components.weatherIcon
import com.vivek.agriflow.ui.theme.AgriTheme
import kotlinx.datetime.LocalDateTime
import org.koin.compose.viewmodel.koinViewModel

/** Every place the home screen can send the user. AppNavigation maps these to routes. */
enum class DashboardDestination {
    Employees, Attendance, AttendanceSummary,
    FarmPlan, SprayLog, SellOrHold,
    Weather, CropCalendar, DiseaseDetect, DiagnosisHistory,
    Mandi, Expenses, ProfitLoss, Analytics, LoanReport,
    FertilizerCalc, PesticideCalc, SeedSpacing,
    Alarms, CreateAlarm,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigate: (DashboardDestination) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: DashboardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }

    LaunchedEffect(state.loggedOut) {
        if (state.loggedOut) onLoggedOut()
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
            title = { Text("Sign out?") },
            text = { Text("Unsynced changes stay on this device and will sync after you sign in again.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    viewModel.onAction(DashboardAction.Logout)
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } },
        )
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoadingUser && state.user == null -> LoadingState("Loading your farm…")
            state.user == null && state.error != null -> ErrorState(
                message = state.error!!,
                onRetry = { viewModel.onAction(DashboardAction.Refresh) },
            )
            else -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.onAction(DashboardAction.Refresh) },
                modifier = Modifier.fillMaxSize(),
            ) {
                DashboardContent(
                    state = state,
                    onNavigate = onNavigate,
                    onRefresh = { viewModel.onAction(DashboardAction.Refresh) },
                    onLogout = { confirmLogout = true },
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    state: DashboardState,
    onNavigate: (DashboardDestination) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "hero") {
            HeroHeader(state, onNavigate, onRefresh, onLogout)
        }

        item(key = "quick") {
            ContentWidth {
                QuickActions(onNavigate, Modifier.padding(top = 16.dp))
            }
        }

        if (state.noFarmLinked) {
            item(key = "nofarm") {
                ContentWidth {
                    EmptyState(
                        icon = Icons.Default.Agriculture,
                        title = "No farm linked yet",
                        message = "Ask your admin to link a farm to this account to see weather, money and tasks here.",
                    )
                }
            }
        } else {
            item(key = "plan") {
                ContentWidth {
                    PlanCard(state, onNavigate, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }

            state.topAlert?.let { alert ->
                item(key = "alert") {
                    ContentWidth {
                        AlertBanner(
                            title = alert.title,
                            body = alert.description,
                            onClick = { onNavigate(DashboardDestination.Weather) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            item(key = "money") {
                ContentWidth {
                    MoneyCard(state, onNavigate, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }

            item(key = "tasks") {
                ContentWidth {
                    TasksCard(state, onNavigate, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }

            item(key = "market") {
                ContentWidth {
                    MarketCard(state, onNavigate, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
        }

        toolSections.forEach { section ->
            item(key = "section-${section.title}") {
                ContentWidth {
                    Column(Modifier.padding(horizontal = 16.dp).padding(top = 20.dp)) {
                        Text(section.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        ToolGrid(section.tools, onNavigate)
                    }
                }
            }
        }
    }
}

// ───────────────────────────── Hero ─────────────────────────────

@Composable
private fun HeroHeader(
    state: DashboardState,
    onNavigate: (DashboardDestination) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    val colors = AgriTheme.colors
    val onHero = Color.White
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.verticalGradient(listOf(colors.heroStart, colors.heroEnd))),
    ) {
        ContentWidth {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Spa, contentDescription = null, tint = onHero, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AgriFlow", style = MaterialTheme.typography.titleMedium, color = onHero)
                    Spacer(Modifier.weight(1f))
                    if (!state.isOnline) {
                        StatusChip(
                            text = "Offline",
                            icon = Icons.Default.CloudOff,
                            container = Color.White.copy(alpha = 0.18f),
                            content = onHero,
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = onHero)
                    }
                    IconButton(onClick = onLogout, enabled = !state.isLoggingOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = onHero)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    greeting(state.now, state.user?.name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = onHero,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 12.dp),
                )
                state.now?.let {
                    Text(
                        "${weekdayName(it)}, ${it.dayOfMonth} ${monthName(it.monthNumber)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onHero.copy(alpha = 0.8f),
                    )
                }

                if (!state.noFarmLinked) {
                    Spacer(Modifier.height(16.dp))
                    WeatherPanel(state, onClick = { onNavigate(DashboardDestination.Weather) })
                }
            }
        }
    }
}

@Composable
private fun WeatherPanel(state: DashboardState, onClick: () -> Unit) {
    val onHero = Color.White
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        contentColor = onHero,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(end = 12.dp).clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
    ) {
        val weather = state.weather
        when {
            weather == null && state.weatherError -> Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.CloudOff, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text("Weather unavailable. Tap to open forecast.", style = MaterialTheme.typography.bodyMedium)
            }
            weather == null -> Row(
                Modifier.padding(16.dp).heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(color = onHero, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text("Fetching today's weather…", style = MaterialTheme.typography.bodyMedium)
            }
            else -> Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(weatherIcon(weather.description), contentDescription = null, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${weather.temperatureCelsius.toInt()}°C",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        // Backend forecast starts tomorrow, so label it as such.
                        val range = state.forecasts.firstOrNull()?.let {
                            " · Tomorrow ${it.maxTempCelsius.toInt()}°/${it.minTempCelsius.toInt()}°"
                        } ?: ""
                        Text(
                            weather.description.replaceFirstChar { it.uppercase() } + range,
                            style = MaterialTheme.typography.bodyMedium,
                            color = onHero.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MiniStat(Icons.Default.WaterDrop, "${weather.humidity}%", "Humidity")
                    MiniStat(Icons.Default.Air, "${weather.windSpeedKmh.oneDecimal()} km/h", "Wind")
                    MiniStat(Icons.Default.Umbrella, "${weather.rainfallMm.oneDecimal()} mm", "Rain")
                }
                state.sprayWindow?.let { spray ->
                    Spacer(Modifier.height(12.dp))
                    val safe = spray.canSprayNow
                    Surface(
                        color = if (safe) Color(0xFFDDF8DD) else Color(0xFFFFE3E0),
                        contentColor = if (safe) Color(0xFF0F5223) else Color(0xFF8C1D18),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (safe) Icons.Default.CheckCircle else Icons.Default.Block, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    if (safe) "Good time to spray" else "Avoid spraying now",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                val detail = spray.nextSafeWindow?.takeIf { !safe }?.let { "Next window: $it" } ?: spray.reason
                                Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(icon: ImageVector, value: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

// ───────────────────────────── Quick actions ─────────────────────────────

private data class QuickAction(val label: String, val icon: ImageVector, val destination: DashboardDestination)

private val quickActions = listOf(
    QuickAction("Mark attendance", Icons.Default.HowToReg, DashboardDestination.Attendance),
    QuickAction("Add expense", Icons.AutoMirrored.Filled.ReceiptLong, DashboardDestination.Expenses),
    QuickAction("Scan a leaf", Icons.Default.CameraAlt, DashboardDestination.DiseaseDetect),
    QuickAction("Log a spray", Icons.Default.PestControl, DashboardDestination.SprayLog),
    QuickAction("New reminder", Icons.Default.AddAlarm, DashboardDestination.CreateAlarm),
)

@Composable
private fun QuickActions(onNavigate: (DashboardDestination) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        quickActions.forEach { action ->
            Surface(
                onClick = { onNavigate(action.destination) },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(action.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(action.label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

// ───────────────────────────── Cards ─────────────────────────────

@Composable
private fun PlanCard(state: DashboardState, onNavigate: (DashboardDestination) -> Unit, modifier: Modifier = Modifier) {
    val plan = state.plan
    ElevatedCard(
        onClick = { onNavigate(DashboardDestination.FarmPlan) },
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Today's farm plan", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Your reminders checked against weather, heat and spray safety",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
            if (plan == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                plan.advice.take(3).forEach { AdviceCard(it, compact = true) }
                if (plan.advice.size > 3) {
                    Text(
                        "+${plan.advice.size - 3} more",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertBanner(title: String, body: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        color = AgriTheme.colors.warningContainer,
        contentColor = AgriTheme.colors.warning,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun MoneyCard(state: DashboardState, onNavigate: (DashboardDestination) -> Unit, modifier: Modifier = Modifier) {
    val summary = state.monthSummary
    val colors = AgriTheme.colors
    ElevatedCard(
        onClick = { onNavigate(DashboardDestination.ProfitLoss) },
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${state.monthLabel} so far", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Income, costs and profit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
            Spacer(Modifier.height(14.dp))

            if (summary == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                return@Column
            }

            val net = summary.profitLoss
            Text(
                formatRupees(net, showSign = true),
                style = MaterialTheme.typography.headlineMedium,
                color = if (net >= 0) colors.positive else colors.negative,
            )
            Text(
                if (net >= 0) "Net profit this month" else "Net loss this month",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MoneyFigure("Income", summary.totalIncome, colors.positive, colors.positiveContainer, Modifier.weight(1f))
                MoneyFigure("Expenses", summary.totalExpenses, colors.negative, colors.negativeContainer, Modifier.weight(1f))
            }
            if (summary.totalIncome > 0 || summary.totalExpenses > 0) {
                Spacer(Modifier.height(12.dp))
                val ratio = if (summary.totalIncome <= 0) 1f
                else (summary.totalExpenses / summary.totalIncome).toFloat().coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (ratio >= 0.9f) colors.negative else colors.warning,
                    trackColor = colors.positiveContainer,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(4.dp))
                val pct = (ratio * 100).toInt()
                Text(
                    if (summary.totalIncome <= 0) "No income recorded yet this month"
                    else "Costs are $pct% of income",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            summary.expensesByCategory.maxByOrNull { it.value }?.let { (category, amount) ->
                Spacer(Modifier.height(8.dp))
                Text(
                    "Biggest cost: ${prettyEnum(category.name)} (${formatRupeesCompact(amount)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MoneyFigure(label: String, amount: Double, tint: Color, container: Color, modifier: Modifier = Modifier) {
    Surface(color = container, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
            Text(formatRupees(amount), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun TasksCard(state: DashboardState, onNavigate: (DashboardDestination) -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            SectionHeader(
                title = "Upcoming field work",
                actionLabel = "See all",
                onAction = { onNavigate(DashboardDestination.Alarms) },
            )
            if (state.upcomingTasks.isEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(end = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Nothing scheduled. Add reminders for irrigation, sprays and harvest.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onNavigate(DashboardDestination.CreateAlarm) }) { Text("Add") }
                }
            } else {
                state.upcomingTasks.forEach { task ->
                    val now = state.now
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(
                            icon = activityIcon(task.alarm.activity),
                            tint = MaterialTheme.colorScheme.primary,
                            container = MaterialTheme.colorScheme.primaryContainer,
                            size = 40.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(task.alarm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val repeat = task.alarm.recurrenceDays?.let { " · every $it d" } ?: ""
                            Text(
                                prettyEnum(task.alarm.activity.name) + repeat,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (now != null) {
                            val (label, soon) = relativeWhen(now, task.at)
                            StatusChip(
                                text = label,
                                container = if (soon) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                content = if (soon) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketCard(state: DashboardState, onNavigate: (DashboardDestination) -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            SectionHeader(
                title = "Market pulse",
                actionLabel = "All prices",
                onAction = { onNavigate(DashboardDestination.Mandi) },
            )
            state.marketHeadline?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(end = 8.dp, bottom = 6.dp),
                )
            }
            when {
                state.marketMovers.isNotEmpty() -> state.marketMovers.forEach { MarketRow(it) }
                state.marketError -> Text(
                    "Couldn't load mandi prices. Pull down to retry.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                else -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(end = 8.dp, bottom = 8.dp))
            }
        }
    }
}

@Composable
private fun MarketRow(price: MandiPriceItemResponse) {
    val colors = AgriTheme.colors
    val (icon, tint) = when (price.trend) {
        "SPIKE", "UP" -> Icons.AutoMirrored.Filled.TrendingUp to colors.positive
        "DROP", "DOWN" -> Icons.AutoMirrored.Filled.TrendingDown to colors.negative
        else -> Icons.AutoMirrored.Filled.TrendingFlat to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(price.cropLabel, style = MaterialTheme.typography.titleSmall)
            Text(
                price.mandiName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("₹${price.modalPriceRsPerKg.oneDecimal()}/kg", style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = price.trend, tint = tint, modifier = Modifier.size(16.dp))
                price.weeklyChangePercent?.let {
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "${if (it > 0) "+" else ""}${it.oneDecimal()}% wk",
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                    )
                }
            }
        }
    }
}

// ───────────────────────────── Tool grid ─────────────────────────────

private data class Tool(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val destination: DashboardDestination,
    val tone: Tone,
)

private enum class Tone { Primary, Secondary, Tertiary }

private data class ToolSection(val title: String, val tools: List<Tool>)

private val toolSections = listOf(
    ToolSection(
        "Smart advisor",
        listOf(
            Tool("Today's plan", "What to do & why", Icons.Default.AutoAwesome, DashboardDestination.FarmPlan, Tone.Primary),
            Tool("Spray safety", "Re-entry & harvest dates", Icons.Default.HealthAndSafety, DashboardDestination.SprayLog, Tone.Tertiary),
            Tool("Sell or hold", "Best time to sell", Icons.Default.Balance, DashboardDestination.SellOrHold, Tone.Secondary),
        ),
    ),
    ToolSection(
        "Crops & field",
        listOf(
            Tool("Crop calendar", "AI season plan", Icons.Default.CalendarMonth, DashboardDestination.CropCalendar, Tone.Primary),
            Tool("Weather", "7-day forecast", Icons.Default.WbSunny, DashboardDestination.Weather, Tone.Primary),
            Tool("Disease scan", "Photo diagnosis", Icons.Default.Biotech, DashboardDestination.DiseaseDetect, Tone.Primary),
            Tool("Scan history", "Past diagnoses", Icons.Default.History, DashboardDestination.DiagnosisHistory, Tone.Primary),
            Tool("Reminders", "Field work alarms", Icons.Default.Alarm, DashboardDestination.Alarms, Tone.Primary),
        ),
    ),
    ToolSection(
        "Workers",
        listOf(
            Tool("Employees", "Team & wages", Icons.Default.Groups, DashboardDestination.Employees, Tone.Tertiary),
            Tool("Attendance", "Mark today", Icons.Default.HowToReg, DashboardDestination.Attendance, Tone.Tertiary),
            Tool("Monthly summary", "Days & salary", Icons.Default.Summarize, DashboardDestination.AttendanceSummary, Tone.Tertiary),
        ),
    ),
    ToolSection(
        "Money & market",
        listOf(
            Tool("Mandi prices", "Today's rates", Icons.Default.Storefront, DashboardDestination.Mandi, Tone.Secondary),
            Tool("Expenses", "Track costs", Icons.AutoMirrored.Filled.ReceiptLong, DashboardDestination.Expenses, Tone.Secondary),
            Tool("Profit & loss", "Season summary", Icons.Default.AccountBalance, DashboardDestination.ProfitLoss, Tone.Secondary),
            Tool("Analytics", "Trends & breakdown", Icons.Default.Insights, DashboardDestination.Analytics, Tone.Secondary),
            Tool("Loan report", "PDF for the bank", Icons.Default.EventNote, DashboardDestination.LoanReport, Tone.Secondary),
        ),
    ),
    ToolSection(
        "Calculators",
        listOf(
            Tool("Fertilizer", "NPK dosage", Icons.Default.Science, DashboardDestination.FertilizerCalc, Tone.Primary),
            Tool("Pesticide", "Spray mix", Icons.Default.PestControl, DashboardDestination.PesticideCalc, Tone.Primary),
            Tool("Seed spacing", "Plants per acre", Icons.Default.Grass, DashboardDestination.SeedSpacing, Tone.Primary),
        ),
    ),
)

@Composable
private fun ToolGrid(tools: List<Tool>, onNavigate: (DashboardDestination) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // ~150dp per tile: 2 columns on phones, 3 on large phones, up to 6 on desktop.
        val columns = (maxWidth / 150.dp).toInt().coerceIn(2, 6)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tools.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { tool ->
                        ToolTile(tool, onClick = { onNavigate(tool.destination) }, modifier = Modifier.weight(1f))
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ToolTile(tool: Tool, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (tint, container) = when (tool.tone) {
        Tone.Primary -> scheme.primary to scheme.primaryContainer
        Tone.Secondary -> scheme.secondary to scheme.secondaryContainer
        Tone.Tertiary -> scheme.tertiary to scheme.tertiaryContainer
    }
    Card(
        onClick = onClick,
        modifier = modifier.heightIn(min = 112.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLowest),
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.padding(14.dp)) {
            IconBadge(tool.icon, tint = tint, container = container, size = 40.dp)
            Spacer(Modifier.height(10.dp))
            Text(tool.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                tool.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ───────────────────────────── Helpers ─────────────────────────────

private fun greeting(now: LocalDateTime?, name: String?): String {
    val part = when (now?.hour ?: 9) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    val first = name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
    return if (first != null) "$part, $first" else part
}

private fun weekdayName(dt: LocalDateTime): String =
    dt.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }

internal fun prettyEnum(name: String): String =
    name.lowercase().split('_').joinToString(" ").replaceFirstChar { it.uppercase() }

/** "Today 6:30", "Tomorrow 7:00", "In 3 days", "12 Dec". Second value = due within ~24h. */
private fun relativeWhen(now: LocalDateTime, at: LocalDateTime): Pair<String, Boolean> {
    val days = at.date.toEpochDays() - now.date.toEpochDays()
    val time = "${at.hour}:${at.minute.toString().padStart(2, '0')}"
    return when {
        days <= 0 -> "Today $time" to true
        days == 1L -> "Tomorrow $time" to true
        days < 7 -> "In $days days" to false
        else -> "${at.dayOfMonth} ${monthName(at.monthNumber).take(3)}" to false
    }
}

private fun activityIcon(type: ActivityType): ImageVector = when (type) {
    ActivityType.IRRIGATION -> Icons.Default.WaterDrop
    ActivityType.FERTILIZING -> Icons.Default.Science
    ActivityType.PESTICIDE_SPRAY -> Icons.Default.PestControl
    ActivityType.HARVEST -> Icons.Default.Agriculture
    ActivityType.SOWING -> Icons.Default.Grass
    ActivityType.WEEDING -> Icons.Default.Spa
    ActivityType.PRUNING -> Icons.Default.ContentCut
    ActivityType.SOIL_TESTING -> Icons.Default.Biotech
    ActivityType.OTHER -> Icons.Default.EventNote
}
