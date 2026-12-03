package com.example.myttrpgapp.data.sync

import com.example.myttrpgapp.data.local.CharacterRow
import com.example.myttrpgapp.data.local.EntityTypes
import com.example.myttrpgapp.data.local.LocalDatabase
import com.example.myttrpgapp.data.local.LocalStore
import com.example.myttrpgapp.data.local.OutboxKinds
import com.example.myttrpgapp.data.local.PendingChange
import com.example.myttrpgapp.data.local.snapshot.CharacterSheetCodec
import com.example.myttrpgapp.data.local.snapshot.CharacterSnapshot
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.domain.model.AuthUser
import com.example.myttrpgapp.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Covers the two guarantees that are easy to get wrong: the later edit wins
 * regardless of sync order, and a deleted character is never resurrected.
 */
class SyncManagerTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }
    private val codec = CharacterSheetCodec(json)
    private val auth = FakeAuthRepository(AuthUser(uid = OWNER, username = "alice", email = "alice@example.com"))
    private val clock = SyncClock { NOW }

    @Test
    fun `a newer remote character replaces the local copy`() = runTest {
        val store = newStore()
        store.seedCharacter(uuid = UUID, name = "Old", changedAt = 100, changedBy = "device")
        val gateway = FakeGateway(pull(user(character(UUID, "New", 200, "other"))))
        val manager = manager(store, gateway)

        val result = manager.sync(OWNER)

        assertTrue(result.isSuccess)
        val row = assertNotNull(store.character(OWNER, UUID))
        assertEquals("New", row.name)
        assertEquals(200, row.changedAt)
        assertEquals(200, row.remoteChangedAt)
        assertTrue(store.outbox(OWNER).isEmpty())
        assertTrue(gateway.mutations.isEmpty())
    }

    @Test
    fun `a newer local character wins and is pushed`() = runTest {
        val store = newStore()
        store.seedCharacter(uuid = UUID, name = "Mine", changedAt = 200, changedBy = "device")
        val gateway = FakeGateway(pull(user(character(UUID, "Theirs", 100, "other"))))
        val manager = manager(store, gateway)

        val result = manager.sync(OWNER)

        assertTrue(result.isSuccess)
        val row = assertNotNull(store.character(OWNER, UUID))
        assertEquals("Mine", row.name)
        assertEquals(200, row.changedAt)
        assertEquals(listOf("PushCharacter"), gateway.mutations.map { it.first })
        assertTrue(store.outbox(OWNER).isEmpty())
    }

    @Test
    fun `a newer local edit wins when the timestamps differ only by device`() = runTest {
        val store = newStore()
        store.seedCharacter(uuid = UUID, name = "Mine", changedAt = 200, changedBy = "z-device")
        val gateway = FakeGateway(pull(user(character(UUID, "Theirs", 200, "a-device"))))
        val manager = manager(store, gateway)

        assertTrue(manager.sync(OWNER).isSuccess)

        val row = assertNotNull(store.character(OWNER, UUID))
        assertEquals("Mine", row.name)
        assertEquals(listOf("PushCharacter"), gateway.mutations.map { it.first })
    }

    @Test
    fun `a remote tombstone discards local pending edits`() = runTest {
        val store = newStore()
        store.seedCharacter(uuid = UUID, name = "Edited", changedAt = 300, changedBy = "device")
        val gateway = FakeGateway(
            pull(user(character(UUID, "Deleted", 50, "other", deleted = true, deletedAt = 60))),
        )
        val manager = manager(store, gateway)

        assertTrue(manager.sync(OWNER).isSuccess)

        val row = assertNotNull(store.character(OWNER, UUID))
        assertTrue(row.deleted)
        assertEquals(50, row.changedAt)
        assertTrue(store.outbox(OWNER).isEmpty())
        // No push: the stale local edit must not leave the device.
        assertTrue(gateway.mutations.isEmpty())
    }

    @Test
    fun `a local tombstone stays deleted and is pushed even when the server has newer content`() = runTest {
        val store = newStore()
        store.seedCharacter(
            uuid = UUID,
            name = "Deleted",
            changedAt = 100,
            changedBy = "device",
            deleted = true,
            kind = OutboxKinds.DELETE,
        )
        val gateway = FakeGateway(pull(user(character(UUID, "Resurrected", 500, "other"))))
        val manager = manager(store, gateway)

        assertTrue(manager.sync(OWNER).isSuccess)

        val row = assertNotNull(store.character(OWNER, UUID))
        assertTrue(row.deleted)
        assertEquals(listOf("TombstoneCharacter"), gateway.mutations.map { it.first })
        assertTrue(store.outbox(OWNER).isEmpty())
    }

    @Test
    fun `an offline character without a profile creates and pushes the profile first`() = runTest {
        val store = newStore()
        store.seedCharacter(uuid = UUID, name = "Offline", changedAt = 100, changedBy = "device")
        val gateway = FakeGateway(JsonObject(emptyMap()))
        val manager = manager(store, gateway)

        assertTrue(manager.sync(OWNER).isSuccess)

        // The profile row is materialised so the character cannot fail the user FK.
        val profile = assertNotNull(store.profile(OWNER))
        assertEquals("alice", profile.username)
        assertEquals(NOW, profile.changedAt)
        assertEquals(listOf("PushMyProfile", "PushCharacter"), gateway.mutations.map { it.first })
        assertTrue(store.outbox(OWNER).isEmpty())
    }

    // ---------- fixtures ----------

    private fun newStore(): LocalStore = LocalStore(LocalDatabase(":memory:"))

    private fun manager(store: LocalStore, gateway: DataConnectGateway) = SyncManager(
        store = store,
        gateway = gateway,
        registry = IdRegistry(),
        codec = codec,
        json = json,
        clock = clock,
        notifier = LocalChangeNotifier(),
        authRepository = auth,
    )

    private suspend fun LocalStore.seedCharacter(
        uuid: String,
        name: String,
        changedAt: Long,
        changedBy: String,
        deleted: Boolean = false,
        kind: String = OutboxKinds.UPSERT,
    ) {
        saveCharacter(
            CharacterRow(
                ownerId = OWNER,
                uuid = uuid,
                localId = nextLocalId(),
                name = name,
                description = "",
                promise = 0,
                portraitDataUrl = null,
                sheetJson = codec.encode(CharacterSnapshot(name = name)),
                changedAt = changedAt,
                changedBy = changedBy,
                deleted = deleted,
                deletedAt = if (deleted) changedAt else null,
            ),
            PendingChange(OWNER, EntityTypes.CHARACTER, uuid, kind, changedAt, changedBy),
        )
    }

    private fun pull(user: JsonObject): JsonObject =
        buildJsonObject { put("user", user) }

    private fun user(vararg characters: JsonObject): JsonObject = buildJsonObject {
        put("id", OWNER)
        put("username", "alice")
        put("characters_on_user", JsonArray(characters.toList()))
    }

    private fun character(
        uuid: String,
        name: String,
        changedAt: Long,
        changedBy: String,
        deleted: Boolean = false,
        deletedAt: Long? = null,
    ): JsonObject = buildJsonObject {
        put("id", uuid)
        put("name", name)
        put("changedAt", changedAt.toDouble())
        put("changedBy", changedBy)
        put("deleted", deleted)
        if (deletedAt != null) put("deletedAt", deletedAt.toDouble())
    }

    private companion object {
        const val OWNER = "uid"
        const val UUID = "11111111-1111-1111-1111-111111111111"
        const val NOW = 5_000L
    }
}

private class FakeGateway(
    private val queryResponse: JsonObject,
) : DataConnectGateway {

    val mutations = mutableListOf<Pair<String, JsonObject>>()

    override suspend fun executeQuery(operationName: String, variables: JsonObject): JsonObject =
        queryResponse

    override suspend fun executeMutation(operationName: String, variables: JsonObject): JsonObject {
        mutations += operationName to variables
        return JsonObject(emptyMap())
    }
}

private class FakeAuthRepository(user: AuthUser?) : AuthRepository {

    private val _authState = MutableStateFlow(user)
    override val authState: StateFlow<AuthUser?> = _authState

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
