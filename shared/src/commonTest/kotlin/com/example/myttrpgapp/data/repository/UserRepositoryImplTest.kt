package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.AuthUser
import com.example.myttrpgapp.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserRepositoryImplTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    @Test
    fun `refresh recreates a missing profile from the auth identity`() = runTest {
        val auth = FakeAuthRepository(AuthUser(uid = "uid", username = "alice", email = ""))
        val gateway = FakeDataConnectGateway(
            profile = null,
            profileAfterUpsert = userJson(
                username = "alice",
                name = "alice",
                email = "alice@myttrpgapp.invalid",
                description = null,
                avatarId = 1,
            ),
        )
        val repository = UserRepositoryImpl(gateway, json, IdRegistry(), auth)

        val result = repository.refresh()

        assertTrue(result.isSuccess)
        assertEquals("alice", repository.profile.value?.name)

        val upsert = gateway.mutations.single { it.operationName == "UpsertMyProfile" }
        assertEquals("alice", upsert.variables["username"]?.jsonPrimitive?.contentOrNull)
        assertEquals(
            "alice@myttrpgapp.invalid",
            upsert.variables["email"]?.jsonPrimitive?.contentOrNull,
        )
        assertEquals(1, upsert.variables["avatarId"]?.jsonPrimitive?.int)
        assertEquals(2, gateway.queries.count { it.operationName == "GetMyProfile" })
    }

    @Test
    fun `updateProfile upserts when no profile is loaded`() = runTest {
        val auth = FakeAuthRepository(
            AuthUser(uid = "uid", username = "alice", email = "alice@example.com"),
        )
        val gateway = FakeDataConnectGateway(
            profile = null,
            profileAfterUpsert = userJson(
                name = "Alice",
                email = "alice@example.com",
                description = "Bio",
                avatarId = 2,
            ),
        )
        val repository = UserRepositoryImpl(gateway, json, IdRegistry(), auth)

        val result = repository.updateProfile(name = "Alice", description = "Bio", avatarId = 2)

        assertTrue(result.isSuccess)
        val upsert = gateway.mutations.single { it.operationName == "UpsertMyProfile" }
        assertEquals("alice", upsert.variables["username"]?.jsonPrimitive?.contentOrNull)
        assertEquals("alice@example.com", upsert.variables["email"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Alice", upsert.variables["name"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Bio", upsert.variables["description"]?.jsonPrimitive?.contentOrNull)
        assertEquals(2, upsert.variables["avatarId"]?.jsonPrimitive?.int)

        assertEquals("Alice", repository.profile.value?.name)
        assertEquals("Bio", repository.profile.value?.description)
        assertEquals(2, repository.profile.value?.avatarId)
    }

    @Test
    fun `updateProfile reuses the persisted username and email`() = runTest {
        val existing = userJson(
            username = "alice",
            name = "Alice",
            email = "alice@example.com",
            description = "Old bio",
            avatarId = 1,
        )
        val gateway = FakeDataConnectGateway(profile = existing, profileAfterUpsert = existing)
        val repository = UserRepositoryImpl(gateway, json, IdRegistry(), FakeAuthRepository(null))

        val result = repository.updateProfile(
            name = "Alice Updated",
            description = "New bio",
            avatarId = 3,
        )

        assertTrue(result.isSuccess)
        val upsert = gateway.mutations.single()
        assertEquals("alice", upsert.variables["username"]?.jsonPrimitive?.contentOrNull)
        assertEquals("alice@example.com", upsert.variables["email"]?.jsonPrimitive?.contentOrNull)

        // The refresh may still return the previous document; the local merge must win.
        assertEquals("Alice Updated", repository.profile.value?.name)
        assertEquals("New bio", repository.profile.value?.description)
        assertEquals(3, repository.profile.value?.avatarId)
    }

    @Test
    fun `updateProfile fails without a profile or auth identity`() = runTest {
        val gateway = FakeDataConnectGateway(profile = null)
        val repository = UserRepositoryImpl(gateway, json, IdRegistry(), FakeAuthRepository(null))

        val result = repository.updateProfile(name = "Alice", description = "Bio", avatarId = 1)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppException.Unauthorized)
        assertTrue(gateway.mutations.isEmpty())
    }

    @Test
    fun `refresh leaves the profile empty without an auth identity`() = runTest {
        val gateway = FakeDataConnectGateway(profile = null)
        val repository = UserRepositoryImpl(gateway, json, IdRegistry(), FakeAuthRepository(null))

        val result = repository.refresh()

        assertTrue(result.isSuccess)
        assertNull(repository.profile.value)
        assertTrue(gateway.mutations.isEmpty())
    }

    @Test
    fun `updateProfile ignores a profile cached for another account`() = runTest {
        val auth = FakeAuthRepository(
            AuthUser(uid = "uid-a", username = "alice", email = "alice@example.com"),
        )
        val gateway = FakeDataConnectGateway(
            profile = userJson(username = "alice", email = "alice@example.com"),
        )
        val repository = UserRepositoryImpl(gateway, json, IdRegistry(), auth)

        assertTrue(repository.refresh().isSuccess)

        auth.setUser(AuthUser(uid = "uid-b", username = "bob", email = "bob@example.com"))
        gateway.profile = null
        gateway.profileAfterUpsert = userJson(
            id = "uid-b",
            username = "bob",
            name = "Bob",
            email = "bob@example.com",
        )

        val result = repository.updateProfile(name = "Bob", description = "", avatarId = 1)

        assertTrue(result.isSuccess)
        val upsert = gateway.mutations.single { it.operationName == "UpsertMyProfile" }
        assertEquals("bob", upsert.variables["username"]?.jsonPrimitive?.contentOrNull)
        assertEquals("bob@example.com", upsert.variables["email"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Bob", repository.profile.value?.name)
    }

    private fun userJson(
        id: String = "uid",
        legacyId: Int = 7,
        username: String = "alice",
        name: String = "Alice",
        email: String = "alice@example.com",
        description: String? = "Bio",
        avatarId: Int = 1,
    ): JsonObject = buildJsonObject {
        put("id", id)
        put("legacyId", legacyId)
        put("username", username)
        put("name", name)
        put("email", email)
        put("description", description)
        put("avatarId", avatarId)
    }
}

private data class RecordedCall(val operationName: String, val variables: JsonObject)

private class FakeDataConnectGateway(
    var profile: JsonObject? = null,
    var profileAfterUpsert: JsonObject? = null,
) : DataConnectGateway {

    val queries = mutableListOf<RecordedCall>()
    val mutations = mutableListOf<RecordedCall>()

    override suspend fun executeQuery(operationName: String, variables: JsonObject): JsonObject {
        queries += RecordedCall(operationName, variables)
        return when (operationName) {
            "GetMyProfile" -> buildJsonObject { put("user", profile ?: JsonNull) }
            "GetUserByUsername" -> buildJsonObject { put("users", buildJsonArray { }) }
            else -> JsonObject(emptyMap())
        }
    }

    override suspend fun executeMutation(operationName: String, variables: JsonObject): JsonObject {
        mutations += RecordedCall(operationName, variables)
        if (operationName == "UpsertMyProfile") {
            profile = profileAfterUpsert
        }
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
