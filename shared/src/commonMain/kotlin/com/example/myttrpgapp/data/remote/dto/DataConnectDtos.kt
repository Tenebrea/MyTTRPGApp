package com.example.myttrpgapp.data.remote.dto

import kotlinx.serialization.Serializable

/** Hand-written response models: Data Connect has no generated SDK for JVM/Desktop. */
@Serializable
data class UserDto(
    val id: String = "",
    val legacyId: Int? = null,
    val username: String = "",
    val name: String = "",
    val email: String = "",
    val description: String? = null,
    val avatarId: Int = 1,
    val isAdmin: Boolean = false,
    val changedAt: Double = 0.0,
    val changedBy: String = "",
    val syncedAt: String? = null,
    val deleted: Boolean = false,
    val characters_on_user: List<CharacterDto> = emptyList(),
    val userCampaigns_on_user: List<UserCampaignDto> = emptyList(),
    val favorites_on_user: List<FavoriteDto> = emptyList(),
    val invitations_on_invitee: List<InvitationDto> = emptyList(),
)

@Serializable
data class CharacterDto(
    val id: String = "",
    val legacyId: Int? = null,
    val name: String = "",
    val description: String? = null,
    val promise: Int = 0,
    val portraitUrl: String? = null,
    val sheetJson: String? = null,
    val changedAt: Double = 0.0,
    val changedBy: String = "",
    val syncedAt: String? = null,
    val deleted: Boolean = false,
    val deletedAt: Double? = null,
    val user: UserDto? = null,
    val themes_on_character: List<ThemeDto> = emptyList(),
    val tags_on_character: List<TagDto> = emptyList(),
    val statuses_on_character: List<StatusDto> = emptyList(),
    val backpackTags_on_character: List<TagDto> = emptyList(),
    val quintessences_on_character: List<QuintessenceDto> = emptyList(),
    val characterRelationships_on_character: List<RelationshipDto> = emptyList(),
    val campaigns_via_CharacterCampaign: List<CampaignDto> = emptyList(),
)

@Serializable
data class ThemeDto(
    val id: String = "",
    val legacyId: Int? = null,
    val name: String = "",
    val category: String = "",
    val nameTagState: String = "UNSELECTED",
    val group: String? = null,
    val might: String = "ORIGIN",
    val quest: String? = null,
    val description: String? = null,
    val milestoneCount: Int = 0,
    val improveCount: Int = 0,
    val abandonCount: Int = 0,
    val isFellowship: Boolean = false,
    val powerTags_on_theme: List<TagDto> = emptyList(),
    val weaknessTags_on_theme: List<TagDto> = emptyList(),
    val specialImprovements_on_theme: List<ImprovementDto> = emptyList(),
)

@Serializable
data class TagDto(
    val id: String = "",
    val legacyId: Int? = null,
    val name: String = "",
    val tagState: String = "UNSELECTED",
)

@Serializable
data class StatusDto(
    val id: String = "",
    val legacyId: Int? = null,
    val name: String = "",
    val tagState: String = "UNSELECTED",
    val markedValues: List<Int> = emptyList(),
)

@Serializable
data class ImprovementDto(
    val id: String = "",
    val legacyId: Int? = null,
    val name: String = "",
    val text: String = "",
)

@Serializable
data class QuintessenceDto(
    val id: String = "",
    val legacyId: Int? = null,
    val name: String = "",
    val description: String? = null,
    val effect: String? = null,
)

@Serializable
data class RelationshipDto(
    val tagName: String = "",
    val tagState: String = "UNSELECTED",
    val target: CharacterDto? = null,
)

@Serializable
data class CampaignDto(
    val id: String = "",
    val legacyId: Int? = null,
    val name: String = "",
    val description: String? = null,
    val startDate: String? = null,
    val maxPlayerCount: Int = 4,
    val price: Int = 0,
    val gmId: Int? = null,
    val status: StatusRefDto? = null,
    val characters_via_CharacterCampaign: List<CharacterDto> = emptyList(),
    val userCampaigns_on_campaign: List<UserCampaignDto> = emptyList(),
    val gmcs_on_campaign: List<GmcDto> = emptyList(),
)

@Serializable
data class StatusRefDto(
    val id: String = "",
    val name: String = "",
)

@Serializable
data class RoleDto(
    val id: String = "",
    val name: String = "",
)

@Serializable
data class UserCampaignDto(
    val role: RoleDto? = null,
    val campaign: CampaignDto? = null,
    val user: UserDto? = null,
)

@Serializable
data class FavoriteDto(val campaign: CampaignDto? = null)

@Serializable
data class InvitationDto(
    val status: String = "PENDING",
    val createdAt: String? = null,
    val inviter: UserDto? = null,
    val campaign: CampaignDto? = null,
)

@Serializable
data class GmcDto(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    val limits_on_gmc: List<LimitDto> = emptyList(),
    val gmcTags_on_gmc: List<TagDto> = emptyList(),
    val gmcStatuses_on_gmc: List<TagDto> = emptyList(),
)

@Serializable
data class LimitDto(
    val id: String = "",
    val name: String = "",
    val level: Int = 0,
)

@Serializable
data class CampaignsResponse(val campaigns: List<CampaignDto> = emptyList())

@Serializable
data class UsersResponse(val users: List<UserDto> = emptyList())

@Serializable
data class ReferenceDataResponse(
    val userRoles: List<RoleDto> = emptyList(),
    val campaignStatuses: List<StatusRefDto> = emptyList(),
)

@Serializable
data class RollHistoryDto(
    val result: Int = 0,
    val createdAt: String? = null,
    val user: UserDto? = null,
)
