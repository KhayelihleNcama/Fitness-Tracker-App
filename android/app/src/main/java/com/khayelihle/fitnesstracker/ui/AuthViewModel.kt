package com.khayelihle.fitnesstracker.ui

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.khayelihle.fitnesstracker.data.AuthRepository
import com.khayelihle.fitnesstracker.data.Session
import com.khayelihle.fitnesstracker.data.SessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.khayelihle.fitnesstracker.data.ApiClient

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val displayName: String) : SessionState
}

data class AuthFormState(
    val isLoading: Boolean = false,
    val error: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(SessionStore(application))

    private val _session = MutableStateFlow<SessionState>(SessionState.Loading)
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private val _form = MutableStateFlow(AuthFormState())
    val form: StateFlow<AuthFormState> = _form.asStateFlow()

    init {
        ApiClient.onUnauthorized = { logout() }
        viewModelScope.launch {
            val saved = repository.restoreSession()
            _session.value = if (saved != null) {
                SessionState.LoggedIn(saved.displayName)
            } else {
                SessionState.LoggedOut
            }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isEmpty()) {
            _form.value = AuthFormState(error = "Enter your email and password")
            return
        }
        submit { repository.login(email, password) }
    }

    fun register(name: String, email: String, password: String) {
        when {
            name.isBlank() ->
                _form.value = AuthFormState(error = "Enter your name")
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                _form.value = AuthFormState(error = "Enter a valid email address")
            password.length < 8 ->
                _form.value = AuthFormState(error = "Password must be at least 8 characters")
            else -> submit { repository.register(name, email, password) }
        }
    }

    fun clearError() {
        if (_form.value.error != null) {
            _form.value = _form.value.copy(error = null)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _form.value = AuthFormState()
            _session.value = SessionState.LoggedOut
        }
    }

    private fun submit(request: suspend () -> Result<Session>) {
        viewModelScope.launch {
            _form.value = AuthFormState(isLoading = true)
            request()
                .onSuccess { session ->
                    _form.value = AuthFormState()
                    _session.value = SessionState.LoggedIn(session.displayName)
                }
                .onFailure { error ->
                    _form.value = AuthFormState(error = error.message ?: "Something went wrong")
                }
        }
    }
}