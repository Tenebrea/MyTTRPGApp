package com.example.myttrpgapp.presentation.characters.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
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
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterCard(
    modifier: Modifier = Modifier,
    character: PlayerCharacter,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onExportFellowship: () -> Unit = {},
) {
    var isMenuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp,
            pressedElevation = 6.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Section: Portrait, Info, and Options Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Portrait Container
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        .border(
                            BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (character.portrait != null) {
                        Image(
                            bitmap = character.portrait,
                            contentDescription = stringResource(Res.string.character_portrait_of, character.name),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(Res.drawable.placeholder_image),
                            contentDescription = stringResource(Res.string.character_default_portrait_of, character.name),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // Name & Description Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (character.description.isNotBlank()) {
                        Text(
                            text = character.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Options Menu Button
                Box {
                    IconButton(
                        onClick = { isMenuExpanded = !isMenuExpanded },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.options),
                            contentDescription = stringResource(Res.string.character_options_for, character.name),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    DropdownMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                        modifier = Modifier.width(240.dp),
                    ) {
                        DropdownMenuItem(
                            onClick = {
                                isMenuExpanded = false
                                onExport()
                            },
                            text = {
                                Text(
                                    text = stringResource(Res.string.character_export_json),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.export),
                                    contentDescription = stringResource(Res.string.character_export),
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        )
                        DropdownMenuItem(
                            enabled = character.fellowshipTheme.name.name.isNotBlank(),
                            onClick = {
                                isMenuExpanded = false
                                onExportFellowship()
                            },
                            text = {
                                Text(
                                    text = stringResource(Res.string.character_export_fellowship),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.export),
                                    contentDescription = stringResource(Res.string.character_export_fellowship_content_desc),
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        )
                        DropdownMenuItem(
                            onClick = {
                                isMenuExpanded = false
                                onDelete()
                            },
                            text = {
                                Text(
                                    text = stringResource(Res.string.common_delete),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.remove),
                                    contentDescription = stringResource(Res.string.common_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun CharacterCardPreview() {
    TTRPGAppTheme {
        CharacterCard(
            modifier = Modifier,
            character = PlayerCharacter(
                id = 1,
                portrait = null,
                name = "Valeros",
                description = "A brave warrior",
                promise = 3,
                fellowshipTheme = Theme(
                    id = 1,
                    name = Tag(
                        id = 1,
                        name = "Fellowship",
                        tagState = TagState.UNSELECTED,
                        tagCategory = TagCategory.POWER
                    ),
                    group = "Fellowship",
                    might = Might.ORIGIN,
                    description = "Our shared bond",
                    quest = "Protect the realm",
                    powerTags = listOf(
                        Tag(
                            2,
                            "Comrades in Arms",
                            TagState.UNSELECTED,
                            TagCategory.POWER
                        )
                    ),
                    weaknessTags = listOf(
                        Tag(
                            3,
                            "Shared Burden",
                            TagState.UNSELECTED,
                            TagCategory.WEAKNESS
                        )
                    ),
                    milestoneCount = 1,
                    improveCount = 2,
                    abandonCount = 0,
                    specialImprovements = emptyList()
                ),
                themes = listOf(
                    Theme(
                        id = 2,
                        name = Tag(
                            id = 4,
                            name = "Firestarter",
                            tagState = TagState.UNSELECTED,
                            tagCategory = TagCategory.POWER
                        ),
                        group = "Magic",
                        might = Might.ORIGIN,
                        description = "Master of flames and heat",
                        quest = "Learn the truth behind the eternal flame",
                        powerTags = listOf(
                            Tag(
                                5,
                                "Fireball",
                                TagState.UNSELECTED,
                                TagCategory.POWER
                            ),
                            Tag(
                                6,
                                "Heat Resistance",
                                TagState.SELECTED,
                                TagCategory.POWER
                            )
                        ),
                        weaknessTags = listOf(
                            Tag(
                                7,
                                "Water Weakness",
                                TagState.UNSELECTED,
                                TagCategory.WEAKNESS
                            )
                        ),
                        milestoneCount = 2,
                        improveCount = 1,
                        abandonCount = 0,
                        specialImprovements = emptyList()
                    )
                ),
                backpackTags = listOf(
                    Tag(
                        8,
                        "Healing Potion",
                        TagState.SELECTED,
                        TagCategory.BACKPACK
                    ),
                    Tag(
                        9,
                        "Rope & Hook",
                        TagState.UNSELECTED,
                        TagCategory.BACKPACK
                    )
                ),
                storyTags = listOf(
                    Tag(
                        10,
                        "Marked by the Cult",
                        TagState.UNSELECTED,
                        TagCategory.POWER
                    )
                ),
                status = listOf(
                    Status(
                        id = 1,
                        name = "Wounded",
                        tagState = TagState.UNSELECTED,
                        markedValues = listOf(1, 2)
                    )
                ),
                relationships = emptyMap(),
                quintessence = emptyList()
            ),
            onClick = {},
            onDelete = {},
            onExport = {}
        )
    }
}