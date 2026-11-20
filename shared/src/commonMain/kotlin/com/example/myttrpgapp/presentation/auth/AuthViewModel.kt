package com.example.myttrpgapp.presentation.auth

import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.UserRepository
import com.example.myttrpgapp.presentation.common.AuthEffect
import com.example.myttrpgapp.presentation.common.MviViewModel
import com.example.myttrpgapp.presentation.common.authErrorMessage

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : MviViewModel<AuthUiState, AuthEvent, AuthEffect>(
    AuthUiState(isGoogleSignInAvailable = authRepository.isGoogleSignInAvailable),
) {

    override fun onEvent(intent: AuthEvent) {
        when (intent) {
            is AuthEvent.OnUsernameChange -> setState { copy(username = intent.value, errorMessage = null) }
            is AuthEvent.OnEmailChange -> setState { copy(email = intent.value, errorMessage = null) }
            is AuthEvent.OnPasswordChange -> setState { copy(password = intent.value, errorMessage = null) }
            AuthEvent.OnToggleMode -> setState { copy(isRegisterMode = !isRegisterMode, errorMessage = null) }
            AuthEvent.OnDismissError -> setState { copy(errorMessage = null) }
            AuthEvent.OnSubmit -> submit()
            AuthEvent.OnGoogleSignIn -> signInWithGoogle()
        }
    }

    private fun submit() {
        val snapshot = currentState
        if (snapshot.isLoading) return
        setState { copy(isLoading = true, errorMessage = null) }
        launch {
            val result = if (snapshot.isRegisterMode) {
                authRepository.register(snapshot.username, snapshot.email, snapshot.password)
            } else {
                authRepository.login(snapshot.username, snapshot.password)
            }
            result
                .onSuccess {
                    userRepository.refresh()
                    sendEffect(AuthEffect.NavigateToApp)
                }
                .onFailure { error -> setState { copy(errorMessage = authErrorMessage(error)) } }
            setState { copy(isLoading = false) }
        }
    }

    private fun signInWithGoogle() {
        if (currentState.isLoading) return
        setState { copy(isLoading = true, errorMessage = null) }
        launch {
            authRepository.signInWithGoogle()
                .onSuccess {
                    userRepository.refresh()
                    sendEffect(AuthEffect.NavigateToApp)
                }
                .onFailure { error -> setState { copy(errorMessage = authErrorMessage(error)) } }
            setState { copy(isLoading = false) }
        }
    }
}
