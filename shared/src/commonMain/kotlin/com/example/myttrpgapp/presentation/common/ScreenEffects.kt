package com.example.myttrpgapp.presentation.common

import com.example.myttrpgapp.domain.model.PlayerCharacter

/** One-shot events that must not live in an immutable screen state. */

sealed interface AuthEffect {
    data object NavigateToApp : AuthEffect
    data class ShowMessage(val text: String) : AuthEffect
}

sealed interface ProfileEffect {
    data class NavigateToCampaign(val campaignId: Int) : ProfileEffect
    data class NavigateToCharacter(val characterId: Int) : ProfileEffect
    data object Logout : ProfileEffect
    data class ShowMessage(val text: String) : ProfileEffect
}

sealed interface CharacterListEffect {
    data class NavigateToCharacter(val characterId: Int) : CharacterListEffect
    data object NavigateToCreateCharacter : CharacterListEffect
    data class ExportCharacter(val character: PlayerCharacter) : CharacterListEffect
    data class ShowMessage(val text: String) : CharacterListEffect
}

sealed interface CharacterCreateEffect {
    data class NavigateToCharacter(val characterId: Int) : CharacterCreateEffect
    data object NavigateBack : CharacterCreateEffect
    data class ShowMessage(val text: String) : CharacterCreateEffect
}

sealed interface CampaignSearchEffect {
    data class NavigateToCampaign(val campaignId: Int) : CampaignSearchEffect
    data class ShowMessage(val text: String) : CampaignSearchEffect
}

sealed interface CampaignEffect {
    data object NavigateBack : CampaignEffect
    data class ShowMessage(val text: String) : CampaignEffect
}

sealed interface CharacterSheetEffect {
    data object NavigateBack : CharacterSheetEffect
    data class ShowMessage(val text: String) : CharacterSheetEffect
}
