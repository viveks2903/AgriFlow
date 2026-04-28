package com.vivek.agriflow.ui.screens.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.WeatherData
import com.vivek.agriflow.domain.models.WeatherForecast
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeatherState(
    val current: WeatherData? = null,
    val forecasts: List<WeatherForecast> = emptyList(),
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
                    weatherRepository.getCurrentWeather(farmId)
                        .onSuccess { response ->
                            _state.value = _state.value.copy(
                                current = response.current,
                                forecasts = response.forecasts,
                                isLoading = false,
                            )
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to load weather",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }
}
