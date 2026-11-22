package com.example.myttrpgapp.presentation.characterSheet

import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.SpecialImprovement
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.CharacterRepository
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterSheetViewModelBurnTest {

    private lateinit var dispatcher: TestDispatcher

    @BeforeTest
    fun setUp() {
        dispatcher = kotlinx.coroutines.test.StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `tag selected to burn contributes plus three instead of plus one`() {
        val burning = Tag(11, "Fireball", TagState.SELECTED, TagCategory.POWER)
        val weakness = Tag(12, "Fear", TagState.SELECTED, TagCategory.WEAKNESS)

        val state = CharacterSheetUiState(
            selectedHelpfulTags = setOf(burning),
            selectedWeakeningTags = setOf(weakness),
            burningTags = setOf(burning),
        )

        assertEquals(2, state.totalModifier)
    }

    @Test
    fun `opening dice dialog hydrates active selections and leaves burnt tags out`() = runTest(dispatcher) {
        val selected = Tag(11, "Selected", TagState.SELECTED, TagCategory.POWER)
        val weakened = Tag(12, "Weakened", TagState.WEAKENED, TagCategory.WEAKNESS)
        val burnt = Tag(13, "Burned", TagState.BURNING, TagCategory.POWER)
        val theme = theme(
            id = 2,
            name = "Firestarter",
            nameState = TagState.SELECTED,
            powerTags = listOf(selected, burnt),
            weaknessTags = listOf(weakened),
        )
        val character = character(theme)
        val repository = FakeCharacterRepository(character)
        val viewModel = CharacterSheetViewModel(repository)

        try {
            viewModel.load(character.id)
            runCurrent()

            viewModel.onEvent(CharacterSheetEvent.OnOpenDiceRollDialog)
            val state = viewModel.state.value

            assertTrue(state.isDiceRollDialogOpen)
            assertTrue(selected in state.selectedHelpfulTags)
            assertTrue(weakened in state.selectedWeakeningTags)
            assertTrue(theme.name in state.selectedHelpfulTags)
            assertTrue(burnt !in state.selectedHelpfulTags)
            assertTrue(state.burningTags.isEmpty())
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `burning is power-only and becomes burnt only after a roll`() = runTest(dispatcher) {
        val power = Tag(11, "Fireball", TagState.SELECTED, TagCategory.POWER)
        val weakness = Tag(12, "Fear", TagState.SELECTED, TagCategory.WEAKNESS)
        val theme = theme(
            id = 2,
            name = "Firestarter",
            powerTags = listOf(power),
            weaknessTags = listOf(weakness),
        )
        val character = character(theme)
        val repository = FakeCharacterRepository(character)
        val viewModel = CharacterSheetViewModel(repository)

        try {
            viewModel.load(character.id)
            runCurrent()

            viewModel.onEvent(CharacterSheetEvent.OnToggleBurnTag(weakness))
            assertTrue(repository.savedCharacters.isEmpty())
            assertTrue(viewModel.state.value.burningTags.isEmpty())

            viewModel.onEvent(CharacterSheetEvent.OnToggleBurnTag(power))
            val selectedBurn = viewModel.state.value
            assertTrue(selectedBurn.burningTags.any { it.id == power.id })
            assertEquals(3, selectedBurn.totalModifier)
            assertEquals(
                TagState.SELECTED,
                selectedBurn.character.themes.single().powerTags.single { it.id == power.id }.tagState,
            )

            advanceTimeBy(600)
            runCurrent()
            assertTrue(repository.savedCharacters.isEmpty())

            viewModel.onEvent(CharacterSheetEvent.OnRollDiceClick)
            runCurrent()

            val afterRoll = viewModel.state.value
            assertTrue(afterRoll.burningTags.isEmpty())
            assertEquals(3, afterRoll.rollOutcome?.modifier)
            assertEquals(
                TagState.BURNING,
                afterRoll.character.themes.single().powerTags.single { it.id == power.id }.tagState,
            )

            advanceTimeBy(600)
            runCurrent()
            val persisted = repository.savedCharacters.last()
            assertEquals(
                TagState.BURNING,
                persisted.themes.single().powerTags.single { it.id == power.id }.tagState,
            )
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    private fun character(theme: Theme) = PlayerCharacter(
        id = 7,
        portrait = null,
        name = "Hero",
        description = "",
        status = emptyList(),
        themes = listOf(theme),
        storyTags = emptyList(),
        backpackTags = emptyList(),
        fellowshipTheme = blankTheme(),
        relationships = emptyMap(),
        promise = 0,
        quintessence = emptyList(),
    )

    private fun theme(
        id: Int,
        name: String,
        nameState: TagState = TagState.UNSELECTED,
        powerTags: List<Tag> = emptyList(),
        weaknessTags: List<Tag> = emptyList(),
    ) = Theme(
        id = id,
        name = Tag(id, name, nameState, TagCategory.POWER),
        group = "Test group",
        might = Might.ADVENTURE,
        description = "",
        quest = "",
        powerTags = powerTags,
        weaknessTags = weaknessTags,
        milestoneCount = 0,
        improveCount = 0,
        abandonCount = 0,
        specialImprovements = emptyList(),
    )

    private fun blankTheme() = Theme(
        id = 1,
        name = Tag(1, "Fellowship", TagState.UNSELECTED, TagCategory.POWER),
        group = "",
        might = Might.ORIGIN,
        description = "",
        quest = "",
        powerTags = emptyList(),
        weaknessTags = emptyList(),
        milestoneCount = 0,
        improveCount = 0,
        abandonCount = 0,
        specialImprovements = emptyList(),
    )

    private class FakeCharacterRepository(initial: PlayerCharacter) : CharacterRepository {
        override val characters: StateFlow<List<PlayerCharacter>> = MutableStateFlow(listOf(initial))
        private var stored = initial
        val savedCharacters = mutableListOf<PlayerCharacter>()

        override suspend fun refresh(): Result<Unit> = Result.success(Unit)
        override suspend fun getCharacter(id: Int): Result<PlayerCharacter?> =
            Result.success(stored.takeIf { it.id == id })
        override suspend fun createCharacter(name: String, description: String): Result<Int> =
            Result.success(0)
        override suspend fun deleteCharacter(id: Int): Result<Unit> = Result.success(Unit)
        override suspend fun saveCharacter(character: PlayerCharacter): Result<Unit> {
            savedCharacters += character
            stored = character
            return Result.success(Unit)
        }
        override suspend fun addTag(
            characterId: Int,
            name: String,
            category: TagCategory,
        ): Result<Int> = Result.success(0)
        override suspend fun updateTag(tag: Tag): Result<Unit> = Result.success(Unit)
        override suspend fun removeTag(tag: Tag): Result<Unit> = Result.success(Unit)
        override suspend fun addStatus(characterId: Int, name: String): Result<Int> = Result.success(0)
        override suspend fun updateStatus(status: Status): Result<Unit> = Result.success(Unit)
        override suspend fun removeStatus(status: Status): Result<Unit> = Result.success(Unit)
        override suspend fun addTheme(
            characterId: Int,
            name: String,
            group: String,
            quest: String,
        ): Result<Int> = Result.success(0)
        override suspend fun updateTheme(theme: Theme): Result<Unit> = Result.success(Unit)
        override suspend fun removeTheme(theme: Theme): Result<Unit> = Result.success(Unit)
        override suspend fun addPowerTag(themeId: Int, name: String): Result<Int> = Result.success(0)
        override suspend fun addWeaknessTag(themeId: Int, name: String): Result<Int> = Result.success(0)
        override suspend fun addSpecialImprovement(
            themeId: Int,
            name: String,
            description: String,
        ): Result<Int> = Result.success(0)
        override suspend fun removeTagFromTheme(tag: Tag): Result<Unit> = Result.success(Unit)
        override suspend fun removeImprovement(improvementId: Int): Result<Unit> = Result.success(Unit)
        override suspend fun addQuintessence(characterId: Int): Result<Int> = Result.success(0)
        override suspend fun updateQuintessence(quintessence: Quintessence): Result<Unit> =
            Result.success(Unit)
        override suspend fun removeQuintessence(quintessence: Quintessence): Result<Unit> =
            Result.success(Unit)
    }
}
