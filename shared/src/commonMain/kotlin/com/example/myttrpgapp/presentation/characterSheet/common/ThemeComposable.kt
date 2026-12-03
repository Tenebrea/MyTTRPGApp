package com.example.myttrpgapp.presentation.characterSheet.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.presentation.common.mightLabel
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeComposable(
    theme: Theme,
    modifier: Modifier = Modifier,
    onThemeNameClick: (Theme) -> Unit,
    onPowerTagClick: (Tag) -> Unit,
    onWeaknessTagClick: (Tag) -> Unit,
    onImproveClick: (Int) -> Unit,
    onMilestoneClick: (Int) -> Unit,
    onAbandonClick: (Int) -> Unit,
) {
    Box(modifier = modifier) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = theme.group,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)

                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val lineHeightDp = with(LocalDensity.current) {
                        MaterialTheme.typography.bodyMedium.lineHeight.toDp()
                    }
                    val isPreview = LocalInspectionMode.current
                    val mightPainter = if (isPreview) {
                        painterResource(Res.drawable.status_selected)
                    } else {
                        painterResource(
                            when (theme.might) {
                                Might.ORIGIN -> Res.drawable.origin_theme
                                Might.ADVENTURE -> Res.drawable.adventure_theme
                                Might.GREATNESS -> Res.drawable.greatness_theme
                            }
                        )
                    }
                    Image(
                        painter = mightPainter,
                        contentDescription = stringResource(Res.string.theme_might_level, mightLabel(theme.might)),
                        modifier = Modifier.height(lineHeightDp * 2)
                    )
                    TagComposable(
                        tag = theme.name,
                        onClick = { onThemeNameClick(theme) },
                        isThemeName = true
                    )
                }
                if (theme.description.isNotBlank()) {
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
                            Text(
                                text = theme.description,
                                modifier = Modifier.padding(top = 8.dp),
                                maxLines = 5,
                            )
                        }
                    }
                }

                if (theme.powerTags.isNotEmpty() || theme.weaknessTags.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        theme.powerTags.forEach { tag ->
                            TagComposable(
                                tag = tag,
                                onClick = { onPowerTagClick(tag) }
                            )
                        }
                        theme.weaknessTags.forEach { tag ->
                            TagComposable(
                                tag = tag,
                                onClick = { onWeaknessTagClick(tag) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Counter(
                            count = theme.milestoneCount,
                            name = stringResource(Res.string.counter_milestone),
                            modifier = Modifier.weight(1f),
                            onClick = onMilestoneClick
                        )
                        Counter(
                            count = theme.abandonCount,
                            name = stringResource(Res.string.counter_abandon),
                            modifier = Modifier.weight(1f),
                            onClick = onAbandonClick
                        )
                    }
                    Counter(
                        count = theme.improveCount,
                        name = stringResource(Res.string.counter_improve),
                        onClick = onImproveClick
                    )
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
                        Text(
                            text = theme.quest,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                if (theme.specialImprovements.isNotEmpty()) {
                    theme.specialImprovements.forEach {
                        SpecialImprovementComposable(
                            specialImprovement = it,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpecialImprovementComposable(
    modifier: Modifier = Modifier,
    specialImprovement: SpecialImprovement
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
                text = specialImprovement.name,
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = specialImprovement.description,
            )
        }
    }
}

@Composable
fun Counter(
    count: Int,
    modifier: Modifier = Modifier,
    maxCount: Int = 3,
    name: String,
    onClick: (Int) -> Unit
) {
    val lineHeightDp = with(LocalDensity.current) {
        MaterialTheme.typography.bodyMedium.lineHeight.toDp()
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = name,
            modifier = Modifier
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 1..maxCount) {
                val isSelected = i <= count
                Image(
                    painter = if (isSelected) {
                        painterResource(Res.drawable.status_selected)
                    } else {
                        painterResource(Res.drawable.status_selectable)
                    },
                    contentDescription = if (isSelected) {
                        stringResource(Res.string.counter_selected_desc, name, i)
                    } else {
                        stringResource(Res.string.counter_unselected_desc, name, i)
                    },
                    modifier = Modifier
                        .clickable { onClick(if (i == count) i - 1 else i) }
                        .height(lineHeightDp)
                )
            }
        }
    }
}

@Preview
@Composable
fun ThemeComposablePreview() {
    TTRPGAppTheme {
        ThemeComposable(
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
                        id = 3,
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
                    ),
                    SpecialImprovement(
                        id = 1,
                        name = "Black sheep",
                        description = "You're allowed to do everything"
                    )
                ),
                group = "Magic",
                might = Might.ORIGIN
            ),
            onThemeNameClick = {},
            onPowerTagClick = {},
            onWeaknessTagClick = {},
            onImproveClick = {},
            onMilestoneClick = {},
            onAbandonClick = {}
        )
    }
}