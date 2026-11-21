package com.example.myttrpgapp.navigation

import kotlinx.serialization.Serializable

/** Type-safe destinations. Int ids are the stable domain ids exposed by the repositories. */
@Serializable
data object AuthScreen

@Serializable
data object CampaignSearchScreen

@Serializable
data object CharacterListScreen

@Serializable
data object ProfileScreen

@Serializable
data object CharacterCreateScreen

@Serializable
data class CampaignDetailScreen(val campaignId: Int)

@Serializable
data class CharacterDetailScreen(val characterId: Int)
