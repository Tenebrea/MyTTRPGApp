package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.mapper.DomainMappers
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectClient
import com.example.myttrpgapp.data.remote.dto.ProfileResponse
import com.example.myttrpgapp.data.remote.dto.UserDto
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class UserRepositoryImpl(
    private val dataConnect: DataConnectClient,
    private val json: Json,
    private val registry: IdRegistry,
) : UserRepository {

    private val _profile = MutableStateFlow<User?>(null)
    override val profile: StateFlow<User?> = _profile.asStateFlow()

    override suspend fun refresh(): Result<User?> = runCatching {
        val data = dataConnect.executeQuery("GetMyProfile")
        val dto = json.decodeOrNull(data["user"], ProfileResponse.serializer())?.user
        val user = dto?.let { DomainMappers.user(it, registry) }
        _profile.value = user
        user
    }.mapDataError()

    override suspend fun updateProfile(name: String, description: String, avatarId: Int): Result<Unit> =
        runCatching {
            dataConnect.executeMutation(
                operationName = "UpdateMyProfile",
                variables = buildJsonObject {
                    put("name", name)
                    put("description", description.ifBlank { null })
                    put("avatarId", avatarId)
                },
            )
            refresh().getOrThrow()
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
}
