package com.example.myttrpgapp.presentation.campaigns.campaignSearch

import com.example.myttrpgapp.domain.model.campaign.Campaign
import com.example.myttrpgapp.domain.model.campaign.CampaignStatus
import com.example.myttrpgapp.domain.repository.CampaignRepository
import com.example.myttrpgapp.presentation.common.CampaignSearchEffect
import com.example.myttrpgapp.presentation.common.MviViewModel
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.campaign_search_application_sent
import myttrpgapp.shared.generated.resources.campaign_search_error_apply
import myttrpgapp.shared.generated.resources.campaign_search_error_favorites
import myttrpgapp.shared.generated.resources.campaign_search_error_load
import org.jetbrains.compose.resources.getString

class CampaignSearchViewModel(
    private val campaignRepository: CampaignRepository,
) : MviViewModel<CampaignSearchUiState, CampaignSearchEvents, CampaignSearchEffect>(
    CampaignSearchUiState(),
) {

    init { launch { search() } }

    override fun onEvent(intent: CampaignSearchEvents) {
        when (intent) {
            is CampaignSearchEvents.UpdateSearch -> {
                setState { copy(searchTerm = intent.value) }
                launch { search() }
            }

            is CampaignSearchEvents.ToggleFilter -> {
                setState {
                    copy(
                        filterToggles = if (intent.filter in filterToggles) {
                            filterToggles - intent.filter
                        } else {
                            filterToggles + intent.filter
                        },
                    )
                }
                launch { search() }
            }

            CampaignSearchEvents.ClearFilters -> {
                setState { copy(filterToggles = emptyList()) }
                launch { search() }
            }

            CampaignSearchEvents.ToggleFiltersVisible ->
                setState { copy(filtersVisible = !filtersVisible) }

            is CampaignSearchEvents.ApplyToCampaign -> apply(intent.campaign.id)

            is CampaignSearchEvents.ToggleFavoriteCampaign -> {
                val favorite = !intent.campaign.isFavorite
                setState {
                    copy(
                        campaigns = campaigns.map {
                            if (it.id == intent.campaign.id) it.copy(isFavorite = favorite) else it
                        },
                    )
                }
                launch {
                    campaignRepository.toggleFavorite(intent.campaign.id, favorite)
                        .onFailure {
                            sendEffect(
                                CampaignSearchEffect.ShowMessage(
                                    getString(Res.string.campaign_search_error_favorites),
                                ),
                            )
                        }
                }
            }
        }
    }

    private suspend fun search() {
        val snapshot = currentState
        campaignRepository.search(snapshot.searchTerm)
            .onSuccess { results ->
                val filtered = results.filter { campaign -> matchesFilters(campaign, snapshot.filterToggles) }
                setState { copy(campaigns = filtered) }
            }
            .onFailure {
                sendEffect(
                    CampaignSearchEffect.ShowMessage(
                        getString(Res.string.campaign_search_error_load),
                    ),
                )
            }
    }

    private fun matchesFilters(campaign: Campaign, filters: List<CampaignFilter>): Boolean {
        if (filters.isEmpty()) return true
        return filters.all { filter ->
            when (filter) {
                CampaignFilter.FREE -> campaign.price == 0
                CampaignFilter.LOOKING_FOR_PLAYERS ->
                    campaign.status == CampaignStatus.LOOKING_FOR_PLAYERS
            }
        }
    }

    private fun apply(campaignId: Int) {
        launch {
            campaignRepository.joinCampaign(campaignId)
                .onSuccess {
                    sendEffect(
                        CampaignSearchEffect.ShowMessage(
                            getString(Res.string.campaign_search_application_sent),
                        ),
                    )
                }
                .onFailure {
                    sendEffect(
                        CampaignSearchEffect.ShowMessage(
                            getString(Res.string.campaign_search_error_apply),
                        ),
                    )
                }
        }
    }
}
