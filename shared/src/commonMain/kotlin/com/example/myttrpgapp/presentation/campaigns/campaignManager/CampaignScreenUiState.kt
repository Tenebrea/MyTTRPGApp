package com.example.myttrpgapp.presentation.campaigns.campaignManager

import com.example.myttrpgapp.domain.model.campaign.Campaign
import com.example.myttrpgapp.domain.model.campaign.CampaignStatus

data class CampaignScreenUiState(
    val campaign: Campaign = Campaign(
        id = 0,
        name = "",
        description = "",
        characters = emptyList(),
        startDate = null,
        players = emptyList(),
        maxPlayerCount = 4,
        price = 0,
        status = CampaignStatus.LOOKING_FOR_PLAYERS,
        gmId = 0,
        isFavorite = false
    ),
    val isEdit: Boolean = false,
    val isInputError: Boolean = false,
    val isNetworkError: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
