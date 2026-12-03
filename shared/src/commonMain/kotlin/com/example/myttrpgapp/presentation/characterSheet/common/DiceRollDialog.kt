package com.example.myttrpgapp.presentation.characterSheet.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.presentation.characterSheet.CharacterSheetEvent
import com.example.myttrpgapp.presentation.characterSheet.CharacterSheetUiState
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DiceRollDialog(
    uiState: CharacterSheetUiState,
    onDismissRequest: () -> Unit,
    onEvent: (CharacterSheetEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(onDismissRequest = onDismissRequest) {
        DiceRollDialogContent(
            uiState = uiState,
            onDismissRequest = onDismissRequest,
            onEvent = onEvent,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiceRollDialogContent(
    uiState: CharacterSheetUiState,
    onDismissRequest: () -> Unit,
    onEvent: (CharacterSheetEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val character = uiState.character

    // Theme names are power tags too and participate in rolls and burning.
    val themeNames = listOf(character.fellowshipTheme.name) + character.themes.map { it.name }
    val fellowshipPowerTags = character.fellowshipTheme.powerTags
    val fellowshipWeaknessTags = character.fellowshipTheme.weaknessTags
    val themePowerTags = character.themes.flatMap { it.powerTags }
    val themeWeaknessTags = character.themes.flatMap { it.weaknessTags }

    // Grouping Tags by TagCategory
    val powerTags = (themeNames + fellowshipPowerTags + themePowerTags).distinctBy { it.id }
    val weaknessTags = (fellowshipWeaknessTags + themeWeaknessTags).distinctBy { it.id }
    val backpackTags = character.backpackTags
    val storyTags = character.storyTags
    val statuses = character.status

    val totalModifier = uiState.totalModifier

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp)
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(Res.string.dice_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.dice_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(Res.drawable.remove),
                        contentDescription = stringResource(Res.string.dice_close_dialog),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }

            // Total Calculated Modifier Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.dice_calculated_modifier),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (totalModifier >= 0) "+$totalModifier" else totalModifier.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Section 1: Power Tags (TagCategory.POWER)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.dice_power_tags),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (powerTags.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.dice_no_power_tags),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        powerTags.forEach { tag ->
                            DialogTagItem(
                                tag = tag,
                                isHelpful = tag in uiState.selectedHelpfulTags,
                                isWeakening = tag in uiState.selectedWeakeningTags,
                                isBurned = tag.tagState == TagState.BURNING,
                                isBurning = uiState.burningTags.any { it.id == tag.id },
                                isEligibleToBurn = tag.tagCategory == TagCategory.POWER,
                                onToggleHelpful = { onEvent(CharacterSheetEvent.OnToggleHelpfulTag(tag)) },
                                onToggleWeakening = { onEvent(CharacterSheetEvent.OnToggleWeakeningTag(tag)) },
                                onToggleBurn = { onEvent(CharacterSheetEvent.OnToggleBurnTag(tag)) }
                            )
                        }
                    }
                }
            }

            // Section 2: Weakness Tags (TagCategory.WEAKNESS)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.dice_weakness_tags),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                if (weaknessTags.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.dice_no_weakness_tags),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        weaknessTags.forEach { tag ->
                            DialogTagItem(
                                tag = tag,
                                isHelpful = tag in uiState.selectedHelpfulTags,
                                isWeakening = tag in uiState.selectedWeakeningTags,
                                isBurned = tag.tagState == TagState.BURNING,
                                isBurning = uiState.burningTags.any { it.id == tag.id },
                                isEligibleToBurn = tag.tagCategory == TagCategory.POWER,
                                onToggleHelpful = { onEvent(CharacterSheetEvent.OnToggleHelpfulTag(tag)) },
                                onToggleWeakening = { onEvent(CharacterSheetEvent.OnToggleWeakeningTag(tag)) },
                                onToggleBurn = { onEvent(CharacterSheetEvent.OnToggleBurnTag(tag)) }
                            )
                        }
                    }
                }
            }

            // Section 3: Backpack Tags (TagCategory.BACKPACK)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.dice_backpack_tags),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (backpackTags.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.dice_no_backpack_tags),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        backpackTags.forEach { tag ->
                            DialogTagItem(
                                tag = tag,
                                isHelpful = tag in uiState.selectedHelpfulTags,
                                isWeakening = tag in uiState.selectedWeakeningTags,
                                isBurned = false,
                                isBurning = false,
                                isEligibleToBurn = false,
                                onToggleHelpful = { onEvent(CharacterSheetEvent.OnToggleHelpfulTag(tag)) },
                                onToggleWeakening = { onEvent(CharacterSheetEvent.OnToggleWeakeningTag(tag)) },
                                onToggleBurn = {}
                            )
                        }
                    }
                }
            }

            // Section 4: Story Tags (TagCategory.STORY)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.dice_story_tags),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (storyTags.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.dice_no_story_tags),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        storyTags.forEach { tag ->
                            DialogTagItem(
                                tag = tag,
                                isHelpful = tag in uiState.selectedHelpfulTags,
                                isWeakening = tag in uiState.selectedWeakeningTags,
                                isBurned = false,
                                isBurning = false,
                                isEligibleToBurn = false,
                                onToggleHelpful = { onEvent(CharacterSheetEvent.OnToggleHelpfulTag(tag)) },
                                onToggleWeakening = { onEvent(CharacterSheetEvent.OnToggleWeakeningTag(tag)) },
                                onToggleBurn = {}
                            )
                        }
                    }
                }
            }

            // Section 5: Statuses
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.dice_statuses),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )

                if (statuses.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.dice_no_statuses),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        statuses.forEach { status ->
                            DialogStatusItem(
                                status = status,
                                isHelpful = status in uiState.selectedHelpfulStatuses,
                                isWeakening = status in uiState.selectedWeakeningStatuses,
                                onToggleHelpful = { onEvent(CharacterSheetEvent.OnToggleHelpfulStatus(status)) },
                                onToggleWeakening = { onEvent(CharacterSheetEvent.OnToggleWeakeningStatus(status)) }
                            )
                        }
                    }
                }
            }

            // Section 6: Might Level Difference Scale (-6 to +6)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.dice_might_difference),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (uiState.mightDifference >= 0) "+${uiState.mightDifference}" else "${uiState.mightDifference}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (uiState.mightDifference > -6) {
                                onEvent(CharacterSheetEvent.OnMightDifferenceChange(uiState.mightDifference - 1))
                            }
                        },
                        enabled = uiState.mightDifference > -6
                    ) {
                        Text(text = "-", style = MaterialTheme.typography.titleLarge)
                    }

                    Slider(
                        value = uiState.mightDifference.toFloat(),
                        onValueChange = { newValue ->
                            // Slider values are floats; truncation skips values like -2 and +1.
                            onEvent(
                                CharacterSheetEvent.OnMightDifferenceChange(
                                    newValue.roundToInt().coerceIn(-6, 6),
                                ),
                            )
                        },
                        valueRange = -6f..6f,
                        steps = 11,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            if (uiState.mightDifference < 6) {
                                onEvent(CharacterSheetEvent.OnMightDifferenceChange(uiState.mightDifference + 1))
                            }
                        },
                        enabled = uiState.mightDifference < 6
                    ) {
                        Text(text = "+", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            // Section 7: Additional Numeric Modifier
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.dice_additional_modifier),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onEvent(CharacterSheetEvent.OnDecrementCustomModifier) },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(text = "-", style = MaterialTheme.typography.titleLarge)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = if (uiState.customModifier >= 0) "+${uiState.customModifier}" else "${uiState.customModifier}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    OutlinedButton(
                        onClick = { onEvent(CharacterSheetEvent.OnIncrementCustomModifier) },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(text = "+", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            // Action Buttons (Roll & Close)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = stringResource(Res.string.common_close))
                }

                Button(
                    onClick = { onEvent(CharacterSheetEvent.OnRollDiceClick) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.play_icon),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.rollOutcome == null) stringResource(Res.string.dice_roll)
                        else stringResource(Res.string.dice_reroll),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogTagItem(
    tag: Tag,
    isHelpful: Boolean,
    isWeakening: Boolean,
    isBurned: Boolean,
    isBurning: Boolean,
    isEligibleToBurn: Boolean,
    onToggleHelpful: () -> Unit,
    onToggleWeakening: () -> Unit,
    onToggleBurn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isScratched = tag.tagState == TagState.SCRATCHED
    val isBurningState = isBurned || isBurning

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = when {
            isBurningState -> MaterialTheme.colorScheme.errorContainer
            isHelpful -> MaterialTheme.colorScheme.primaryContainer
            isWeakening -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        border = CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isBurningState) {
                Icon(
                    painter = painterResource(Res.drawable.burning),
                    contentDescription = stringResource(Res.string.dice_burning_tag),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            }

            Text(
                text = tag.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    textDecoration = if (isScratched) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = when {
                    isBurningState -> MaterialTheme.colorScheme.onErrorContainer
                    isHelpful -> MaterialTheme.colorScheme.onPrimaryContainer
                    isWeakening -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            // +1 Helpful Toggle Chip
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isHelpful) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                modifier = Modifier.clickable(enabled = !isBurningState) { onToggleHelpful() }
            ) {
                Text(
                    text = "+1",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isHelpful) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // -1 Weakening Toggle Chip
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isWeakening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                modifier = Modifier.clickable(enabled = !isBurningState) { onToggleWeakening() }
            ) {
                Text(
                    text = "-1",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isWeakening) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Burn Button (+3 instead of +1; power tags only)
            if (isEligibleToBurn) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isBurningState) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.clickable(enabled = !isBurned) { onToggleBurn() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.burning),
                            contentDescription = stringResource(Res.string.dice_burn_for_three),
                            modifier = Modifier.size(12.dp),
                            tint = if (isBurningState) Color.White else MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = when {
                                isBurned -> stringResource(Res.string.dice_burnt)
                                isBurning -> stringResource(Res.string.dice_burning_three)
                                else -> stringResource(Res.string.dice_burn_three)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBurningState) Color.White else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogStatusItem(
    status: Status,
    isHelpful: Boolean,
    isWeakening: Boolean,
    onToggleHelpful: () -> Unit,
    onToggleWeakening: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isScratched = status.tagState == TagState.SCRATCHED
    val statusLevel = status.markedValues.maxOrNull() ?: 1

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = when {
            isHelpful -> MaterialTheme.colorScheme.tertiaryContainer
            isWeakening -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        border = CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.status),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = if (isWeakening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
            )

            Text(
                text = stringResource(Res.string.dice_status_level, status.name, statusLevel),
                style = MaterialTheme.typography.labelMedium.copy(
                    textDecoration = if (isScratched) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = when {
                    isHelpful -> MaterialTheme.colorScheme.onTertiaryContainer
                    isWeakening -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            // +Lvl Helpful Toggle Chip
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isHelpful) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                modifier = Modifier.clickable { onToggleHelpful() }
            ) {
                Text(
                    text = "+$statusLevel",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isHelpful) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // -Lvl Weakening Toggle Chip
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isWeakening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                modifier = Modifier.clickable { onToggleWeakening() }
            ) {
                Text(
                    text = "-$statusLevel",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isWeakening) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Preview(heightDp = 2000)
@Composable
fun DiceRollDialogPreview() {
    TTRPGAppTheme {
        DiceRollDialogContent(
            uiState = CharacterSheetUiState(
                character = PlayerCharacter(
                    id = 1,
                    portrait = null,
                    name = "Valeros",
                    description = "A brave warrior",
                    promise = 3,
                    fellowshipTheme = Theme(
                        id = 1,
                        name = Tag(1, "Fellowship", TagState.UNSELECTED, TagCategory.POWER),
                        group = "Fellowship",
                        might = Might.ORIGIN,
                        description = "Shared bond",
                        quest = "Quest",
                        powerTags = listOf(Tag(2, "Comrades in Arms", TagState.UNSELECTED, TagCategory.POWER)),
                        weaknessTags = listOf(Tag(3, "Shared Burden", TagState.UNSELECTED, TagCategory.WEAKNESS)),
                        milestoneCount = 0,
                        improveCount = 0,
                        abandonCount = 0,
                        specialImprovements = emptyList()
                    ),
                    themes = listOf(
                        Theme(
                            id = 2,
                            name = Tag(4, "Firestarter", TagState.UNSELECTED, TagCategory.POWER),
                            group = "Magic",
                            might = Might.ORIGIN,
                            description = "Fire master",
                            quest = "Flame",
                            powerTags = listOf(Tag(5, "Fireball", TagState.UNSELECTED, TagCategory.POWER)),
                            weaknessTags = listOf(Tag(6, "Water Weakness", TagState.UNSELECTED, TagCategory.WEAKNESS)),
                            milestoneCount = 0,
                            improveCount = 0,
                            abandonCount = 0,
                            specialImprovements = emptyList()
                        )
                    ),
                    backpackTags = listOf(Tag(7, "Healing Potion", TagState.UNSELECTED, TagCategory.BACKPACK)),
                    storyTags = listOf(Tag(8, "Marked by Cult", TagState.UNSELECTED, TagCategory.POWER)),
                    status = listOf(Status(1, "Wounded", TagState.UNSELECTED, listOf(1, 2))),
                    relationships = emptyMap(),
                    quintessence = emptyList()
                )
            ),
            onDismissRequest = {},
            onEvent = {}
        )
    }
}
