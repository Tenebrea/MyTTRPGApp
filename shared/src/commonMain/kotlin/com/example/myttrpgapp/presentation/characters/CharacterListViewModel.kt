package com.example.myttrpgapp.presentation.characters

import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.CharacterExportRepository
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.presentation.common.CharacterListEffect
import com.example.myttrpgapp.presentation.common.MviViewModel
import com.example.myttrpgapp.presentation.common.localizedUserMessage
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.export_character_success
import myttrpgapp.shared.generated.resources.export_failed
import myttrpgapp.shared.generated.resources.export_fellowship_success
import org.jetbrains.compose.resources.getString

class CharacterListViewModel(
    private val characterRepository: CharacterRepository,
    private val characterExportRepository: CharacterExportRepository,
) : MviViewModel<CharacterListUiState, CharacterListEvent, CharacterListEffect>(
    CharacterListUiState(isLoading = true),
) {

    init {
        launch {
            characterRepository.characters.collect { characters ->
                setState { copy(characters = characters) }
            }
        }
        launch { refresh() }
    }

    private suspend fun refresh() {
        characterRepository.refresh()
            .onSuccess { setState { copy(isLoading = false) } }
            .onFailure { error ->
                val message = error.toAppException().localizedUserMessage()
                setState { copy(isLoading = false, errorMessage = message) }
            }
    }

    override fun onEvent(intent: CharacterListEvent) {
        when (intent) {
            CharacterListEvent.CreateCharacter -> sendEffect(CharacterListEffect.NavigateToCreateCharacter)
            is CharacterListEvent.DeleteCharacter -> deleteCharacter(intent.character.id)
            is CharacterListEvent.ExportCharacterToJson -> exportCharacter(intent.character)
            is CharacterListEvent.ExportFellowshipThemeToJson ->
                exportFellowshipTheme(intent.character.fellowshipTheme)
            CharacterListEvent.DismissMessage -> setState { copy(message = null, errorMessage = null) }
        }
    }

    private fun deleteCharacter(id: Int) {
        launch {
            characterRepository.deleteCharacter(id)
                .onFailure { error ->
                    val message = error.toAppException().localizedUserMessage()
                    setState { copy(errorMessage = message) }
                }
            refresh()
        }
    }

    private fun exportCharacter(character: PlayerCharacter) {
        launch {
            characterExportRepository.exportToJson(character)
                .onSuccess { path ->
                    if (path != null) {
                        val message = getString(Res.string.export_character_success, path)
                        setState { copy(message = message) }
                    }
                }
                .onFailure { error ->
                    val detail = error.toAppException().localizedUserMessage()
                    val message = getString(Res.string.export_failed, detail)
                    setState { copy(message = message) }
                }
        }
    }

    private fun exportFellowshipTheme(theme: Theme) {
        launch {
            characterExportRepository.exportFellowshipToJson(theme)
                .onSuccess { path ->
                    if (path != null) {
                        val message = getString(Res.string.export_fellowship_success, path)
                        setState { copy(message = message) }
                    }
                }
                .onFailure { error ->
                    val detail = error.toAppException().localizedUserMessage()
                    val message = getString(Res.string.export_failed, detail)
                    setState { copy(message = message) }
                }
        }
    }
}
