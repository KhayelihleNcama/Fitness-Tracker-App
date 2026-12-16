package com.khayelihle.fitnesstracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khayelihle.fitnesstracker.data.Dashboard
import com.khayelihle.fitnesstracker.data.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeState(
    val isLoading: Boolean = true,
    val dashboard: Dashboard? = null,
    val error: String? = null
)

class HomeViewModel : ViewModel() {

    private val repository = DashboardRepository()

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            // Keep showing the old numbers while loading, so the screen doesn't flash empty
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.load(todayIso())
                .onSuccess { dashboard ->
                    _state.value = HomeState(isLoading = false, dashboard = dashboard)
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(isLoading = false, error = e.message)
                }
        }
    }
}