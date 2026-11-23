package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.mapper.DomainMappers
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectClient
import com.example.myttrpgapp.data.remote.dto.CharacterDto
import com.example.myttrpgapp.data.remote.dto.UserDto
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.CharacterRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class CharacterRepositoryImpl(
    private val dataConnect: DataConnectClient,
    private val json: Json,
    private val registry: IdRegistry,
) : CharacterRepository {

    private val _characters = MutableStateFlow<List<PlayerCharacter>>(emptyList())
    override val characters: StateFlow<List<PlayerCharacter>> = _characters.asStateFlow()

    override suspend fun refresh(): Result<Unit> = runCatching {
        val data = dataConnect.executeQuery("ListMyCharacters")
        val user = json.decodeOrNull(data["user"], UserDto.serializer())
        _characters.value = user?.characters_on_user.orEmpty().map { DomainMappers.character(it, registry) }
        Unit
    }.mapDataError()

    override suspend fun getCharacter(id: Int): Result<PlayerCharacter?> = runCatching {
        val uuid = registry.uuidFor(id) ?: return@runCatching null
        val dto = readCharacter(uuid) ?: return@runCatching null
        val character = DomainMappers.character(dto, registry)
        val current = _characters.value.toMutableList()
        val index = current.indexOfFirst { it.id == character.id }
        if (index >= 0) current[index] = character else current += character
        _characters.value = current
        character
    }.mapDataError()

    override suspend fun createCharacter(name: String, description: String): Result<Int> = runCatching {
        val uuid = Ids.uuid()
        dataConnect.executeMutation(
            operationName = "CreateCharacter",
            variables = buildJsonObject {
                put("id", uuid)
                put("name", name)
                put("description", description.ifBlank { null })
            },
        )
        val dto = readCharacter(uuid) ?: throw AppException.NotFound("Character")
        val character = DomainMappers.character(dto, registry)
        _characters.value = _characters.value + character
        character.id
    }.mapDataError()

    override suspend fun deleteCharacter(id: Int): Result<Unit> = runCatching {
        val uuid = registry.requireUuid(id)
        dataConnect.executeMutation("DeleteCharacter", uuidVar("id", uuid))
        _characters.value = _characters.value.filterNot { it.id == id }
        Unit
    }.mapDataError()

    override suspend fun saveCharacter(character: PlayerCharacter): Result<Unit> = runCatching {
        val characterUuid = registry.requireUuid(character.id)
        dataConnect.executeMutation(
            operationName = "UpdateCharacter",
            variables = buildJsonObject {
                put("id", characterUuid)
                put("name", character.name)
                put("description", character.description.ifBlank { null })
                put("promise", character.promise)
                put("portraitUrl", character.portraitDataUrl)
            },
        )

        character.status.forEach { writeStatus(it, characterUuid) }
        character.storyTags.forEach { writeTag(it, characterUuid) }
        character.backpackTags.forEach { writeTag(it, characterUuid) }
        character.quintessence.forEach { writeQuintessence(it, characterUuid) }

        (character.themes + character.fellowshipTheme)
            .distinctBy { it.id }
            .forEach { theme ->
                val themeUuid = writeTheme(theme, characterUuid, theme.id == character.fellowshipTheme.id)
                theme.powerTags.forEach { writeThemeTag(it, themeUuid) }
                theme.weaknessTags.forEach { writeThemeTag(it, themeUuid) }
                theme.specialImprovements.forEach { writeImprovement(it, themeUuid) }
            }

        character.relationships.forEach { (target, tag) -> writeRelationship(characterUuid, target, tag) }

        // Read back so newly inserted rows get their server-assigned legacy ids.
        getCharacter(character.id).getOrThrow()
        Unit
    }.mapDataError()

    override suspend fun addTag(characterId: Int, name: String, category: TagCategory): Result<Int> = runCatching {
        val characterUuid = registry.requireUuid(characterId)
        val newUuid = Ids.uuid()
        registry.registerParent(newUuid, characterUuid)
        val operation = if (category == TagCategory.BACKPACK) "CreateBackpackTag" else "CreateTag"
        dataConnect.executeMutation(
            operationName = operation,
            variables = buildJsonObject {
                put("id", newUuid)
                put("characterId", characterUuid)
                put("name", name)
                put("tagState", "UNSELECTED")
            },
        )
        createdRowId(newUuid)
    }.mapDataError()

    override suspend fun updateTag(tag: Tag): Result<Unit> = runCatching {
        val uuid = registry.requireUuid(tag.id)
        val operation = if (tag.tagCategory == TagCategory.BACKPACK) "UpdateBackpackTag" else "UpdateTag"
        dataConnect.executeMutation(
            operationName = operation,
            variables = buildJsonObject {
                put("id", uuid)
                put("name", tag.name)
                put("tagState", tag.tagState.name)
            },
        )
        Unit
    }.mapDataError()

    override suspend fun removeTag(tag: Tag): Result<Unit> = runCatching {
        val uuid = registry.requireUuid(tag.id)
        val operation = if (tag.tagCategory == TagCategory.BACKPACK) "DeleteBackpackTag" else "DeleteTag"
        dataConnect.executeMutation(operation, uuidVar("id", uuid))
        Unit
    }.mapDataError()

    override suspend fun addStatus(characterId: Int, name: String): Result<Int> = runCatching {
        val characterUuid = registry.requireUuid(characterId)
        val newUuid = Ids.uuid()
        registry.registerParent(newUuid, characterUuid)
        dataConnect.executeMutation(
            operationName = "CreateStatus",
            variables = buildJsonObject {
                put("id", newUuid)
                put("characterId", characterUuid)
                put("name", name)
                put("tagState", "UNSELECTED")
                put("markedValues", buildJsonArray { })
            },
        )
        createdRowId(newUuid)
    }.mapDataError()

    override suspend fun updateStatus(status: Status): Result<Unit> = runCatching {
        dataConnect.executeMutation(
            operationName = "UpdateStatus",
            variables = buildJsonObject {
                put("id", registry.requireUuid(status.id))
                put("name", status.name)
                put("tagState", status.tagState.name)
                put("markedValues", buildJsonArray { status.markedValues.forEach { add(it) } })
            },
        )
        Unit
    }.mapDataError()

    override suspend fun removeStatus(status: Status): Result<Unit> = runCatching {
        dataConnect.executeMutation("DeleteStatus", uuidVar("id", registry.requireUuid(status.id)))
        Unit
    }.mapDataError()

    override suspend fun addTheme(
        characterId: Int,
        name: String,
        group: String,
        quest: String,
    ): Result<Int> = runCatching {
        val characterUuid = registry.requireUuid(characterId)
        val newUuid = Ids.uuid()
        registry.registerParent(newUuid, characterUuid)
        dataConnect.executeMutation(
            operationName = "CreateTheme",
            variables = buildJsonObject {
                put("id", newUuid)
                put("characterId", characterUuid)
                put("name", name)
                put("category", "THEME")
                put("nameTagState", TagState.UNSELECTED.name)
                put("group", group)
                put("might", "ORIGIN")
                put("quest", quest)
                put("isFellowship", false)
            },
        )
        createdRowId(newUuid)
    }.mapDataError()

    override suspend fun updateTheme(theme: Theme): Result<Unit> = runCatching {
        val owningCharacter = _characters.value.firstOrNull { character ->
            character.fellowshipTheme.id == theme.id || character.themes.any { it.id == theme.id }
        }
        val themeUuid = registry.uuidFor(theme.id)
        val characterUuid = themeUuid?.let(registry::characterUuidFor)
            ?: owningCharacter?.id?.let(registry::uuidFor)
            ?: throw AppException.NotFound("Theme")
        val isFellowship = owningCharacter?.fellowshipTheme?.id == theme.id
        writeTheme(theme, characterUuid, isFellowship)
        if (themeUuid == null) createdRowId(characterUuid)
        Unit
    }.mapDataError()

    override suspend fun removeTheme(theme: Theme): Result<Unit> = runCatching {
        dataConnect.executeMutation("DeleteTheme", uuidVar("id", registry.requireUuid(theme.id)))
        Unit
    }.mapDataError()

    override suspend fun addPowerTag(themeId: Int, name: String): Result<Int> =
        addThemeTag(themeId, name, TagCategory.POWER)

    override suspend fun addWeaknessTag(themeId: Int, name: String): Result<Int> =
        addThemeTag(themeId, name, TagCategory.WEAKNESS)

    override suspend fun addSpecialImprovement(
        themeId: Int,
        name: String,
        description: String,
    ): Result<Int> = runCatching {
        val themeUuid = registry.requireUuid(themeId)
        val newUuid = Ids.uuid()
        registry.registerParent(newUuid, themeUuid)
        dataConnect.executeMutation(
            operationName = "CreateSpecialImprovement",
            variables = buildJsonObject {
                put("id", newUuid)
                put("themeId", themeUuid)
                put("name", name)
                put("text", description)
            },
        )
        createdRowId(newUuid)
    }.mapDataError()

    override suspend fun removeTagFromTheme(tag: Tag): Result<Unit> = runCatching {
        val operation = if (tag.tagCategory == TagCategory.POWER) "DeletePowerTag" else "DeleteWeaknessTag"
        dataConnect.executeMutation(operation, uuidVar("id", registry.requireUuid(tag.id)))
        Unit
    }.mapDataError()

    override suspend fun removeImprovement(improvementId: Int): Result<Unit> = runCatching {
        dataConnect.executeMutation(
            "DeleteSpecialImprovement",
            uuidVar("id", registry.requireUuid(improvementId)),
        )
        Unit
    }.mapDataError()

    override suspend fun addQuintessence(characterId: Int): Result<Int> = runCatching {
        val characterUuid = registry.requireUuid(characterId)
        val newUuid = Ids.uuid()
        registry.registerParent(newUuid, characterUuid)
        dataConnect.executeMutation(
            operationName = "CreateQuintessence",
            variables = buildJsonObject {
                put("id", newUuid)
                put("characterId", characterUuid)
                put("name", "")
            },
        )
        createdRowId(newUuid)
    }.mapDataError()

    override suspend fun updateQuintessence(quintessence: Quintessence): Result<Unit> = runCatching {
        writeQuintessence(quintessence, registry.characterUuidFor(registry.requireUuid(quintessence.id)) ?: "")
        Unit
    }.mapDataError()

    override suspend fun removeQuintessence(quintessence: Quintessence): Result<Unit> = runCatching {
        dataConnect.executeMutation(
            "DeleteQuintessence",
            uuidVar("id", registry.requireUuid(quintessence.id)),
        )
        Unit
    }.mapDataError()

    // ---------- helpers ----------

    private suspend fun readCharacter(characterUuid: String): CharacterDto? {
        val data = dataConnect.executeQuery(
            operationName = "GetMyCharacter",
            variables = buildJsonObject { put("characterId", characterUuid) },
        )
        val user = json.decodeOrNull(data["user"], UserDto.serializer()) ?: return null
        return user.characters_on_user.firstOrNull {
            IdRegistry.normalize(it.id) == IdRegistry.normalize(characterUuid)
        }
    }

    /** Re-reads the owning character and returns the real domain id of a new row. */
    private suspend fun createdRowId(rowUuid: String): Int {
        val characterUuid = registry.characterUuidFor(rowUuid)
        if (characterUuid != null) {
            readCharacter(characterUuid)?.let { DomainMappers.character(it, registry) }
        }
        return registry.intFor(rowUuid) ?: registry.register(rowUuid, null)
    }

    private suspend fun addThemeTag(themeId: Int, name: String, category: TagCategory): Result<Int> = runCatching {
        val themeUuid = registry.requireUuid(themeId)
        val newUuid = Ids.uuid()
        registry.registerParent(newUuid, themeUuid)
        val operation = if (category == TagCategory.POWER) "CreatePowerTag" else "CreateWeaknessTag"
        dataConnect.executeMutation(
            operationName = operation,
            variables = buildJsonObject {
                put("id", newUuid)
                put("themeId", themeUuid)
                put("name", name)
                put("tagState", "UNSELECTED")
            },
        )
        createdRowId(newUuid)
    }.mapDataError()

    private suspend fun writeTag(tag: Tag, characterUuid: String) {
        val uuid = registry.uuidFor(tag.id)
        if (uuid == null) {
            val newUuid = Ids.uuid()
            registry.registerParent(newUuid, characterUuid)
            val operation = if (tag.tagCategory == TagCategory.BACKPACK) "CreateBackpackTag" else "CreateTag"
            dataConnect.executeMutation(
                operationName = operation,
                variables = buildJsonObject {
                    put("id", newUuid)
                    put("characterId", characterUuid)
                    put("name", tag.name)
                    put("tagState", tag.tagState.name)
                },
            )
        } else {
            val operation = if (tag.tagCategory == TagCategory.BACKPACK) "UpdateBackpackTag" else "UpdateTag"
            dataConnect.executeMutation(
                operationName = operation,
                variables = buildJsonObject {
                    put("id", uuid)
                    put("name", tag.name)
                    put("tagState", tag.tagState.name)
                },
            )
        }
    }

    private suspend fun writeStatus(status: Status, characterUuid: String) {
        val values = buildJsonArray { status.markedValues.forEach { add(it) } }
        val uuid = registry.uuidFor(status.id)
        if (uuid == null) {
            val newUuid = Ids.uuid()
            registry.registerParent(newUuid, characterUuid)
            dataConnect.executeMutation(
                operationName = "CreateStatus",
                variables = buildJsonObject {
                    put("id", newUuid)
                    put("characterId", characterUuid)
                    put("name", status.name)
                    put("tagState", status.tagState.name)
                    put("markedValues", values)
                },
            )
        } else {
            dataConnect.executeMutation(
                operationName = "UpdateStatus",
                variables = buildJsonObject {
                    put("id", uuid)
                    put("name", status.name)
                    put("tagState", status.tagState.name)
                    put("markedValues", values)
                },
            )
        }
    }

    private suspend fun writeQuintessence(quintessence: Quintessence, characterUuid: String) {
        val uuid = registry.uuidFor(quintessence.id)
        if (uuid == null) {
            val newUuid = Ids.uuid()
            registry.registerParent(newUuid, characterUuid)
            dataConnect.executeMutation(
                operationName = "CreateQuintessence",
                variables = buildJsonObject {
                    put("id", newUuid)
                    put("characterId", characterUuid)
                    put("name", quintessence.name)
                    put("description", quintessence.description.ifBlank { null })
                    put("effect", quintessence.effect.ifBlank { null })
                },
            )
        } else {
            dataConnect.executeMutation(
                operationName = "UpdateQuintessence",
                variables = buildJsonObject {
                    put("id", uuid)
                    put("name", quintessence.name)
                    put("description", quintessence.description.ifBlank { null })
                    put("effect", quintessence.effect.ifBlank { null })
                },
            )
        }
    }

    /** Returns the UUID used, so the caller can attach theme children to it. */
    private suspend fun writeTheme(theme: Theme, characterUuid: String, isFellowship: Boolean): String {
        val uuid = registry.uuidFor(theme.id)
        if (uuid == null) {
            val newUuid = Ids.uuid()
            registry.registerParent(newUuid, characterUuid)
            dataConnect.executeMutation(
                operationName = "CreateTheme",
                variables = buildJsonObject {
                    put("id", newUuid)
                    put("characterId", characterUuid)
                    put("name", theme.name.name)
                    put("category", theme.name.tagCategory.name)
                    put("nameTagState", theme.name.tagState.name)
                    put("group", theme.group.ifBlank { null })
                    put("might", theme.might.name)
                    put("quest", theme.quest.ifBlank { null })
                    put("description", theme.description.ifBlank { null })
                    put("isFellowship", isFellowship)
                },
            )
            return newUuid
        }
        dataConnect.executeMutation(
            operationName = "UpdateTheme",
            variables = buildJsonObject {
                put("id", uuid)
                put("name", theme.name.name)
                put("category", theme.name.tagCategory.name)
                put("nameTagState", theme.name.tagState.name)
                put("group", theme.group.ifBlank { null })
                put("might", theme.might.name)
                put("quest", theme.quest.ifBlank { null })
                put("description", theme.description.ifBlank { null })
                put("milestoneCount", theme.milestoneCount)
                put("improveCount", theme.improveCount)
                put("abandonCount", theme.abandonCount)
                put("isFellowship", isFellowship)
            },
        )
        return uuid
    }

    private suspend fun writeThemeTag(tag: Tag, themeUuid: String) {
        val uuid = registry.uuidFor(tag.id)
        if (uuid == null) {
            val newUuid = Ids.uuid()
            registry.registerParent(newUuid, themeUuid)
            val operation = if (tag.tagCategory == TagCategory.POWER) "CreatePowerTag" else "CreateWeaknessTag"
            dataConnect.executeMutation(
                operationName = operation,
                variables = buildJsonObject {
                    put("id", newUuid)
                    put("themeId", themeUuid)
                    put("name", tag.name)
                    put("tagState", tag.tagState.name)
                },
            )
        } else {
            val operation = if (tag.tagCategory == TagCategory.POWER) "UpdatePowerTag" else "UpdateWeaknessTag"
            dataConnect.executeMutation(
                operationName = operation,
                variables = buildJsonObject {
                    put("id", uuid)
                    put("name", tag.name)
                    put("tagState", tag.tagState.name)
                },
            )
        }
    }

    private suspend fun writeImprovement(improvement: SpecialImprovement, themeUuid: String) {
        val uuid = registry.uuidFor(improvement.id)
        if (uuid == null) {
            val newUuid = Ids.uuid()
            registry.registerParent(newUuid, themeUuid)
            dataConnect.executeMutation(
                operationName = "CreateSpecialImprovement",
                variables = buildJsonObject {
                    put("id", newUuid)
                    put("themeId", themeUuid)
                    put("name", improvement.name)
                    put("text", improvement.description)
                },
            )
        } else {
            dataConnect.executeMutation(
                operationName = "UpdateSpecialImprovement",
                variables = buildJsonObject {
                    put("id", uuid)
                    put("name", improvement.name)
                    put("text", improvement.description)
                },
            )
        }
    }

    private suspend fun writeRelationship(characterUuid: String, target: PlayerCharacter, tag: Tag) {
        val targetUuid = registry.uuidFor(target.id) ?: return
        dataConnect.executeMutation(
            operationName = "UpsertCharacterRelationship",
            variables = buildJsonObject {
                put("characterId", characterUuid)
                put("targetId", targetUuid)
                put("tagName", tag.name)
                put("tagState", tag.tagState.name)
            },
        )
    }
}
