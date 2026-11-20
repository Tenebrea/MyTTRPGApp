package com.example.myttrpgapp.data.auth

/**
 * Desktop Google sign-in needs a system browser + PKCE loopback flow, which is not built yet.
 * The auth screen hides the Google button while this reports unavailable.
 */
actual fun createGoogleSignInProvider(): GoogleSignInProvider = UnavailableGoogleSignInProvider

private object UnavailableGoogleSignInProvider : GoogleSignInProvider {
    override val isAvailable: Boolean = false
    override suspend fun requestIdToken(): String? = null
}
