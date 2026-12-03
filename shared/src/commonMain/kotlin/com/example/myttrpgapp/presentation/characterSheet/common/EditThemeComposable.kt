package com.example.myttrpgapp.presentation.characterSheet.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.presentation.common.mightLabel
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun EditThemeComposable(
    modifier: Modifier = Modifier,
    onNameChange: (String) -> Unit,
    theme: Theme,
    onAddPowerTag: () -> Unit,
    onAddWeaknessTag: () -> Unit,
    onRemovePowerTag: (Tag) -> Unit,
    onRemoveWeaknessTag: (Tag) -> Unit,
    onPowerTagChange: (Tag, String) -> Unit,
    onWeaknessTagChange: (Tag, String) -> Unit,
    onQuestChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onThemeMightChange: (Might) -> Unit,
    onAddSpecialImprovement: () -> Unit,
    onSpecialImprovementNameChange: (SpecialImprovement, String) -> Unit,
    onSpecialImprovementDescriptionChange: (SpecialImprovement, String) -> Unit,
    onRemoveSpecialImprovement: (SpecialImprovement) -> Unit,
    onThemeGroupChange: (String) -> Unit,
    onThemeRemove: () -> Unit,
    onThemeSave: () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextField(
            value = theme.name.name,
            onValueChange = onNameChange,
            placeholder = { Text(stringResource(Res.string.theme_name_label)) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 1
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextField(
                value = theme.group,
                onValueChange = onThemeGroupChange,
                placeholder = { Text(stringResource(Res.string.theme_group_placeholder)) },
                modifier = Modifier.weight(1f),
                maxLines = 1
            )

            var expandedState by remember{ mutableStateOf(false) }
            OutlinedCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.fillMaxWidth().clickable { expandedState = true }) {
                    Text(
                        text = mightLabel(theme.might),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    DropdownMenu(
                        expanded = expandedState,
                        onDismissRequest = { expandedState = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(mightLabel(Might.ORIGIN)) },
                            onClick = {
                                onThemeMightChange(Might.GREATNESS)
                                expandedState = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(mightLabel(Might.ADVENTURE)) },
                            onClick = {
                                onThemeMightChange(Might.GREATNESS)
                                expandedState = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(mightLabel(Might.GREATNESS)) },
                            onClick = {
                                onThemeMightChange(Might.GREATNESS)
                                expandedState = false
                            }
                        )
                    }
                }
            }
        }


        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.common_description),
                    style = MaterialTheme.typography.displaySmall,
                )
                TextField(
                    value = theme.description,
                    onValueChange = onDescriptionChange,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.theme_power_tags),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    IconButton(
                        onClick = onAddPowerTag
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.add),
                            contentDescription = stringResource(Res.string.theme_add_power_tag)
                        )
                    }
                }

                theme.powerTags.forEach { tag ->
                    EditTagComposable(
                        modifier = Modifier.fillMaxWidth(),
                        tag = tag,
                        onValueChanged = { onPowerTagChange(tag, it) },
                        onRemoveTag = onRemovePowerTag
                    )
                }
            }
        }
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.theme_weakness_tags),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    IconButton(
                        onClick = onAddWeaknessTag
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.add),
                            contentDescription = stringResource(Res.string.theme_add_weakness_tag)
                        )
                    }
                }

                theme.weaknessTags.forEach { tag ->
                    EditTagComposable(
                        modifier = Modifier.fillMaxWidth(),
                        tag = tag,
                        onValueChanged = { onWeaknessTagChange(tag, it) },
                        onRemoveTag = onRemoveWeaknessTag
                    )
                }
            }
        }
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.theme_quest),
                    style = MaterialTheme.typography.displaySmall,
                )
                TextField(
                    value = theme.quest,
                    onValueChange = onQuestChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.theme_special_improvements),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    IconButton(
                        onClick = onAddSpecialImprovement
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.add),
                            contentDescription = stringResource(Res.string.theme_add_improvement)
                        )
                    }
                }

                theme.specialImprovements.forEach { specialImprovement ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            TextField(
                                value = specialImprovement.name,
                                onValueChange = { onSpecialImprovementNameChange(specialImprovement, it) },
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = specialImprovement.description,
                                onValueChange = { onSpecialImprovementDescriptionChange(specialImprovement, it) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        IconButton(
                            onClick = { onRemoveSpecialImprovement(specialImprovement) }
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.remove),
                                contentDescription = stringResource(
                                    Res.string.improvement_remove,
                                    specialImprovement.name,
                                )
                            )
                        }
                    }
                }
            }
        }


        Button(
            onClick = onThemeSave,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = stringResource(Res.string.theme_save)
            )
        }
        OutlinedButton(
            onClick = onThemeRemove,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = stringResource(Res.string.theme_delete)
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
fun EditThemeComposablePreview() {
    TTRPGAppTheme {
        EditThemeComposable(
            theme = Theme(
                id = 1,
                name = Tag(
                    id = 0,
                    name = "Firestarter",
                    tagState = TagState.UNSELECTED,
                    tagCategory = TagCategory.POWER
                ),
                description = "Master of flames and heat.",
                quest = "Learn the truth behind the eternal flame.",
                powerTags = listOf(
                    Tag(
                        id = 1,
                        name = "Fireball",
                        tagState = TagState.UNSELECTED,
                        tagCategory = TagCategory.POWER
                    ),
                    Tag(
                        id = 2,
                        name = "Heat Resistance",
                        tagState = TagState.SELECTED,
                        tagCategory = TagCategory.POWER
                    )
                ),
                weaknessTags = listOf(
                    Tag(
                        id = 3,
                        name = "Water Weakness",
                        tagState = TagState.UNSELECTED,
                        tagCategory = TagCategory.WEAKNESS
                    )
                ),
                milestoneCount = 2,
                improveCount = 1,
                abandonCount = 0,
                specialImprovements = listOf(
                    SpecialImprovement(
                        id = 1,
                        name = "Black sheep",
                        description = "You're allowed to do everything"
                    )
                ),
                group = "Magic",
                might = Might.ORIGIN
            ),
            onNameChange = {},
            onAddPowerTag = {},
            onAddWeaknessTag = {},
            onRemovePowerTag = {},
            onRemoveWeaknessTag = {},
            onPowerTagChange = { _, _ -> },
            onWeaknessTagChange = { _, _ -> },
            onQuestChange = {},
            onDescriptionChange = {},
            onThemeMightChange = {},
            onAddSpecialImprovement = {},
            onSpecialImprovementNameChange = { _, _ -> },
            onSpecialImprovementDescriptionChange = { _, _ -> },
            onRemoveSpecialImprovement = {},
            onThemeGroupChange = {},
            onThemeRemove = {},
            onThemeSave = {},
            modifier = Modifier.scrollable(
                rememberScrollState(),
                orientation = Orientation.Vertical
            )
        )
    }
}