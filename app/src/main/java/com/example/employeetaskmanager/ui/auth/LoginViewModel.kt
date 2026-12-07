package com.example.employeetaskmanager.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.employeetaskmanager.data.auth.AuthRepository
import com.example.employeetaskmanager.data.auth.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _emailInput = MutableStateFlow("user@company.com")
    val emailInput: StateFlow<String> = _emailInput.asStateFlow()

    private val _passwordInput = MutableStateFlow("password123")
    val passwordInput: StateFlow<String> = _passwordInput.asStateFlow()

    private val _validationError = MutableStateFlow<String?>(null)
    val validationError: StateFlow<String?> = _validationError.asStateFlow()

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChanged(newEmail: String) {
        _emailInput.value = newEmail
        if (_validationError.value != null) _validationError.value = null
    }

    fun onPasswordChanged(newPassword: String) {
        _passwordInput.value = newPassword
        if (_validationError.value != null) _validationError.value = null
    }

    fun login() {
        val email = _emailInput.value.trim()
        val password = _passwordInput.value.trim()

        if (email.isEmpty() || password.isEmpty()) {
            _validationError.value = "Email and password fields cannot be empty."
            _uiState.value = LoginUiState.Error("Email and password fields cannot be empty.")
            return
        }

        _validationError.value = null
        _uiState.value = LoginUiState.Loading

        viewModelScope.launch {
            authRepository.login(email, password)
                .onSuccess { session ->
                    sessionManager.saveSession(session)
                    _uiState.value = LoginUiState.Success(session)
                }
                .onFailure { exception ->
                    val errorMsg = exception.message ?: "Authentication failed. Please try again."
                    _uiState.value = LoginUiState.Error(errorMsg)
                }
        }
    }

    fun resetUiState() {
        _uiState.value = LoginUiState.Idle
        _validationError.value = null
    }
}
