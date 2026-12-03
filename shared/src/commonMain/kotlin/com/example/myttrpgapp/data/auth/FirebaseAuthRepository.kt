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
    private val accountStore: RememberedAccountStore,
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _authState = MutableStateFlow(Firebase.auth.currentUser?.toAuthUser())
    override val authState: StateFlow<AuthUser?> = _authState.asStateFlow()

    private val _rememberedAccounts = MutableStateFlow(accountStore.load())
    override val rememberedAccounts: StateFlow<List<String>> = _rememberedAccounts.asStateFlow()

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
        // Publish the identity now so callers can remember the account immediately;
        // the auth-state collector will emit the same value again.
        _authState.value = user.toAuthUser()
        val base = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: "player"
        upsertProfile(
            username = "${base.take(40)}_${user.uid.take(6)}",
            email = user.email.orEmpty(),
            displayName = user.displayName ?: base,
        )
    }

    override fun rememberAccount(username: String) {
        // Only valid usernames can be replayed on the auth form. Google identities use
        // a display name here, so they are skipped; Google has its own account picker.
        if (UsernameRules.validate(username) != null) return
        val normalized = UsernameRules.normalize(username)

        val updated = (listOf(normalized) + _rememberedAccounts.value.filterNot { it == normalized })
            .take(MAX_REMEMBERED_ACCOUNTS)
        _rememberedAccounts.value = updated
        accountStore.save(updated)
    }

    override fun forgetAccount(username: String) {
        val normalized = UsernameRules.normalize(username)
        val updated = _rememberedAccounts.value.filterNot { it == normalized }
        _rememberedAccounts.value = updated
        accountStore.save(updated)
    }

    override suspend fun logout() {
        Firebase.auth.signOut()
    }

    override suspend fun idToken(forceRefresh: Boolean): String? = runCatching {
        Firebase.auth.currentUser?.getIdToken(forceRefresh)
    }.getOrNull()

    /**
     * Best-effort bootstrap of the server profile after auth creates an account.
     *
     * The mutation is insert-only, so a repeated Google sign-in fails with
     * PROFILE_EXISTS instead of clobbering edits. Any failure is ignored: the
     * offline-first profile repository and [com.example.myttrpgapp.data.sync.SyncManager]
     * create the row on the next sync.
     */
    private suspend fun upsertProfile(
        username: String,
        email: String,
        displayName: String = username,
    ) {
        runCatching {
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
        const val MAX_REMEMBERED_ACCOUNTS = 5
        val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
