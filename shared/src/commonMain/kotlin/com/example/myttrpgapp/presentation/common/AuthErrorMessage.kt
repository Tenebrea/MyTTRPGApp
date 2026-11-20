package com.example.myttrpgapp.presentation.common

import com.example.myttrpgapp.domain.repository.AuthValidationException

/** Maps auth failures onto text that is safe to show in the UI. */
fun authErrorMessage(error: Throwable): String {
    if (error is AuthValidationException) return error.message ?: "Invalid input"

    val raw = error.message.orEmpty()
    val text = raw.lowercase()
    return when {
        text.contains("already in use") || text.contains("already exists") || text.contains("email_exists") ->
            "That username is already taken"

        text.contains("password is invalid") || text.contains("wrong password") ||
            text.contains("invalid_password") || text.contains("invalid_login_credentials") ||
            text.contains("no user record") || text.contains("email_not_found") ||
            text.contains("user not found") -> "Wrong username or password"

        text.contains("password should be") || text.contains("weak_password") ->
            "That password is too weak"

        text.contains("badly formatted") || text.contains("invalid_email") ->
            "That email address is not valid"

        text.contains("too many") || text.contains("too_many_requests") ->
            "Too many attempts. Try again in a moment"

        text.contains("network") || text.contains("timeout") || text.contains("unavailable") ||
            text.contains("connection") -> "Network error. Check your connection and try again"

        raw.isBlank() -> "Something went wrong. Please try again"

        else -> raw.substringBefore(" [").trim().ifBlank { "Something went wrong. Please try again" }
    }
}
