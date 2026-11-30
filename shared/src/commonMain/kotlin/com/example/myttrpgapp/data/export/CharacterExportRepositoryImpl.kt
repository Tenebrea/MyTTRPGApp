package com.example.myttrpgapp.data.export

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.CharacterExportRepository
import kotlinx.serialization.json.Json

internal val foundryExportJson = Json {
    prettyPrint = true
    encodeDefaults = true
    explicitNulls = true
}

class CharacterExportRepositoryImpl : CharacterExportRepository {

    override suspend fun exportToJson(character: PlayerCharacter): Result<String?> = runCatching {
        val contents = foundryExportJson.encodeToString(
            FoundryActorDto.serializer(),
            character.toFoundryActorDto(),
        )
        val fileName = "fvtt-Actor-${sanitizeExportFileName(character.name)}-${character.id}.json"
        writeCharacterExport(fileName, contents).getOrThrow()
    }

    override suspend fun exportFellowshipToJson(theme: Theme): Result<String?> = runCatching {
        val actorName = theme.name.name.ifBlank { "Fellowship" }
        val contents = foundryExportJson.encodeToString(
            FoundryActorDto.serializer(),
            theme.toFoundryFellowshipActorDto(),
        )
        val fileName = "fvtt-Actor-${sanitizeExportFileName(actorName)}-fellowship-${theme.id}.json"
        writeCharacterExport(fileName, contents).getOrThrow()
    }
}
