package com.vivek.agriflow.ui.screens.advisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.advisor.SprayLogStore
import com.vivek.agriflow.advisor.SprayRecord
import com.vivek.agriflow.advisor.SprayStatus
import com.vivek.agriflow.advisor.statusAt
import com.vivek.agriflow.data.local.generateLocalId
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FarmRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

data class SprayForm(
    val fieldId: String? = null,
    val fieldName: String = "",
    val product: String = "",
    val phiDays: String = "",
    val reiHours: String = "24",
    val hoursAgo: Int = 0,
    val notes: String = "",
) {
    val isValid: Boolean
        get() = fieldName.isNotBlank() && product.isNotBlank() &&
            (phiDays.toIntOrNull() ?: -1) >= 0 && (reiHours.toIntOrNull() ?: -1) >= 0
}

data class SprayLogState(
    val statuses: List<SprayStatus> = emptyList(),
    val fields: List<Field> = emptyList(),
    val form: SprayForm? = null,
)

class SprayLogViewModel(
    private val store: SprayLogStore,
    private val authRepository: AuthRepository,
    private val farmRepository: FarmRepository,
) : ViewModel() {

    private val tz = TimeZone.currentSystemDefault()
    private val _state = MutableStateFlow(SprayLogState())
    val state: StateFlow<SprayLogState> = _state.asStateFlow()

    init {
        viewModelScope.launch { store.records.collect { recompute() } }
        // Re-entry countdowns change with time; refresh once a minute while the screen is open.
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                recompute()
            }
        }
        viewModelScope.launch {
            val farmId = authRepository.getMe().getOrNull()?.farmId ?: return@launch
            launch { farmRepository.observeFields(farmId).collect { f -> _state.update { it.copy(fields = f) } } }
            farmRepository.refreshFields(farmId)
        }
    }

    fun openForm() = _state.update { it.copy(form = SprayForm()) }
    fun closeForm() = _state.update { it.copy(form = null) }
    fun updateForm(transform: (SprayForm) -> SprayForm) = _state.update { s -> s.copy(form = s.form?.let(transform)) }

    fun save() {
        val f = _state.value.form ?: return
        if (!f.isValid) return
        val sprayedAt = Clock.System.now().minus(f.hoursAgo, DateTimeUnit.HOUR).toLocalDateTime(tz)
        store.add(
            SprayRecord(
                id = generateLocalId("spray"),
                fieldId = f.fieldId,
                fieldName = f.fieldName.trim(),
                productName = f.product.trim(),
                sprayedAt = sprayedAt,
                reEntryIntervalHours = f.reiHours.toInt(),
                preHarvestIntervalDays = f.phiDays.toInt(),
                notes = f.notes.trim().ifEmpty { null },
            ),
        )
        closeForm()
    }

    fun delete(id: String) = store.delete(id)

    private fun recompute() {
        val now = Clock.System.now().toLocalDateTime(tz)
        _state.update { s -> s.copy(statuses = store.records.value.map { it.statusAt(now, tz) }) }
    }
}
