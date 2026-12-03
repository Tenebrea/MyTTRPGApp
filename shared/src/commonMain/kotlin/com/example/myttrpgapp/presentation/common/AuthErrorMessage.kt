package com.example.myttrpgapp.presentation.common

import com.example.myttrpgapp.data.auth.UsernameRules
import com.example.myttrpgapp.domain.repository.AuthValidationException
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.auth_error_generic
import myttrpgapp.shared.generated.resources.auth_error_invalid_email
import myttrpgapp.shared.generated.resources.auth_error_network
import myttrpgapp.shared.generated.resources.auth_error_too_many
import myttrpgapp.shared.generated.resources.auth_error_username_taken
import myttrpgapp.shared.generated.resources.auth_error_weak_password
import myttrpgapp.shared.generated.resources.auth_error_wrong_credentials
import myttrpgapp.shared.generated.resources.auth_validation_charset
import myttrpgapp.shared.generated.resources.auth_validation_enter_email
import myttrpgapp.shared.generated.resources.auth_validation_enter_password
import myttrpgapp.shared.generated.resources.auth_validation_enter_username
import myttrpgapp.shared.generated.resources.auth_validation_google_cancelled
import myttrpgapp.shared.generated.resources.auth_validation_google_unavailable
import myttrpgapp.shared.generated.resources.auth_validation_max_length
import myttrpgapp.shared.generated.resources.auth_validation_min_length
import myttrpgapp.shared.generated.resources.auth_validation_password_min
import myttrpgapp.shared.generated.resources.error_invalid_input
import org.jetbrains.compose.resources.getString

private val numberPattern = Regex("\\d+")

/** Maps auth failures onto localized text that is safe to show in the UI. */
suspend fun authErrorMessage(error: Throwable): String {
    if (error is AuthValidationException) return authValidationMessage(error.message.orEmpty())

    val raw = error.message.orEmpty()
    val text = raw.lowercase()
    return when {
        text.contains("already in use") || text.contains("already exists") || text.contains("email_exists") ->
            getString(Res.string.auth_error_username_taken)

        text.contains("password is invalid") || text.contains("wrong password") ||
            text.contains("invalid_password") || text.contains("invalid_login_credentials") ||
            text.contains("no user record") || text.contains("email_not_found") ||
            text.contains("user not found") -> getString(Res.string.auth_error_wrong_credentials)

        text.contains("password should be") || text.contains("weak_password") ->
            getString(Res.string.auth_error_weak_password)

        text.contains("badly formatted") || text.contains("invalid_email") ->
            getString(Res.string.auth_error_invalid_email)

        text.contains("too many") || text.contains("too_many_requests") ->
            getString(Res.string.auth_error_too_many)

        text.contains("network") || text.contains("timeout") || text.contains("unavailable") ||
            text.contains("connection") -> getString(Res.string.auth_error_network)

        raw.isBlank() -> getString(Res.string.auth_error_generic)

        else -> getString(Res.string.auth_error_generic)
    }
}

private suspend fun authValidationMessage(raw: String): String {
    val text = raw.lowercase()
    return when {
        text.contains("enter a username") -> getString(Res.string.auth_validation_enter_username)

        text.contains("at least") && text.contains("password") ->
            getString(
                Res.string.auth_validation_password_min,
                numberPattern.find(raw)?.value?.toIntOrNull() ?: 6,
            )

        text.contains("at least") ->
            getString(Res.string.auth_validation_min_length, UsernameRules.MIN_LENGTH)

        text.contains("at most") ->
            getString(Res.string.auth_validation_max_length, UsernameRules.MAX_LENGTH)

        text.contains("lowercase letters") -> getString(Res.string.auth_validation_charset)

        text.contains("valid email") || text.contains("email address") ->
            getString(Res.string.auth_validation_enter_email)

        text.contains("enter your password") -> getString(Res.string.auth_validation_enter_password)

        text.contains("google") && text.contains("cancel") ->
            getString(Res.string.auth_validation_google_cancelled)

        text.contains("google") -> getString(Res.string.auth_validation_google_unavailable)

        raw.isBlank() -> getString(Res.string.error_invalid_input)

        else -> getString(Res.string.error_invalid_input)
    }
}
