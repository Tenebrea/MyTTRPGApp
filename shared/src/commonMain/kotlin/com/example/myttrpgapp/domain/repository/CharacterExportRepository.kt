package com.example.myttrpgapp.domain.repository

import com.example.myttrpgapp.domain.model.PlayerCharacter

/** Serializes a character and writes it to a user-visible JSON file. */
interface CharacterExportRepository {
    /** Returns the chosen destination, or null when the user cancelled. */
    suspend fun exportToJson(character: PlayerCharacter): Result<String?>
}
