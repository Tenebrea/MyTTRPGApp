package com.example.myttrpgapp.presentation.characters

import com.example.myttrpgapp.domain.model.PlayerCharacter

data class CharacterListUiState(
    val characters: List<PlayerCharacter> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val message: String? = null,
)
