package com.example.myttrpgapp.presentation.auth

data class AuthUiState(
    val isRegisterMode: Boolean = false,
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isGoogleSignInAvailable: Boolean = false,
)
