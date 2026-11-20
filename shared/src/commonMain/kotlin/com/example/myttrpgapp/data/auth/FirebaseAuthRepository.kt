package com.example.myttrpgapp.data.auth

import com.example.myttrpgapp.data.remote.DataConnectClient
import com.example.myttrpgapp.domain.model.AuthUser
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.AuthValidationException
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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class FirebaseAuthRepository(
    private val dataConnect: DataConnectClient,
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
        upsertProfile(normalized, cleanEmail)
    }

    override suspend fun login(username: String, password: String): Result<Unit> = runCatching {
        UsernameRules.validate(username)?.let { throw AuthValidationException(it) }
        if (password.isEmpty()) throw AuthValidationException("Enter your password")
        Firebase.auth.signInWithEmailAndPassword(UsernameRules.aliasFor(UsernameRules.normalize(username)), password)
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
        val user = Firebase.auth.currentUser ?: return@runCatching
        val base = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: "player"
        upsertProfile(
            username = "${base.take(40)}_${user.uid.take(6)}",
            email = user.email.orEmpty(),
            displayName = user.displayName ?: base,
        )
    }

    override suspend fun logout() {
        Firebase.auth.signOut()
    }

    override suspend fun idToken(forceRefresh: Boolean): String? = runCatching {
        Firebase.auth.currentUser?.getIdToken(forceRefresh)
    }.getOrNull()

    private suspend fun upsertProfile(
        username: String,
        email: String,
        displayName: String = username,
    ) {
        dataConnect.executeMutation(
            operationName = "UpsertMyProfile",
            variables = buildJsonObject {
                put("username", username)
                put("name", displayName)
                put("email", email)
                put("description", "")
                put("avatarId", 1)
            },
        )
    }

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
