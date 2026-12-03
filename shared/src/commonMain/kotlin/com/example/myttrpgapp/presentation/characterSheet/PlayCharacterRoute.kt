package com.example.myttrpgapp.presentation.characterSheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.Brown
import com.example.myhabitapp.ui.theme.MustardLight
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.presentation.characterSheet.common.Counter
import com.example.myttrpgapp.presentation.characterSheet.common.DiceRollDialog
import com.example.myttrpgapp.presentation.characterSheet.common.StatusComposable
import com.example.myttrpgapp.presentation.characterSheet.common.TagComposable
import com.example.myttrpgapp.presentation.characterSheet.common.ThemeComposable
import com.example.myttrpgapp.presentation.characterSheet.common.themeColumns
import com.example.myttrpgapp.presentation.characterSheet.common.themeItemWidth
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private data class RollNotificationInfo(
    val title: String,
    val icon: DrawableResource,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
private fun RollOutcomeIcon(
    iconRes: DrawableResource,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    val painter = if (isPreview) {
        painterResource(Res.drawable.status_selected)
    } else {
        painterResource(iconRes)
    }

    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayCharacterRoute(
    modifier: Modifier = Modifier,
    uiState: CharacterSheetUiState,
    onEvent: (CharacterSheetEvent) -> Unit,
    onEditCLick: () -> Unit
) {
    // Auto-dismiss roll notification after delay
    LaunchedEffect(uiState.rollOutcome) {
        if (uiState.rollOutcome != null) {
            delay(4000L)
            onEvent(CharacterSheetEvent.OnDismissRollOutcome)
        }
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(CharacterSheetEvent.OnOpenDiceRollDialog) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.play_icon),
                        contentDescription = stringResource(Res.string.dice_roll),
                        modifier = Modifier.width(16.dp)
                    )
                    Text(
                        text = stringResource(Res.string.dice_roll),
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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.character.portrait != null) {
                        Image(
                            bitmap = uiState.character.portrait,
                            contentDescription = stringResource(Res.string.character_portrait_of, uiState.character.name),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = uiState.character.name,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Counter(
                            count = uiState.character.promise,
                            maxCount = 5,
                            name = stringResource(Res.string.counter_promise),
                            modifier = Modifier,
                            onClick = {
                                onEvent(
                                    CharacterSheetEvent.OnPromiseClick(
                                        it
                                    )
                                )
                            }
                        )
                    }

                    Button(
                        onClick = { onEvent(CharacterSheetEvent.OnOpenDiceRollDialog) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.play_icon),
                            contentDescription = stringResource(Res.string.dice_roll),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(Res.string.dice_roll), style = MaterialTheme.typography.labelMedium)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { onEditCLick() },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.edit),
                            contentDescription = stringResource(Res.string.character_edit_content_desc)
                        )
                    }
                }

            // Description
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.character_description_title),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(
                        text = uiState.character.description,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // Quintessence
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.quintessence_title),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    if (uiState.character.quintessence.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.quintessence_empty),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    uiState.character.quintessence.forEach { quintessence ->
                        QuintessenceComposable(
                            quintessence = quintessence,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Fellowship theme
            ThemeComposable(
                theme = uiState.character.fellowshipTheme,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                onThemeNameClick = {
                    onEvent(CharacterSheetEvent.OnThemeNameClick(uiState.character.fellowshipTheme.id))
                },
                onPowerTagClick = {
                    onEvent(
                        CharacterSheetEvent.OnPowerTagClick(
                            it,
                            uiState.character.fellowshipTheme
                        )
                    )
                },
                onWeaknessTagClick = {
                    onEvent(
                        CharacterSheetEvent.OnWeaknessTagClick(
                            it,
                            uiState.character.fellowshipTheme
                        )
                    )
                },
                onImproveClick = {
                    onEvent(
                        CharacterSheetEvent.OnImproveClick(
                            it,
                            uiState.character.fellowshipTheme
                        )
                    )
                },
                onMilestoneClick = {
                    onEvent(
                        CharacterSheetEvent.OnMilestoneClick(
                            it,
                            uiState.character.fellowshipTheme
                        )
                    )
                },
                onAbandonClick = {
                    onEvent(
                        CharacterSheetEvent.OnAbandonClick(
                            it,
                            uiState.character.fellowshipTheme
                        )
                    )
                }
            )

            // All character themes
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = themeColumns(
                    maxWidth = maxWidth,
                    maxColumns = 2,
                    minItemWidth = 420.dp,
                )
                val itemWidth = themeItemWidth(
                    maxWidth = maxWidth,
                    columns = columns,
                    spacing = 8.dp,
                    maxItemWidth = 640.dp,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = columns,
                ) {
                    uiState.character.themes.forEach { theme ->
                        ThemeComposable(
                            theme = theme,
                            modifier = Modifier.width(itemWidth),
                            onThemeNameClick = {
                                onEvent(CharacterSheetEvent.OnThemeNameClick(theme.id))
                            },
                            onPowerTagClick = {
                                onEvent(
                                    CharacterSheetEvent.OnPowerTagClick(
                                        it,
                                        theme
                                    )
                                )
                            },
                            onWeaknessTagClick = {
                                onEvent(
                                    CharacterSheetEvent.OnWeaknessTagClick(
                                        it,
                                        theme
                                    )
                                )
                            },
                            onImproveClick = {
                                onEvent(
                                    CharacterSheetEvent.OnImproveClick(
                                        it,
                                        theme
                                    )
                                )
                            },
                            onMilestoneClick = {
                                onEvent(
                                    CharacterSheetEvent.OnMilestoneClick(
                                        it,
                                        theme
                                    )
                                )
                            },
                            onAbandonClick = {
                                onEvent(
                                    CharacterSheetEvent.OnAbandonClick(
                                        it,
                                        theme
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // Backpack theme
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.backpack_title),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.character.backpackTags.forEach { tag ->
                            TagComposable(
                                tag = tag,
                                onClick = {
                                    onEvent(
                                        CharacterSheetEvent.OnBackpackTagClick(
                                            tag
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Story tags and statuses
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.story_tags_statuses_title),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    if (uiState.character.storyTags.isEmpty() && uiState.character.status.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.story_tags_statuses_empty),
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.character.storyTags.forEach { tag ->
                                TagComposable(
                                    tag = tag,
                                    onClick = {
                                        onEvent(
                                            CharacterSheetEvent.OnStoryTagClick(
                                                tag
                                            )
                                        )
                                    }
                                )
                            }
                            uiState.character.status.forEach { status ->
                                StatusComposable(
                                    status = status,
                                    modifier = Modifier,
                                    onStatusClick = {
                                        onEvent(
                                            CharacterSheetEvent.OnStatusClick(
                                                status
                                            )
                                        )
                                    },
                                    onLevelClick = {
                                        onEvent(
                                            CharacterSheetEvent.OnStatusLevelClick(
                                                status,
                                                it
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Roll Outcome Notification on top of everything at the bottom!
        AnimatedVisibility(
            visible = uiState.rollOutcome != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = with(this) { Modifier.align(Alignment.BottomCenter) }
                .padding(start = 16.dp, end = 16.dp, bottom = 80.dp)
        ) {
            uiState.rollOutcome?.let { outcome ->
                val info = when {
                    outcome.total >= 10 -> RollNotificationInfo(
                        stringResource(Res.string.roll_success),
                        Res.drawable.success,
                        MustardLight,
                        Brown
                    )
                    outcome.total >= 7 -> RollNotificationInfo(
                        stringResource(Res.string.roll_success_consequences),
                        Res.drawable.snc,
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    else -> RollNotificationInfo(
                        stringResource(Res.string.roll_consequences),
                        Res.drawable.consequences,
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = info.containerColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RollOutcomeIcon(
                            iconRes = info.icon,
                            contentDescription = info.title,
                            modifier = Modifier.size(48.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = info.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = info.contentColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    Res.string.dice_roll_total,
                                    outcome.total,
                                    outcome.die1,
                                    outcome.die2,
                                    if (outcome.modifier >= 0) "+ ${outcome.modifier}" else "- ${abs(outcome.modifier)}",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = info.contentColor.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Dice Roll Dialog
    if (uiState.isDiceRollDialogOpen) {
        DiceRollDialog(
            uiState = uiState,
            onDismissRequest = { onEvent(CharacterSheetEvent.OnDismissDiceRollDialog) },
            onEvent = onEvent
        )
    }
}
}

@Composable
fun QuintessenceComposable(
    modifier: Modifier = Modifier,
    quintessence: Quintessence
) {
    val lineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.bodyMedium.lineHeight.toDp()
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Image(
            painter = painterResource(Res.drawable.status_selected),
            contentDescription = null,
            modifier = Modifier.height(lineHeight)
        )
        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = quintessence.name,
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = quintessence.description,
            )
        }
    }
}

private fun samplePreviewCharacter() = PlayerCharacter(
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
)

@Preview(showBackground = true, heightDp = 1800)
@Composable
fun CharacterRoutePreview() {
    TTRPGAppTheme {
        PlayCharacterRoute(
            modifier = Modifier.padding(16.dp),
            uiState = CharacterSheetUiState(

                character = samplePreviewCharacter()
            ),
            onEvent = {},
            onEditCLick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RollOutcomeSuccessNotificationPreview() {
    TTRPGAppTheme {
        PlayCharacterRoute(
            modifier = Modifier.padding(16.dp),
            uiState = CharacterSheetUiState(
                character = samplePreviewCharacter(),
                rollOutcome = RollOutcome(die1 = 5, die2 = 5, modifier = 2, total = 12)
            ),
            onEvent = {},
            onEditCLick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RollOutcomeSncNotificationPreview() {
    TTRPGAppTheme {
        PlayCharacterRoute(
            modifier = Modifier.padding(16.dp),
            uiState = CharacterSheetUiState(
                character = samplePreviewCharacter(),
                rollOutcome = RollOutcome(die1 = 4, die2 = 3, modifier = 1, total = 8)
            ),
            onEvent = {},
            onEditCLick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RollOutcomeConsequencesNotificationPreview() {
    TTRPGAppTheme {
        PlayCharacterRoute(
            modifier = Modifier.padding(16.dp),
            uiState = CharacterSheetUiState(
                character = samplePreviewCharacter(),
                rollOutcome = RollOutcome(die1 = 2, die2 = 3, modifier = 0, total = 5)
            ),
            onEvent = {},
            onEditCLick = {}
        )
    }
}
