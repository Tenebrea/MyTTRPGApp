package com.example.myttrpgapp.presentation.characters.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.export
import myttrpgapp.shared.generated.resources.options
import myttrpgapp.shared.generated.resources.remove
import org.jetbrains.compose.resources.painterResource

@Composable
fun CharacterCard(
    modifier: Modifier = Modifier,
    character: PlayerCharacter,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    Card(
        modifier = modifier
    ) {
        Row {
            Box(modifier = Modifier.clickable { onClick() }) {
                if (character.portrait != null) {
                    Image(
                        bitmap = character.portrait,
                        contentDescription = "${character.name}'s portrait"
                    )
                }
                Column {
                    Text(
                        text = character.name
                    )
                    Text(
                        text = character.description,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(modifier = Modifier) {
                IconButton(onClick = { isMenuExpanded = !isMenuExpanded }) {
                    Icon(
                        painter = painterResource(Res.drawable.options),
                        contentDescription = "Show menu for ${character.name} character"
                    )
                }
                DropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = { isMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        onClick = onExport,
                        text = { Text(text = "Export") },
                        leadingIcon = { Icon(painter = painterResource(Res.drawable.export), contentDescription = null) }
                    )
                    DropdownMenuItem(
                        onClick = onDelete,
                        text = { Text(text = "Remove") },
                        leadingIcon = { Icon(painter = painterResource(Res.drawable.remove), contentDescription = null) }
                    )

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