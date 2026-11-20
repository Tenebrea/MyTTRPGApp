package com.example.myttrpgapp.domain.model

/**
 * Signed-in identity exposed to the UI.
 *
 * [email] is empty for accounts created through the synthetic alias scheme, because
 * the real address is stored in Data Connect and never on the auth record.
 */
data class AuthUser(
    val uid: String,
    val username: String,
    val email: String,
)
