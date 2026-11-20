package com.example.myttrpgapp.data.auth

import com.example.myttrpgapp.data.remote.ProfileRemoteDataSource
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FirebaseAuthRepository(
    private val profileRemote: ProfileRemoteDataSource,
    private val googleSignIn: GoogleSignInProvider,
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _authState = MutableStateFlow(Firebase.auth.currentUser?.toAuthUser())
    override val authState: StateFlow<AuthUser?> = _authState.asStateFlow()

    override val isGoogleSignInAvailable: Boolean
        get() = googleSignIn.isAvailable

    init {
        scope.launch {
            Firebase.auth.authStateChanged.collect { user ->
                _authState.value = user?.toAuthUser()
            }
        }
    }

    override suspend fun register(username: String, email: String, password: String): Result<Unit> = runCatching {
        UsernameRules.validate(username)?.let { throw AuthValidationException(it) }
        val cleanEmail = email.trim()
        if (!EMAIL_PATTERN.matches(cleanEmail)) {
            throw AuthValidationException("Enter a valid email address")
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            throw AuthValidationException("Password must be at least $MIN_PASSWORD_LENGTH characters")
        }

        val normalized = UsernameRules.normalize(username)
        Firebase.auth.createUserWithEmailAndPassword(UsernameRules.aliasFor(normalized), password)

        // Best effort: the Data Connect schema is still being reshaped, so a failed
        // profile write must not discard the account that was just created.
        runCatching { profileRemote.upsertMyProfile(username = normalized, email = cleanEmail) }
    }

    override suspend fun login(username: String, password: String): Result<Unit> = runCatching {
        UsernameRules.validate(username)?.let { throw AuthValidationException(it) }
        if (password.isEmpty()) throw AuthValidationException("Enter your password")
        Firebase.auth.signInWithEmailAndPassword(UsernameRules.aliasFor(username), password)
    }

    override suspend fun signInWithGoogle(): Result<Unit> = runCatching {
        if (!googleSignIn.isAvailable) {
            throw AuthValidationException("Google sign-in is not configured for this platform yet")
        }
        val idToken = googleSignIn.requestIdToken()
            ?: throw AuthValidationException("Google sign-in was cancelled")
        Firebase.auth.signInWithCredential(
            GoogleAuthProvider.credential(idToken = idToken, accessToken = null),
        )
    }

    override suspend fun logout() {
        Firebase.auth.signOut()
    }

    override suspend fun idToken(forceRefresh: Boolean): String? = runCatching {
        Firebase.auth.currentUser?.getIdToken(forceRefresh)
    }.getOrNull()

    private fun FirebaseUser.toAuthUser(): AuthUser {
        val address = email.orEmpty()
        val username = UsernameRules.usernameFromAlias(address)
            ?: displayName?.takeIf { it.isNotBlank() }
            ?: address.substringBefore('@')
        val visibleEmail = address.takeUnless { UsernameRules.isAlias(it) }.orEmpty()
        return AuthUser(uid = uid, username = username, email = visibleEmail)
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6
        val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}

/** Maps Firebase auth failures onto text that is safe to show in the UI. */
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
