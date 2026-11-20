package com.example.myttrpgapp.presentation.characterSheet

import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.presentation.common.CharacterSheetEffect
import com.example.myttrpgapp.presentation.common.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.random.Random

class CharacterSheetViewModel(
    private val characterRepository: CharacterRepository,
) : MviViewModel<CharacterSheetUiState, CharacterSheetEvent, CharacterSheetEffect>(
    CharacterSheetUiState(),
) {

    private var saveJob: Job? = null
    private var rollJob: Job? = null

    fun load(id: Int) {
        if (currentState.character.id == id) return
        launch {
            characterRepository.getCharacter(id)
                .onSuccess { character ->
                    if (character != null) setState { copy(character = character) }
                    else sendEffect(CharacterSheetEffect.ShowMessage("Character not found"))
                }
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not load the character")) }
        }
    }

    override fun onEvent(intent: CharacterSheetEvent) {
        when (intent) {
            is CharacterSheetEvent.OnPowerTagClick -> updateTheme(intent.theme.id) { theme ->
                theme.copy(powerTags = toggle(theme.powerTags, intent.tag))
            }

            is CharacterSheetEvent.OnWeaknessTagClick -> updateTheme(intent.theme.id) { theme ->
                theme.copy(weaknessTags = toggle(theme.weaknessTags, intent.tag))
            }

            is CharacterSheetEvent.OnPromiseClick -> updateCharacter {
                copy(character = character.copy(promise = intent.promise))
            }

            is CharacterSheetEvent.OnMilestoneClick -> updateTheme(intent.theme.id) {
                it.copy(milestoneCount = intent.milestone)
            }

            is CharacterSheetEvent.OnAbandonClick -> updateTheme(intent.theme.id) {
                it.copy(abandonCount = intent.abandon)
            }

            is CharacterSheetEvent.OnImproveClick -> updateTheme(intent.theme.id) {
                it.copy(improveCount = intent.improve)
            }

            is CharacterSheetEvent.OnBackpackTagClick -> updateCharacter {
                copy(character = character.copy(backpackTags = toggle(character.backpackTags, intent.tag)))
            }

            is CharacterSheetEvent.OnStatusClick -> updateCharacter {
                copy(
                    character = character.copy(
                        status = character.status.map { current ->
                            if (current.id == intent.status.id) {
                                current.copy(tagState = nextState(current.tagState))
                            } else {
                                current
                            }
                        },
                    ),
                )
            }

            is CharacterSheetEvent.OnStatusLevelClick -> updateCharacter {
                copy(
                    character = character.copy(
                        status = character.status.map { current ->
                            if (current.id != intent.status.id) current
                            else current.copy(
                                markedValues = if (intent.level in current.markedValues) {
                                    current.markedValues - intent.level
                                } else {
                                    current.markedValues + intent.level
                                },
                            )
                        },
                    ),
                )
            }

            CharacterSheetEvent.OnAddBackpackTagClick -> addTag(TagCategory.BACKPACK)
            is CharacterSheetEvent.OnBackpackTagChange -> updateCharacter {
                copy(
                    character = character.copy(
                        backpackTags = character.backpackTags.rename(intent.tag.id, intent.value),
                    ),
                )
            }

            is CharacterSheetEvent.OnBackpackTagRemove -> removeTag(intent.tag)

            CharacterSheetEvent.OnCharacterPortraitChange ->
                sendEffect(CharacterSheetEffect.ShowMessage("Portrait upload is not available yet"))

            is CharacterSheetEvent.OnCharacterNameChange -> updateCharacter {
                copy(character = character.copy(name = intent.name))
            }

            is CharacterSheetEvent.OnCharacterDescriptionChange -> updateCharacter {
                copy(character = character.copy(description = intent.description))
            }

            is CharacterSheetEvent.OnStoryTagChanged -> updateCharacter {
                copy(
                    character = character.copy(
                        storyTags = character.storyTags.rename(intent.tag.id, intent.value),
                    ),
                )
            }

            is CharacterSheetEvent.OnStoryTagRemove -> removeTag(intent.tag)

            is CharacterSheetEvent.OnStatusChanged -> updateCharacter {
                copy(
                    character = character.copy(
                        status = character.status.map { current ->
                            if (current.id == intent.status.id) {
                                current.copy(name = intent.value)
                            } else {
                                current
                            }
                        },
                    ),
                )
            }

            is CharacterSheetEvent.OnStatusRemove -> removeStatus(intent.status)
            CharacterSheetEvent.OnAddStoryTagClick -> addTag(TagCategory.STORY)
            CharacterSheetEvent.OnAddStatusClick -> addStatus()

            is CharacterSheetEvent.OnRemoveQuintessenceClick -> removeQuintessence(intent.quintessence)

            is CharacterSheetEvent.OnQuintessenceNameChange -> updateCharacter {
                copy(
                    character = character.copy(
                        quintessence = character.quintessence.map { current ->
                            if (current.id == intent.quintessence.id) {
                                current.copy(name = intent.value)
                            } else {
                                current
                            }
                        },
                    ),
                )
            }

            is CharacterSheetEvent.OnQuintessenceDescriptionChange -> updateCharacter {
                copy(
                    character = character.copy(
                        quintessence = character.quintessence.map { current ->
                            if (current.id == intent.quintessence.id) {
                                current.copy(description = intent.value)
                            } else {
                                current
                            }
                        },
                    ),
                )
            }

            CharacterSheetEvent.OnAddQuintessenceClick -> addQuintessence()

            CharacterSheetEvent.OnOpenDiceRollDialog -> setState { copy(isDiceRollDialogOpen = true) }
            CharacterSheetEvent.OnDismissDiceRollDialog -> setState { copy(isDiceRollDialogOpen = false) }

            is CharacterSheetEvent.OnToggleHelpfulTag -> setState {
                copy(
                    selectedHelpfulTags = toggleSet(selectedHelpfulTags, intent.tag),
                    selectedWeakeningTags = selectedWeakeningTags - intent.tag,
                )
            }

            is CharacterSheetEvent.OnToggleWeakeningTag -> setState {
                copy(
                    selectedWeakeningTags = toggleSet(selectedWeakeningTags, intent.tag),
                    selectedHelpfulTags = selectedHelpfulTags - intent.tag,
                )
            }

            is CharacterSheetEvent.OnToggleHelpfulStatus -> setState {
                copy(
                    selectedHelpfulStatuses = toggleSet(selectedHelpfulStatuses, intent.status),
                    selectedWeakeningStatuses = selectedWeakeningStatuses - intent.status,
                )
            }

            is CharacterSheetEvent.OnToggleWeakeningStatus -> setState {
                copy(
                    selectedWeakeningStatuses = toggleSet(selectedWeakeningStatuses, intent.status),
                    selectedHelpfulStatuses = selectedHelpfulStatuses - intent.status,
                )
            }

            is CharacterSheetEvent.OnToggleBurnTag -> setState {
                copy(burnedTags = toggleSet(burnedTags, intent.tag))
            }

            is CharacterSheetEvent.OnMightDifferenceChange ->
                setState { copy(mightDifference = intent.difference) }

            is CharacterSheetEvent.OnCustomModifierChange ->
                setState { copy(customModifier = intent.modifier) }

            CharacterSheetEvent.OnIncrementCustomModifier ->
                setState { copy(customModifier = customModifier + 1) }

            CharacterSheetEvent.OnDecrementCustomModifier ->
                setState { copy(customModifier = customModifier - 1) }

            CharacterSheetEvent.OnRollDiceClick -> rollDice()
            CharacterSheetEvent.OnDismissRollOutcome -> setState { copy(rollOutcome = null) }
            is CharacterSheetEvent.OnBurnTag -> burnTag(intent.tag)

            is CharacterSheetEvent.OnRollDice -> setState {
                copy(
                    rollOutcome = RollOutcome(
                        die1 = intent.die1,
                        die2 = intent.die2,
                        modifier = intent.totalModifier,
                        total = intent.totalResult,
                    ),
                )
            }
        }
    }

    // ---------- edits and debounced persistence ----------

    private fun updateCharacter(reduce: CharacterSheetUiState.() -> CharacterSheetUiState) {
        setState(reduce)
        scheduleSave()
    }

    private fun updateTheme(themeId: Int, reduce: (Theme) -> Theme) {
        updateCharacter {
            copy(
                character = character.copy(
                    themes = character.themes.map { if (it.id == themeId) reduce(it) else it },
                    fellowshipTheme = if (character.fellowshipTheme.id == themeId) {
                        reduce(character.fellowshipTheme)
                    } else {
                        character.fellowshipTheme
                    },
                ),
            )
        }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = launch {
            delay(AUTOSAVE_DELAY_MS)
            val character = currentState.character
            if (character.id <= 0) return@launch
            characterRepository.saveCharacter(character)
                .onSuccess {
                    characterRepository.getCharacter(character.id).onSuccess { refreshed ->
                        if (refreshed != null) setState { copy(character = refreshed) }
                    }
                }
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not save changes")) }
        }
    }

    private fun addTag(category: TagCategory) {
        val characterId = currentState.character.id
        val name = "New ${category.name.lowercase()} tag"
        launch {
            characterRepository.addTag(characterId, name, category)
                .onSuccess { id ->
                    val tag = Tag(id, name, TagState.UNSELECTED, category)
                    setState {
                        copy(
                            character = character.copy(
                                storyTags = if (category == TagCategory.STORY) {
                                    character.storyTags + tag
                                } else {
                                    character.storyTags
                                },
                                backpackTags = if (category == TagCategory.BACKPACK) {
                                    character.backpackTags + tag
                                } else {
                                    character.backpackTags
                                },
                            ),
                        )
                    }
                }
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not add the tag")) }
        }
    }

    private fun addStatus() {
        val characterId = currentState.character.id
        launch {
            characterRepository.addStatus(characterId, "New status")
                .onSuccess { id ->
                    setState {
                        copy(
                            character = character.copy(
                                status = character.status + Status(
                                    id,
                                    "New status",
                                    TagState.UNSELECTED,
                                    emptyList(),
                                ),
                            ),
                        )
                    }
                }
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not add the status")) }
        }
    }

    private fun addQuintessence() {
        val characterId = currentState.character.id
        launch {
            characterRepository.addQuintessence(characterId)
                .onSuccess { id ->
                    setState {
                        copy(
                            character = character.copy(
                                quintessence = character.quintessence + Quintessence(id, "", "", ""),
                            ),
                        )
                    }
                }
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not add quintessence")) }
        }
    }

    private fun removeTag(tag: Tag) {
        saveJob?.cancel()
        setState {
            copy(
                character = character.copy(
                    storyTags = character.storyTags.filterNot { it.id == tag.id },
                    backpackTags = character.backpackTags.filterNot { it.id == tag.id },
                ),
            )
        }
        launch {
            characterRepository.removeTag(tag)
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not remove the tag")) }
        }
    }

    private fun removeStatus(status: Status) {
        saveJob?.cancel()
        setState {
            copy(character = character.copy(status = character.status.filterNot { it.id == status.id }))
        }
        launch {
            characterRepository.removeStatus(status)
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not remove the status")) }
        }
    }

    private fun removeQuintessence(quintessence: Quintessence) {
        saveJob?.cancel()
        setState {
            copy(
                character = character.copy(
                    quintessence = character.quintessence.filterNot { it.id == quintessence.id },
                ),
            )
        }
        launch {
            characterRepository.removeQuintessence(quintessence)
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not remove quintessence")) }
        }
    }

    private fun burnTag(tag: Tag) {
        saveJob?.cancel()
        setState { copy(burnedTags = burnedTags + tag) }
        launch {
            characterRepository.removeTag(tag)
                .onFailure { sendEffect(CharacterSheetEffect.ShowMessage("Could not burn the tag")) }
        }
    }

    // ---------- dice ----------

    private fun rollDice() {
        rollJob?.cancel()
        rollJob = launch {
            val die1 = Random.nextInt(1, 7)
            val die2 = Random.nextInt(1, 7)
            val modifier = currentState.totalModifier
            setState {
                copy(
                    rollOutcome = RollOutcome(die1, die2, modifier, die1 + die2 + modifier),
                    isDiceRollDialogOpen = false,
                )
            }
        }
    }

    // ---------- small helpers ----------

    private fun toggle(tags: List<Tag>, tag: Tag): List<Tag> = tags.map {
        if (it.id == tag.id) it.copy(tagState = nextState(it.tagState)) else it
    }

    private fun nextState(state: TagState): TagState = when (state) {
        TagState.UNSELECTED -> TagState.SELECTED
        TagState.SELECTED -> TagState.WEAKENED
        TagState.WEAKENED -> TagState.UNSELECTED
        TagState.SCRATCHED -> TagState.UNSELECTED
        TagState.BURNING -> TagState.UNSELECTED
    }

    private fun List<Tag>.rename(id: Int, value: String): List<Tag> = map {
        if (it.id == id) it.copy(name = value) else it
    }

    private fun <T> toggleSet(set: Set<T>, item: T): Set<T> =
        if (item in set) set - item else set + item

    private companion object {
        const val AUTOSAVE_DELAY_MS = 400L
    }
}
