package com.example.myttrpgapp.presentation.characters

import com.example.myttrpgapp.domain.model.PlayerCharacter

interface CharacterListEvent {
    data class ExportCharacterToJson(val character: PlayerCharacter) : CharacterListEvent
    data class ExportFellowshipThemeToJson(val character: PlayerCharacter) : CharacterListEvent
    data class DeleteCharacter(val character: PlayerCharacter) : CharacterListEvent
    data object CreateCharacter : CharacterListEvent
    data object DismissMessage : CharacterListEvent
}