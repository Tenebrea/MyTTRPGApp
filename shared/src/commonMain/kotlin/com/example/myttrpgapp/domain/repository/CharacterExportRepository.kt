package com.example.myttrpgapp.domain.repository

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.themes.Theme

/** Serializes sheet data into Foundry VTT Actor JSON and writes it to a user-visible file. */
interface CharacterExportRepository {
    /** Exports the character as a `litm-character` Actor. */
    suspend fun exportToJson(character: PlayerCharacter): Result<String?>

    /** Exports the fellowship themecard as a separate `litm-fellowship-themecard` Actor. */
    suspend fun exportFellowshipToJson(theme: Theme): Result<String?>
}
