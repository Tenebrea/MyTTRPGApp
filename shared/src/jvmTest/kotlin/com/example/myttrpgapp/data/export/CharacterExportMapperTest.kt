package com.example.myttrpgapp.data.export

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CharacterExportMapperTest {

    private val json = Json

    @Test
    fun `character export has Foundry actor structure and mappings`() {
        val character = testCharacter()
        val root = encode(character.toFoundryActorDto())

        assertEquals("litm-character", root.text("type"))
        assertEquals("Hero", root.text("name"))
        assertEquals("Hero", root.obj("prototypeToken").text("name"))
        assertEquals(DEFAULT_PORTRAIT, root.text("img"))
        assertEquals(DEFAULT_PORTRAIT, root.obj("prototypeToken").obj("texture").text("src"))

        val system = root.obj("system")
        assertEquals("A brave adventurer", system.text("shortDescription"))
        assertEquals(2, system.number("promises"))
        assertEquals("", system.text("actorSharedSingleThemecardId"))
        val fellowship = system.array("fellowships").single().jsonObject
        assertEquals("Companion", fellowship.text("companion"))
        assertEquals("Ally", fellowship.text("relationshipTag"))

        val floating = system.array("floatingTagsAndStatuses").map { it.jsonObject }
        val weakened = floating.single { it.text("name") == "Weakened" }
        assertEquals(true, weakened.bool("isStatus"))
        assertEquals(false, weakened.bool("positive"))
        assertEquals(3, weakened.number("value"))
        assertEquals(
            listOf(true, false, true, false, false, false),
            weakened.array("markings").map { it.jsonPrimitive.boolean },
        )

        val wounded = floating.single { it.text("name") == "Wounded" }
        assertEquals(true, wounded.bool("isStatus"))
        assertEquals(true, wounded.bool("positive"))

        val storyTag = floating.single { it.text("name") == "Marked" }
        assertEquals(false, storyTag.bool("isStatus"))
        assertEquals(true, storyTag.bool("selected"))

        val items = root.array("items").map { it.jsonObject }
        val backpack = items.single { it.text("type") == "backpack" }
        val backpackTags = backpack.obj("system").array("items").map { it.jsonObject }
        assertEquals(listOf("Rope"), backpackTags.map { it.text("name") })
        assertEquals(true, backpack.obj("flags").obj("mist").bool("autoAdded"))

        val themebook = items.single { it.text("type") == "themebook" }
        val themeSystem = themebook.obj("system")
        assertEquals("Firestarter", themebook.text("name"))
        assertEquals("litm-adventure", themeSystem.text("type"))
        assertEquals("litm-adventure", themeSystem.text("color"))
        assertEquals("Quest", themeSystem.text("quest"))
        assertEquals(1, themeSystem.number("milestone"))
        assertEquals("Test group", themebook.obj("flags").obj("myttrpgapp").text("group"))
        assertEquals(listOf("Fireball"), themeSystem.array("powertags").map { it.jsonObject.text("name") })
        assertEquals(10, themeSystem.keys.count { it.startsWith("powertag") && it != "powertags" })
        assertEquals(4, themeSystem.keys.count { it.startsWith("weaknesstag") && it != "weaknesstags" })

        val quintessence = items.single { it.text("type") == "quintessence" }
        val description = quintessence.obj("system").text("description")
        assertTrue(description.contains("A fragment of power"))
        assertTrue(description.contains("Effect text"))
        assertTrue(description.contains("\n"))
        assertEquals("Effect text", quintessence.obj("flags").obj("myttrpgapp").text("effect"))

        assertTrue(items.all { Regex("[A-Za-z0-9]{16}").matches(it.text("_id")) })
    }

    @Test
    fun `filename sanitizer keeps unicode letters`() {
        assertEquals("Деррил", sanitizeExportFileName("  Деррил!  "))
    }

    @Test
    fun `fellowship export is a standalone themecard actor`() {
        val root = encode(theme(1, "Fellowship", Might.ADVENTURE).toFoundryFellowshipActorDto())

        assertEquals("litm-fellowship-themecard", root.text("type"))
        assertEquals("Fellowship", root.text("name"))
        assertTrue(root.array("items").isEmpty())

        val system = root.obj("system")
        assertEquals("Description", system.text("shortDescription"))
        assertEquals("Quest", system.text("quest"))
        assertEquals("litm-adventure", system.text("type"))
        assertEquals(listOf("Fireball"), system.array("powertags").map { it.jsonObject.text("name") })
        assertNull(system["actorSharedSingleThemecardId"])
        assertEquals("Test group", root.obj("flags").obj("myttrpgapp").text("group"))
    }

    private fun encode(dto: FoundryActorDto): JsonObject =
        Json.parseToJsonElement(foundryExportJson.encodeToString(FoundryActorDto.serializer(), dto)).jsonObject

    private fun testCharacter() = PlayerCharacter(
        id = 7,
        portrait = null,
        name = "Hero",
        description = "A brave adventurer",
        promise = 2,
        fellowshipTheme = theme(1, "Fellowship", Might.ORIGIN),
        themes = listOf(theme(2, "Firestarter", Might.ADVENTURE)),
        storyTags = listOf(Tag(8, "Marked", TagState.SELECTED, TagCategory.STORY)),
        backpackTags = listOf(Tag(9, "Rope", TagState.UNSELECTED, TagCategory.BACKPACK)),
        status = listOf(
            Status(10, "Wounded", TagState.SELECTED, listOf(1, 2)),
            Status(11, "Weakened", TagState.WEAKENED, listOf(1, 3)),
        ),
        relationships = mapOf(
            Tag(12, "Ally", TagState.UNSELECTED, TagCategory.STORY) to
                PlayerCharacter(
                    id = 13,
                    portrait = null,
                    name = "Companion",
                    description = "",
                    status = emptyList(),
                    themes = emptyList(),
                    storyTags = emptyList(),
                    backpackTags = emptyList(),
                    fellowshipTheme = theme(99, "Fellowship", Might.ORIGIN),
                    relationships = emptyMap(),
                    promise = 0,
                    quintessence = emptyList(),
                ),
        ).map { (tag, target) -> target to tag }.toMap(),
        quintessence = listOf(
            Quintessence(14, "Spark", "A fragment of power", "Effect text"),
        ),
    )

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
        specialImprovements = listOf(SpecialImprovement(id + 200, "Extra", "Improvement")),
    )

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.contentOrNull ?: ""
    private fun JsonObject.number(key: String): Int = getValue(key).jsonPrimitive.int
    private fun JsonObject.bool(key: String): Boolean = getValue(key).jsonPrimitive.boolean
    private fun JsonObject.obj(key: String): JsonObject = getValue(key).jsonObject
    private fun JsonObject.array(key: String) = getValue(key).jsonArray
}
