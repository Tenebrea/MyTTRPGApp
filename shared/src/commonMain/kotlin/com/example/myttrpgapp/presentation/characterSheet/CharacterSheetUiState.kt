package com.example.myttrpgapp.presentation.characterSheet

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme

data class RollOutcome(
    val die1: Int,
    val die2: Int,
    val modifier: Int,
    val total: Int
)

data class CharacterSheetUiState(
    val character: PlayerCharacter = PlayerCharacter(
        id = 0,
        name = "",
        description = "",
        status = emptyList(),
        themes = emptyList(),
        storyTags = emptyList(),
        backpackTags = emptyList(),
        fellowshipTheme = Theme(
            id = 0,
            name = Tag(
                id = 0,
                name = "",
                tagState = TagState.UNSELECTED,
                tagCategory = TagCategory.POWER
            ),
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
        ),
        relationships = emptyMap(),
        promise = 0,
        quintessence = emptyList(),
        portrait = null
    ),
    val isDiceRollDialogOpen: Boolean = false,
    val selectedHelpfulTags: Set<Tag> = emptySet(),
    val selectedWeakeningTags: Set<Tag> = emptySet(),
    val selectedHelpfulStatuses: Set<Status> = emptySet(),
    val selectedWeakeningStatuses: Set<Status> = emptySet(),
    /** Tags selected to burn for the current roll; they become BURNING after rolling. */
    val burningTags: Set<Tag> = emptySet(),
    val mightDifference: Int = 0,
    val customModifier: Int = 0,
    val rollOutcome: RollOutcome? = null,
    val editingThemeId: Int? = null,
) {
    val allThemes: List<Theme>
        get() = (listOf(character.fellowshipTheme) + character.themes).distinctBy { it.id }

    /** Every taggable element on the sheet, including theme names. */
    val allTags: List<Tag>
        get() = (allThemes.flatMap { listOf(it.name) + it.powerTags + it.weaknessTags } +
            character.storyTags + character.backpackTags).distinctBy { it.id }

    val editingTheme: Theme?
        get() = allThemes.firstOrNull { it.id == editingThemeId }

    val isEditingFellowshipTheme: Boolean
        get() = editingThemeId == character.fellowshipTheme.id

    val totalModifier: Int
        get() {
            val helpfulTagsMod =
                (selectedHelpfulTags - burningTags).size + burningTags.size * BURNED_TAG_MODIFIER
            val weakeningTagsMod = selectedWeakeningTags.size
            val helpfulStatusMod = selectedHelpfulStatuses.sumOf { it.markedValues.maxOrNull() ?: 1 }
            val weakeningStatusMod = selectedWeakeningStatuses.sumOf { it.markedValues.maxOrNull() ?: 1 }
            return helpfulTagsMod - weakeningTagsMod + helpfulStatusMod - weakeningStatusMod + mightDifference + customModifier
        }

    private companion object {
        const val BURNED_TAG_MODIFIER = 3
    }
}
