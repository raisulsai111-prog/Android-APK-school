package com.example.data.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AccessState {
    data object Checking : AccessState
    data class Authorized(
        val uid: String,
        val email: String,
        val displayName: String,
        val role: UserRole
    ) : AccessState
    data class Unauthorized(
        val email: String,
        val displayName: String
    ) : AccessState
    data class Error(val message: String) : AccessState
}
