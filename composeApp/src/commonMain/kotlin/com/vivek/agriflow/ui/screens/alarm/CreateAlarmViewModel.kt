package com.vivek.agriflow.ui.screens.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FarmRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class CreateAlarmState(
    val title: String = "",
    val activityType: ActivityType = ActivityType.IRRIGATION,
    val fields: List<Field> = emptyList(),
    val selectedFieldId: String? = null,
    val recurrenceDays: String = "",
    val notes: String = "",
    val farmId: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

sealed interface CreateAlarmAction {
    data class UpdateTitle(val title: String) : CreateAlarmAction
    data class UpdateActivityType(val type: ActivityType) : CreateAlarmAction
    data class UpdateFieldId(val fieldId: String) : CreateAlarmAction
    data class UpdateRecurrence(val days: String) : CreateAlarmAction
    data class UpdateNotes(val notes: String) : CreateAlarmAction
    data object Save : CreateAlarmAction
    data object ClearError : CreateAlarmAction
}

class CreateAlarmViewModel(
    private val alarmRepository: AlarmRepository,
    private val farmRepository: FarmRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CreateAlarmState())
    val state: StateFlow<CreateAlarmState> = _state.asStateFlow()

    init {
        loadFields()
    }

    fun onAction(action: CreateAlarmAction) {
        when (action) {
            is CreateAlarmAction.UpdateTitle -> _state.value = _state.value.copy(title = action.title)
            is CreateAlarmAction.UpdateActivityType -> _state.value = _state.value.copy(activityType = action.type)
            is CreateAlarmAction.UpdateFieldId -> _state.value = _state.value.copy(selectedFieldId = action.fieldId)
            is CreateAlarmAction.UpdateRecurrence -> _state.value = _state.value.copy(recurrenceDays = action.days)
            is CreateAlarmAction.UpdateNotes -> _state.value = _state.value.copy(notes = action.notes)
            CreateAlarmAction.Save -> save()
            CreateAlarmAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun loadFields() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    _state.value = _state.value.copy(farmId = farmId)
                    farmRepository.getFields(farmId)
                        .onSuccess { fields ->
                            _state.value = _state.value.copy(
                                fields = fields,
                                selectedFieldId = fields.firstOrNull()?.id,
                                isLoading = false,
                            )
                        }
                        .onFailure {
                            _state.value = _state.value.copy(isLoading = false, error = it.message)
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }

    private fun save() {
        val s = _state.value
        if (s.title.isBlank()) {
            _state.value = s.copy(error = "Enter a title")
            return
        }
        val farmId = s.farmId ?: return
        val fieldId = s.selectedFieldId ?: run {
            _state.value = s.copy(error = "Select a field")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null)
            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val alarm = FieldAlarm(
                id = "",
                farmId = farmId,
                fieldId = fieldId,
                title = s.title,
                activity = s.activityType,
                scheduledAt = now,
                recurrenceDays = s.recurrenceDays.toIntOrNull(),
                notes = s.notes.ifBlank { null },
            )
            alarmRepository.createAlarm(alarm)
                .onSuccess {
                    _state.value = _state.value.copy(isSaving = false, saved = true)
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        error = it.message ?: "Failed to save alarm",
                    )
                }
        }
    }
}
