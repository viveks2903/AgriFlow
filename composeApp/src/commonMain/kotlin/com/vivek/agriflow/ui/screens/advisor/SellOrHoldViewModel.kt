package com.vivek.agriflow.ui.screens.advisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.advisor.CropStorage
import com.vivek.agriflow.advisor.HoldAnalysis
import com.vivek.agriflow.advisor.HoldInputs
import com.vivek.agriflow.advisor.SellOrHoldAdvisor
import com.vivek.agriflow.network.dto.MandiPriceItemResponse
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.MandiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SellOrHoldState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val prices: List<MandiPriceItemResponse> = emptyList(),
    val selected: MandiPriceItemResponse? = null,
    val quantityQuintals: String = "20",
    val storageRsPerQuintalMonth: String = "25",
    val lossPercentPerMonth: String = "1",
    val interestPercentYear: String = "9",
    val analysis: HoldAnalysis? = null,
    val storageNote: String? = null,
    val maxWeeks: Int = 8,
)

class SellOrHoldViewModel(
    private val authRepository: AuthRepository,
    private val mandiRepository: MandiRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SellOrHoldState())
    val state: StateFlow<SellOrHoldState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val farmId = authRepository.getMe().getOrNull()?.farmId
            if (farmId.isNullOrBlank()) {
                _state.update { it.copy(isLoading = false, error = "No farm is linked to this account") }
                return@launch
            }
            mandiRepository.getPrices(farmId)
                .onSuccess { r ->
                    _state.update { it.copy(isLoading = false, prices = r.prices) }
                    (_state.value.selected ?: r.prices.firstOrNull())?.let(::select)
                }
                .onFailure { e -> _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load mandi prices") } }
        }
    }

    /** Picking a crop also applies its realistic storage life and loss rate (e.g. tomato ≈ 1 week). */
    fun select(price: MandiPriceItemResponse) {
        val profile = CropStorage.profileFor(price.cropType)
        _state.update {
            it.copy(
                selected = price,
                lossPercentPerMonth = profile.lossPercentPerMonth.toString().removeSuffix(".0"),
                maxWeeks = profile.maxWeeks,
                storageNote = profile.note,
            )
        }
        recompute()
    }
    fun setQuantity(v: String) { _state.update { it.copy(quantityQuintals = v.decimal()) }; recompute() }
    fun setStorage(v: String) { _state.update { it.copy(storageRsPerQuintalMonth = v.decimal()) }; recompute() }
    fun setLoss(v: String) { _state.update { it.copy(lossPercentPerMonth = v.decimal()) }; recompute() }
    fun setInterest(v: String) { _state.update { it.copy(interestPercentYear = v.decimal()) }; recompute() }

    private fun recompute() {
        val s = _state.value
        val price = s.selected
        val qty = s.quantityQuintals.toDoubleOrNull()
        val analysis = if (price == null || qty == null || qty <= 0) null else SellOrHoldAdvisor.analyse(
            HoldInputs(
                quantityKg = qty * 100,
                priceTodayRsPerKg = price.modalPriceRsPerKg,
                weeklyChangePercent = price.weeklyChangePercent ?: 0.0,
                storageRsPerQuintalPerMonth = s.storageRsPerQuintalMonth.toDoubleOrNull() ?: 0.0,
                weightLossPercentPerMonth = s.lossPercentPerMonth.toDoubleOrNull() ?: 0.0,
                interestPercentPerYear = s.interestPercentYear.toDoubleOrNull() ?: 0.0,
                maxWeeks = s.maxWeeks,
            ),
        )
        _state.update { it.copy(analysis = analysis) }
    }

    private fun String.decimal(): String {
        val cleaned = filter { it.isDigit() || it == '.' }
        val firstDot = cleaned.indexOf('.')
        return (if (firstDot < 0) cleaned else cleaned.substring(0, firstDot + 1) + cleaned.substring(firstDot + 1).replace(".", "")).take(8)
    }
}
