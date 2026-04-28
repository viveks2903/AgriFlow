package com.vivek.agriflow.ui.screens.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.WeatherData
import com.vivek.agriflow.domain.models.WeatherForecast
import com.vivek.agriflow.network.dto.PesticideSprayWindow
import com.vivek.agriflow.network.dto.WeatherAlertItem
import com.vivek.agriflow.network.dto.WeatherHistoryItem
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeatherState(
    val current: WeatherData? = null,
    val forecasts: List<WeatherForecast> = emptyList(),
    val alerts: List<WeatherAlertItem> = emptyList(),
    val sprayWindow: PesticideSprayWindow? = null,
    val history: List<WeatherHistoryItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

class WeatherViewModel(
    private val weatherRepository: WeatherRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WeatherState())
    val state: StateFlow<WeatherState> = _state.asStateFlow()

    init {
        loadWeather()
    }

    fun loadWeather() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess

                    // Load weather, alerts, and history in parallel
                    val weatherResult = weatherRepository.getCurrentWeather(farmId)
                    val alertsResult = weatherRepository.getAlerts(farmId)
                    val historyResult = weatherRepository.getWeatherHistory(farmId)

                    weatherResult.onSuccess { response ->
                        _state.value = _state.value.copy(
                            current = response.current,
                            forecasts = response.forecasts,
                        )
                    }

                    alertsResult.onSuccess { response ->
                        _state.value = _state.value.copy(
                            alerts = response.alerts,
                            sprayWindow = response.pesticideSprayWindow,
                        )
                    }

                    historyResult.onSuccess { response ->
                        _state.value = _state.value.copy(history = response.history)
                    }

                    val anyFailed = weatherResult.isFailure && alertsResult.isFailure
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = if (anyFailed) "Failed to load weather data" else null,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }
}
