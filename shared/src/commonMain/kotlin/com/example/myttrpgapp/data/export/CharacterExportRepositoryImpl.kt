package com.example.myttrpgapp.data.export

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.repository.CharacterExportRepository
import kotlinx.serialization.json.Json

class CharacterExportRepositoryImpl(
    private val json: Json,
) : CharacterExportRepository {

    override suspend fun exportToJson(character: PlayerCharacter): Result<String?> = runCatching {
        val contents = json.encodeToString(CharacterExportDto.serializer(), character.toExportDto())
        val fileName = "character-${character.id}-${sanitizeExportFileName(character.name)}.json"
        writeCharacterExport(fileName, contents).getOrThrow()
    }
}
