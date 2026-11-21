package com.example.myttrpgapp.presentation.characters.create

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme

@Composable
fun CharacterCreateRoute(
    modifier: Modifier = Modifier,
    uiState: CharacterCreateUiState = CharacterCreateUiState(),
    onEvent: (CharacterCreateEvent) -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { onEvent(CharacterCreateEvent.OnCancel) },
                enabled = !uiState.isSaving,
            ) {
                Text("← Back")
            }
            Spacer(modifier = Modifier.weight(1f))
        }

        Text(
            text = "Create a character",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Give your adventurer a name and a short backstory. " +
                "You can fill in the rest of the sheet afterwards.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        )

        OutlinedTextField(
            value = uiState.name,
            onValueChange = { onEvent(CharacterCreateEvent.OnNameChange(it)) },
            label = { Text("Character name") },
            singleLine = true,
            enabled = !uiState.isSaving,
            isError = uiState.errorMessage != null && uiState.name.isBlank(),
            supportingText = { Text("${uiState.name.length}/50") },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = uiState.description,
            onValueChange = { onEvent(CharacterCreateEvent.OnDescriptionChange(it)) },
            label = { Text("Description (optional)") },
            enabled = !uiState.isSaving,
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth(),
        )

        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = { onEvent(CharacterCreateEvent.OnSubmit) },
            enabled = uiState.canSubmit,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text("Create character")
            }
        }

        OutlinedButton(
            onClick = { onEvent(CharacterCreateEvent.OnCancel) },
            enabled = !uiState.isSaving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Cancel")
        }
    }
}

@Preview
@Composable
private fun CharacterCreateRoutePreview() {
    TTRPGAppTheme {
        CharacterCreateRoute(
            uiState = CharacterCreateUiState(
                name = "Kara of the Silver Road",
                description = "A wandering duelist looking for the person who stole her family's blade.",
            ),
        )
    }
}
