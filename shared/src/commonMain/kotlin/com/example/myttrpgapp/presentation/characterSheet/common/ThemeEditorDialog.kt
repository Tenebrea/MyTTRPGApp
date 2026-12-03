package com.example.myttrpgapp.presentation.characterSheet.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.presentation.characterSheet.CharacterSheetEvent
import com.example.myttrpgapp.presentation.common.mightLabel
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeEditorDialog(
    theme: Theme,
    isFellowship: Boolean,
    onEvent: (CharacterSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(onDismissRequest = { onEvent(CharacterSheetEvent.OnCloseThemeEditor) }) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isFellowship) stringResource(Res.string.theme_edit_fellowship)
                        else stringResource(Res.string.theme_edit),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onEvent(CharacterSheetEvent.OnCloseThemeEditor) }) {
                        Text(stringResource(Res.string.common_close))
                    }
                }

                OutlinedTextField(
                    value = theme.name.name,
                    onValueChange = { onEvent(CharacterSheetEvent.OnThemeNameChange(theme.id, it)) },
                    label = { Text(stringResource(Res.string.theme_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = theme.group,
                    onValueChange = { onEvent(CharacterSheetEvent.OnThemeGroupChange(theme.id, it)) },
                    label = { Text(stringResource(Res.string.theme_group_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(stringResource(Res.string.theme_might_label), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Might.entries.forEach { might ->
                        FilterChip(
                            selected = theme.might == might,
                            onClick = { onEvent(CharacterSheetEvent.OnThemeMightChange(theme.id, might)) },
                            label = { Text(mightLabel(might)) },
                        )
                    }
                }

                OutlinedTextField(
                    value = theme.description,
                    onValueChange = { onEvent(CharacterSheetEvent.OnThemeDescriptionChange(theme.id, it)) },
                    label = { Text(stringResource(Res.string.common_description)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = theme.quest,
                    onValueChange = { onEvent(CharacterSheetEvent.OnThemeQuestChange(theme.id, it)) },
                    label = { Text(stringResource(Res.string.theme_quest)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                EditorSectionTitle(stringResource(Res.string.theme_power_tags))
                theme.powerTags.forEach { tag ->
                    EditTagComposable(
                        tag = tag,
                        modifier = Modifier.fillMaxWidth(),
                        onValueChanged = {
                            onEvent(CharacterSheetEvent.OnThemePowerTagChange(theme.id, tag, it))
                        },
                        onRemoveTag = {
                            onEvent(CharacterSheetEvent.OnRemoveThemePowerTag(theme.id, tag))
                        },
                    )
                }
                TextButton(
                    onClick = { onEvent(CharacterSheetEvent.OnAddThemePowerTagClick(theme.id)) },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 36.dp),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.add),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 4.dp),
                    )
                    Text(stringResource(Res.string.theme_add_power_tag))
                }

                EditorSectionTitle(stringResource(Res.string.theme_weakness_tags))
                theme.weaknessTags.forEach { tag ->
                    EditTagComposable(
                        tag = tag,
                        modifier = Modifier.fillMaxWidth(),
                        onValueChanged = {
                            onEvent(CharacterSheetEvent.OnThemeWeaknessTagChange(theme.id, tag, it))
                        },
                        onRemoveTag = {
                            onEvent(CharacterSheetEvent.OnRemoveThemeWeaknessTag(theme.id, tag))
                        },
                    )
                }
                TextButton(
                    onClick = { onEvent(CharacterSheetEvent.OnAddThemeWeaknessTagClick(theme.id)) },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 36.dp),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.add),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 4.dp),
                    )
                    Text(stringResource(Res.string.theme_add_weakness_tag))
                }

                EditorSectionTitle(stringResource(Res.string.theme_special_improvements))
                theme.specialImprovements.forEach { improvement ->
                    SpecialImprovementEditorRow(
                        improvement = improvement,
                        modifier = Modifier.fillMaxWidth(),
                        onNameChange = {
                            onEvent(
                                CharacterSheetEvent.OnThemeImprovementNameChange(
                                    theme.id,
                                    improvement,
                                    it,
                                ),
                            )
                        },
                        onDescriptionChange = {
                            onEvent(
                                CharacterSheetEvent.OnThemeImprovementDescriptionChange(
                                    theme.id,
                                    improvement,
                                    it,
                                ),
                            )
                        },
                        onRemove = {
                            onEvent(CharacterSheetEvent.OnRemoveThemeImprovement(theme.id, improvement))
                        },
                    )
                }
                TextButton(
                    onClick = { onEvent(CharacterSheetEvent.OnAddThemeImprovementClick(theme.id)) },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 36.dp),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.add),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 4.dp),
                    )
                    Text(stringResource(Res.string.theme_add_improvement))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    if (!isFellowship) {
                        OutlinedButton(
                            onClick = { onEvent(CharacterSheetEvent.OnRemoveThemeClick(theme.id)) },
                            modifier = Modifier.heightIn(min = 40.dp),
                        ) {
                            Text(stringResource(Res.string.theme_delete))
                        }
                    }
                    Button(
                        onClick = { onEvent(CharacterSheetEvent.OnCloseThemeEditor) },
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Text(stringResource(Res.string.common_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun SpecialImprovementEditorRow(
    improvement: SpecialImprovement,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            TextField(
                value = improvement.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(Res.string.improvement_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            TextField(
                value = improvement.description,
                onValueChange = onDescriptionChange,
                label = { Text(stringResource(Res.string.improvement_description)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                painter = painterResource(Res.drawable.remove),
                contentDescription = stringResource(Res.string.improvement_remove, improvement.name),
            )
        }
    }
}
