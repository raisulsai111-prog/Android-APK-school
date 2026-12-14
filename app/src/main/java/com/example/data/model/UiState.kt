package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    @Immutable
    data class Success<T>(val data: T) : UiState<T>
    @Immutable
    data class Error(val message: String) : UiState<Nothing>
}

@Immutable
sealed interface AccessState {
    data object Checking : AccessState
    @Immutable
    data class Authorized(
        val uid: String,
        val email: String,
        val displayName: String,
        val role: UserRole
    ) : AccessState
    @Immutable
    data class Unauthorized(
        val email: String,
        val displayName: String
    ) : AccessState
    @Immutable
    data class Error(val message: String) : AccessState
}
