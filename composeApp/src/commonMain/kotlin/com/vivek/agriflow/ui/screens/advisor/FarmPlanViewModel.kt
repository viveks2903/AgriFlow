package com.vivek.agriflow.ui.screens.advisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.advisor.FarmPlan
import com.vivek.agriflow.advisor.FarmPlanner
import com.vivek.agriflow.advisor.SprayLogStore
import com.vivek.agriflow.advisor.upcomingTasks
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.domain.models.WeatherData
import com.vivek.agriflow.domain.models.WeatherForecast
import com.vivek.agriflow.network.dto.PesticideSprayWindow
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class FarmPlanState(
    val plan: FarmPlan? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val weatherMissing: Boolean = false,
)

class FarmPlanViewModel(
    private val authRepository: AuthRepository,
    private val weatherRepository: WeatherRepository,
    private val alarmRepository: AlarmRepository,
    private val mandiRepository: MandiRepository,
    private val sprayLogStore: SprayLogStore,
) : ViewModel() {

    private val _state = MutableStateFlow(FarmPlanState())
    val state: StateFlow<FarmPlanState> = _state.asStateFlow()

    private val tz = TimeZone.currentSystemDefault()
    private var current: WeatherData? = null
    private var forecasts: List<WeatherForecast> = emptyList()
    private var sprayWindow: PesticideSprayWindow? = null
    private var crops: Set<CropType> = emptySet()
    private var alarms: List<FieldAlarm> = emptyList()
    private var alarmJob: Job? = null

    init {
        viewModelScope.launch { sprayLogStore.records.collect { rebuild() } }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val farmId = authRepository.getMe().getOrNull()?.farmId
            if (farmId.isNullOrBlank()) {
                _state.update { it.copy(isLoading = false, error = "No farm is linked to this account") }
                return@launch
            }
            if (alarmJob == null) {
                alarmJob = viewModelScope.launch {
                    alarmRepository.observeAlarms(farmId).collect { alarms = it; rebuild() }
                }
            }
            coroutineScope {
                val weather = async { weatherRepository.getCurrentWeather(farmId) }
                val alerts = async { weatherRepository.getAlerts(farmId) }
                val mandi = async { mandiRepository.getPrices(farmId) }
                val refreshAlarms = async { alarmRepository.refreshAlarms(farmId) }
                weather.await().onSuccess { current = it.current; forecasts = it.forecasts }
                alerts.await().onSuccess { sprayWindow = it.pesticideSprayWindow }
                mandi.await().onSuccess { r -> crops = r.prices.map { it.cropType }.toSet() }
                refreshAlarms.await()
            }
            _state.update { it.copy(isLoading = false, weatherMissing = current == null) }
            rebuild()
        }
    }

    private fun rebuild() {
        val now = Clock.System.now()
        val plan = FarmPlanner.build(
            now = now.toLocalDateTime(tz),
            tz = tz,
            current = current,
            forecasts = forecasts,
            tasks = upcomingTasks(alarms, now, tz),
            sprays = sprayLogStore.records.value,
            crops = crops,
            canSprayNow = sprayWindow?.canSprayNow,
            sprayReason = sprayWindow?.reason,
        )
        _state.update { it.copy(plan = plan) }
    }
}
