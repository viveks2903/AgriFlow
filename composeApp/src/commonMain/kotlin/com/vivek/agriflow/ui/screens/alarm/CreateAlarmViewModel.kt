package com.vivek.agriflow.ui.screens.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FarmRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours

data class CreateAlarmState(
    val title: String = "",
    val activityType: ActivityType = ActivityType.IRRIGATION,
    val fields: List<Field> = emptyList(),
    val selectedFieldId: String? = null,
    val scheduledDate: String = defaultScheduledDate(),
    val scheduledTime: String = defaultScheduledTime(),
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
    data class UpdateScheduledDate(val date: String) : CreateAlarmAction
    data class UpdateScheduledTime(val time: String) : CreateAlarmAction
    data class UpdateRecurrence(val days: String) : CreateAlarmAction
    data class UpdateNotes(val notes: String) : CreateAlarmAction
    data object LoadFields : CreateAlarmAction
    data object Save : CreateAlarmAction
    data object ClearError : CreateAlarmAction
}

class CreateAlarmViewModel(
    private val alarmRepository: AlarmRepository,
    private val farmRepository: FarmRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private var fieldsJob: Job? = null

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
            is CreateAlarmAction.UpdateScheduledDate -> _state.value = _state.value.copy(scheduledDate = action.date)
            is CreateAlarmAction.UpdateScheduledTime -> _state.value = _state.value.copy(scheduledTime = action.time)
            is CreateAlarmAction.UpdateRecurrence -> _state.value = _state.value.copy(recurrenceDays = action.days)
            is CreateAlarmAction.UpdateNotes -> _state.value = _state.value.copy(notes = action.notes)
            CreateAlarmAction.LoadFields -> loadFields()
            CreateAlarmAction.Save -> save()
            CreateAlarmAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun loadFields() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId
                    if (farmId.isNullOrBlank()) {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            error = "No farm is linked to this account",
                        )
                        return@onSuccess
                    }
                    _state.value = _state.value.copy(farmId = farmId)
                    observeFields(farmId)
                    farmRepository.refreshFields(farmId)
                        .onSuccess {
                            _state.value = _state.value.copy(isLoading = false)
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to load fields",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to load user",
                    )
                }
        }
    }

    private fun observeFields(farmId: String) {
        fieldsJob?.cancel()
        fieldsJob = viewModelScope.launch {
            farmRepository.observeFields(farmId).collectLatest { fields ->
                val selectedFieldId = _state.value.selectedFieldId
                _state.value = _state.value.copy(
                    fields = fields,
                    selectedFieldId = when {
                        fields.isEmpty() -> null
                        selectedFieldId != null && fields.any { it.id == selectedFieldId } -> selectedFieldId
                        else -> fields.first().id
                    },
                )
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
        val scheduledAt = parseScheduledAt(s.scheduledDate, s.scheduledTime) ?: run {
            _state.value = s.copy(error = "Enter a valid date and time")
            return
        }
        if (scheduledAt.toInstant(TimeZone.currentSystemDefault()) <= Clock.System.now()) {
            _state.value = s.copy(error = "Pick a future time for the reminder")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null)
            val alarm = FieldAlarm(
                id = "",
                farmId = farmId,
                fieldId = fieldId,
                title = s.title.trim(),
                activity = s.activityType,
                scheduledAt = scheduledAt,
                recurrenceDays = s.recurrenceDays.toIntOrNull()?.takeIf { it > 0 },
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

private fun defaultScheduledDate(): String =
    defaultScheduledAt().date.toString()

private fun defaultScheduledTime(): String =
    defaultScheduledAt().let { dateTime ->
        "${dateTime.hour.toString().padStart(2, '0')}:${dateTime.minute.toString().padStart(2, '0')}"
    }

private fun defaultScheduledAt(): LocalDateTime =
    (Clock.System.now() + 1.hours).toLocalDateTime(TimeZone.currentSystemDefault())

private fun parseScheduledAt(date: String, time: String): LocalDateTime? =
    runCatching {
        val normalizedDate = date.trim()
        val normalizedTime = time.trim()
        require(normalizedDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        require(normalizedTime.matches(Regex("\\d{2}:\\d{2}")))
        LocalDateTime.parse("${normalizedDate}T${normalizedTime}:00")
    }.getOrNull()
