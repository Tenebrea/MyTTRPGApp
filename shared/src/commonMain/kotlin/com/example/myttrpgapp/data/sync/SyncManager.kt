package com.example.myttrpgapp.data.sync

import com.example.myttrpgapp.data.auth.UsernameRules
import com.example.myttrpgapp.data.local.CharacterRow
import com.example.myttrpgapp.data.local.EntityTypes
import com.example.myttrpgapp.data.local.LocalStore
import com.example.myttrpgapp.data.local.OutboxKinds
import com.example.myttrpgapp.data.local.OutboxRow
import com.example.myttrpgapp.data.local.PendingChange
import com.example.myttrpgapp.data.local.ProfileRow
import com.example.myttrpgapp.data.local.SyncStateRow
import com.example.myttrpgapp.data.local.snapshot.CharacterSheetCodec
import com.example.myttrpgapp.data.local.snapshot.toSnapshot
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.data.remote.dto.CharacterDto
import com.example.myttrpgapp.data.remote.dto.UserDto
import com.example.myttrpgapp.data.repository.decodeOrNull
import com.example.myttrpgapp.data.repository.toAppException
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.repository.AuthRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Pull-merge-push synchronisation for the profile and characters.
 *
 * The local database is authoritative for the UI. A sync first pulls the server
 * copy and merges it using last-write-wins on `(changedAt, changedBy)`, then
 * drains the outbox. Character deletion is a terminal tombstone: a remote
 * tombstone always discards local pending edits, and a local tombstone is pushed
 * unconditionally so a later edit cannot resurrect the character.
 */
class SyncManager(
    private val store: LocalStore,
    private val gateway: DataConnectGateway,
    private val registry: IdRegistry,
    private val codec: CharacterSheetCodec,
    private val json: Json,
    private val clock: SyncClock,
    private val notifier: LocalChangeNotifier,
    private val authRepository: AuthRepository,
) {

    private val mutex = Mutex()

    suspend fun sync(ownerId: String): Result<Unit> = mutex.withLock {
        runCatching {
            val changedRemotely = pull(ownerId)
            push(ownerId)
            val state = store.syncState(ownerId)
                ?: SyncStateRow(ownerId = ownerId, lastIssuedAt = 0, serverOffsetMs = 0, lastSyncAt = null, lastServerTimeAt = null)
            store.saveSyncState(state.copy(lastSyncAt = clock.now()))
            if (changedRemotely) notifier.tryEmit(ownerId)
        }
    }

    // ---------- pull ----------

    private suspend fun pull(ownerId: String): Boolean {
        val data = gateway.executeQuery("SyncPull")
        val user = json.decodeOrNull(data["user"], UserDto.serializer())
        if (user == null) {
            return enqueueDefaultProfileIfNeeded(ownerId)
        }

        var changed = applyRemoteProfile(ownerId, user)
        user.characters_on_user.forEach { dto ->
            if (applyRemoteCharacter(ownerId, dto)) changed = true
        }
        return changed
    }

    private suspend fun enqueueDefaultProfileIfNeeded(ownerId: String): Boolean {
        // The server has no profile yet. A local row normally exists already, but
        // a character created fully offline can reach the outbox before the
        // profile was ever materialised. Without a placeholder the character push
        // would fail on the user foreign key, so create one from the auth state.
        val local = store.profile(ownerId) ?: createPlaceholderProfile(ownerId)
        // A row with changedAt == 0 is a locally-created placeholder that was
        // never written to the server. Now that a pull proved the server has no
        // profile, it is safe to push it.
        if (local.changedAt != 0L) return false
        val changedAt = store.nextChangedAt(ownerId, clock.now())
        val changedBy = store.deviceId()
        store.saveProfile(
            local.copy(changedAt = changedAt, changedBy = changedBy),
            PendingChange(ownerId, EntityTypes.PROFILE, local.userUuid, OutboxKinds.UPSERT, changedAt, changedBy),
        )
        return true
    }

    private suspend fun createPlaceholderProfile(ownerId: String): ProfileRow {
        val authUser = authRepository.authState.value
        val username = authUser?.username?.takeIf { it.isNotBlank() }.orEmpty()
        val email = authUser?.email?.takeIf { it.isNotBlank() }
            ?: username.takeIf { it.isNotBlank() }?.let(UsernameRules::aliasFor)
            ?: ""
        val localId = registry.allocatePersistent(store, ownerId, null, EntityTypes.PROFILE)
        val row = ProfileRow(
            ownerId = ownerId,
            localId = localId,
            userUuid = ownerId,
            username = username,
            name = username,
            email = email,
            description = "",
            avatarId = 1,
            changedAt = 0,
            changedBy = "",
        )
        store.saveProfile(row, null)
        return row
    }

    private suspend fun applyRemoteProfile(ownerId: String, dto: UserDto): Boolean {
        val uuid = dto.id
        if (uuid.isBlank()) return false
        val localId = registry.allocatePersistent(store, uuid, dto.legacyId, EntityTypes.PROFILE)
        val remoteChangedAt = dto.changedAt.toLong()
        val remoteChangedBy = dto.changedBy
        val remote = ProfileRow(
            ownerId = ownerId,
            localId = localId,
            userUuid = uuid,
            username = dto.username,
            name = dto.name.ifBlank { dto.username },
            email = dto.email,
            description = dto.description.orEmpty(),
            avatarId = dto.avatarId,
            changedAt = remoteChangedAt,
            changedBy = remoteChangedBy,
            remoteChangedAt = remoteChangedAt,
            remoteChangedBy = remoteChangedBy,
            syncedAt = clock.now(),
            deleted = dto.deleted,
        )
        val existing = store.profile(ownerId)
        if (existing == null) {
            store.applyRemoteProfile(remote)
            return true
        }
        val remoteNewer = isRemoteNewer(remoteChangedAt, remoteChangedBy, existing.changedAt, existing.changedBy)
        if (existing.changedAt == 0L || remoteNewer) {
            val contentChanged = existing.username != remote.username ||
                existing.name != remote.name ||
                existing.email != remote.email ||
                existing.description != remote.description ||
                existing.avatarId != remote.avatarId ||
                existing.deleted != remote.deleted
            store.applyRemoteProfile(remote.copy(localId = existing.localId))
            // The remote copy won, so any pending local write is stale.
            store.deleteOutboxFor(ownerId, EntityTypes.PROFILE, uuid)
            return contentChanged
        }
        if (existing.remoteChangedAt != remoteChangedAt || existing.remoteChangedBy != remoteChangedBy) {
            store.applyRemoteProfile(
                existing.copy(remoteChangedAt = remoteChangedAt, remoteChangedBy = remoteChangedBy),
            )
        }
        return false
    }

    private suspend fun applyRemoteCharacter(ownerId: String, dto: CharacterDto): Boolean {
        val uuid = IdRegistry.normalize(dto.id)
        if (uuid.isBlank()) return false
        val localId = registry.allocatePersistent(store, uuid, dto.legacyId, EntityTypes.CHARACTER)
        registry.registerParent(uuid, uuid)
        val snapshot = dto.toSnapshot(registry, codec)
        val remoteChangedAt = dto.changedAt.toLong()
        val remoteChangedBy = dto.changedBy
        val remoteDeleted = dto.deleted
        val remote = CharacterRow(
            ownerId = ownerId,
            uuid = uuid,
            localId = localId,
            name = dto.name,
            description = dto.description.orEmpty(),
            promise = dto.promise,
            portraitDataUrl = dto.portraitUrl?.takeIf { it.isNotBlank() },
            sheetJson = codec.encode(snapshot),
            changedAt = remoteChangedAt,
            changedBy = remoteChangedBy,
            remoteChangedAt = remoteChangedAt,
            remoteChangedBy = remoteChangedBy,
            syncedAt = clock.now(),
            deleted = remoteDeleted,
            deletedAt = dto.deletedAt?.toLong(),
            remoteKnown = true,
        )
        val existing = store.character(ownerId, uuid)
        if (existing == null) {
            store.applyRemoteCharacter(remote)
            return true
        }
        if (remoteDeleted) {
            // Deletion is terminal: a remote tombstone wins over any local edit.
            val contentChanged = !existing.deleted || existing.sheetJson != remote.sheetJson
            store.applyRemoteCharacter(remote.copy(localId = existing.localId))
            store.deleteOutboxFor(ownerId, EntityTypes.CHARACTER, uuid)
            return contentChanged
        }
        if (existing.deleted) {
            // A local tombstone stays deleted even if the server still has content.
            if (existing.remoteChangedAt != remoteChangedAt || existing.remoteChangedBy != remoteChangedBy) {
                store.saveCharacter(
                    existing.copy(remoteChangedAt = remoteChangedAt, remoteChangedBy = remoteChangedBy, remoteKnown = true),
                    null,
                )
            }
            return false
        }
        val remoteNewer = isRemoteNewer(remoteChangedAt, remoteChangedBy, existing.changedAt, existing.changedBy)
        if (existing.changedAt == 0L || remoteNewer) {
            val contentChanged = existing.sheetJson != remote.sheetJson ||
                existing.name != remote.name ||
                existing.description != remote.description ||
                existing.promise != remote.promise ||
                existing.portraitDataUrl != remote.portraitDataUrl ||
                existing.deleted != remote.deleted
            store.applyRemoteCharacter(remote.copy(localId = existing.localId))
            store.deleteOutboxFor(ownerId, EntityTypes.CHARACTER, uuid)
            return contentChanged
        }
        if (existing.remoteChangedAt != remoteChangedAt || existing.remoteChangedBy != remoteChangedBy || !existing.remoteKnown) {
            store.saveCharacter(
                existing.copy(remoteChangedAt = remoteChangedAt, remoteChangedBy = remoteChangedBy, remoteKnown = true),
                null,
            )
        }
        return false
    }

    // ---------- push ----------

    private suspend fun push(ownerId: String) {
        // Push the profile first: characters reference the user row. The outbox is
        // ordered by creation time, which is not enough when a profile
        // placeholder is created during a pull after offline characters already
        // exist.
        val entries = store.outbox(ownerId).sortedBy { if (it.entityType == EntityTypes.PROFILE) 0 else 1 }
        for (entry in entries) {
            try {
                val pushedAt = when {
                    entry.entityType == EntityTypes.PROFILE -> pushProfile(ownerId, entry)
                    entry.entityType == EntityTypes.CHARACTER && entry.kind == OutboxKinds.DELETE ->
                        pushTombstone(ownerId, entry)
                    entry.entityType == EntityTypes.CHARACTER -> pushCharacter(ownerId, entry)
                    else -> null
                }
                if (pushedAt != null) {
                    val current = store.outboxFor(ownerId, entry.entityType, entry.entityUuid)
                    // Only acknowledge the exact change that was pushed; a newer
                    // local edit during the request keeps its outbox entry.
                    if (current != null && current.changedAt == pushedAt) {
                        store.deleteOutbox(current.id)
                    }
                }
            } catch (error: Throwable) {
                if (isConflict(error)) {
                    // The server copy is newer. Drop the stale local write; the
                    // next pull applies the winning value.
                    store.deleteOutboxFor(ownerId, entry.entityType, entry.entityUuid)
                    continue
                }
                val attempts = entry.attempts + 1
                store.markOutboxAttempt(entry.id, attempts, clock.now() + backoffMillis(attempts), error.message)
                val mapped = error.toAppException()
                if (mapped is AppException.Network) throw mapped
                // Other failures are retried on a later sync without blocking here.
            }
        }
    }

    private suspend fun pushProfile(ownerId: String, entry: OutboxRow): Long? {
        val profile = store.profile(ownerId) ?: return null
        if (profile.changedAt != entry.changedAt) return null
        gateway.executeMutation(
            "PushMyProfile",
            buildJsonObject {
                put("username", profile.username)
                put("name", profile.name)
                put("email", profile.email)
                put("description", profile.description.ifBlank { null })
                put("avatarId", profile.avatarId)
                put("changedAt", profile.changedAt.toDouble())
                put("changedBy", profile.changedBy)
            },
        )
        markProfileSynced(ownerId, profile.changedAt, profile.changedBy)
        return profile.changedAt
    }

    private suspend fun pushCharacter(ownerId: String, entry: OutboxRow): Long? {
        val local = store.character(ownerId, entry.entityUuid) ?: return null
        if (local.deleted) return pushTombstone(ownerId, entry)
        if (local.changedAt != entry.changedAt) return null
        gateway.executeMutation(
            "PushCharacter",
            buildJsonObject {
                put("id", local.uuid)
                put("name", local.name)
                put("description", local.description.ifBlank { null })
                put("promise", local.promise)
                put("portraitUrl", local.portraitDataUrl)
                put("sheetJson", local.sheetJson)
                put("changedAt", local.changedAt.toDouble())
                put("changedBy", local.changedBy)
            },
        )
        markCharacterSynced(ownerId, local.uuid, local.changedAt, local.changedBy)
        return local.changedAt
    }

    private suspend fun pushTombstone(ownerId: String, entry: OutboxRow): Long? {
        val local = store.character(ownerId, entry.entityUuid)
        val changedAt = local?.changedAt ?: entry.changedAt
        val changedBy = local?.changedBy ?: entry.changedBy
        gateway.executeMutation(
            "TombstoneCharacter",
            buildJsonObject {
                put("id", entry.entityUuid)
                put("changedAt", changedAt.toDouble())
                put("changedBy", changedBy)
            },
        )
        if (local != null) markCharacterSynced(ownerId, local.uuid, changedAt, changedBy)
        return changedAt
    }

    private suspend fun markProfileSynced(ownerId: String, changedAt: Long, changedBy: String) {
        val current = store.profile(ownerId) ?: return
        if (current.changedAt != changedAt || current.changedBy != changedBy) return
        store.saveProfile(
            current.copy(
                syncedAt = clock.now(),
                remoteChangedAt = changedAt,
                remoteChangedBy = changedBy,
            ),
            null,
        )
    }

    private suspend fun markCharacterSynced(ownerId: String, uuid: String, changedAt: Long, changedBy: String) {
        val current = store.character(ownerId, uuid) ?: return
        if (current.changedAt != changedAt || current.changedBy != changedBy) return
        store.saveCharacter(
            current.copy(
                syncedAt = clock.now(),
                remoteChangedAt = changedAt,
                remoteChangedBy = changedBy,
                remoteKnown = true,
            ),
            null,
        )
    }

    // ---------- helpers ----------

    private fun isRemoteNewer(
        remoteAt: Long,
        remoteBy: String,
        localAt: Long,
        localBy: String,
    ): Boolean = remoteAt > localAt || (remoteAt == localAt && remoteBy > localBy)

    private fun isConflict(error: Throwable): Boolean =
        error.message?.contains("SYNC_CONFLICT", ignoreCase = true) == true

    private fun backoffMillis(attempts: Int): Long {
        val seconds = (1L shl attempts.coerceIn(1, 6)) * 5L
        return seconds.coerceAtMost(300L) * 1_000L
    }
}
