package com.example.myttrpgapp.presentation.campaigns.campaignManager.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.model.campaign.Campaign
import com.example.myttrpgapp.domain.model.campaign.CampaignStatus
import com.example.myttrpgapp.presentation.campaigns.campaignManager.CampaignScreenEvents
import com.example.myttrpgapp.presentation.campaigns.campaignManager.CampaignScreenUiState
import com.example.myttrpgapp.presentation.common.campaignStatusLabel
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampaignScreenEditContent(
    uiState: CampaignScreenUiState,
    onEvent: (CampaignScreenEvents) -> Unit,
    modifier: Modifier = Modifier
) {
    val campaign = uiState.campaign

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(Res.string.campaign_info_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )

            // Campaign Name Input
            OutlinedTextField(
                value = campaign.name,
                onValueChange = { onEvent(CampaignScreenEvents.UpdateName(it)) },
                label = { Text(stringResource(Res.string.campaign_name_label)) },
                placeholder = { Text(stringResource(Res.string.campaign_name_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = uiState.isInputError && campaign.name.isBlank()
            )

            // Description Input
            OutlinedTextField(
                value = campaign.description,
                onValueChange = { onEvent(CampaignScreenEvents.UpdateDescription(it)) },
                label = { Text(stringResource(Res.string.common_description)) },
                placeholder = { Text(stringResource(Res.string.campaign_description_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                maxLines = 6,
                isError = uiState.isInputError && campaign.description.isBlank()
            )

            // Start Date Input
            OutlinedTextField(
                value = campaign.startDate?.toString() ?: "",
                onValueChange = { onEvent(CampaignScreenEvents.UpdateStartDate(it)) },
                label = { Text(stringResource(Res.string.campaign_start_date_label)) },
                placeholder = { Text(stringResource(Res.string.campaign_start_date_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Max Players & Price Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = campaign.maxPlayerCount.toString(),
                    onValueChange = {
                        val maxCount = it.toIntOrNull() ?: 1
                        onEvent(CampaignScreenEvents.UpdateMaxPlayerCount(maxCount))
                    },
                    label = { Text(stringResource(Res.string.campaign_max_players)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                OutlinedTextField(
                    value = campaign.price.toString(),
                    onValueChange = {
                        val priceVal = it.toIntOrNull() ?: 0
                        onEvent(CampaignScreenEvents.UpdatePrice(priceVal))
                    },
                    label = { Text(stringResource(Res.string.campaign_price_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            // Status Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.campaign_status_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CampaignStatus.entries.forEach { status ->
                        FilterChip(
                            selected = campaign.status == status,
                            onClick = { onEvent(CampaignScreenEvents.UpdateStatus(status)) },
                            label = {
                                Text(text = campaignStatusLabel(status))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Save & Cancel Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onEvent(CampaignScreenEvents.CancelEdit) },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(Res.string.common_cancel))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = { onEvent(CampaignScreenEvents.SaveCampaign) },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.play_icon),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.campaign_save_changes))
                }
            }
        }
    }
}

@Preview
@Composable
fun CampaignScreenEditContentPreview() {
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
        CampaignScreenEditContent(
            uiState = CampaignScreenUiState(
                campaign = sampleCampaign,
                isEdit = true
            ),
            onEvent = {}
        )
    }
}