package com.example.myttrpgapp.presentation.characters

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.presentation.characters.common.CharacterCard
import androidx.compose.foundation.isSystemInDarkTheme
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.add
import myttrpgapp.shared.generated.resources.character_sheet_dark_theme
import myttrpgapp.shared.generated.resources.character_sheet_light_theme
import org.jetbrains.compose.resources.painterResource

@Composable
fun CharacterListRoute(
    modifier: Modifier = Modifier,
    uiState: CharacterListUiState,
    onEvent: (CharacterListEvent) -> Unit,
    onCardClick: (PlayerCharacter) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.message, uiState.errorMessage) {
        val message = uiState.message ?: uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onEvent(CharacterListEvent.DismissMessage)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(CharacterListEvent.CreateCharacter) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.add),
                        contentDescription = "Create character",
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "New Character",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading characters...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    }
                }

                uiState.characters.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = CardDefaults.outlinedCardBorder()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Image(
                                    painter = painterResource(
                                        if (isSystemInDarkTheme()) Res.drawable.character_sheet_dark_theme
                                        else Res.drawable.character_sheet_light_theme
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(72.dp)
                                )
                                Text(
                                    text = "No Characters Yet",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Begin your legend by creating your first character sheet. Track your themes, power tags, and statuses in one place.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { onEvent(CharacterListEvent.CreateCharacter) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.add),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Create Character",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 16.dp,
                            end = 16.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Character Roster",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${uiState.characters.size} adventurer${if (uiState.characters.size == 1) "" else "s"} ready",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }

                        items(
                            items = uiState.characters,
                            key = { character -> character.id }
                        ) { character ->
                            CharacterCard(
                                modifier = Modifier.fillMaxWidth(),
                                character = character,
                                onClick = { onCardClick(character) },
                                onDelete = { onEvent(CharacterListEvent.DeleteCharacter(character)) },
                                onExport = { onEvent(CharacterListEvent.ExportCharacterToJson(character)) },
                                onExportFellowship = {
                                    onEvent(CharacterListEvent.ExportFellowshipThemeToJson(character))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun CharacterListRoutePreview() {
    val sampleCharacters = listOf(
        PlayerCharacter(
            id = 1,
            portrait = null,
            name = "Valeros",
            description = "A brave warrior seeking glory and honor in battle.",
            promise = 3,
            fellowshipTheme = Theme(
                id = 1,
                name = Tag(1, "Fellowship of the Sun", TagState.UNSELECTED, TagCategory.POWER),
                group = "Fellowship",
                might = Might.ORIGIN,
                description = "Our shared bond",
                quest = "Protect the realm",
                powerTags = emptyList(),
                weaknessTags = emptyList(),
                milestoneCount = 1,
                improveCount = 2,
                abandonCount = 0,
                specialImprovements = emptyList()
            ),
            themes = listOf(
                Theme(
                    id = 2,
                    name = Tag(2, "Swordmaster", TagState.UNSELECTED, TagCategory.POWER),
                    group = "Combat",
                    might = Might.ADVENTURE,
                    description = "Master of blades",
                    quest = "Defeat the grand champion",
                    powerTags = listOf(Tag(3, "Parry", TagState.UNSELECTED, TagCategory.POWER)),
                    weaknessTags = emptyList(),
                    milestoneCount = 0,
                    improveCount = 0,
                    abandonCount = 0,
                    specialImprovements = emptyList()
                )
            ),
            backpackTags = listOf(Tag(4, "Steel Broadsword", TagState.UNSELECTED, TagCategory.BACKPACK)),
            storyTags = emptyList(),
            status = listOf(Status(1, "Wounded", TagState.UNSELECTED, listOf(1, 2))),
            relationships = emptyMap(),
            quintessence = emptyList()
        ),
        PlayerCharacter(
            id = 2,
            portrait = null,
            name = "Ignis",
            description = "Master of flames and elemental magic.",
            promise = 4,
            fellowshipTheme = Theme(
                id = 5,
                name = Tag(5, "Circle of Magi", TagState.UNSELECTED, TagCategory.POWER),
                group = "Fellowship",
                might = Might.ORIGIN,
                description = "Arcane brotherhood",
                quest = "Uncover lost knowledge",
                powerTags = emptyList(),
                weaknessTags = emptyList(),
                milestoneCount = 0,
                improveCount = 0,
                abandonCount = 0,
                specialImprovements = emptyList()
            ),
            themes = listOf(
                Theme(
                    id = 6,
                    name = Tag(6, "Firestarter", TagState.UNSELECTED, TagCategory.POWER),
                    group = "Magic",
                    might = Might.GREATNESS,
                    description = "Control fire at will",
                    quest = "Master the eternal flame",
                    powerTags = emptyList(),
                    weaknessTags = emptyList(),
                    milestoneCount = 2,
                    improveCount = 1,
                    abandonCount = 0,
                    specialImprovements = emptyList()
                )
            ),
            backpackTags = listOf(Tag(7, "Spell Tome", TagState.UNSELECTED, TagCategory.BACKPACK)),
            storyTags = listOf(Tag(8, "Marked by the Cult", TagState.UNSELECTED, TagCategory.POWER)),
            status = emptyList(),
            relationships = emptyMap(),
            quintessence = emptyList()
        )
    )

    TTRPGAppTheme {
        CharacterListRoute(
            uiState = CharacterListUiState(
                characters = sampleCharacters,
                isLoading = false
            ),
            onEvent = {},
            onCardClick = {}
        )
    }
}

@Preview
@Composable
fun CharacterListRouteEmptyPreview() {
    TTRPGAppTheme {
        CharacterListRoute(
            uiState = CharacterListUiState(
                characters = emptyList(),
                isLoading = false
            ),
            onEvent = {},
            onCardClick = {}
        )
    }
}