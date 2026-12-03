package com.example.myttrpgapp.presentation.characterSheet

import com.example.myttrpgapp.data.image.decodeCharacterImage
import com.example.myttrpgapp.data.image.encodeCharacterImage
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.presentation.common.CharacterSheetEffect
import com.example.myttrpgapp.presentation.common.MviViewModel
import com.example.myttrpgapp.presentation.common.defaultTagName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.random.Random
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.getString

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
                    else sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_not_found),
                        ),
                    )
                }
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_load),
                        ),
                    )
                }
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

            is CharacterSheetEvent.OnStoryTagClick -> updateCharacter {
                copy(character = character.copy(storyTags = toggle(character.storyTags, intent.tag)))
            }

            is CharacterSheetEvent.OnThemeNameClick -> updateTheme(intent.themeId) { theme ->
                theme.copy(name = theme.name.copy(tagState = nextState(theme.name.tagState)))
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

            CharacterSheetEvent.OnCharacterPortraitChange -> changePortrait()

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

            CharacterSheetEvent.OnOpenDiceRollDialog -> setState {
                copy(
                    isDiceRollDialogOpen = true,
                    selectedHelpfulTags = allTags
                        .filter { it.tagState == TagState.SELECTED }
                        .toSet(),
                    selectedWeakeningTags = allTags
                        .filter { it.tagState == TagState.WEAKENED }
                        .toSet(),
                    burningTags = emptySet(),
                )
            }
            CharacterSheetEvent.OnDismissDiceRollDialog -> setState {
                copy(isDiceRollDialogOpen = false, burningTags = emptySet())
            }

            is CharacterSheetEvent.OnToggleHelpfulTag -> setState {
                if (burningTags.any { it.id == intent.tag.id }) {
                    this
                } else {
                    copy(
                        selectedHelpfulTags = toggleSet(selectedHelpfulTags, intent.tag),
                        selectedWeakeningTags = selectedWeakeningTags - intent.tag,
                    )
                }
            }

            is CharacterSheetEvent.OnToggleWeakeningTag -> setState {
                if (burningTags.any { it.id == intent.tag.id }) {
                    this
                } else {
                    copy(
                        selectedWeakeningTags = toggleSet(selectedWeakeningTags, intent.tag),
                        selectedHelpfulTags = selectedHelpfulTags - intent.tag,
                    )
                }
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

            is CharacterSheetEvent.OnToggleBurnTag -> toggleBurnSelection(intent.tag)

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

            is CharacterSheetEvent.OnEditThemeClick -> openThemeEditor(intent.themeId)
            CharacterSheetEvent.OnCloseThemeEditor -> setState { copy(editingThemeId = null) }
            CharacterSheetEvent.OnAddThemeClick -> addTheme()
            is CharacterSheetEvent.OnRemoveThemeClick -> removeTheme(intent.themeId)

            is CharacterSheetEvent.OnThemeNameChange -> updateTheme(intent.themeId) {
                it.copy(name = it.name.copy(name = intent.value))
            }
            is CharacterSheetEvent.OnThemeGroupChange -> updateTheme(intent.themeId) {
                it.copy(group = intent.value)
            }
            is CharacterSheetEvent.OnThemeDescriptionChange -> updateTheme(intent.themeId) {
                it.copy(description = intent.value)
            }
            is CharacterSheetEvent.OnThemeQuestChange -> updateTheme(intent.themeId) {
                it.copy(quest = intent.value)
            }
            is CharacterSheetEvent.OnThemeMightChange -> updateTheme(intent.themeId) {
                it.copy(might = intent.might)
            }

            is CharacterSheetEvent.OnAddThemePowerTagClick ->
                addThemeTag(intent.themeId, TagCategory.POWER)

            is CharacterSheetEvent.OnThemePowerTagChange -> updateTheme(intent.themeId) {
                it.copy(powerTags = it.powerTags.rename(intent.tag.id, intent.value))
            }
            is CharacterSheetEvent.OnRemoveThemePowerTag ->
                removeThemeTag(intent.themeId, intent.tag, TagCategory.POWER)

            is CharacterSheetEvent.OnAddThemeWeaknessTagClick ->
                addThemeTag(intent.themeId, TagCategory.WEAKNESS)

            is CharacterSheetEvent.OnThemeWeaknessTagChange -> updateTheme(intent.themeId) {
                it.copy(weaknessTags = it.weaknessTags.rename(intent.tag.id, intent.value))
            }
            is CharacterSheetEvent.OnRemoveThemeWeaknessTag ->
                removeThemeTag(intent.themeId, intent.tag, TagCategory.WEAKNESS)

            is CharacterSheetEvent.OnAddThemeImprovementClick ->
                addThemeImprovement(intent.themeId)

            is CharacterSheetEvent.OnThemeImprovementNameChange -> updateTheme(intent.themeId) {
                it.copy(
                    specialImprovements = it.specialImprovements.map { improvement ->
                        if (improvement.id == intent.improvement.id) {
                            improvement.copy(name = intent.value)
                        } else {
                            improvement
                        }
                    },
                )
            }
            is CharacterSheetEvent.OnThemeImprovementDescriptionChange -> updateTheme(intent.themeId) {
                it.copy(
                    specialImprovements = it.specialImprovements.map { improvement ->
                        if (improvement.id == intent.improvement.id) {
                            improvement.copy(description = intent.value)
                        } else {
                            improvement
                        }
                    },
                )
            }
            is CharacterSheetEvent.OnRemoveThemeImprovement -> removeThemeImprovement(
                intent.themeId,
                intent.improvement,
            )
        }
    }

    // ---------- edits and debounced persistence ----------

    private fun updateCharacter(reduce: CharacterSheetUiState.() -> CharacterSheetUiState) {
        setState(reduce)
        scheduleSave()
    }

    private fun updateTheme(themeId: Int, reduce: (Theme) -> Theme) {
        setState(replaceTheme(themeId, reduce))
        scheduleSave()
    }

    /** State-only helper shared by text edits and immediate add/remove operations. */
    private fun replaceTheme(
        themeId: Int,
        reduce: (Theme) -> Theme,
    ): CharacterSheetUiState.() -> CharacterSheetUiState = {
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
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_save),
                        ),
                    )
                }
        }
    }

    private fun addTag(category: TagCategory) {
        val characterId = currentState.character.id
        launch {
            val name = defaultTagName(category)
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
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_add_tag),
                        ),
                    )
                }
        }
    }

    /**
     * Picks an image, normalises it to a JPEG data URL, and schedules a save.
     * The decoded bitmap is applied immediately so the editor reflects the choice.
     */
    private fun changePortrait() {
        launch {
            runCatching { pickCharacterPortrait() }
                .onSuccess { picked ->
                    if (picked == null) return@onSuccess

                    val dataUrl = runCatching { encodeCharacterImage(picked.bytes) }.getOrNull()
                    val bitmap = dataUrl?.let { decodeCharacterImage(it) }
                    if (dataUrl == null || bitmap == null) {
                        sendEffect(
                            CharacterSheetEffect.ShowMessage(
                                getString(Res.string.character_error_read_image),
                            ),
                        )
                        return@onSuccess
                    }

                    updateCharacter {
                        copy(
                            character = character.copy(
                                portrait = bitmap,
                                portraitDataUrl = dataUrl,
                            ),
                        )
                    }
                }
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_image_picker),
                        ),
                    )
                }
        }
    }

    private fun addStatus() {
        val characterId = currentState.character.id
        launch {
            val name = getString(Res.string.default_status_name)
            characterRepository.addStatus(characterId, name)
                .onSuccess { id ->
                    setState {
                        copy(
                            character = character.copy(
                                status = character.status + Status(
                                    id,
                                    name,
                                    TagState.UNSELECTED,
                                    emptyList(),
                                ),
                            ),
                        )
                    }
                }
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_add_status),
                        ),
                    )
                }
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
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_add_quintessence),
                        ),
                    )
                }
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
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_remove_tag),
                        ),
                    )
                }
        }
    }

    private fun removeStatus(status: Status) {
        saveJob?.cancel()
        setState {
            copy(character = character.copy(status = character.status.filterNot { it.id == status.id }))
        }
        launch {
            characterRepository.removeStatus(status)
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_remove_status),
                        ),
                    )
                }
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
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_remove_quintessence),
                        ),
                    )
                }
        }
    }

    // ---------- theme editor ----------

    /**
     * A fellowship theme may still be an unsaved placeholder. Persist it first so
     * its children have real ids and can be added/removed immediately afterwards.
     */
    private fun openThemeEditor(themeId: Int) {
        val theme = currentState.allThemes.firstOrNull { it.id == themeId } ?: return
        if (themeId > 0) {
            setState { copy(editingThemeId = themeId) }
            return
        }

        launch {
            val character = currentState.character
            val wasFellowship = character.fellowshipTheme.id == themeId
            val oldName = theme.name.name
            characterRepository.saveCharacter(character)
                .onSuccess {
                    characterRepository.getCharacter(character.id).onSuccess { refreshed ->
                        if (refreshed == null) return@onSuccess
                        val persistedId = if (wasFellowship) {
                            refreshed.fellowshipTheme.id
                        } else {
                            refreshed.themes.firstOrNull { it.name.name == oldName }?.id
                        }
                        setState {
                            copy(
                                character = refreshed,
                                editingThemeId = persistedId ?: themeId,
                            )
                        }
                    }
                }
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_prepare_theme),
                        ),
                    )
                }
        }
    }

    private fun addTheme() {
        val characterId = currentState.character.id
        launch {
            val name = getString(Res.string.default_theme_name)
            val group = getString(Res.string.default_theme_group)
            val quest = getString(Res.string.default_theme_quest)
            characterRepository.addTheme(characterId, name, group, quest)
                .onSuccess { id ->
                    val theme = Theme(
                        id = id,
                        name = Tag(id, name, TagState.UNSELECTED, TagCategory.POWER),
                        group = group,
                        might = Might.ORIGIN,
                        description = "",
                        quest = quest,
                        powerTags = emptyList(),
                        weaknessTags = emptyList(),
                        milestoneCount = 0,
                        improveCount = 0,
                        abandonCount = 0,
                        specialImprovements = emptyList(),
                    )
                    setState {
                        copy(
                            character = character.copy(themes = character.themes + theme),
                            editingThemeId = id,
                        )
                    }
                }
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_add_theme),
                        ),
                    )
                }
        }
    }

    private fun removeTheme(themeId: Int) {
        val theme = currentState.allThemes.firstOrNull { it.id == themeId } ?: return
        if (themeId == currentState.character.fellowshipTheme.id) {
            launch {
                sendEffect(
                    CharacterSheetEffect.ShowMessage(
                        getString(Res.string.character_error_fellowship_remove),
                    ),
                )
            }
            return
        }

        saveJob?.cancel()
        setState {
            copy(
                character = character.copy(themes = character.themes.filterNot { it.id == themeId }),
                editingThemeId = if (editingThemeId == themeId) null else editingThemeId,
            )
        }
        launch {
            characterRepository.removeTheme(theme)
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_remove_theme),
                        ),
                    )
                }
        }
    }

    private fun addThemeTag(themeId: Int, category: TagCategory) {
        launch {
            val name = defaultTagName(category)
            val result = if (category == TagCategory.POWER) {
                characterRepository.addPowerTag(themeId, name)
            } else {
                characterRepository.addWeaknessTag(themeId, name)
            }
            result.onSuccess { id ->
                val tag = Tag(id, name, TagState.UNSELECTED, category)
                setState(
                    replaceTheme(themeId) { theme ->
                        if (category == TagCategory.POWER) {
                            theme.copy(powerTags = theme.powerTags + tag)
                        } else {
                            theme.copy(weaknessTags = theme.weaknessTags + tag)
                        }
                    },
                )
            }.onFailure {
                sendEffect(
                    CharacterSheetEffect.ShowMessage(
                        getString(Res.string.character_error_add_theme_tag),
                    ),
                )
            }
        }
    }

    private fun removeThemeTag(themeId: Int, tag: Tag, category: TagCategory) {
        saveJob?.cancel()
        setState(
            replaceTheme(themeId) { theme ->
                if (category == TagCategory.POWER) {
                    theme.copy(powerTags = theme.powerTags.filterNot { it.id == tag.id })
                } else {
                    theme.copy(weaknessTags = theme.weaknessTags.filterNot { it.id == tag.id })
                }
            },
        )
        launch {
            characterRepository.removeTagFromTheme(tag)
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_remove_theme_tag),
                        ),
                    )
                }
        }
    }

    private fun addThemeImprovement(themeId: Int) {
        launch {
            val name = getString(Res.string.default_improvement_name)
            characterRepository.addSpecialImprovement(themeId, name, "")
                .onSuccess { id ->
                    val improvement = SpecialImprovement(id, name, "")
                    setState(
                        replaceTheme(themeId) { theme ->
                            theme.copy(specialImprovements = theme.specialImprovements + improvement)
                        },
                    )
                }
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_add_improvement),
                        ),
                    )
                }
        }
    }

    private fun removeThemeImprovement(themeId: Int, improvement: SpecialImprovement) {
        saveJob?.cancel()
        setState(
            replaceTheme(themeId) { theme ->
                theme.copy(
                    specialImprovements = theme.specialImprovements.filterNot { it.id == improvement.id },
                )
            },
        )
        launch {
            characterRepository.removeImprovement(improvement.id)
                .onFailure {
                    sendEffect(
                        CharacterSheetEffect.ShowMessage(
                            getString(Res.string.character_error_remove_improvement),
                        ),
                    )
                }
        }
    }

    /**
     * Burning is selected for the current roll and only persisted once the roll is
     * made. Already burnt tags (BURNING) cannot be burnt a second time.
     */
    private fun toggleBurnSelection(tag: Tag) {
        if (tag.tagCategory != TagCategory.POWER || tag.tagState == TagState.BURNING) return

        setState {
            val isSelected = burningTags.any { it.id == tag.id }
            copy(
                burningTags = if (isSelected) {
                    burningTags.filterNot { it.id == tag.id }.toSet()
                } else {
                    burningTags + tag
                },
                selectedHelpfulTags = selectedHelpfulTags.filterNot { it.id == tag.id }.toSet(),
                selectedWeakeningTags = selectedWeakeningTags.filterNot { it.id == tag.id }.toSet(),
            )
        }
    }

    /** Applies the selected burns after the roll, so they survive a reload. */
    private fun commitBurningTags(tags: Set<Tag>) {
        if (tags.isEmpty()) return
        setState { tags.fold(this) { state, tag -> state.withBurningTag(tag) } }
        scheduleSave()
    }

    private fun CharacterSheetUiState.withBurningTag(tag: Tag): CharacterSheetUiState {
        val theme = allThemes.firstOrNull { candidate ->
            candidate.name.id == tag.id || candidate.powerTags.any { it.id == tag.id }
        } ?: return this

        return replaceTheme(theme.id) { current ->
            if (current.name.id == tag.id) {
                current.copy(name = current.name.copy(tagState = TagState.BURNING))
            } else {
                current.copy(
                    powerTags = current.powerTags.map {
                        if (it.id == tag.id) it.copy(tagState = TagState.BURNING) else it
                    },
                )
            }
        }.invoke(this)
    }

    // ---------- dice ----------

    private fun rollDice() {
        rollJob?.cancel()
        rollJob = launch {
            val die1 = Random.nextInt(1, 7)
            val die2 = Random.nextInt(1, 7)
            val modifier = currentState.totalModifier
            val burns = currentState.burningTags
            setState {
                copy(
                    rollOutcome = RollOutcome(die1, die2, modifier, die1 + die2 + modifier),
                    isDiceRollDialogOpen = false,
                    burningTags = emptySet(),
                )
            }
            commitBurningTags(burns)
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
