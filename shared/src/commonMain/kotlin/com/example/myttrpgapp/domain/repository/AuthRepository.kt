package com.example.myttrpgapp.domain.repository

import com.example.myttrpgapp.domain.model.AuthUser
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val authState: StateFlow<AuthUser?>

    /** Usernames remembered on this device. Passwords are never stored. */
    val rememberedAccounts: StateFlow<List<String>>

    /** Google sign-in is wired on Android only; the desktop flow is not implemented yet. */
    val isGoogleSignInAvailable: Boolean

    fun rememberAccount(username: String)

    fun forgetAccount(username: String)

    suspend fun register(username: String, email: String, password: String): Result<Unit>

    suspend fun login(username: String, password: String): Result<Unit>

    suspend fun signInWithGoogle(): Result<Unit>

    suspend fun logout()

    suspend fun idToken(forceRefresh: Boolean = false): String?
}

/** Validation problems that should be shown to the user as-is. */
class AuthValidationException(message: String) : Exception(message)
