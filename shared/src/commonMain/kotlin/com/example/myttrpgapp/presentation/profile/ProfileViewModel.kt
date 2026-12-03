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
import com.example.myttrpgapp.presentation.common.localizedUserMessage
import kotlinx.coroutines.flow.combine
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.profile_enter_display_name
import myttrpgapp.shared.generated.resources.profile_password_unavailable
import org.jetbrains.compose.resources.getString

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
                val message = error.toAppException().localizedUserMessage()
                setState { copy(errorMessage = message) }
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
                    draftAvatar = selectedAvatar,
                    errorMessage = null,
                )
            }

            ProfileEvent.OnCancelEditClick -> setState {
                copy(
                    isEditing = false,
                    editName = user.name,
                    editDescription = user.description,
                    draftAvatar = selectedAvatar,
                    errorMessage = null,
                )
            }

            is ProfileEvent.OnNameChange -> setState { copy(editName = intent.name) }
            is ProfileEvent.OnDescriptionChange -> setState { copy(editDescription = intent.description) }
            is ProfileEvent.OnAvatarSelect -> setState { copy(draftAvatar = intent.avatar) }

            ProfileEvent.OnSaveClick -> save()
            is ProfileEvent.OnCampaignClick ->
                sendEffect(ProfileEffect.NavigateToCampaign(intent.campaign.id))
            is ProfileEvent.OnCharacterClick ->
                sendEffect(ProfileEffect.NavigateToCharacter(intent.character.id))

            ProfileEvent.OnChangePasswordClick ->
                launch {
                    sendEffect(ProfileEffect.ShowMessage(getString(Res.string.profile_password_unavailable)))
                }

            ProfileEvent.OnLogoutClick -> logout()
        }
    }

    private fun applyUser(user: User) {
        setState {
            val persistedAvatar = avatarFor(user)
            copy(
                // Repository lists carry the richer models (themes, tags, portraits);
                // keep them when the profile query only returns a shallow copy.
                user = user.copy(
                    campaigns = this.user.campaigns.ifEmpty { user.campaigns },
                    characters = this.user.characters.ifEmpty { user.characters },
                ),
                selectedAvatar = persistedAvatar,
                draftAvatar = if (isEditing) draftAvatar else persistedAvatar,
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
            launch {
                val message = getString(Res.string.profile_enter_display_name)
                setState { copy(errorMessage = message) }
            }
            return
        }

        val description = snapshot.editDescription.trim()
        val avatar = snapshot.draftAvatar
        val avatarId = avatar.ordinal + 1

        setState { copy(isSaving = true, errorMessage = null) }
        launch {
            userRepository.updateProfile(
                name = name,
                description = description,
                avatarId = avatarId,
            ).onSuccess {
                // Commit locally as well: the repository refresh may race with this
                // state update, and the UI must not depend on its timing.
                setState {
                    copy(
                        user = user.copy(
                            name = name,
                            description = description,
                            avatarId = avatarId,
                        ),
                        selectedAvatar = avatar,
                        draftAvatar = avatar,
                        editName = name,
                        editDescription = description,
                        isEditing = false,
                        isSaving = false,
                        errorMessage = null,
                    )
                }
            }.onFailure { error ->
                val message = error.toAppException().localizedUserMessage()
                setState {
                    copy(
                        isSaving = false,
                        draftAvatar = selectedAvatar,
                        errorMessage = message,
                    )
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
