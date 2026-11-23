package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.auth.UsernameRules
import com.example.myttrpgapp.data.mapper.DomainMappers
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.data.remote.dto.UserDto
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.AuthUser
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class UserRepositoryImpl(
    private val dataConnect: DataConnectGateway,
    private val json: Json,
    private val registry: IdRegistry,
    private val authRepository: AuthRepository,
) : UserRepository {

    private val _profile = MutableStateFlow<User?>(null)
    override val profile: StateFlow<User?> = _profile.asStateFlow()

    /** uid [_profile] was loaded for; keeps a save from reusing another account's row. */
    private var profileUid: String? = null

    override suspend fun refresh(): Result<User?> = runCatching {
        var dto = queryProfile()
        if (dto == null) {
            // Accounts that predate the Data Connect profile row (or were created
            // outside the app) still need a row before any profile data can persist.
            dto = createDefaultProfile()
        }
        val user = dto?.let { DomainMappers.user(it, registry) }
        _profile.value = user
        profileUid = authRepository.authState.value?.uid
        user
    }.mapDataError()

    override suspend fun updateProfile(name: String, description: String, avatarId: Int): Result<Unit> =
        runCatching {
            // The local flow is normally populated by refresh(). Reading once here makes
            // a save work even if the screen was opened before the profile arrived.
            val authUser = authRepository.authState.value
            val cached = _profile.value?.takeIf { authUser == null || profileUid == authUser.uid }
            val existing = cached
                ?: runCatching { queryProfile() }.getOrNull()?.let { DomainMappers.user(it, registry) }
            val identity = resolveIdentity(existing) ?: throw AppException.Unauthorized()

            // Upsert, not update: an update-only mutation silently matches zero rows
            // when the profile row is missing, which made name/bio/avatar look saved.
            dataConnect.executeMutation(
                operationName = "UpsertMyProfile",
                variables = buildJsonObject {
                    put("username", identity.username)
                    put("name", name)
                    put("email", identity.email)
                    put("description", description.ifBlank { null })
                    put("avatarId", avatarId)
                },
            )

            // The mutation itself confirms the write. The follow-up query is only a
            // best-effort refresh: Data Connect can briefly return the previous
            // document, and that must not turn a successful save into an error.
            // It must not create defaults either, or an eventually-consistent read
            // could overwrite the values that were just saved.
            val previous = existing ?: _profile.value
            val updated = runCatching { queryProfile() }.getOrNull()
                ?.let { DomainMappers.user(it, registry) }
            // Prefer the fresh server row, but the values that were just written win:
            // Data Connect can briefly return the previous document.
            _profile.value = (updated ?: previous)?.copy(
                name = name,
                description = description,
                avatarId = avatarId,
            )
            profileUid = authUser?.uid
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

    private suspend fun queryProfile(): UserDto? {
        val data = dataConnect.executeQuery("GetMyProfile")
        // The response is already the `user` object; wrapping it in ProfileResponse
        // (which itself has a `user` field) decoded to null and made every read empty.
        return json.decodeOrNull(data["user"], UserDto.serializer())
    }

    /**
     * Recreates the Data Connect row for an authenticated account whose profile was
     * never created (for example an email login from before the Data Connect setup).
     */
    private suspend fun createDefaultProfile(): UserDto? {
        val authUser = authRepository.authState.value
            ?.takeIf { it.username.isNotBlank() }
            ?: return null

        val username = authUser.username
        dataConnect.executeMutation(
            operationName = "UpsertMyProfile",
            variables = buildJsonObject {
                put("username", username)
                put("name", username)
                put("email", fallbackEmail(authUser, username))
                put("description", "")
                put("avatarId", 1)
            },
        )
        return queryProfile()
    }

    private fun resolveIdentity(existing: User?): ProfileIdentity? {
        val authUser = authRepository.authState.value
        val username = existing?.username?.takeIf { it.isNotBlank() }
            ?: authUser?.username?.takeIf { it.isNotBlank() }
            ?: return null
        val email = existing?.email?.takeIf { it.isNotBlank() }
            ?: authUser?.email?.takeIf { it.isNotBlank() }
            ?: UsernameRules.aliasFor(username)
        return ProfileIdentity(username = username, email = email)
    }

    private fun fallbackEmail(authUser: AuthUser, username: String): String =
        authUser.email.takeIf { it.isNotBlank() } ?: UsernameRules.aliasFor(username)
}

private data class ProfileIdentity(val username: String, val email: String)
