package com.example.myttrpgapp.data.export

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

private const val CHARACTER_TYPE = "litm-character"
private const val FELLOWSHIP_TYPE = "litm-fellowship-themecard"
private const val BACKPACK_TYPE = "backpack"
private const val THEMEBOOK_TYPE = "themebook"
private const val QUINTESSENCE_TYPE = "quintessence"
private const val ID_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

/** Maps the app's domain model to a Foundry `litm-character` Actor. */
internal fun PlayerCharacter.toFoundryActorDto(): FoundryActorDto {
    val portrait = portraitDataUrl?.takeIf { it.isNotBlank() } ?: DEFAULT_PORTRAIT
    val timestamp = currentTimeMillis()

    return FoundryActorDto(
        name = name,
        type = CHARACTER_TYPE,
        prototypeToken = FoundryPrototypeTokenDto(
            name = name,
            texture = FoundryTokenTextureDto(src = portrait),
        ),
        img = portrait,
        system = buildJsonObject {
            put("biography", "")
            put("editMode", false)
            put("shortDescription", description)
            put("customFontColor", "")
            put("floatingTagsAndStatusesEditable", false)
            putJsonArray("floatingTagsAndStatuses") {
                status.forEach { add(it.toFloatingEntry(isStatus = true)) }
                storyTags.forEach { add(it.toFloatingEntry(isStatus = false)) }
            }
            put("promises", promise)
            putJsonArray("cardLayout") {}
            put("notes", "")
            put("actorSharedSingleThemecardId", "")
            putJsonArray("fellowships") {
                relationships.forEach { (target, tag) ->
                    addJsonObject {
                        put("companion", target.name)
                        put("relationshipTag", tag.name)
                        put("selected", tag.tagState == TagState.SELECTED || tag.tagState == TagState.WEAKENED)
                        put("scratched", tag.tagState == TagState.SCRATCHED)
                    }
                }
            }
        },
        items = buildList {
            add(toBackpackItem(timestamp))
            themes.forEach { add(it.toThemebookItem(timestamp)) }
            quintessence.forEach { add(it.toQuintessenceItem(timestamp)) }
        },
        flags = buildJsonObject {
            putJsonObject("myttrpgapp") {
                put("characterId", id)
                putJsonArray("statusStates") { addNamedTagStates(status.map { it.name to it.tagState }) }
                putJsonArray("storyTagStates") { addNamedTagStates(storyTags.map { it.name to it.tagState }) }
                putJsonArray("backpackTagStates") { addNamedTagStates(backpackTags.map { it.name to it.tagState }) }
            }
        },
        _stats = foundryStats(timestamp),
    )
}

/** Fellowship themecards live in their own Foundry Actor document. */
internal fun Theme.toFoundryFellowshipActorDto(): FoundryActorDto {
    val actorName = name.name.ifBlank { "Fellowship" }
    val timestamp = currentTimeMillis()

    return FoundryActorDto(
        name = actorName,
        type = FELLOWSHIP_TYPE,
        prototypeToken = FoundryPrototypeTokenDto(
            name = actorName,
            texture = FoundryTokenTextureDto(src = THEMATIC_IMG),
        ),
        img = THEMATIC_IMG,
        system = buildJsonObject {
            put("biography", "")
            put("editMode", false)
            put("shortDescription", description)
            put("customFontColor", "")
            put("floatingTagsAndStatusesEditable", false)
            putJsonArray("floatingTagsAndStatuses") {}
            put("notes", "")
            put("type", might.toFoundryMight())
            put("quest", quest)
            put("abandon", abandonCount)
            put("improve", improveCount)
            put("milestone", milestoneCount)
            addLegacyTagFields(this)
            putJsonArray("specialImprovements") { addSpecialImprovements(specialImprovements) }
            putJsonArray("powertags") { powerTags.forEach { add(it.toPowerTag()) } }
            putJsonArray("weaknesstags") { weaknessTags.forEach { add(it.toPowerTag()) } }
        },
        flags = themeFlags(),
        _stats = foundryStats(timestamp),
    )
}

private fun PlayerCharacter.toBackpackItem(timestamp: Long): FoundryItemDto = FoundryItemDto(
    name = "Backpack",
    type = BACKPACK_TYPE,
    img = BACKPACK_IMG,
    _id = foundryId(BACKPACK_TYPE, id, "backpack"),
    system = buildJsonObject {
        put("description", "")
        putJsonArray("items") {
            backpackTags.forEach { tag ->
                addJsonObject {
                    put("name", tag.name)
                    val flags = tag.tagState.toFoundryFlags()
                    put("selected", flags.selected)
                    put("burned", flags.burned)
                    put("toBurn", flags.toBurn)
                    put("planned", false)
                    put("expiring", false)
                    put("expired", false)
                }
            }
        }
    },
    flags = buildJsonObject {
        putJsonObject("mist") { put("autoAdded", true) }
        putJsonObject("myttrpgapp") {
            putJsonArray("backpackTagStates") { addNamedTagStates(backpackTags.map { it.name to it.tagState }) }
        }
    },
    _stats = foundryStats(timestamp),
)

private fun Theme.toThemebookItem(timestamp: Long): FoundryItemDto {
    val mightType = might.toFoundryMight()
    return FoundryItemDto(
        name = name.name.ifBlank { "Theme" },
        type = THEMEBOOK_TYPE,
        img = THEMATIC_IMG,
        _id = foundryId(THEMEBOOK_TYPE, id, name.name),
        system = buildJsonObject {
            put("description", description)
            put("abandon", abandonCount)
            put("improve", improveCount)
            put("milestone", milestoneCount)
            addLegacyTagFields(this)
            putJsonArray("specialImprovements") { addSpecialImprovements(specialImprovements) }
            put("type", mightType)
            put("color", mightType)
            put("tabCategory", "main")
            putJsonObject("options") { put("isStoryTheme", false) }
            putJsonArray("powertags") { powerTags.forEach { add(it.toPowerTag()) } }
            putJsonArray("weaknesstags") { weaknessTags.forEach { add(it.toPowerTag()) } }
            put("quest", quest)
        },
        flags = themeFlags(),
        _stats = foundryStats(timestamp),
    )
}

private fun Quintessence.toQuintessenceItem(timestamp: Long): FoundryItemDto = FoundryItemDto(
    name = name.ifBlank { "Quintessence" },
    type = QUINTESSENCE_TYPE,
    img = QUINTESSENCE_IMG,
    _id = foundryId(QUINTESSENCE_TYPE, id, name),
    system = buildJsonObject {
        val sections = listOf(description, effect).filter { it.isNotBlank() }
        put("description", sections.joinToString("\n\n"))
    },
    flags = buildJsonObject {
        putJsonObject("myttrpgapp") {
            put("quintessenceId", id)
            put("effect", effect)
        }
    },
    _stats = foundryStats(timestamp),
)

private fun Theme.themeFlags(): JsonObject = buildJsonObject {
    putJsonObject("myttrpgapp") {
        put("themeId", id)
        put("group", group)
        put("nameTagState", name.tagState.name)
    }
}

private fun Status.toFloatingEntry(isStatus: Boolean): JsonObject = buildJsonObject {
    put("name", name)
    val highestMark = markedValues.filter { it in 1..6 }.maxOrNull() ?: 0
    put("value", highestMark)
    put("isStatus", isStatus)
    val flags = tagState.toFoundryFlags()
    put("burned", flags.burned)
    put("toBurn", flags.toBurn)
    put("selected", flags.selected)
    put("positive", !(isStatus && tagState == TagState.WEAKENED))
    putJsonArray("markings") {
        repeat(6) { index -> add(index + 1 in markedValues) }
    }
    put("might", 0)
    put("mightIcon", "adventure")
}

private fun Tag.toFloatingEntry(isStatus: Boolean): JsonObject = buildJsonObject {
    put("name", name)
    put("value", 0)
    put("isStatus", isStatus)
    val flags = tagState.toFoundryFlags()
    put("burned", flags.burned)
    put("toBurn", flags.toBurn)
    put("selected", flags.selected)
    put("positive", true)
    putJsonArray("markings") { repeat(6) { add(false) } }
    put("might", 0)
    put("mightIcon", "adventure")
}

private fun Tag.toPowerTag(): JsonObject = buildJsonObject {
    put("name", name)
    put("question", "")
    val flags = tagState.toFoundryFlags()
    put("burned", flags.burned)
    put("toBurn", flags.toBurn)
    put("planned", false)
    put("selected", flags.selected)
    put("expiring", false)
    put("expired", false)
}

private fun JsonArrayBuilder.addNamedTagStates(entries: List<Pair<String, TagState>>) {
    entries.forEach { (name, state) ->
        addJsonObject {
            put("name", name)
            put("tagState", state.name)
        }
    }
}

private fun JsonArrayBuilder.addSpecialImprovements(improvements: List<SpecialImprovement>) {
    val count = maxOf(5, improvements.size)
    repeat(count) { index ->
        val improvement = improvements.getOrNull(index)
        addJsonObject {
            put("name", improvement?.name.orEmpty())
            put("active", improvement?.name?.isNotBlank() == true)
            put("description", improvement?.description.orEmpty())
        }
    }
}

private fun addLegacyTagFields(builder: JsonObjectBuilder) {
    repeat(10) { index ->
        builder.putJsonObject("powertag${index + 1}") { putLegacyTagFields() }
    }
    repeat(4) { index ->
        builder.putJsonObject("weaknesstag${index + 1}") { putLegacyTagFields() }
    }
}

private fun JsonObjectBuilder.putLegacyTagFields() {
    put("burned", false)
    put("toBurn", false)
    put("planned", false)
    put("selected", false)
    put("question", "")
}

private data class FoundryTagFlags(
    val selected: Boolean,
    val burned: Boolean,
    val toBurn: Boolean,
)

private fun TagState.toFoundryFlags(): FoundryTagFlags = when (this) {
    TagState.UNSELECTED -> FoundryTagFlags(false, false, false)
    TagState.SELECTED -> FoundryTagFlags(true, false, false)
    TagState.WEAKENED -> FoundryTagFlags(true, false, false)
    TagState.SCRATCHED -> FoundryTagFlags(false, true, false)
    TagState.BURNING -> FoundryTagFlags(false, true, true)
}

private fun Might.toFoundryMight(): String = when (this) {
    Might.ORIGIN -> "litm-origin"
    Might.ADVENTURE -> "litm-adventure"
    Might.GREATNESS -> "litm-greatness"
}

private fun foundryStats(timestamp: Long): FoundryStatsDto = FoundryStatsDto(
    createdTime = timestamp,
    modifiedTime = timestamp,
)

internal expect fun currentTimeMillis(): Long

/** Stable 16-character alphanumeric Foundry-style ID derived from the app's IDs. */
private fun foundryId(prefix: String, id: Int, name: String): String {
    val seed = "$prefix:$id:${name.trim()}"
    return (0 until 4).joinToString("") { index ->
        val hash = fnv1a("$seed:$index") and 0xFFFF
        toBase62(hash.toLong()).padStart(4, '0')
    }
}

private fun fnv1a(value: String): Int {
    var hash = 0x811c9dc5.toInt()
    for (character in value) {
        hash = hash xor character.code
        hash *= 0x01000193
    }
    return hash
}

private fun toBase62(value: Long): String {
    if (value == 0L) return "0"
    var remaining = value
    val result = StringBuilder()
    while (remaining > 0) {
        result.append(ID_ALPHABET[(remaining % 62).toInt()])
        remaining /= 62
    }
    return result.reverse().toString()
}
