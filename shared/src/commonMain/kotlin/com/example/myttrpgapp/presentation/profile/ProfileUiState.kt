package com.example.myttrpgapp.presentation.profile

import com.example.myttrpgapp.domain.model.AuthUser
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.model.UserAvatars

data class ProfileUiState(
    val user: User = User(
        id = 0,
        name = "",
        email = "",
        password = "",
        description = "",
        campaigns = emptyList(),
        characters = emptyList()
    ),
    val authUser: AuthUser? = null,
    /** The avatar persisted on the server. */
    val selectedAvatar: UserAvatars = UserAvatars.AVATAR1,
    /** The avatar being chosen in the current edit session; only committed on Save. */
    val draftAvatar: UserAvatars = UserAvatars.AVATAR1,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val editName: String = "",
    val editDescription: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val displayedAvatar: UserAvatars
        get() = if (isEditing) draftAvatar else selectedAvatar
}
