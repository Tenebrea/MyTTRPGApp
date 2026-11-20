package com.example.myttrpgapp.presentation.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.myttrpgapp.data.auth.AuthRepository
import com.example.myttrpgapp.data.auth.authErrorMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Plain state holder instead of a ViewModel: the rest of the app does not use view models yet
 * and this keeps the auth screen testable without a lifecycle owner.
 */
class AuthController(
    private val repository: AuthRepository,
    private val scope: CoroutineScope,
) {
    var state by mutableStateOf(
        AuthUiState(isGoogleSignInAvailable = repository.isGoogleSignInAvailable),
    )
        private set

    fun onEvent(event: AuthEvent) {
        when (event) {
            is AuthEvent.OnUsernameChange -> state = state.copy(username = event.value, errorMessage = null)
            is AuthEvent.OnEmailChange -> state = state.copy(email = event.value, errorMessage = null)
            is AuthEvent.OnPasswordChange -> state = state.copy(password = event.value, errorMessage = null)
            AuthEvent.OnSubmit -> submit()
            AuthEvent.OnToggleMode -> state = state.copy(
                isRegisterMode = !state.isRegisterMode,
                errorMessage = null,
            )
            AuthEvent.OnGoogleSignIn -> signInWithGoogle()
            AuthEvent.OnDismissError -> state = state.copy(errorMessage = null)
        }
    }

    private fun submit() {
        if (state.isLoading) return
        state = state.copy(isLoading = true, errorMessage = null)
        scope.launch {
            val result = if (state.isRegisterMode) {
                repository.register(
                    username = state.username,
                    email = state.email,
                    password = state.password,
                )
            } else {
                repository.login(username = state.username, password = state.password)
            }
            state = result.fold(
                onSuccess = { state.copy(isLoading = false) },
                onFailure = { state.copy(isLoading = false, errorMessage = authErrorMessage(it)) },
            )
        }
    }

    private fun signInWithGoogle() {
        if (state.isLoading) return
        state = state.copy(isLoading = true, errorMessage = null)
        scope.launch {
            state = repository.signInWithGoogle().fold(
                onSuccess = { state.copy(isLoading = false) },
                onFailure = { state.copy(isLoading = false, errorMessage = authErrorMessage(it)) },
            )
        }
    }
}
