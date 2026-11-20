package com.example.myttrpgapp.presentation.characters

import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.presentation.common.CharacterListEffect
import com.example.myttrpgapp.presentation.common.MviViewModel

class CharacterListViewModel(
    private val characterRepository: CharacterRepository,
) : MviViewModel<CharacterListUiState, CharacterListEvent, CharacterListEffect>(
    CharacterListUiState(isLoading = true),
) {

    init { launch { refresh() } }

    private suspend fun refresh() {
        characterRepository.refresh()
            .onSuccess {
                setState {
                    copy(characters = characterRepository.characters.value, isLoading = false)
                }
            }
            .onFailure { error ->
                setState { copy(isLoading = false, errorMessage = error.toAppException().userMessage) }
            }
    }

    override fun onEvent(intent: CharacterListEvent) {
        when (intent) {
            CharacterListEvent.CreateCharacter -> createCharacter()
            is CharacterListEvent.DeleteCharacter -> deleteCharacter(intent.character.id)
            is CharacterListEvent.ExportCharacterToJson ->
                sendEffect(CharacterListEffect.ExportCharacter(intent.character))
        }
    }

    private fun createCharacter() {
        launch {
            characterRepository.createCharacter(name = "New Character", description = "")
                .onSuccess { id -> sendEffect(CharacterListEffect.NavigateToCharacter(id)) }
                .onFailure { error ->
                    setState { copy(errorMessage = error.toAppException().userMessage) }
                }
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
}
