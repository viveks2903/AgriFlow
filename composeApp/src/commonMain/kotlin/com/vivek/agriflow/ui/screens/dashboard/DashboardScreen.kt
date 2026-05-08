package com.vivek.agriflow.ui.screens.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardScreen(
    onNavigateToEmployees: () -> Unit = {},
    onNavigateToAttendance: () -> Unit = {},
    onNavigateToAttendanceSummary: () -> Unit = {},
    onNavigateToWeather: () -> Unit = {},
    onNavigateToCropCalendar: () -> Unit = {},
    onNavigateToMandiPrices: () -> Unit = {},
    onNavigateToFertilizerCalc: () -> Unit = {},
    onNavigateToExpenses: () -> Unit = {},
    onNavigateToProfitLoss: () -> Unit = {},
    onNavigateToDisease: () -> Unit = {},
    onNavigateToAlarms: () -> Unit = {},
    viewModel: DashboardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("AgriFlow", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.height(4.dp))
                val greeting = state.user?.name?.let { "Welcome, $it!" } ?: "Welcome back!"
                Text(greeting, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { DashboardCard("Employees", "Manage workers", onNavigateToEmployees) }
            item { DashboardCard("Attendance", "Mark daily", onNavigateToAttendance) }
            item { DashboardCard("Summary", "Monthly report", onNavigateToAttendanceSummary) }
            item { DashboardCard("Weather", "Forecast & alerts", onNavigateToWeather) }
            item { DashboardCard("Crop Calendar", "AI field plan", onNavigateToCropCalendar) }
            item { DashboardCard("Mandi Prices", "Today's market rates", onNavigateToMandiPrices) }
            item { DashboardCard("Fertilizer", "NPK calculator", onNavigateToFertilizerCalc) }
            item { DashboardCard("Expenses", "Track costs", onNavigateToExpenses) }
            item { DashboardCard("Profit/Loss", "Financial summary", onNavigateToProfitLoss) }
            item { DashboardCard("Disease AI", "Scan & diagnose", onNavigateToDisease) }
            item { DashboardCard("Alarms", "Reminders & AI tips", onNavigateToAlarms) }
        }
    }
}

@Composable
private fun DashboardCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1.2f).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}
