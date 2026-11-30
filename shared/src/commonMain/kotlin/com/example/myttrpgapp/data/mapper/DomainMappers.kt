package com.example.myttrpgapp.data.mapper

import com.example.myttrpgapp.data.auth.UsernameRules
import com.example.myttrpgapp.data.image.decodeCharacterImage
import com.example.myttrpgapp.data.remote.dto.CampaignDto
import com.example.myttrpgapp.data.remote.dto.CharacterDto
import com.example.myttrpgapp.data.remote.dto.QuintessenceDto
import com.example.myttrpgapp.data.remote.dto.StatusDto
import com.example.myttrpgapp.data.remote.dto.TagDto
import com.example.myttrpgapp.data.remote.dto.ThemeDto
import com.example.myttrpgapp.data.remote.dto.UserDto
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.model.campaign.Campaign
import com.example.myttrpgapp.domain.model.campaign.CampaignStatus
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import kotlinx.datetime.LocalDate

/** DTO -> domain. The domain models are never modified to fit the database. */
object DomainMappers {

    fun user(dto: UserDto, registry: IdRegistry): User = User(
        id = registry.register(dto.id, dto.legacyId),
        name = dto.name.ifBlank { dto.username },
        // Synthetic login aliases are an implementation detail; never show them.
        email = dto.email.takeUnless { UsernameRules.isAlias(it) }.orEmpty(),
        password = "", // never stored in Data Connect
        description = dto.description.orEmpty(),
        campaigns = emptyList(),
        characters = dto.characters_on_user.map { character(it, registry) },
        username = dto.username,
        avatarId = dto.avatarId,
    )

    fun character(dto: CharacterDto, registry: IdRegistry): PlayerCharacter {
        val id = registry.register(dto.id, dto.legacyId)
        registry.registerParent(dto.id, dto.id)
        dto.themes_on_character.forEach { themeDto ->
            registry.registerParent(themeDto.id, dto.id)
            themeDto.powerTags_on_theme.forEach { registry.registerParent(it.id, themeDto.id) }
            themeDto.weaknessTags_on_theme.forEach { registry.registerParent(it.id, themeDto.id) }
            themeDto.specialImprovements_on_theme.forEach { registry.registerParent(it.id, themeDto.id) }
        }
        dto.tags_on_character.forEach { registry.registerParent(it.id, dto.id) }
        dto.backpackTags_on_character.forEach { registry.registerParent(it.id, dto.id) }
        dto.statuses_on_character.forEach { registry.registerParent(it.id, dto.id) }
        dto.quintessences_on_character.forEach { registry.registerParent(it.id, dto.id) }

        val themes = dto.themes_on_character.map { theme(it, registry) }
        val fellowship = dto.themes_on_character.firstOrNull { it.isFellowship }
            ?.let { theme(it, registry) }
            ?: blankTheme(registry)

        return PlayerCharacter(
            id = id,
            portrait = decodeCharacterImage(dto.portraitUrl),
            name = dto.name,
            description = dto.description.orEmpty(),
            status = dto.statuses_on_character.map { status(it, registry) },
            themes = themes.filter { it != fellowship },
            storyTags = dto.tags_on_character.map { tag(it, registry, TagCategory.STORY) },
            backpackTags = dto.backpackTags_on_character.map { tag(it, registry, TagCategory.BACKPACK) },
            fellowshipTheme = fellowship,
            relationships = dto.characterRelationships_on_character.mapNotNull { relation ->
                val target = relation.target ?: return@mapNotNull null
                val targetId = registry.register(target.id, target.legacyId)
                val targetCharacter = PlayerCharacter(
                    id = targetId,
                    portrait = decodeCharacterImage(target.portraitUrl),
                    name = target.name,
                    description = target.description.orEmpty(),
                    status = emptyList(),
                    themes = emptyList(),
                    storyTags = emptyList(),
                    backpackTags = emptyList(),
                    fellowshipTheme = blankTheme(registry),
                    relationships = emptyMap(),
                    promise = 0,
                    quintessence = emptyList(),
                    portraitDataUrl = target.portraitUrl?.takeIf { it.isNotBlank() },
                )
                targetCharacter to Tag(
                    id = targetId,
                    name = relation.tagName,
                    tagState = tagState(relation.tagState),
                    tagCategory = TagCategory.STORY,
                )
            }.toMap(),
            promise = dto.promise,
            quintessence = dto.quintessences_on_character.map { quintessence(it, registry) },
            portraitDataUrl = dto.portraitUrl?.takeIf { it.isNotBlank() },
        )
    }

    fun campaign(
        dto: CampaignDto,
        registry: IdRegistry,
        favoriteUuids: Set<String> = emptySet(),
    ): Campaign {
        val id = registry.register(dto.id, dto.legacyId)
        val members = dto.userCampaigns_on_campaign.mapNotNull { member -> member.user?.let { user(it, registry) } }
        val gmId = dto.gmId
            ?: dto.userCampaigns_on_campaign
                .firstOrNull { it.role?.name.equals("Game Master", ignoreCase = true) }
                ?.user?.let { registry.intFor(it.id) }
            ?: 0

        return Campaign(
            id = id,
            name = dto.name,
            description = dto.description.orEmpty(),
            characters = dto.characters_via_CharacterCampaign.map { character(it, registry) },
            startDate = dto.startDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            players = members,
            maxPlayerCount = dto.maxPlayerCount.takeIf { it > 0 } ?: 4,
            price = dto.price,
            status = campaignStatus(dto.status?.name),
            gmId = gmId,
            isFavorite = IdRegistry.normalize(dto.id) in favoriteUuids,
        )
    }

    fun theme(dto: ThemeDto, registry: IdRegistry): Theme {
        val id = registry.register(dto.id, dto.legacyId)
        return Theme(
            id = id,
            name = Tag(
                id = id,
                name = dto.name,
                tagState = tagState(dto.nameTagState),
                tagCategory = TagCategory.POWER,
            ),
            group = dto.group.orEmpty(),
            might = might(dto.might),
            description = dto.description.orEmpty(),
            quest = dto.quest.orEmpty(),
            powerTags = dto.powerTags_on_theme.map { tag(it, registry, TagCategory.POWER) },
            weaknessTags = dto.weaknessTags_on_theme.map { tag(it, registry, TagCategory.WEAKNESS) },
            milestoneCount = dto.milestoneCount,
            improveCount = dto.improveCount,
            abandonCount = dto.abandonCount,
            specialImprovements = dto.specialImprovements_on_theme.map { improvement(it, registry) },
        )
    }

    /** A non-persisted theme used when a character has no fellowship theme yet. */
    fun blankTheme(registry: IdRegistry): Theme {
        val id = registry.newTempId()
        return Theme(
            id = id,
            name = Tag(id, "", TagState.UNSELECTED, TagCategory.POWER),
            group = "",
            might = Might.ORIGIN,
            description = "",
            quest = "",
            powerTags = emptyList(),
            weaknessTags = emptyList(),
            milestoneCount = 0,
            improveCount = 0,
            abandonCount = 0,
            specialImprovements = emptyList(),
        )
    }

    fun tag(dto: TagDto, registry: IdRegistry, category: TagCategory): Tag = Tag(
        id = registry.register(dto.id, dto.legacyId),
        name = dto.name,
        tagState = tagState(dto.tagState),
        tagCategory = category,
    )

    fun status(dto: StatusDto, registry: IdRegistry): Status = Status(
        id = registry.register(dto.id, dto.legacyId),
        name = dto.name,
        tagState = tagState(dto.tagState),
        markedValues = dto.markedValues,
    )

    fun quintessence(dto: QuintessenceDto, registry: IdRegistry): Quintessence = Quintessence(
        id = registry.register(dto.id, dto.legacyId),
        name = dto.name,
        description = dto.description.orEmpty(),
        effect = dto.effect.orEmpty(),
    )

    fun improvement(dto: com.example.myttrpgapp.data.remote.dto.ImprovementDto, registry: IdRegistry) =
        SpecialImprovement(
            id = registry.register(dto.id, dto.legacyId),
            name = dto.name,
            description = dto.text,
        )

    fun tagState(value: String?): TagState = when (value?.trim()?.uppercase()) {
        "SELECTED" -> TagState.SELECTED
        "WEAKENED" -> TagState.WEAKENED
        "SCRATCHED" -> TagState.SCRATCHED
        "BURNING" -> TagState.BURNING
        else -> TagState.UNSELECTED
    }

    fun might(value: String?): Might = when (value?.trim()?.uppercase()) {
        "ADVENTURE" -> Might.ADVENTURE
        "GREATNESS" -> Might.GREATNESS
        else -> Might.ORIGIN
    }

    /** Accepts both the old seed names and the Kotlin enum names. */
    fun campaignStatus(value: String?): CampaignStatus = when (value?.trim()?.lowercase()?.replace('_', ' ')) {
        "planned", "looking for players" -> CampaignStatus.LOOKING_FOR_PLAYERS
        "active", "started" -> CampaignStatus.STARTED
        "completed", "finished" -> CampaignStatus.FINISHED
        "cancelled", "canceled", "archived" -> CampaignStatus.CANCELLED
        "paused" -> CampaignStatus.PAUSED
        else -> CampaignStatus.PAUSED
    }

    fun statusName(status: CampaignStatus): String = when (status) {
        CampaignStatus.LOOKING_FOR_PLAYERS -> "Looking for players"
        CampaignStatus.STARTED -> "Started"
        CampaignStatus.FINISHED -> "Finished"
        CampaignStatus.CANCELLED -> "Cancelled"
        CampaignStatus.PAUSED -> "Paused"
    }
}
