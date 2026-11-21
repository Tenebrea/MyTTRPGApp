package com.example.myttrpgapp.presentation.characters.create

data class CharacterCreateUiState(
    val name: String = "",
    val description: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
) {
    val canSubmit: Boolean
        get() = name.isNotBlank() && !isSaving
}
