package com.example.myttrpgapp.data.export

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertTrue

class CharacterExportMapperTest {

    @Test
    fun `character export contains all sheet sections as serializable data`() {
        val character = PlayerCharacter(
            id = 7,
            portrait = null,
            name = "Hero",
            description = "A brave adventurer",
            promise = 2,
            fellowshipTheme = theme(1, "Fellowship", Might.ORIGIN),
            themes = listOf(theme(2, "Firestarter", Might.ADVENTURE)),
            storyTags = listOf(Tag(8, "Marked", TagState.SELECTED, TagCategory.STORY)),
            backpackTags = listOf(Tag(9, "Rope", TagState.UNSELECTED, TagCategory.BACKPACK)),
            status = listOf(Status(10, "Wounded", TagState.SELECTED, listOf(1, 2))),
            relationships = emptyMap(),
            quintessence = emptyList(),
        )

        val json = Json.encodeToString(
            CharacterExportDto.serializer(),
            character.toExportDto(),
        )

        assertTrue("\"schemaVersion\":1" in json)
        assertTrue("\"name\":\"Hero\"" in json)
        assertTrue("\"hasPortrait\":false" in json)
        assertTrue("\"might\":\"ADVENTURE\"" in json)
        assertTrue("\"tagState\":\"SELECTED\"" in json)
        assertTrue("Fireball" in json)
        assertTrue("\"storyTags\"" in json)
        assertTrue("\"backpackTags\"" in json)
        assertTrue("\"quintessence\"" in json)
    }

    private fun theme(id: Int, name: String, might: Might) = Theme(
        id = id,
        name = Tag(id, name, TagState.UNSELECTED, TagCategory.POWER),
        group = "Test group",
        might = might,
        description = "Description",
        quest = "Quest",
        powerTags = listOf(Tag(id + 100, "Fireball", TagState.UNSELECTED, TagCategory.POWER)),
        weaknessTags = emptyList(),
        milestoneCount = 1,
        improveCount = 0,
        abandonCount = 0,
        specialImprovements = emptyList(),
    )
}
