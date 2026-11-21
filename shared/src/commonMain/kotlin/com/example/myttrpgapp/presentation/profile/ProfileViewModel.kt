package com.example.myttrpgapp.presentation.profile

import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.model.User
import com.example.myttrpgapp.domain.model.UserAvatars
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.CampaignRepository
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.domain.repository.UserRepository
import com.example.myttrpgapp.presentation.common.MviViewModel
import com.example.myttrpgapp.presentation.common.ProfileEffect
import kotlinx.coroutines.flow.combine

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val characterRepository: CharacterRepository,
    private val campaignRepository: CampaignRepository,
) : MviViewModel<ProfileUiState, ProfileEvent, ProfileEffect>(ProfileUiState(isLoading = true)) {

    init {
        launch {
            authRepository.authState.collect { authUser ->
                setState { copy(authUser = authUser) }
            }
        }

        launch {
            userRepository.profile.collect { user ->
                if (user != null) applyUser(user)
            }
        }

        launch {
            combine(characterRepository.characters, campaignRepository.campaigns) { characters, campaigns ->
                characters to campaigns
            }.collect { (characters, campaigns) ->
                setState { copy(user = user.copy(characters = characters, campaigns = campaigns)) }
            }
        }

        launch {
            characterRepository.refresh()
            campaignRepository.refresh()
            userRepository.refresh().onFailure { error ->
                setState { copy(errorMessage = error.toAppException().userMessage) }
            }
            setState { copy(isLoading = false) }
        }
    }

    override fun onEvent(intent: ProfileEvent) {
        when (intent) {
            ProfileEvent.OnEditClick -> setState {
                copy(
                    isEditing = true,
                    editName = user.name,
                    editDescription = user.description,
                    errorMessage = null,
                )
            }

            ProfileEvent.OnCancelEditClick -> setState {
                copy(
                    isEditing = false,
                    editName = user.name,
                    editDescription = user.description,
                    errorMessage = null,
                )
            }

            is ProfileEvent.OnNameChange -> setState { copy(editName = intent.name) }
            is ProfileEvent.OnDescriptionChange -> setState { copy(editDescription = intent.description) }
            is ProfileEvent.OnAvatarSelect -> setState { copy(selectedAvatar = intent.avatar) }

            ProfileEvent.OnSaveClick -> save()
            is ProfileEvent.OnCampaignClick ->
                sendEffect(ProfileEffect.NavigateToCampaign(intent.campaign.id))
            is ProfileEvent.OnCharacterClick ->
                sendEffect(ProfileEffect.NavigateToCharacter(intent.character.id))

            ProfileEvent.OnChangePasswordClick ->
                sendEffect(ProfileEffect.ShowMessage("Password changes are not available yet"))

            ProfileEvent.OnLogoutClick -> logout()
        }
    }

    private fun applyUser(user: User) {
        setState {
            copy(
                // Repository lists carry the richer models (themes, tags, portraits);
                // keep them when the profile query only returns a shallow copy.
                user = user.copy(
                    campaigns = this.user.campaigns.ifEmpty { user.campaigns },
                    characters = this.user.characters.ifEmpty { user.characters },
                ),
                selectedAvatar = avatarFor(user),
                editName = if (isEditing) editName else user.name,
                editDescription = if (isEditing) editDescription else user.description,
            )
        }
    }

    private fun save() {
        val snapshot = currentState
        if (snapshot.isSaving) return

        val name = snapshot.editName.trim()
        if (name.isEmpty()) {
            setState { copy(errorMessage = "Enter a display name") }
            return
        }

        setState { copy(isSaving = true, errorMessage = null) }
        launch {
            userRepository.updateProfile(
                name = name,
                description = snapshot.editDescription.trim(),
                avatarId = snapshot.selectedAvatar.ordinal + 1,
            ).onSuccess {
                setState { copy(isEditing = false, isSaving = false) }
            }.onFailure { error ->
                setState {
                    copy(isSaving = false, errorMessage = error.toAppException().userMessage)
                }
            }
        }
    }

    private fun logout() {
        launch {
            authRepository.logout()
            sendEffect(ProfileEffect.Logout)
        }
    }

    private fun avatarFor(user: User): UserAvatars =
        UserAvatars.entries.getOrNull(user.avatarId - 1) ?: UserAvatars.AVATAR1
}
