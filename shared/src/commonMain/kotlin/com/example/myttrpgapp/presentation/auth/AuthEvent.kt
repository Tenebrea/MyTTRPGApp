package com.example.myttrpgapp.presentation.auth

sealed interface AuthEvent {
    data class OnUsernameChange(val value: String) : AuthEvent
    data class OnEmailChange(val value: String) : AuthEvent
    data class OnPasswordChange(val value: String) : AuthEvent
    data class OnRememberAccountChange(val value: Boolean) : AuthEvent
    data class OnPrivacyAcceptedChange(val value: Boolean) : AuthEvent
    data class OnSelectRememberedAccount(val username: String) : AuthEvent
    data class OnForgetAccount(val username: String) : AuthEvent
    data object OnSubmit : AuthEvent
    data object OnToggleMode : AuthEvent
    data object OnGoogleSignIn : AuthEvent
    data object OnDismissError : AuthEvent
}
