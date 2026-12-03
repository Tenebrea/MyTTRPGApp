package com.example.myttrpgapp.presentation.characters.create

import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.presentation.common.CharacterCreateEffect
import com.example.myttrpgapp.presentation.common.MviViewModel
import com.example.myttrpgapp.presentation.common.localizedUserMessage
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.character_error_enter_name
import org.jetbrains.compose.resources.getString

class CharacterCreateViewModel(
    private val characterRepository: CharacterRepository,
) : MviViewModel<CharacterCreateUiState, CharacterCreateEvent, CharacterCreateEffect>(
    CharacterCreateUiState(),
) {

    override fun onEvent(intent: CharacterCreateEvent) {
        when (intent) {
            is CharacterCreateEvent.OnNameChange -> setState {
                copy(name = intent.value.take(MAX_NAME_LENGTH), errorMessage = null)
            }

            is CharacterCreateEvent.OnDescriptionChange -> setState {
                copy(description = intent.value, errorMessage = null)
            }

            CharacterCreateEvent.OnSubmit -> submit()
            CharacterCreateEvent.OnCancel -> sendEffect(CharacterCreateEffect.NavigateBack)
            CharacterCreateEvent.OnDismissError -> setState { copy(errorMessage = null) }
        }
    }

    private fun submit() {
        val snapshot = currentState
        if (snapshot.isSaving) return

        val name = snapshot.name.trim()
        if (name.isEmpty()) {
            launch {
                val message = getString(Res.string.character_error_enter_name)
                setState { copy(errorMessage = message) }
            }
            return
        }

        setState { copy(isSaving = true, errorMessage = null) }
        launch {
            characterRepository.createCharacter(name = name, description = snapshot.description.trim())
                .onSuccess { id -> sendEffect(CharacterCreateEffect.NavigateToCharacter(id)) }
                .onFailure { error ->
                    val message = error.toAppException().localizedUserMessage()
                    setState {
                        copy(isSaving = false, errorMessage = message)
                    }
                }
        }
    }

    private companion object {
        /** Matches the `varchar(50)` limit on `character.name`. */
        const val MAX_NAME_LENGTH = 50
    }
}
