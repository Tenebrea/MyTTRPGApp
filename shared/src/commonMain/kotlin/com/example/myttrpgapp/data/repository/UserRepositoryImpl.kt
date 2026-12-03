package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.auth.UsernameRules
import com.example.myttrpgapp.data.local.EntityTypes
import com.example.myttrpgapp.data.local.LocalStore
import com.example.myttrpgapp.data.local.OutboxKinds
import com.example.myttrpgapp.data.local.PendingChange
import com.example.myttrpgapp.data.local.ProfileRow
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.data.remote.dto.UserDto
import com.example.myttrpgapp.data.sync.LocalChangeNotifier
import com.example.myttrpgapp.data.sync.SyncClock
import com.example.myttrpgapp.data.sync.SyncRequester
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.UserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Local-first profile repository.
 *
 * The profile row lives in [LocalStore] and is edited offline. A missing row is
 * materialised as a `changedAt == 0` placeholder; [com.example.myttrpgapp.data.sync.SyncManager]
 * pushes it once a pull proves the server has no profile either.
 */
class UserRepositoryImpl(
    private val dataConnect: DataConnectGateway,
    private val json: Json,
    private val store: LocalStore,
    private val registry: IdRegistry,
    private val authRepository: AuthRepository,
    private val clock: SyncClock,
    private val notifier: LocalChangeNotifier,
    private val syncRequester: SyncRequester,
) : UserRepository {

    private val _profile = MutableStateFlow<User?>(null)
    override val profile: StateFlow<User?> = _profile.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        scope.launch {
            authRepository.authState
                .map { it?.uid }
                .distinctUntilChanged()
                .collect { ownerId -> reload(ownerId) }
        }
        scope.launch {
            notifier.changes.collect { ownerId ->
                if (ownerId == currentOwner()) reload(ownerId)
            }
        }
    }

    override suspend fun refresh(): Result<User?> = runCatching {
        val ownerId = currentOwner() ?: return@runCatching null
        val row = loadOrCreate(ownerId)
        syncRequester.requestSync(ownerId)
        _profile.value = row.toDomain()
        _profile.value
    }.mapDataError()

    override suspend fun updateProfile(
        name: String,
        description: String,
        avatarId: Int,
    ): Result<Unit> = runCatching {
        val ownerId = currentOwner() ?: throw AppException.Unauthorized()
        val current = loadOrCreate(ownerId)
        val changedAt = store.nextChangedAt(ownerId, clock.now())
        val changedBy = store.deviceId()
        val updated = current.copy(
            name = name,
            description = description,
            avatarId = avatarId,
            changedAt = changedAt,
            changedBy = changedBy,
        )
        store.saveProfile(
            updated,
            PendingChange(ownerId, EntityTypes.PROFILE, updated.userUuid, OutboxKinds.UPSERT, changedAt, changedBy),
        )
        _profile.value = updated.toDomain()
        notifier.emit(ownerId)
        syncRequester.requestSync(ownerId)
        Unit
    }.mapDataError()

    override suspend fun findUserByUsername(username: String): Result<Int?> = runCatching {
        val data = dataConnect.executeQuery(
            operationName = "GetUserByUsername",
            variables = buildJsonObject { put("username", username) },
        )
        val users = data["users"]?.let {
            json.decodeFromJsonElement(ListSerializer(UserDto.serializer()), it)
        }.orEmpty()
        users.firstOrNull()?.let { registry.register(it.id, it.legacyId) }
    }.mapDataError()

    private suspend fun reload(ownerId: String?) {
        if (ownerId == null) {
            _profile.value = null
            return
        }
        _profile.value = loadOrCreate(ownerId).toDomain()
    }

    private suspend fun loadOrCreate(ownerId: String): ProfileRow {
        registry.ensureLoaded(store)
        store.profile(ownerId)?.let { return it }

        val authUser = authRepository.authState.value
        val username = authUser?.username?.takeIf { it.isNotBlank() }.orEmpty()
        val email = authUser?.email?.takeIf { it.isNotBlank() }
            ?: username.takeIf { it.isNotBlank() }?.let(UsernameRules::aliasFor)
            ?: ""
        val localId = registry.allocatePersistent(store, ownerId, null, EntityTypes.PROFILE)
        val row = ProfileRow(
            ownerId = ownerId,
            localId = localId,
            userUuid = ownerId,
            username = username,
            name = username,
            email = email,
            description = "",
            avatarId = 1,
            // 0 marks a locally-created placeholder that has never reached the
            // server. The sync pull decides whether to push or accept remote.
            changedAt = 0,
            changedBy = "",
        )
        store.saveProfile(row, null)
        return row
    }

    private fun ProfileRow.toDomain(): User = User(
        id = localId,
        name = name.ifBlank { username },
        // Synthetic login aliases are an implementation detail; never show them.
        email = email.takeUnless { UsernameRules.isAlias(it) }.orEmpty(),
        password = "",
        description = description,
        campaigns = emptyList(),
        characters = emptyList(),
        username = username,
        avatarId = avatarId,
    )

    private fun currentOwner(): String? = authRepository.authState.value?.uid
}
