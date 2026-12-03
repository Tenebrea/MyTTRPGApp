package com.example.myttrpgapp.presentation.campaigns.campaignManager

import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.campaign.Campaign
import com.example.myttrpgapp.domain.repository.CampaignRepository
import com.example.myttrpgapp.presentation.common.CampaignEffect
import com.example.myttrpgapp.presentation.common.MviViewModel
import com.example.myttrpgapp.presentation.common.localizedUserMessage
import kotlinx.datetime.LocalDate
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.campaign_error_name_required
import myttrpgapp.shared.generated.resources.campaign_error_not_found
import org.jetbrains.compose.resources.getString

class CampaignViewModel(
    private val campaignRepository: CampaignRepository,
) : MviViewModel<CampaignScreenUiState, CampaignScreenEvents, CampaignEffect>(
    CampaignScreenUiState(isLoading = true),
) {

    private var campaignId: Int = 0

    fun load(id: Int) {
        if (campaignId == id && currentState.campaign.id == id) return
        campaignId = id
        launch { reload() }
    }

    private suspend fun reload() {
        campaignRepository.getCampaign(campaignId)
            .onSuccess { campaign ->
                if (campaign != null) setState { copy(campaign = campaign, isLoading = false) }
                else {
                    val message = getString(Res.string.campaign_error_not_found)
                    setState { copy(isLoading = false, errorMessage = message) }
                }
            }
            .onFailure { error ->
                val message = error.toAppException().localizedUserMessage()
                setState { copy(isLoading = false, errorMessage = message) }
            }
    }

    override fun onEvent(intent: CampaignScreenEvents) {
        when (intent) {
            is CampaignScreenEvents.UpdateName ->
                setState { copy(campaign = campaign.copy(name = intent.value)) }

            is CampaignScreenEvents.UpdateDescription ->
                setState { copy(campaign = campaign.copy(description = intent.value)) }

            is CampaignScreenEvents.UpdateStartDate -> setState {
                val date = runCatching { LocalDate.parse(intent.value) }.getOrNull()
                copy(campaign = campaign.copy(startDate = date))
            }

            is CampaignScreenEvents.UpdateMaxPlayerCount ->
                setState { copy(campaign = campaign.copy(maxPlayerCount = intent.value)) }

            is CampaignScreenEvents.UpdatePrice ->
                setState { copy(campaign = campaign.copy(price = intent.value)) }

            is CampaignScreenEvents.UpdateStatus ->
                setState { copy(campaign = campaign.copy(status = intent.status)) }

            CampaignScreenEvents.ToggleEditMode -> setState { copy(isEdit = !isEdit, errorMessage = null) }

            CampaignScreenEvents.SaveCampaign -> save()

            CampaignScreenEvents.CancelEdit -> {
                setState { copy(isEdit = false) }
                launch { reload() }
            }

            is CampaignScreenEvents.RemovePlayer -> removeMember(intent.player.id)
            is CampaignScreenEvents.RemoveCharacter -> removeCharacter(intent.character.id)
            CampaignScreenEvents.DeleteCampaign -> delete()
        }
    }

    private fun save() {
        val campaign = currentState.campaign
        if (campaign.name.isBlank()) {
            launch {
                val message = getString(Res.string.campaign_error_name_required)
                setState { copy(isInputError = true, errorMessage = message) }
            }
            return
        }
        setState { copy(isLoading = true, isInputError = false, isNetworkError = false) }
        launch {
            campaignRepository.updateCampaign(campaign)
                .onSuccess { setState { copy(isEdit = false, isLoading = false) } }
                .onFailure { error -> handleError(error) }
        }
    }

    private fun removeMember(userId: Int) {
        launch {
            campaignRepository.removeMember(campaignId, userId)
                .onFailure { error -> handleError(error) }
        }
    }

    private fun removeCharacter(characterId: Int) {
        launch {
            campaignRepository.removeCharacterFromCampaign(campaignId, characterId)
                .onSuccess { reload() }
                .onFailure { error -> handleError(error) }
        }
    }

    private fun delete() {
        launch {
            campaignRepository.deleteCampaign(campaignId)
                .onSuccess { sendEffect(CampaignEffect.NavigateBack) }
                .onFailure { error -> handleError(error) }
        }
    }

    private fun handleError(error: Throwable) {
        launch {
            val message = error.toAppException().localizedUserMessage()
            setState {
                copy(
                    isLoading = false,
                    isNetworkError = error is AppException.Network,
                    errorMessage = message,
                )
            }
        }
    }
}
