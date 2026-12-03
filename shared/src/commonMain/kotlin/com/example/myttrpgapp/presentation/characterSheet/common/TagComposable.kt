package com.example.myttrpgapp.presentation.characterSheet.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.SelectedPowerTagColor
import com.example.myhabitapp.ui.theme.SelectedWeaknessTagColor
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TagComposable(
    tag: Tag,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    isThemeName: Boolean = false
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .clickable { onClick() },
            shape = RoundedCornerShape(if (isThemeName) 4.dp else 16.dp),
            colors = CardDefaults.cardColors(
                when (tag.tagState) {
                    TagState.SELECTED -> {
                        when (tag.tagCategory) {
                            TagCategory.POWER -> SelectedPowerTagColor
                            TagCategory.WEAKNESS -> SelectedWeaknessTagColor
                            TagCategory.STORY -> SelectedPowerTagColor
                            TagCategory.BACKPACK -> SelectedPowerTagColor
                        }
                    }
                    TagState.WEAKENED -> {
                        SelectedWeaknessTagColor
                    }
                    else -> {
                        when (tag.tagCategory) {
                            TagCategory.POWER -> MaterialTheme.colorScheme.primary
                            TagCategory.WEAKNESS -> MaterialTheme.colorScheme.secondary
                            TagCategory.STORY -> MaterialTheme.colorScheme.primary
                            TagCategory.BACKPACK -> MaterialTheme.colorScheme.primary
                        }
                    }
                }
            ),
            elevation = CardDefaults.cardElevation(4.dp),
            border = CardDefaults.outlinedCardBorder()
        ) {
            Row {
                if (tag.tagState == TagState.BURNING) {
                    val lineHeightDp = with(LocalDensity.current) {
                        MaterialTheme.typography.bodyMedium.lineHeight.toDp()
                    }
                    Image(
                        painter = painterResource(Res.drawable.burning),
                        contentDescription = stringResource(Res.string.dice_burning_tag),
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp).height(lineHeightDp)
                    )
                }
                if (isThemeName) {
                    Text(
                        text = tag.name,
                        modifier = Modifier.padding(4.dp),
                        style = MaterialTheme.typography.displayMedium
                            .plus(TextStyle(textDecoration = if (tag.tagState == TagState.SCRATCHED) TextDecoration.LineThrough else null)),
                        color = when (tag.tagCategory) {
                            TagCategory.POWER -> MaterialTheme.colorScheme.onPrimary
                            TagCategory.WEAKNESS -> MaterialTheme.colorScheme.onSecondary
                            TagCategory.STORY -> MaterialTheme.colorScheme.onPrimary
                            TagCategory.BACKPACK -> MaterialTheme.colorScheme.onPrimary
                        }
                    )
                } else {
                    Text(
                        text = tag.name,
                        modifier = Modifier.padding(4.dp),
                        style = MaterialTheme.typography.bodyMedium
                            .plus(TextStyle(textDecoration = if (tag.tagState == TagState.SCRATCHED) TextDecoration.LineThrough else null)),
                        color = when (tag.tagCategory) {
                            TagCategory.POWER -> MaterialTheme.colorScheme.onPrimary
                            TagCategory.WEAKNESS -> MaterialTheme.colorScheme.onSecondary
                            TagCategory.STORY -> MaterialTheme.colorScheme.onPrimary
                            TagCategory.BACKPACK -> MaterialTheme.colorScheme.onPrimary
                        }
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun TagPreview() {
    TTRPGAppTheme(darkTheme = true) {
        TagComposable(
            Tag(
                1,
                "Some pretty long text",
                TagState.BURNING,
                TagCategory.POWER
            ),
            onClick = {},
        )
    }
}