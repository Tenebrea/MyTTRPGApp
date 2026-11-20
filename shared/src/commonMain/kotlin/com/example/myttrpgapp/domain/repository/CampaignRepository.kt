package com.example.myttrpgapp.domain.repository

import com.example.myttrpgapp.domain.model.campaign.Campaign
import kotlinx.coroutines.flow.StateFlow

interface CampaignRepository {
    val campaigns: StateFlow<List<Campaign>>

    suspend fun refresh(): Result<Unit>

    /** Returns all discoverable campaigns; filtering is applied in the view model. */
    suspend fun search(query: String): Result<List<Campaign>>

    suspend fun getCampaign(id: Int): Result<Campaign?>

    suspend fun createCampaign(
        name: String,
        description: String,
        statusName: String,
        maxPlayerCount: Int,
        price: Int,
    ): Result<Int>

    suspend fun updateCampaign(campaign: Campaign): Result<Unit>

    suspend fun deleteCampaign(id: Int): Result<Unit>

    suspend fun joinCampaign(id: Int): Result<Unit>

    suspend fun leaveCampaign(id: Int): Result<Unit>

    suspend fun toggleFavorite(id: Int, favorite: Boolean): Result<Unit>

    suspend fun addCharacterToCampaign(campaignId: Int, characterId: Int): Result<Unit>

    suspend fun removeCharacterFromCampaign(campaignId: Int, characterId: Int): Result<Unit>

    suspend fun removeMember(campaignId: Int, userId: Int): Result<Unit>

    suspend fun inviteByUsername(campaignId: Int, username: String): Result<Unit>
}
