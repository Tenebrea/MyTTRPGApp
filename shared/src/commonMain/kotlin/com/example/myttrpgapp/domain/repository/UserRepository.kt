package com.example.myttrpgapp.domain.repository

import com.example.myttrpgapp.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface UserRepository {
    val profile: StateFlow<User?>

    suspend fun refresh(): Result<User?>

    suspend fun updateProfile(name: String, description: String, avatarId: Int): Result<Unit>

    /** Resolves a username to the domain id used when creating an invitation. */
    suspend fun findUserByUsername(username: String): Result<Int?>
}
