package com.example.myttrpgapp.domain.repository

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.themes.Theme
import kotlinx.coroutines.flow.StateFlow

interface CharacterRepository {
    val characters: StateFlow<List<PlayerCharacter>>

    suspend fun refresh(): Result<Unit>

    suspend fun getCharacter(id: Int): Result<PlayerCharacter?>

    suspend fun createCharacter(name: String, description: String): Result<Int>

    suspend fun deleteCharacter(id: Int): Result<Unit>

    /**
     * Persists all changes made on the edit sheet. Rows whose UUID is not known
     * yet are inserted; known rows are updated. Deletions have dedicated methods
     * below so they cannot be lost in a debounced autosave.
     */
    suspend fun saveCharacter(character: PlayerCharacter): Result<Unit>

    suspend fun addTag(characterId: Int, name: String, category: TagCategory): Result<Int>

    suspend fun updateTag(tag: Tag): Result<Unit>

    suspend fun removeTag(tag: Tag): Result<Unit>

    suspend fun addStatus(characterId: Int, name: String): Result<Int>

    suspend fun updateStatus(status: Status): Result<Unit>

    suspend fun removeStatus(status: Status): Result<Unit>

    suspend fun addTheme(characterId: Int, name: String, group: String, quest: String): Result<Int>

    suspend fun updateTheme(theme: Theme): Result<Unit>

    suspend fun removeTheme(theme: Theme): Result<Unit>

    suspend fun addPowerTag(themeId: Int, name: String): Result<Int>

    suspend fun addWeaknessTag(themeId: Int, name: String): Result<Int>

    suspend fun addSpecialImprovement(themeId: Int, name: String, description: String): Result<Int>

    suspend fun removeTagFromTheme(tag: Tag): Result<Unit>

    suspend fun removeImprovement(improvementId: Int): Result<Unit>

    suspend fun addQuintessence(characterId: Int): Result<Int>

    suspend fun updateQuintessence(quintessence: Quintessence): Result<Unit>

    suspend fun removeQuintessence(quintessence: Quintessence): Result<Unit>
}
