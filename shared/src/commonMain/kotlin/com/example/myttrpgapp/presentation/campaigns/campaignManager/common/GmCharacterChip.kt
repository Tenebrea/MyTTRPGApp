package com.example.myttrpgapp.presentation.campaigns.campaignManager.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.presentation.util.toImageBitmap
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun GmCharacterChip(
    character: PlayerCharacter,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val portraitBitmap: ImageBitmap = if (character.portrait == null) {
        val placeholderImage = painterResource(Res.drawable.placeholder_image)
        placeholderImage.toImageBitmap(
            size = placeholderImage.intrinsicSize,
            density = LocalDensity.current
        )
    } else {
        character.portrait
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = CardDefaults.outlinedCardBorder()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Image(
                bitmap = portraitBitmap,
                contentDescription = stringResource(Res.string.character_portrait_of, character.name),
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = character.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                painter = painterResource(Res.drawable.remove),
                contentDescription = stringResource(Res.string.character_remove, character.name),
                modifier = Modifier
                    .size(14.dp)
                    .clickable { onRemove() },
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Preview
@Composable
fun GmCharacterChipPreview() {
    val sampleCharacter = PlayerCharacter(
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
            description = "Bond",
            quest = "Quest",
            powerTags = emptyList(),
            weaknessTags = emptyList(),
            milestoneCount = 0,
            improveCount = 0,
            abandonCount = 0,
            specialImprovements = emptyList()
        ),
        themes = emptyList(),
        backpackTags = emptyList(),
        storyTags = emptyList(),
        status = emptyList(),
        relationships = emptyMap(),
        quintessence = emptyList()
    )

    TTRPGAppTheme {
        GmCharacterChip(
            character = sampleCharacter,
            onRemove = {}
        )
    }
}