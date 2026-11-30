package com.example.myttrpgapp.presentation.characters

import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.CharacterExportRepository
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.presentation.common.CharacterListEffect
import com.example.myttrpgapp.presentation.common.MviViewModel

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
                setState { copy(isLoading = false, errorMessage = error.toAppException().userMessage) }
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
                    setState { copy(errorMessage = error.toAppException().userMessage) }
                }
            refresh()
        }
    }

    private fun exportCharacter(character: PlayerCharacter) {
        launch {
            characterExportRepository.exportToJson(character)
                .onSuccess { path ->
                    if (path != null) {
                        setState { copy(message = "Exported character JSON to $path") }
                    }
                }
                .onFailure { error ->
                    setState { copy(message = "Export failed: ${error.toAppException().userMessage}") }
                }
        }
    }

    private fun exportFellowshipTheme(theme: Theme) {
        launch {
            characterExportRepository.exportFellowshipToJson(theme)
                .onSuccess { path ->
                    if (path != null) {
                        setState { copy(message = "Exported fellowship themecard JSON to $path") }
                    }
                }
                .onFailure { error ->
                    setState { copy(message = "Export failed: ${error.toAppException().userMessage}") }
                }
        }
    }
}
