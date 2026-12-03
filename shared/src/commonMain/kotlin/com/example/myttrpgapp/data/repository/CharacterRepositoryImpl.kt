package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.local.CharacterRow
import com.example.myttrpgapp.data.local.EntityTypes
import com.example.myttrpgapp.data.local.LocalStore
import com.example.myttrpgapp.data.local.OutboxKinds
import com.example.myttrpgapp.data.local.PendingChange
import com.example.myttrpgapp.data.local.snapshot.CharacterSheetCodec
import com.example.myttrpgapp.data.local.snapshot.CharacterSnapshot
import com.example.myttrpgapp.data.local.snapshot.ImprovementSnapshot
import com.example.myttrpgapp.data.local.snapshot.QuintessenceSnapshot
import com.example.myttrpgapp.data.local.snapshot.StatusSnapshot
import com.example.myttrpgapp.data.local.snapshot.TagSnapshot
import com.example.myttrpgapp.data.local.snapshot.ThemeSnapshot
import com.example.myttrpgapp.data.local.snapshot.toDomain
import com.example.myttrpgapp.data.local.snapshot.toSnapshot
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.sync.LocalChangeNotifier
import com.example.myttrpgapp.data.sync.SyncClock
import com.example.myttrpgapp.data.sync.SyncRequester
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.PlayerCharacter
import com.example.myttrpgapp.domain.model.Quintessence
import com.example.myttrpgapp.domain.model.statuses.Status
import com.example.myttrpgapp.domain.model.tags.Tag
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.tags.TagState
import com.example.myttrpgapp.domain.model.themes.Might
import com.example.myttrpgapp.domain.model.themes.Theme
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.CharacterRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Local-first character repository.
 *
 * Every read comes from [LocalStore], so the sheet works offline. Mutations write
 * the whole serialized sheet plus an outbox entry in one transaction; the sync
 * loop is what eventually talks to Data Connect. The UI is notified through
 * [LocalChangeNotifier] and [SyncRequester] asks for a foreground sync attempt.
 */
class CharacterRepositoryImpl(
    private val store: LocalStore,
    private val registry: IdRegistry,
    private val codec: CharacterSheetCodec,
    private val authRepository: AuthRepository,
    private val clock: SyncClock,
    private val notifier: LocalChangeNotifier,
    private val syncRequester: SyncRequester,
) : CharacterRepository {

    private val _characters = MutableStateFlow<List<PlayerCharacter>>(emptyList())
    override val characters: StateFlow<List<PlayerCharacter>> = _characters.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        scope.launch {
            authRepository.authState
                .map { it?.uid }
                .distinctUntilChanged()
                .collect { ownerId -> reload(ownerId) }
        }
        scope.launch {
            notifier.changes.collect { ownerId ->
                if (ownerId == currentOwner()) reload(ownerId)
            }
        }
    }

    override suspend fun refresh(): Result<Unit> = runCatching {
        val ownerId = currentOwner()
        reload(ownerId)
        ownerId?.let(syncRequester::requestSync)
        Unit
    }.mapDataError()

    override suspend fun getCharacter(id: Int): Result<PlayerCharacter?> = runCatching {
        val ownerId = requireOwner()
        val row = store.characterByLocalId(ownerId, id) ?: return@runCatching null
        if (row.deleted) return@runCatching null
        row.toDomainOrNull()
    }.mapDataError()

    override suspend fun createCharacter(name: String, description: String): Result<Int> = runCatching {
        val ownerId = requireOwner()
        registry.ensureLoaded(store)
        val uuid = Ids.uuid()
        val localId = registry.allocatePersistent(store, uuid, null, EntityTypes.CHARACTER)
        registry.registerParent(uuid, uuid)

        val changedAt = store.nextChangedAt(ownerId, clock.now())
        val changedBy = store.deviceId()
        val snapshot = CharacterSnapshot(name = name, description = description)
        val row = CharacterRow(
            ownerId = ownerId,
            uuid = uuid,
            localId = localId,
            name = name,
            description = description,
            promise = 0,
            portraitDataUrl = null,
            sheetJson = codec.encode(snapshot),
            changedAt = changedAt,
            changedBy = changedBy,
        )
        store.saveCharacter(
            row,
            PendingChange(ownerId, EntityTypes.CHARACTER, uuid, OutboxKinds.UPSERT, changedAt, changedBy),
        )
        afterLocalChange(ownerId)
        localId
    }.mapDataError()

    override suspend fun deleteCharacter(id: Int): Result<Unit> = runCatching {
        val ownerId = requireOwner()
        val row = store.characterByLocalId(ownerId, id) ?: return@runCatching
        if (row.deleted) return@runCatching

        val changedAt = store.nextChangedAt(ownerId, clock.now())
        val changedBy = store.deviceId()
        store.tombstoneCharacter(
            ownerId = ownerId,
            uuid = row.uuid,
            changedAt = changedAt,
            changedBy = changedBy,
            change = PendingChange(
                ownerId = ownerId,
                entityType = EntityTypes.CHARACTER,
                entityUuid = row.uuid,
                kind = OutboxKinds.DELETE,
                changedAt = changedAt,
                changedBy = changedBy,
            ),
        )
        afterLocalChange(ownerId)
    }.mapDataError()

    override suspend fun saveCharacter(character: PlayerCharacter): Result<Unit> = runCatching {
        val ownerId = requireOwner()
        val row = requireEditableRow(ownerId, character.id)
        val snapshot = character.toSnapshot(registry)
        val sheetJson = codec.encode(snapshot)

        // Autosave fires often; skip untouched sheets so it does not churn the
        // LWW timestamp or the outbox.
        val unchanged = row.sheetJson == sheetJson &&
            row.name == character.name &&
            row.description == character.description &&
            row.promise == character.promise &&
            row.portraitDataUrl == character.portraitDataUrl
        if (unchanged) return@runCatching

        persistRow(
            ownerId = ownerId,
            row = row.copy(
                name = character.name,
                description = character.description,
                promise = character.promise,
                portraitDataUrl = character.portraitDataUrl,
                sheetJson = sheetJson,
            ),
        )
    }.mapDataError()

    override suspend fun addTag(
        characterId: Int,
        name: String,
        category: TagCategory,
    ): Result<Int> = onCharacter(characterId) { ownerId, row, snapshot ->
        val tag = TagSnapshot(id = nextChildId(), name = name, tagState = TagState.UNSELECTED.name)
        val updated = when (category) {
            TagCategory.BACKPACK -> snapshot.copy(backpackTags = snapshot.backpackTags + tag)
            else -> snapshot.copy(storyTags = snapshot.storyTags + tag)
        }
        mutateRow(ownerId, row, updated)
        tag.id
    }

    override suspend fun updateTag(tag: Tag): Result<Unit> = onChild(tag.id) { ownerId, row, snapshot ->
        mutateRow(ownerId, row, snapshot.updateTag(tag.id) { it.copy(name = tag.name, tagState = tag.tagState.name) })
    }

    override suspend fun removeTag(tag: Tag): Result<Unit> = onChild(tag.id) { ownerId, row, snapshot ->
        mutateRow(ownerId, row, snapshot.removeTag(tag.id))
    }

    override suspend fun addStatus(characterId: Int, name: String): Result<Int> = onCharacter(characterId) { ownerId, row, snapshot ->
        val status = StatusSnapshot(
            id = nextChildId(),
            name = name,
            tagState = TagState.UNSELECTED.name,
        )
        mutateRow(ownerId, row, snapshot.copy(status = snapshot.status + status))
        status.id
    }

    override suspend fun updateStatus(status: Status): Result<Unit> = onChild(status.id) { ownerId, row, snapshot ->
        mutateRow(
            ownerId,
            row,
            snapshot.copy(
                status = snapshot.status.map {
                    if (it.id == status.id) {
                        it.copy(
                            name = status.name,
                            tagState = status.tagState.name,
                            markedValues = status.markedValues,
                        )
                    } else {
                        it
                    }
                },
            ),
        )
    }

    override suspend fun removeStatus(status: Status): Result<Unit> = onChild(status.id) { ownerId, row, snapshot ->
        mutateRow(ownerId, row, snapshot.copy(status = snapshot.status.filterNot { it.id == status.id }))
    }

    override suspend fun addTheme(
        characterId: Int,
        name: String,
        group: String,
        quest: String,
    ): Result<Int> = onCharacter(characterId) { ownerId, row, snapshot ->
        val theme = ThemeSnapshot(
            id = nextChildId(),
            name = name,
            nameTagState = TagState.UNSELECTED.name,
            group = group,
            might = Might.ORIGIN.name,
            quest = quest,
        )
        mutateRow(ownerId, row, snapshot.copy(themes = snapshot.themes + theme))
        theme.id
    }

    override suspend fun updateTheme(theme: Theme): Result<Unit> = onChild(theme.id) { ownerId, row, snapshot ->
        val replacement: (ThemeSnapshot) -> ThemeSnapshot = {
            it.copy(
                name = theme.name.name,
                nameTagState = theme.name.tagState.name,
                group = theme.group,
                might = theme.might.name,
                description = theme.description,
                quest = theme.quest,
                milestoneCount = theme.milestoneCount,
                improveCount = theme.improveCount,
                abandonCount = theme.abandonCount,
            )
        }
        val updated = snapshot.copy(
            themes = snapshot.themes.map { if (it.id == theme.id) replacement(it) else it },
            fellowshipTheme = snapshot.fellowshipTheme?.let {
                if (it.id == theme.id) replacement(it) else it
            },
        )
        mutateRow(ownerId, row, updated)
    }

    override suspend fun removeTheme(theme: Theme): Result<Unit> = onChild(theme.id) { ownerId, row, snapshot ->
        mutateRow(
            ownerId,
            row,
            snapshot.copy(
                themes = snapshot.themes.filterNot { it.id == theme.id },
                fellowshipTheme = snapshot.fellowshipTheme?.takeUnless { it.id == theme.id },
            ),
        )
    }

    override suspend fun addPowerTag(themeId: Int, name: String): Result<Int> =
        addThemeTag(themeId, name, power = true)

    override suspend fun addWeaknessTag(themeId: Int, name: String): Result<Int> =
        addThemeTag(themeId, name, power = false)

    override suspend fun addSpecialImprovement(
        themeId: Int,
        name: String,
        description: String,
    ): Result<Int> = onChild(themeId) { ownerId, row, snapshot ->
        val improvement = ImprovementSnapshot(id = nextChildId(), name = name, description = description)
        val updated = snapshot.copy(
            themes = snapshot.themes.map {
                if (it.id == themeId) it.copy(specialImprovements = it.specialImprovements + improvement) else it
            },
            fellowshipTheme = snapshot.fellowshipTheme?.let {
                if (it.id == themeId) it.copy(specialImprovements = it.specialImprovements + improvement) else it
            },
        )
        mutateRow(ownerId, row, updated)
        improvement.id
    }

    override suspend fun removeTagFromTheme(tag: Tag): Result<Unit> = onChild(tag.id) { ownerId, row, snapshot ->
        mutateRow(ownerId, row, snapshot.removeThemeTag(tag.id))
    }

    override suspend fun removeImprovement(improvementId: Int): Result<Unit> =
        onChild(improvementId) { ownerId, row, snapshot ->
            val updated = snapshot.copy(
                themes = snapshot.themes.map {
                    it.copy(specialImprovements = it.specialImprovements.filterNot { row -> row.id == improvementId })
                },
                fellowshipTheme = snapshot.fellowshipTheme?.let {
                    it.copy(specialImprovements = it.specialImprovements.filterNot { row -> row.id == improvementId })
                },
            )
            mutateRow(ownerId, row, updated)
        }

    override suspend fun addQuintessence(characterId: Int): Result<Int> = onCharacter(characterId) { ownerId, row, snapshot ->
        val quintessence = QuintessenceSnapshot(id = nextChildId(), name = "", description = "", effect = "")
        mutateRow(ownerId, row, snapshot.copy(quintessence = snapshot.quintessence + quintessence))
        quintessence.id
    }

    override suspend fun updateQuintessence(quintessence: Quintessence): Result<Unit> =
        onChild(quintessence.id) { ownerId, row, snapshot ->
            mutateRow(
                ownerId,
                row,
                snapshot.copy(
                    quintessence = snapshot.quintessence.map {
                        if (it.id == quintessence.id) {
                            it.copy(
                                name = quintessence.name,
                                description = quintessence.description,
                                effect = quintessence.effect,
                            )
                        } else {
                            it
                        }
                    },
                ),
            )
        }

    override suspend fun removeQuintessence(quintessence: Quintessence): Result<Unit> =
        onChild(quintessence.id) { ownerId, row, snapshot ->
            mutateRow(
                ownerId,
                row,
                snapshot.copy(quintessence = snapshot.quintessence.filterNot { it.id == quintessence.id }),
            )
        }

    // ---------- helpers ----------

    private suspend fun <T> onCharacter(
        characterId: Int,
        block: suspend (ownerId: String, row: CharacterRow, snapshot: CharacterSnapshot) -> T,
    ): Result<T> = runCatching {
        val ownerId = requireOwner()
        val row = requireEditableRow(ownerId, characterId)
        block(ownerId, row, codec.decode(row.sheetJson))
    }.mapDataError()

    private suspend fun <T> onChild(
        childId: Int,
        block: suspend (ownerId: String, row: CharacterRow, snapshot: CharacterSnapshot) -> T,
    ): Result<T> = runCatching {
        val ownerId = requireOwner()
        val row = store.characters(ownerId).firstOrNull { codec.decode(it.sheetJson).containsChild(childId) }
            ?: throw AppException.NotFound("Character")
        block(ownerId, row, codec.decode(row.sheetJson))
    }.mapDataError()

    private suspend fun addThemeTag(themeId: Int, name: String, power: Boolean): Result<Int> =
        onChild(themeId) { ownerId, row, snapshot ->
            val tag = TagSnapshot(id = nextChildId(), name = name, tagState = TagState.UNSELECTED.name)
            val updated = snapshot.copy(
                themes = snapshot.themes.map {
                    if (it.id == themeId) it.withTag(tag, power) else it
                },
                fellowshipTheme = snapshot.fellowshipTheme?.let {
                    if (it.id == themeId) it.withTag(tag, power) else it
                },
            )
            mutateRow(ownerId, row, updated)
            tag.id
        }

    private suspend fun mutateRow(ownerId: String, row: CharacterRow, snapshot: CharacterSnapshot) {
        persistRow(ownerId, row.copy(sheetJson = codec.encode(snapshot)))
    }

    private suspend fun persistRow(ownerId: String, row: CharacterRow) {
        val changedAt = store.nextChangedAt(ownerId, clock.now())
        val changedBy = store.deviceId()
        store.saveCharacter(
            row.copy(changedAt = changedAt, changedBy = changedBy),
            PendingChange(ownerId, EntityTypes.CHARACTER, row.uuid, OutboxKinds.UPSERT, changedAt, changedBy),
        )
        afterLocalChange(ownerId)
    }

    private suspend fun afterLocalChange(ownerId: String) {
        notifier.emit(ownerId)
        syncRequester.requestSync(ownerId)
        reload(ownerId)
    }

    private suspend fun reload(ownerId: String?) {
        if (ownerId == null) {
            _characters.value = emptyList()
            return
        }
        registry.ensureLoaded(store)
        _characters.value = store.characters(ownerId).mapNotNull { it.toDomainOrNull() }
    }

    private fun CharacterRow.toDomainOrNull(): PlayerCharacter? = runCatching {
        registry.bind(uuid, localId)
        registry.registerParent(uuid, uuid)
        val snapshot = codec.decode(sheetJson)
        snapshot.relationships.forEach { relation ->
            if (relation.targetUuid.isNotBlank()) {
                registry.bind(relation.targetUuid, relation.targetLocalId)
                registry.registerParent(relation.targetUuid, relation.targetUuid)
            }
        }
        snapshot.toDomain(this)
    }.getOrNull()

    private suspend fun requireEditableRow(ownerId: String, localId: Int): CharacterRow {
        val row = store.characterByLocalId(ownerId, localId) ?: throw AppException.NotFound("Character")
        // Deletion is terminal: no local edit may resurrect the tombstone.
        if (row.deleted) throw AppException.NotFound("Character")
        return row
    }

    private fun currentOwner(): String? = authRepository.authState.value?.uid

    private fun requireOwner(): String = currentOwner() ?: throw AppException.Unauthorized()

    private suspend fun nextChildId(): Int = CHILD_ID_BASE + store.nextLocalId()

    private companion object {
        /**
         * Child ids are local-only and never sent to the server. Offsetting them
         * keeps them from colliding with character local ids, which come from the
         * same autoincrement sequence.
         */
        const val CHILD_ID_BASE = 100_000_000
    }
}

// ---------- snapshot child edits ----------

private fun CharacterSnapshot.containsChild(id: Int): Boolean =
    themes.any { it.id == id || it.containsChild(id) } ||
        fellowshipTheme?.let { it.id == id || it.containsChild(id) } == true ||
        status.any { it.id == id } ||
        storyTags.any { it.id == id } ||
        backpackTags.any { it.id == id } ||
        quintessence.any { it.id == id } ||
        relationships.any { it.targetLocalId == id }

private fun ThemeSnapshot.containsChild(id: Int): Boolean =
    powerTags.any { it.id == id } ||
        weaknessTags.any { it.id == id } ||
        specialImprovements.any { it.id == id }

private fun ThemeSnapshot.withTag(tag: TagSnapshot, power: Boolean): ThemeSnapshot =
    if (power) copy(powerTags = powerTags + tag) else copy(weaknessTags = weaknessTags + tag)

private inline fun CharacterSnapshot.updateTag(
    id: Int,
    transform: (TagSnapshot) -> TagSnapshot,
): CharacterSnapshot = copy(
    storyTags = storyTags.map { if (it.id == id) transform(it) else it },
    backpackTags = backpackTags.map { if (it.id == id) transform(it) else it },
    themes = themes.map { it.mapTag(id, transform) },
    fellowshipTheme = fellowshipTheme?.mapTag(id, transform),
)

private inline fun ThemeSnapshot.mapTag(
    id: Int,
    transform: (TagSnapshot) -> TagSnapshot,
): ThemeSnapshot = copy(
    powerTags = powerTags.map { if (it.id == id) transform(it) else it },
    weaknessTags = weaknessTags.map { if (it.id == id) transform(it) else it },
)

private fun CharacterSnapshot.removeTag(id: Int): CharacterSnapshot = copy(
    storyTags = storyTags.filterNot { it.id == id },
    backpackTags = backpackTags.filterNot { it.id == id },
    themes = themes.map { it.withoutTag(id) },
    fellowshipTheme = fellowshipTheme?.withoutTag(id),
)

private fun ThemeSnapshot.withoutTag(id: Int): ThemeSnapshot = copy(
    powerTags = powerTags.filterNot { it.id == id },
    weaknessTags = weaknessTags.filterNot { it.id == id },
)

private fun CharacterSnapshot.removeThemeTag(id: Int): CharacterSnapshot = copy(
    themes = themes.map { it.withoutTag(id) },
    fellowshipTheme = fellowshipTheme?.withoutTag(id),
)
