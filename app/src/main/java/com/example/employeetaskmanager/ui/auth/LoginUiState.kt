package com.example.employeetaskmanager.ui.auth

import com.example.employeetaskmanager.data.auth.model.UserSession

sealed interface LoginUiState {
    object Idle : LoginUiState
    object Loading : LoginUiState
    data class Success(val session: UserSession) : LoginUiState
    data class Error(val message: String) : LoginUiState
}
