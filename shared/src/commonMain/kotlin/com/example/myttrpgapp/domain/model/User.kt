package com.example.myttrpgapp.domain.model

import com.example.myttrpgapp.domain.model.campaign.Campaign

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val password: String,
    val description: String,
    val campaigns: List<Campaign>,
    val characters: List<PlayerCharacter>,
    val username: String = "",
    /** One-based index into [UserAvatars.entries]. */
    val avatarId: Int = 1,
)
