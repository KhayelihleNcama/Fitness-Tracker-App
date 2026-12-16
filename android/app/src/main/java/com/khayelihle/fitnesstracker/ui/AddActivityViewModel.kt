package com.khayelihle.fitnesstracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khayelihle.fitnesstracker.data.ActivityRepository
import com.khayelihle.fitnesstracker.data.ActivityType
import com.khayelihle.fitnesstracker.data.NewActivityRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Today's date as 2026-12-15, in the phone's own time zone
fun todayIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

// The date picker gives milliseconds in UTC, so format them in UTC too.
// Using the local time zone here would shift the date by a day.
fun utcMillisToIso(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(millis))

data class AddActivityState(
    val types: List<ActivityType> = emptyList(),
    val isLoadingTypes: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
)

class AddActivityViewModel : ViewModel() {

    private val repository = ActivityRepository()

    private val _state = MutableStateFlow(AddActivityState())
    val state: StateFlow<AddActivityState> = _state.asStateFlow()

    init {
        loadTypes()
    }

    fun loadTypes() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoadingTypes = true, error = null)
            repository.loadTypes()
                .onSuccess { types ->
                    _state.value = _state.value.copy(types = types, isLoadingTypes = false)
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(isLoadingTypes = false, error = e.message)
                }
        }
    }

    fun save(
        typeId: Int?,
        date: String,
        duration: String,
        calories: String,
        steps: String,
        notes: String
    ) {
        val durationValue = duration.toIntOrNull() ?: 0
        val caloriesValue = calories.toIntOrNull() ?: 0
        val stepsValue = steps.toIntOrNull() ?: 0

        val problem = when {
            typeId == null -> "Choose an activity type"
            date > todayIso() -> "The date cannot be in the future"
            durationValue == 0 && stepsValue == 0 -> "Enter a duration or a step count"
            durationValue > 1440 -> "Duration cannot be more than 1440 minutes (24 hours)"
            caloriesValue > 20000 -> "Calories look too high"
            stepsValue > 100000 -> "Steps look too high"
            else -> null
        }
        if (problem != null) {
            _state.value = _state.value.copy(error = problem)
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null)
            val request = NewActivityRequest(
                activityTypeId = typeId!!,
                activityDate = date,
                durationMinutes = durationValue,
                caloriesBurned = caloriesValue,
                steps = stepsValue,
                notes = notes.trim().ifEmpty { null }
            )
            repository.addActivity(request)
                .onSuccess {
                    _state.value = _state.value.copy(isSaving = false, saved = true)
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(isSaving = false, error = e.message)
                }
        }
    }

    fun clearError() {
        if (_state.value.error != null) {
            _state.value = _state.value.copy(error = null)
        }
    }

    fun consumeSaved() {
        _state.value = _state.value.copy(saved = false)
    }
}