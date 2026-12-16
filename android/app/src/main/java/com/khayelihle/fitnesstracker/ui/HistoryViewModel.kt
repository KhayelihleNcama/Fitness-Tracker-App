package com.khayelihle.fitnesstracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khayelihle.fitnesstracker.data.ActivityItem
import com.khayelihle.fitnesstracker.data.ActivityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HistoryState(
    val isLoading: Boolean = true,
    val items: List<ActivityItem> = emptyList(),
    val error: String? = null,
    // Tells "nothing logged yet" apart from "not loaded yet"
    val loadedOnce: Boolean = false
)

class HistoryViewModel : ViewModel() {

    private val repository = ActivityRepository()

    private val _state = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.loadAll()
                .onSuccess { items ->
                    _state.value = HistoryState(isLoading = false, items = items, loadedOnce = true)
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(isLoading = false, error = e.message)
                }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
                .onSuccess {
                    // Remove it from the list on screen without reloading everything
                    _state.value = _state.value.copy(
                        items = _state.value.items.filterNot { it.id == id },
                        error = null
                    )
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(error = e.message)
                }
        }
    }
}