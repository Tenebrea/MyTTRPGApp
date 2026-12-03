package com.example.myttrpgapp.data.local.snapshot

import com.example.myttrpgapp.data.image.decodeCharacterImage
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.dto.CharacterDto
import com.example.myttrpgapp.data.remote.dto.ThemeDto
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The whole character sheet, persisted as one JSON value.
 *
 * Keeping the aggregate serialized means every child edit moves with the
 * character row and there is only one outbox entry/LWW timestamp to reason
 * about. Child [id]s are local-only; the server never sees them.
 */
@Serializable
data class CharacterSnapshot(
    val name: String = "",
    val description: String = "",
    val promise: Int = 0,
    val portraitDataUrl: String? = null,
    val status: List<StatusSnapshot> = emptyList(),
    val themes: List<ThemeSnapshot> = emptyList(),
    val fellowshipTheme: ThemeSnapshot? = null,
    val storyTags: List<TagSnapshot> = emptyList(),
    val backpackTags: List<TagSnapshot> = emptyList(),
    val quintessence: List<QuintessenceSnapshot> = emptyList(),
    val relationships: List<RelationshipSnapshot> = emptyList(),
)

@Serializable
data class TagSnapshot(
    val id: Int,
    val name: String,
    val tagState: String = TagState.UNSELECTED.name,
)

@Serializable
data class StatusSnapshot(
    val id: Int,
    val name: String,
    val tagState: String = TagState.UNSELECTED.name,
    val markedValues: List<Int> = emptyList(),
)

@Serializable
data class ThemeSnapshot(
    val id: Int,
    val name: String,
    val nameTagState: String = TagState.UNSELECTED.name,
    val group: String = "",
    val might: String = Might.ORIGIN.name,
    val description: String = "",
    val quest: String = "",
    val powerTags: List<TagSnapshot> = emptyList(),
    val weaknessTags: List<TagSnapshot> = emptyList(),
    val milestoneCount: Int = 0,
    val improveCount: Int = 0,
    val abandonCount: Int = 0,
    val specialImprovements: List<ImprovementSnapshot> = emptyList(),
)

@Serializable
data class ImprovementSnapshot(
    val id: Int,
    val name: String,
    val description: String,
)

@Serializable
data class QuintessenceSnapshot(
    val id: Int,
    val name: String,
    val description: String,
    val effect: String,
)

@Serializable
data class RelationshipSnapshot(
    val targetUuid: String = "",
    val targetLocalId: Int,
    val targetName: String = "",
    val targetDescription: String = "",
    val targetPortraitDataUrl: String? = null,
    val tagName: String = "",
    val tagState: String = TagState.UNSELECTED.name,
)

class CharacterSheetCodec(private val json: Json) {

    fun encode(snapshot: CharacterSnapshot): String =
        json.encodeToString(CharacterSnapshot.serializer(), snapshot)

    fun decode(value: String?): CharacterSnapshot {
        if (value.isNullOrBlank()) return CharacterSnapshot()
        return runCatching {
            json.decodeFromString(CharacterSnapshot.serializer(), value)
        }.getOrElse { CharacterSnapshot() }
    }
}

// ---------- domain -> snapshot ----------

fun PlayerCharacter.toSnapshot(registry: IdRegistry): CharacterSnapshot = CharacterSnapshot(
    name = name,
    description = description,
    promise = promise,
    portraitDataUrl = portraitDataUrl,
    status = status.map { it.toStatusSnapshot() },
    themes = themes.map { it.toThemeSnapshot() },
    fellowshipTheme = fellowshipTheme.toThemeSnapshot(),
    storyTags = storyTags.map { it.toTagSnapshot() },
    backpackTags = backpackTags.map { it.toTagSnapshot() },
    quintessence = quintessence.map { it.toQuintessenceSnapshot() },
    relationships = relationships.map { (target, tag) ->
        RelationshipSnapshot(
            targetUuid = registry.uuidFor(target.id).orEmpty(),
            targetLocalId = target.id,
            targetName = target.name,
            targetDescription = target.description,
            targetPortraitDataUrl = target.portraitDataUrl,
            tagName = tag.name,
            tagState = tag.tagState.name,
        )
    },
)

internal fun Status.toStatusSnapshot() = StatusSnapshot(
    id = id,
    name = name,
    tagState = tagState.name,
    markedValues = markedValues,
)

internal fun Tag.toTagSnapshot() = TagSnapshot(id = id, name = name, tagState = tagState.name)

internal fun Theme.toThemeSnapshot() = ThemeSnapshot(
    id = id,
    name = name.name,
    nameTagState = name.tagState.name,
    group = group,
    might = might.name,
    description = description,
    quest = quest,
    powerTags = powerTags.map { it.toTagSnapshot() },
    weaknessTags = weaknessTags.map { it.toTagSnapshot() },
    milestoneCount = milestoneCount,
    improveCount = improveCount,
    abandonCount = abandonCount,
    specialImprovements = specialImprovements.map {
        ImprovementSnapshot(id = it.id, name = it.name, description = it.description)
    },
)

internal fun Quintessence.toQuintessenceSnapshot() = QuintessenceSnapshot(
    id = id,
    name = name,
    description = description,
    effect = effect,
)

// ---------- snapshot -> domain ----------

fun CharacterSnapshot.toDomain(row: com.example.myttrpgapp.data.local.CharacterRow): PlayerCharacter {
    val blank = blankTheme()
    return PlayerCharacter(
        id = row.localId,
        portrait = decodeCharacterImage(row.portraitDataUrl),
        name = name.ifBlank { row.name },
        description = description.ifBlank { row.description },
        status = status.map { it.toDomain() },
        themes = themes.map { it.toDomain() },
        storyTags = storyTags.map { it.toDomain(TagCategory.STORY) },
        backpackTags = backpackTags.map { it.toDomain(TagCategory.BACKPACK) },
        fellowshipTheme = fellowshipTheme?.toDomain() ?: blank,
        relationships = relationships.associate { it.toDomainPair(blank) },
        promise = promise,
        quintessence = quintessence.map { it.toDomain() },
        portraitDataUrl = row.portraitDataUrl,
    )
}

private fun StatusSnapshot.toDomain() = Status(
    id = id,
    name = name,
    tagState = tagStateEnum(tagState),
    markedValues = markedValues,
)

private fun TagSnapshot.toDomain(category: TagCategory) = Tag(
    id = id,
    name = name,
    tagState = tagStateEnum(tagState),
    tagCategory = category,
)

private fun ThemeSnapshot.toDomain(): Theme = Theme(
    id = id,
    name = Tag(id, name, tagStateEnum(nameTagState), TagCategory.POWER),
    group = group,
    might = mightEnum(might),
    description = description,
    quest = quest,
    powerTags = powerTags.map { it.toDomain(TagCategory.POWER) },
    weaknessTags = weaknessTags.map { it.toDomain(TagCategory.WEAKNESS) },
    milestoneCount = milestoneCount,
    improveCount = improveCount,
    abandonCount = abandonCount,
    specialImprovements = specialImprovements.map {
        SpecialImprovement(id = it.id, name = it.name, description = it.description)
    },
)

private fun QuintessenceSnapshot.toDomain() = Quintessence(
    id = id,
    name = name,
    description = description,
    effect = effect,
)

private fun RelationshipSnapshot.toDomainPair(blank: Theme): Pair<PlayerCharacter, Tag> {
    val target = PlayerCharacter(
        id = targetLocalId,
        portrait = decodeCharacterImage(targetPortraitDataUrl),
        name = targetName,
        description = targetDescription,
        status = emptyList(),
        themes = emptyList(),
        storyTags = emptyList(),
        backpackTags = emptyList(),
        fellowshipTheme = blank,
        relationships = emptyMap(),
        promise = 0,
        quintessence = emptyList(),
        portraitDataUrl = targetPortraitDataUrl,
    )
    return target to Tag(
        id = targetLocalId,
        name = tagName,
        tagState = tagStateEnum(tagState),
        tagCategory = TagCategory.STORY,
    )
}

private fun blankTheme(): Theme = Theme(
    id = 0,
    name = Tag(0, "", TagState.UNSELECTED, TagCategory.POWER),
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

// ---------- server DTO -> snapshot ----------

fun CharacterDto.toSnapshot(
    registry: IdRegistry,
    codec: CharacterSheetCodec,
): CharacterSnapshot {
    val base = codec.decode(sheetJson)
    if (!sheetJson.isNullOrBlank()) {
        return base.copy(
            name = name.ifBlank { base.name },
            description = description ?: base.description,
            promise = promise,
            portraitDataUrl = portraitUrl ?: base.portraitDataUrl,
        )
    }

    val themeDtos = themes_on_character
    val fellowship = themeDtos.firstOrNull { it.isFellowship }
    val regularThemes = themeDtos.filterNot { it.isFellowship }

    return base.copy(
        name = name,
        description = description.orEmpty(),
        promise = promise,
        portraitDataUrl = portraitUrl,
        status = statuses_on_character.map {
            StatusSnapshot(
                id = registry.register(it.id, it.legacyId),
                name = it.name,
                tagState = it.tagState,
                markedValues = it.markedValues,
            )
        },
        themes = regularThemes.map { it.toSnapshot(registry) },
        fellowshipTheme = fellowship?.toSnapshot(registry),
        storyTags = tags_on_character.map {
            TagSnapshot(registry.register(it.id, it.legacyId), it.name, it.tagState)
        },
        backpackTags = backpackTags_on_character.map {
            TagSnapshot(registry.register(it.id, it.legacyId), it.name, it.tagState)
        },
        quintessence = quintessences_on_character.map {
            QuintessenceSnapshot(
                id = registry.register(it.id, it.legacyId),
                name = it.name,
                description = it.description.orEmpty(),
                effect = it.effect.orEmpty(),
            )
        },
        relationships = characterRelationships_on_character.mapNotNull { relation ->
            val target = relation.target ?: return@mapNotNull null
            RelationshipSnapshot(
                targetUuid = IdRegistry.normalize(target.id),
                targetLocalId = registry.register(target.id, target.legacyId),
                targetName = target.name,
                targetDescription = target.description.orEmpty(),
                targetPortraitDataUrl = target.portraitUrl,
                tagName = relation.tagName,
                tagState = relation.tagState,
            )
        },
    )
}

private fun ThemeDto.toSnapshot(registry: IdRegistry): ThemeSnapshot {
    val themeId = registry.register(id, legacyId)
    return ThemeSnapshot(
        id = themeId,
        name = name,
        nameTagState = nameTagState,
        group = group.orEmpty(),
        might = might,
        description = description.orEmpty(),
        quest = quest.orEmpty(),
        powerTags = powerTags_on_theme.map {
            TagSnapshot(registry.register(it.id, it.legacyId), it.name, it.tagState)
        },
        weaknessTags = weaknessTags_on_theme.map {
            TagSnapshot(registry.register(it.id, it.legacyId), it.name, it.tagState)
        },
        milestoneCount = milestoneCount,
        improveCount = improveCount,
        abandonCount = abandonCount,
        specialImprovements = specialImprovements_on_theme.map {
            ImprovementSnapshot(
                id = registry.register(it.id, it.legacyId),
                name = it.name,
                description = it.text,
            )
        },
    )
}

private fun tagStateEnum(value: String?): TagState = runCatching {
    TagState.valueOf(value.orEmpty().uppercase())
}.getOrElse { TagState.UNSELECTED }

private fun mightEnum(value: String?): Might = runCatching {
    Might.valueOf(value.orEmpty().uppercase())
}.getOrElse { Might.ORIGIN }
