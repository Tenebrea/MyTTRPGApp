package com.example.myttrpgapp.presentation.campaigns.campaignManager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.model.campaign.Campaign
import com.example.myttrpgapp.domain.model.campaign.CampaignStatus
import com.example.myttrpgapp.presentation.campaigns.campaignManager.common.CampaignScreenEditContent
import com.example.myttrpgapp.presentation.campaigns.campaignManager.common.CampaignScreenViewContent
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.campaign_edit_content_desc
import myttrpgapp.shared.generated.resources.campaign_edit_title
import myttrpgapp.shared.generated.resources.campaign_error_input
import myttrpgapp.shared.generated.resources.campaign_error_network
import myttrpgapp.shared.generated.resources.campaign_gm_view
import myttrpgapp.shared.generated.resources.campaign_loading
import myttrpgapp.shared.generated.resources.campaign_manager_title
import myttrpgapp.shared.generated.resources.campaign_save_content_desc
import myttrpgapp.shared.generated.resources.common_cancel
import myttrpgapp.shared.generated.resources.common_save
import myttrpgapp.shared.generated.resources.edit
import myttrpgapp.shared.generated.resources.play_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CampaignScreen(
    modifier: Modifier = Modifier,
    uiState: CampaignScreenUiState = CampaignScreenUiState(),
    onEvent: (CampaignScreenEvents) -> Unit = {}
) {
    Scaffold(
        modifier = modifier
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
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(Res.string.campaign_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // GM Screen Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.isEdit) stringResource(Res.string.campaign_edit_title) else stringResource(Res.string.campaign_manager_title),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(Res.string.campaign_gm_view),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Action Button: Edit Toggle / Save
                            if (uiState.isEdit) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onEvent(CampaignScreenEvents.CancelEdit) },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(stringResource(Res.string.common_cancel))
                                    }
                                    Button(
                                        onClick = { onEvent(CampaignScreenEvents.SaveCampaign) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        )
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.play_icon),
                                            contentDescription = stringResource(Res.string.campaign_save_content_desc),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(Res.string.common_save))
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = { onEvent(CampaignScreenEvents.ToggleEditMode) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.edit),
                                        contentDescription = stringResource(Res.string.campaign_edit_content_desc),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Error Banner (if any)
                        if (uiState.isInputError || uiState.isNetworkError || uiState.errorMessage != null) {
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                                ),
                                border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(MaterialTheme.colorScheme.error))
                            ) {
                                Text(
                                    text = uiState.errorMessage ?: if (uiState.isInputError) stringResource(Res.string.campaign_error_input) else stringResource(Res.string.campaign_error_network),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Content according to mode (View vs Edit)
                        if (uiState.isEdit) {
                            CampaignScreenEditContent(
                                uiState = uiState,
                                onEvent = onEvent
                            )
                        } else {
                            CampaignScreenViewContent(
                                uiState = uiState,
                                onEvent = onEvent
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
fun CampaignScreenViewPreview() {
    val samplePlayers = listOf(
        User(1, "Alice", "alice@example.com", "", "", emptyList(), emptyList()),
        User(2, "Bob", "bob@example.com", "", "", emptyList(), emptyList())
    )

    val sampleCampaign = Campaign(
        id = 1,
        name = "Curse of Strahd - Gothic Horror",
        description = "Under raging storm clouds, the vampire Count Strahd von Zarovich stands silhouetted against the ancient walls of Castle Ravenloft. Rumbling thunder shakes the castle towers.",
        characters = emptyList(),
        startDate = null,
        players = samplePlayers,
        maxPlayerCount = 5,
        price = 15,
        status = CampaignStatus.LOOKING_FOR_PLAYERS,
        gmId = 42,
        isFavorite = true
    )

    TTRPGAppTheme {
        CampaignScreen(
            uiState = CampaignScreenUiState(
                campaign = sampleCampaign,
                isEdit = false
            ),
            onEvent = {}
        )
    }
}

@Preview
@Composable
fun CampaignScreenEditPreview() {
    val sampleCampaign = Campaign(
        id = 1,
        name = "Curse of Strahd",
        description = "A gothic horror campaign set in the land of Barovia.",
        characters = emptyList(),
        startDate = null,
        players = emptyList(),
        maxPlayerCount = 4,
        price = 10,
        status = CampaignStatus.LOOKING_FOR_PLAYERS,
        gmId = 42,
        isFavorite = false
    )

    TTRPGAppTheme {
        CampaignScreen(
            uiState = CampaignScreenUiState(
                campaign = sampleCampaign,
                isEdit = true
            ),
            onEvent = {}
        )
    }
}
