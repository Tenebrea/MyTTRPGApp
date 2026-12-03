package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.local.EntityTypes
import com.example.myttrpgapp.data.local.LocalDatabase
import com.example.myttrpgapp.data.local.LocalStore
import com.example.myttrpgapp.data.local.OutboxKinds
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.data.sync.LocalChangeNotifier
import com.example.myttrpgapp.data.sync.SyncClock
import com.example.myttrpgapp.data.sync.SyncRequester
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.AuthUser
import com.example.myttrpgapp.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserRepositoryImplTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    @Test
    fun `refresh creates a local placeholder profile from the auth identity`() = runTest {
        val auth = FakeAuthRepository(AuthUser(uid = "uid", username = "alice", email = ""))
        val gateway = FakeDataConnectGateway()
        val requester = FakeSyncRequester()
        val store = newStore()
        val repository = repository(gateway, store, auth, requester)

        val result = repository.refresh()

        assertTrue(result.isSuccess)
        val user = assertNotNull(result.getOrNull())
        assertEquals("alice", user.name)
        assertEquals("alice", user.username)
        // The synthetic alias is hidden from the UI.
        assertEquals("", user.email)

        val row = assertNotNull(store.profile("uid"))
        assertEquals("alice", row.username)
        // Placeholder: the sync pull decides whether to push or accept remote.
        assertEquals(0L, row.changedAt)
        assertTrue(gateway.queries.isEmpty())
        assertTrue(gateway.mutations.isEmpty())
        assertEquals(listOf("uid"), requester.owners)
    }

    @Test
    fun `updateProfile writes the local row and outbox without touching the network`() = runTest {
        val auth = FakeAuthRepository(
            AuthUser(uid = "uid", username = "alice", email = "alice@example.com"),
        )
        val gateway = FakeDataConnectGateway()
        val requester = FakeSyncRequester()
        val store = newStore()
        val repository = repository(gateway, store, auth, requester)

        assertTrue(repository.refresh().isSuccess)
        val result = repository.updateProfile(name = "Alice", description = "Bio", avatarId = 2)

        assertTrue(result.isSuccess)
        val row = assertNotNull(store.profile("uid"))
        assertEquals("alice", row.username)
        assertEquals("alice@example.com", row.email)
        assertEquals("Alice", row.name)
        assertEquals("Bio", row.description)
        assertEquals(2, row.avatarId)
        assertEquals(1_000L, row.changedAt)
        assertTrue(row.changedBy.isNotBlank())

        val outbox = store.outbox("uid").single()
        assertEquals(EntityTypes.PROFILE, outbox.entityType)
        assertEquals(OutboxKinds.UPSERT, outbox.kind)
        assertEquals(row.changedAt, outbox.changedAt)
        assertEquals(row.changedBy, outbox.changedBy)

        assertTrue(gateway.mutations.isEmpty())
        assertEquals("Alice", repository.profile.value?.name)
        assertEquals("Bio", repository.profile.value?.description)
        assertEquals(2, repository.profile.value?.avatarId)
    }

    @Test
    fun `updateProfile fails without an auth identity`() = runTest {
        val gateway = FakeDataConnectGateway()
        val store = newStore()
        val repository = repository(gateway, store, FakeAuthRepository(null), FakeSyncRequester())

        val result = repository.updateProfile(name = "Alice", description = "Bio", avatarId = 1)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppException.Unauthorized)
        assertTrue(gateway.mutations.isEmpty())
    }

    @Test
    fun `refresh leaves the profile empty without an auth identity`() = runTest {
        val gateway = FakeDataConnectGateway()
        val store = newStore()
        val repository = repository(gateway, store, FakeAuthRepository(null), FakeSyncRequester())

        val result = repository.refresh()

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
        assertNull(repository.profile.value)
        assertTrue(gateway.mutations.isEmpty())
    }

    private fun newStore(): LocalStore = LocalStore(LocalDatabase(":memory:"))

    private fun repository(
        gateway: DataConnectGateway,
        store: LocalStore,
        auth: AuthRepository,
        requester: SyncRequester,
    ) = UserRepositoryImpl(
        dataConnect = gateway,
        json = json,
        store = store,
        registry = IdRegistry(),
        authRepository = auth,
        clock = SyncClock { 1_000L },
        notifier = LocalChangeNotifier(),
        syncRequester = requester,
    )
}

private class FakeSyncRequester : SyncRequester {
    val owners = mutableListOf<String>()

    override fun requestSync(ownerId: String) {
        owners += ownerId
    }
}

private class FakeDataConnectGateway : DataConnectGateway {

    val queries = mutableListOf<String>()
    val mutations = mutableListOf<String>()

    override suspend fun executeQuery(operationName: String, variables: JsonObject): JsonObject {
        queries += operationName
        return JsonObject(emptyMap())
    }

    override suspend fun executeMutation(operationName: String, variables: JsonObject): JsonObject {
        mutations += operationName
        return JsonObject(emptyMap())
    }
}

private class FakeAuthRepository(user: AuthUser? = null) : AuthRepository {

    private val _authState = MutableStateFlow(user)
    override val authState: StateFlow<AuthUser?> = _authState

    fun setUser(value: AuthUser?) {
        _authState.value = value
    }

    override val rememberedAccounts: StateFlow<List<String>> = MutableStateFlow(emptyList())
    override val isGoogleSignInAvailable: Boolean = false

    override fun rememberAccount(username: String) = Unit
    override fun forgetAccount(username: String) = Unit

    override suspend fun register(username: String, email: String, password: String): Result<Unit> =
        Result.success(Unit)

    override suspend fun login(username: String, password: String): Result<Unit> = Result.success(Unit)

    override suspend fun signInWithGoogle(): Result<Unit> = Result.success(Unit)

    override suspend fun logout() = Unit

    override suspend fun idToken(forceRefresh: Boolean): String? = null
}
