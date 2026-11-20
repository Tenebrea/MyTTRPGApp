package com.example.myttrpgapp.presentation.profile

import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.model.UserAvatars
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.CampaignRepository
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.domain.repository.UserRepository
import com.example.myttrpgapp.presentation.common.MviViewModel
import com.example.myttrpgapp.presentation.common.ProfileEffect

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val characterRepository: CharacterRepository,
    private val campaignRepository: CampaignRepository,
) : MviViewModel<ProfileUiState, ProfileEvent, ProfileEffect>(ProfileUiState(isLoading = true)) {

    init {
        launch {
            characterRepository.refresh()
            campaignRepository.refresh()
            userRepository.refresh().onSuccess { user ->
                if (user != null) {
                    setState {
                        copy(
                            user = user,
                            editName = user.name,
                            editEmail = user.email,
                            editDescription = user.description,
                            selectedAvatar = avatarFor(user),
                        )
                    }
                }
            }.onFailure { error ->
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
                    editEmail = user.email,
                    editDescription = user.description,
                    errorMessage = null,
                )
            }

            ProfileEvent.OnCancelEditClick -> setState {
                copy(
                    isEditing = false,
                    editName = user.name,
                    editEmail = user.email,
                    editDescription = user.description,
                    errorMessage = null,
                )
            }

            is ProfileEvent.OnNameChange -> setState { copy(editName = intent.name) }
            is ProfileEvent.OnEmailChange -> setState { copy(editEmail = intent.email) }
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

    private fun save() {
        val snapshot = currentState
        setState { copy(isLoading = true, errorMessage = null) }
        launch {
            userRepository.updateProfile(
                name = snapshot.editName,
                description = snapshot.editDescription,
                avatarId = snapshot.selectedAvatar.ordinal + 1,
            ).onSuccess {
                setState { copy(isEditing = false) }
            }.onFailure { error ->
                setState { copy(errorMessage = error.toAppException().userMessage) }
            }
            setState { copy(isLoading = false) }
        }
    }

    private fun logout() {
        launch {
            authRepository.logout()
            sendEffect(ProfileEffect.Logout)
        }
    }

    // The domain User has no avatar field; keep the default until a richer model exists.
    private fun avatarFor(user: com.example.myttrpgapp.domain.model.User): UserAvatars = UserAvatars.AVATAR1
}
