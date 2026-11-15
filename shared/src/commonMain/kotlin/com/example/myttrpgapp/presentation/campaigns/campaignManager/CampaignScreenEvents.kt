package com.example.myttrpgapp.presentation.campaigns.campaignManager

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.model.campaign.CampaignStatus

interface CampaignScreenEvents {
    data class UpdateName(val value: String) : CampaignScreenEvents
    data class UpdateDescription(val value: String) : CampaignScreenEvents
    data class UpdateStartDate(val value: String) : CampaignScreenEvents
    data class UpdateMaxPlayerCount(val value: Int) : CampaignScreenEvents
    data class UpdatePrice(val value: Int) : CampaignScreenEvents
    data class UpdateStatus(val status: CampaignStatus) : CampaignScreenEvents
    object ToggleEditMode : CampaignScreenEvents
    object SaveCampaign : CampaignScreenEvents
    object CancelEdit : CampaignScreenEvents
    data class RemovePlayer(val player: User) : CampaignScreenEvents
    data class RemoveCharacter(val character: PlayerCharacter) : CampaignScreenEvents
    object DeleteCampaign : CampaignScreenEvents
}
