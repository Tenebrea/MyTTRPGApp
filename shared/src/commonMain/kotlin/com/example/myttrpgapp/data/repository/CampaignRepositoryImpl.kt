package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.mapper.DomainMappers
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectClient
import com.example.myttrpgapp.data.remote.dto.CampaignDto
import com.example.myttrpgapp.data.remote.dto.ReferenceDataResponse
import com.example.myttrpgapp.data.remote.dto.UserDto
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.campaign.Campaign
import com.example.myttrpgapp.domain.repository.CampaignRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class CampaignRepositoryImpl(
    private val dataConnect: DataConnectClient,
    private val json: Json,
    private val registry: IdRegistry,
) : CampaignRepository {

    private val _campaigns = MutableStateFlow<List<Campaign>>(emptyList())
    override val campaigns: StateFlow<List<Campaign>> = _campaigns.asStateFlow()

    private var favoriteUuids: Set<String> = emptySet()
    private var favoritesLoaded = false

    override suspend fun refresh(): Result<Unit> = runCatching {
        val data = dataConnect.executeQuery("ListMyCampaigns")
        val user = json.decodeOrNull(data["user"], UserDto.serializer())
        favoriteUuids = user?.favorites_on_user
            ?.mapNotNull { it.campaign?.id }
            ?.map(IdRegistry::normalize)
            ?.toSet()
            .orEmpty()
        favoritesLoaded = true
        _campaigns.value = user?.userCampaigns_on_user
            ?.mapNotNull { it.campaign }
            ?.map { DomainMappers.campaign(it, registry, favoriteUuids) }
            .orEmpty()
        Unit
    }.mapDataError()

    override suspend fun search(query: String): Result<List<Campaign>> = runCatching {
        if (!favoritesLoaded) refresh().getOrThrow()
        val data = dataConnect.executeQuery(
            operationName = "SearchCampaigns",
            variables = buildJsonObject { put("limit", 100) },
        )
        val campaigns = data["campaigns"]?.let {
            json.decodeFromJsonElement(ListSerializer(CampaignDto.serializer()), it)
        }.orEmpty()
        val term = query.trim()
        campaigns.filter { dto ->
            if (term.isEmpty()) return@filter true
            dto.name.contains(term, ignoreCase = true) ||
                dto.description.orEmpty().contains(term, ignoreCase = true) ||
                dto.status?.name.orEmpty().contains(term, ignoreCase = true)
        }.map { DomainMappers.campaign(it, registry, favoriteUuids) }
    }.mapDataError()

    override suspend fun getCampaign(id: Int): Result<Campaign?> = runCatching {
        val uuid = registry.uuidFor(id) ?: return@runCatching null
        val dto = readCampaign(uuid) ?: return@runCatching null
        val campaign = DomainMappers.campaign(dto, registry, favoriteUuids)
        val current = _campaigns.value.toMutableList()
        val index = current.indexOfFirst { it.id == campaign.id }
        if (index >= 0) current[index] = campaign else current += campaign
        _campaigns.value = current
        campaign
    }.mapDataError()

    override suspend fun createCampaign(
        name: String,
        description: String,
        statusName: String,
        maxPlayerCount: Int,
        price: Int,
    ): Result<Int> = runCatching {
        val reference = referenceData()
        val statusId = reference.campaignStatuses
            .firstOrNull { it.name.equals(statusName, ignoreCase = true) }
            ?.id
            ?: throw AppException.Validation("Unknown campaign status: $statusName")
        val gmRoleId = reference.userRoles
            .firstOrNull { it.name.equals("Game Master", ignoreCase = true) }
            ?.id
            ?: throw AppException.Validation("The Game Master role is missing on the server")

        val uuid = Ids.uuid()
        dataConnect.executeMutation(
            operationName = "CreateCampaign",
            variables = buildJsonObject {
                put("id", uuid)
                put("name", name)
                put("description", description.ifBlank { null })
                put("statusId", statusId)
                put("roleId", gmRoleId)
                put("maxPlayerCount", maxPlayerCount)
                put("price", price)
            },
        )
        val dto = readCampaign(uuid) ?: throw AppException.NotFound("Campaign")
        val campaign = DomainMappers.campaign(dto, registry, favoriteUuids)
        _campaigns.value = _campaigns.value + campaign
        campaign.id
    }.mapDataError()

    override suspend fun updateCampaign(campaign: Campaign): Result<Unit> = runCatching {
        val uuid = registry.requireUuid(campaign.id)
        val statusId = referenceData().campaignStatuses
            .firstOrNull { it.name.equals(DomainMappers.statusName(campaign.status), ignoreCase = true) }
            ?.id
            ?: throw AppException.Validation("Unknown campaign status")

        dataConnect.executeMutation(
            operationName = "UpdateCampaign",
            variables = buildJsonObject {
                put("id", uuid)
                put("name", campaign.name)
                put("description", campaign.description.ifBlank { null })
                put("statusId", statusId)
                campaign.startDate?.let { put("startDate", it.toString()) }
                put("maxPlayerCount", campaign.maxPlayerCount)
                put("price", campaign.price)
            },
        )
        refresh().getOrThrow()
        Unit
    }.mapDataError()

    override suspend fun deleteCampaign(id: Int): Result<Unit> = runCatching {
        dataConnect.executeMutation("DeleteCampaign", uuidVar("id", registry.requireUuid(id)))
        _campaigns.value = _campaigns.value.filterNot { it.id == id }
        Unit
    }.mapDataError()

    override suspend fun joinCampaign(id: Int): Result<Unit> = runCatching {
        val roleId = referenceData().userRoles
            .firstOrNull { it.name.equals("Player", ignoreCase = true) }
            ?.id
            ?: throw AppException.Validation("The Player role is missing on the server")
        dataConnect.executeMutation(
            operationName = "JoinCampaign",
            variables = buildJsonObject {
                put("campaignId", registry.requireUuid(id))
                put("roleId", roleId)
            },
        )
        refresh().getOrThrow()
        Unit
    }.mapDataError()

    override suspend fun leaveCampaign(id: Int): Result<Unit> = runCatching {
        dataConnect.executeMutation(
            "LeaveCampaign",
            buildJsonObject { put("campaignId", registry.requireUuid(id)) },
        )
        refresh().getOrThrow()
        Unit
    }.mapDataError()

    override suspend fun toggleFavorite(id: Int, favorite: Boolean): Result<Unit> = runCatching {
        val uuid = registry.requireUuid(id)
        dataConnect.executeMutation(
            operationName = if (favorite) "AddFavorite" else "RemoveFavorite",
            variables = buildJsonObject { put("campaignId", uuid) },
        )
        val key = IdRegistry.normalize(uuid)
        favoriteUuids = if (favorite) favoriteUuids + key else favoriteUuids - key
        _campaigns.value = _campaigns.value.map {
            if (it.id == id) it.copy(isFavorite = favorite) else it
        }
        Unit
    }.mapDataError()

    override suspend fun addCharacterToCampaign(campaignId: Int, characterId: Int): Result<Unit> = runCatching {
        dataConnect.executeMutation(
            operationName = "AddCharacterToCampaign",
            variables = buildJsonObject {
                put("characterId", registry.requireUuid(characterId))
                put("campaignId", registry.requireUuid(campaignId))
            },
        )
        refresh().getOrThrow()
        Unit
    }.mapDataError()

    override suspend fun removeCharacterFromCampaign(campaignId: Int, characterId: Int): Result<Unit> = runCatching {
        dataConnect.executeMutation(
            operationName = "RemoveCharacterFromCampaign",
            variables = buildJsonObject {
                put("characterId", registry.requireUuid(characterId))
                put("campaignId", registry.requireUuid(campaignId))
            },
        )
        refresh().getOrThrow()
        Unit
    }.mapDataError()

    override suspend fun removeMember(campaignId: Int, userId: Int): Result<Unit> = runCatching {
        val memberUuid = registry.requireUuid(userId)
        dataConnect.executeMutation(
            operationName = "RemoveMember",
            variables = buildJsonObject {
                put("campaignId", registry.requireUuid(campaignId))
                put("userId", memberUuid)
            },
        )
        refresh().getOrThrow()
        Unit
    }.mapDataError()

    override suspend fun inviteByUsername(campaignId: Int, username: String): Result<Unit> = runCatching {
        val data = dataConnect.executeQuery(
            operationName = "GetUserByUsername",
            variables = buildJsonObject { put("username", username) },
        )
        val invitee = data["users"]?.let {
            json.decodeFromJsonElement(ListSerializer(UserDto.serializer()), it)
        }.orEmpty().firstOrNull() ?: throw AppException.NotFound("User $username")

        dataConnect.executeMutation(
            operationName = "CreateInvitation",
            variables = buildJsonObject {
                put("campaignId", registry.requireUuid(campaignId))
                put("inviteeId", invitee.id)
            },
        )
        Unit
    }.mapDataError()

    // ---------- helpers ----------

    private suspend fun referenceData(): ReferenceDataResponse {
        val data = dataConnect.executeQuery("ListReferenceData")
        return json.decode(data, ReferenceDataResponse.serializer())
    }

    private suspend fun readCampaign(campaignUuid: String): CampaignDto? {
        val data = dataConnect.executeQuery(
            operationName = "GetMyCampaign",
            variables = buildJsonObject { put("campaignId", campaignUuid) },
        )
        val user = json.decodeOrNull(data["user"], UserDto.serializer()) ?: return null
        return user.userCampaigns_on_user.firstOrNull()?.campaign
    }
}
