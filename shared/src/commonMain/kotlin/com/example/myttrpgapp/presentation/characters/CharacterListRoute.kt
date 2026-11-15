package com.example.myttrpgapp.presentation.characters

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.presentation.characters.common.CharacterCard

@Composable
fun CharacterListRoute(
    modifier: Modifier = Modifier,
    uiState: CharacterListUiState,
    onEvent: (CharacterListEvent) -> Unit,
    onCardClick: (PlayerCharacter) -> Unit
) {
    LazyColumn(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(items = uiState.characters) { character ->
            CharacterCard(
                modifier = Modifier.fillMaxWidth(),
                character = character,
                onClick = { onCardClick(character) },
                onDelete = { onEvent(CharacterListEvent.DeleteCharacter(character)) },
                onExport = { onEvent(CharacterListEvent.ExportCharacterToJson(character)) },
            )
        }
    }
}