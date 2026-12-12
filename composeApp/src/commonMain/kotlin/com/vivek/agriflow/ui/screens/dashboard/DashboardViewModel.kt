package com.vivek.agriflow.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.advisor.FarmPlan
import com.vivek.agriflow.advisor.FarmPlanner
import com.vivek.agriflow.advisor.ScheduledTask
import com.vivek.agriflow.advisor.SprayLogStore
import com.vivek.agriflow.advisor.upcomingTasks
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.domain.models.User
import com.vivek.agriflow.domain.models.WeatherData
import com.vivek.agriflow.domain.models.WeatherForecast
import com.vivek.agriflow.network.NetworkMonitor
import com.vivek.agriflow.network.dto.FinanceSummaryResponse
import com.vivek.agriflow.network.dto.MandiPriceItemResponse
import com.vivek.agriflow.network.dto.PesticideSprayWindow
import com.vivek.agriflow.network.dto.WeatherAlertItem
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FinanceRepository
import com.vivek.agriflow.repository.MandiRepository
import com.vivek.agriflow.repository.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs

data class DashboardState(
    val user: User? = null,
    val now: LocalDateTime? = null,
    val isOnline: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingUser: Boolean = true,
    val error: String? = null,
    val noFarmLinked: Boolean = false,
    // Weather
    val weather: WeatherData? = null,
    val forecasts: List<WeatherForecast> = emptyList(),
    val sprayWindow: PesticideSprayWindow? = null,
    val topAlert: WeatherAlertItem? = null,
    val weatherError: Boolean = false,
    // Money (current calendar month)
    val monthLabel: String = "",
    val monthSummary: FinanceSummaryResponse? = null,
    // Reminders
    val upcomingTasks: List<ScheduledTask> = emptyList(),
    // Market
    val marketHeadline: String? = null,
    val marketMovers: List<MandiPriceItemResponse> = emptyList(),
    val marketError: Boolean = false,
    // Today's Farm Plan (cross-module advice)
    val plan: FarmPlan? = null,
    val isLoggingOut: Boolean = false,
    val loggedOut: Boolean = false,
)

sealed interface DashboardAction {
    data object Refresh : DashboardAction
    data object Logout : DashboardAction
}

class DashboardViewModel(
    private val authRepository: AuthRepository,
    private val weatherRepository: WeatherRepository,
    private val financeRepository: FinanceRepository,
    private val alarmRepository: AlarmRepository,
    private val mandiRepository: MandiRepository,
    private val networkMonitor: NetworkMonitor,
    private val sprayLogStore: SprayLogStore,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private var observeJobs: List<Job> = emptyList()
    private val timeZone = TimeZone.currentSystemDefault()
    private var allAlarms: List<FieldAlarm> = emptyList()
    private var mandiPrices: List<MandiPriceItemResponse> = emptyList()

    init {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online -> _state.update { it.copy(isOnline = online) } }
        }
        viewModelScope.launch {
            sprayLogStore.records.collect { rebuildPlan() }
        }
        bootstrap()
    }

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.Refresh -> {
                val farmId = _state.value.user?.farmId
                if (farmId == null) bootstrap() else refresh(farmId)
            }
            DashboardAction.Logout -> logout()
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val now = Clock.System.now().toLocalDateTime(timeZone)
            _state.update {
                it.copy(isLoadingUser = true, error = null, now = now, monthLabel = monthName(now.monthNumber))
            }
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId
                    _state.update {
                        it.copy(user = user, isLoadingUser = false, noFarmLinked = farmId.isNullOrBlank())
                    }
                    if (!farmId.isNullOrBlank()) {
                        observeLocal(farmId)
                        refresh(farmId)
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(isLoadingUser = false, error = e.message ?: "Couldn't load your profile") }
                }
        }
    }

    /** Local-first data (finance + alarms) streams straight from the SQLDelight cache. */
    private fun observeLocal(farmId: String) {
        observeJobs.forEach { it.cancel() }
        val month = currentMonthKey()
        observeJobs = listOf(
            viewModelScope.launch {
                financeRepository.observeSummary(farmId, month).collect { summary ->
                    _state.update { it.copy(monthSummary = summary) }
                }
            },
            viewModelScope.launch {
                alarmRepository.observeAlarms(farmId).collect { alarms ->
                    allAlarms = alarms
                    _state.update {
                        it.copy(upcomingTasks = upcomingTasks(alarms, Clock.System.now(), timeZone).take(3))
                    }
                    rebuildPlan()
                }
            },
        )
    }

    private fun refresh(farmId: String) {
        viewModelScope.launch {
            _state.update {
                it.copy(isRefreshing = true, now = Clock.System.now().toLocalDateTime(timeZone))
            }
            val month = currentMonthKey()
            coroutineScope {
                val weather = async { weatherRepository.getCurrentWeather(farmId) }
                val alerts = async { weatherRepository.getAlerts(farmId) }
                val mandi = async { mandiRepository.getPrices(farmId) }
                // Cache refreshes: results flow back through observeLocal().
                val expenses = async { financeRepository.refreshExpenses(farmId, month) }
                val income = async { financeRepository.refreshIncome(farmId, month) }
                val alarms = async { alarmRepository.refreshAlarms(farmId) }

                weather.await()
                    .onSuccess { response ->
                        _state.update {
                            it.copy(weather = response.current, forecasts = response.forecasts, weatherError = false)
                        }
                    }
                    .onFailure { _state.update { it.copy(weatherError = it.weather == null) } }

                alerts.await().onSuccess { response ->
                    val top = response.alerts.minByOrNull { severityRank(it.severity) }
                    _state.update { it.copy(sprayWindow = response.pesticideSprayWindow, topAlert = top) }
                }

                mandi.await()
                    .onSuccess { response ->
                        mandiPrices = response.prices
                        val movers = response.prices
                            .sortedByDescending { abs(it.weeklyChangePercent ?: 0.0) }
                            .take(3)
                        _state.update {
                            it.copy(marketMovers = movers, marketHeadline = response.headlineAlert, marketError = false)
                        }
                    }
                    .onFailure { _state.update { it.copy(marketError = it.marketMovers.isEmpty()) } }

                expenses.await(); income.await(); alarms.await()
            }
            _state.update { it.copy(isRefreshing = false) }
            rebuildPlan()
        }
    }

    private fun rebuildPlan() {
        val s = _state.value
        if (s.user?.farmId == null) return
        val nowInstant = Clock.System.now()
        val plan = FarmPlanner.build(
            now = nowInstant.toLocalDateTime(timeZone),
            tz = timeZone,
            current = s.weather,
            forecasts = s.forecasts,
            tasks = upcomingTasks(allAlarms, nowInstant, timeZone),
            sprays = sprayLogStore.records.value,
            // Mandi prices are already filtered to the crops this farm grows.
            crops = mandiPrices.map { it.cropType }.toSet(),
            canSprayNow = s.sprayWindow?.canSprayNow,
            sprayReason = s.sprayWindow?.reason,
        )
        _state.update { it.copy(plan = plan) }
    }

    private fun logout() {
        viewModelScope.launch {
            _state.update { it.copy(isLoggingOut = true) }
            // Local session is cleared even if the network call fails.
            authRepository.logout()
            _state.update { it.copy(isLoggingOut = false, loggedOut = true) }
        }
    }

    private fun currentMonthKey(): String {
        val today = Clock.System.now().toLocalDateTime(timeZone).date
        return "${today.year}-${today.monthNumber.toString().padStart(2, '0')}"
    }

    private fun severityRank(severity: String): Int = when (severity.uppercase()) {
        "CRITICAL" -> 0
        "HIGH" -> 1
        "MEDIUM" -> 2
        else -> 3
    }
}

internal fun monthName(month: Int): String = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)[month - 1]
