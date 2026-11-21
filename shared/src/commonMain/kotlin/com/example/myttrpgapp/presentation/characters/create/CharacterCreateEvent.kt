package com.example.myttrpgapp.presentation.characters.create

sealed interface CharacterCreateEvent {
    data class OnNameChange(val value: String) : CharacterCreateEvent
    data class OnDescriptionChange(val value: String) : CharacterCreateEvent
    data object OnSubmit : CharacterCreateEvent
    data object OnCancel : CharacterCreateEvent
    data object OnDismissError : CharacterCreateEvent
}
