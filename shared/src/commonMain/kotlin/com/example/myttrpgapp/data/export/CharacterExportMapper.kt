package com.example.myttrpgapp.data.export

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme

/** Maps the immutable domain model into a serializable, storage-independent DTO. */
internal fun PlayerCharacter.toExportDto(): CharacterExportDto = CharacterExportDto(
    schemaVersion = 1,
    id = id,
    name = name,
    description = description,
    promise = promise,
    hasPortrait = portrait != null,
    status = status.map { it.toDto() },
    themes = themes.map { it.toDto() },
    fellowshipTheme = fellowshipTheme.toDto(),
    storyTags = storyTags.map { it.toDto() },
    backpackTags = backpackTags.map { it.toDto() },
    quintessence = quintessence.map { it.toDto() },
    relationships = relationships.map { (target, tag) ->
        RelationshipExportDto(
            targetId = target.id,
            targetName = target.name,
            tag = tag.toDto(),
        )
    },
)

private fun Status.toDto() = StatusExportDto(
    id = id,
    name = name,
    tagState = tagState.name,
    markedValues = markedValues,
)

private fun Tag.toDto() = TagExportDto(
    id = id,
    name = name,
    tagState = tagState.name,
    tagCategory = tagCategory.name,
)

private fun Theme.toDto() = ThemeExportDto(
    id = id,
    name = name.toDto(),
    group = group,
    might = might.name,
    description = description,
    quest = quest,
    powerTags = powerTags.map { it.toDto() },
    weaknessTags = weaknessTags.map { it.toDto() },
    milestoneCount = milestoneCount,
    improveCount = improveCount,
    abandonCount = abandonCount,
    specialImprovements = specialImprovements.map { it.toDto() },
)

private fun SpecialImprovement.toDto() = SpecialImprovementExportDto(
    id = id,
    name = name,
    description = description,
)

private fun Quintessence.toDto() = QuintessenceExportDto(
    id = id,
    name = name,
    description = description,
    effect = effect,
)
