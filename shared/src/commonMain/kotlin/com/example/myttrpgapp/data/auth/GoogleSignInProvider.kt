package com.example.myttrpgapp.data.auth

/**
 * Platform specific Google credential acquisition.
 *
 * Android implements this with Credential Manager; desktop reports itself as
 * unavailable until the browser + PKCE loopback flow is added.
 */
interface GoogleSignInProvider {
    val isAvailable: Boolean

    /** @return a Google ID token, or `null` when the user cancelled / nothing is available. */
    suspend fun requestIdToken(): String?
}

expect fun createGoogleSignInProvider(): GoogleSignInProvider
