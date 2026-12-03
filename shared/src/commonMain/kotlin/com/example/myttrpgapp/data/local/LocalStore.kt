package com.example.myttrpgapp.data.local

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.example.myttrpgapp.data.repository.Ids

/** A local change that also needs to be pushed to the server. */
data class PendingChange(
    val ownerId: String,
    val entityType: String,
    val entityUuid: String,
    val kind: String,
    val changedAt: Long,
    val changedBy: String,
    val payload: String? = null,
)

/**
 * All local reads and writes.
 *
 * Mutations update the cached row and coalesce a matching outbox entry in the
 * same transaction. The UI always reads the row; the outbox is only consumed by
 * [com.example.myttrpgapp.data.sync.SyncManager].
 */
class LocalStore(
    private val database: LocalDatabase,
) {

    // ---------- profile ----------

    suspend fun profile(ownerId: String): ProfileRow? = database.read { connection ->
        connection.queryOne(
            "SELECT * FROM profiles WHERE owner_id = ?",
            { bindText(1, ownerId) },
            ::readProfile,
        )
    }

    suspend fun saveProfile(profile: ProfileRow, change: PendingChange?) = database.transaction { connection ->
        writeProfile(connection, profile)
        if (change != null) upsertOutbox(connection, change)
    }

    /** Queues a push without touching the cached row (used after a pull decides a write is needed). */
    suspend fun enqueue(change: PendingChange) = database.transaction { connection ->
        upsertOutbox(connection, change)
    }

    // ---------- characters ----------

    suspend fun characters(ownerId: String, includeDeleted: Boolean = false): List<CharacterRow> =
        database.read { connection ->
            val clause = if (includeDeleted) "" else " AND deleted = 0"
            connection.queryMany(
                "SELECT * FROM characters WHERE owner_id = ?$clause ORDER BY local_id",
                { bindText(1, ownerId) },
                ::readCharacter,
            )
        }

    suspend fun character(ownerId: String, uuid: String): CharacterRow? = database.read { connection ->
        connection.queryOne(
            "SELECT * FROM characters WHERE owner_id = ? AND uuid = ?",
            {
                bindText(1, ownerId)
                bindText(2, uuid)
            },
            ::readCharacter,
        )
    }

    suspend fun characterByLocalId(ownerId: String, localId: Int): CharacterRow? =
        database.read { connection ->
            connection.queryOne(
                "SELECT * FROM characters WHERE owner_id = ? AND local_id = ?",
                {
                    bindText(1, ownerId)
                    bindInt(2, localId)
                },
                ::readCharacter,
            )
        }

    suspend fun saveCharacter(character: CharacterRow, change: PendingChange?) =
        database.transaction { connection ->
            writeCharacter(connection, character)
            if (change != null) upsertOutbox(connection, change)
        }

    suspend fun tombstoneCharacter(
        ownerId: String,
        uuid: String,
        changedAt: Long,
        changedBy: String,
        change: PendingChange,
    ) = database.transaction { connection ->
        val existing = connection.queryOne(
            "SELECT * FROM characters WHERE owner_id = ? AND uuid = ?",
            {
                bindText(1, ownerId)
                bindText(2, uuid)
            },
            ::readCharacter,
        )
        if (existing != null) {
            writeCharacter(
                connection,
                existing.copy(
                    deleted = true,
                    deletedAt = existing.deletedAt ?: changedAt,
                    changedAt = changedAt,
                    changedBy = changedBy,
                ),
            )
            upsertOutbox(connection, change)
        }
    }

    /** Applies a server row without queueing an outbox entry. */
    suspend fun applyRemoteCharacter(character: CharacterRow) = database.transaction { connection ->
        writeCharacter(connection, character)
    }

    suspend fun applyRemoteProfile(profile: ProfileRow) = database.transaction { connection ->
        writeProfile(connection, profile)
    }

    // ---------- outbox ----------

    suspend fun outbox(ownerId: String): List<OutboxRow> = database.read { connection ->
        connection.queryMany(
            "SELECT * FROM outbox WHERE owner_id = ? ORDER BY created_at, id",
            { bindText(1, ownerId) },
            ::readOutbox,
        )
    }

    suspend fun outboxFor(ownerId: String, entityType: String, entityUuid: String): OutboxRow? =
        database.read { connection ->
            connection.queryOne(
                "SELECT * FROM outbox WHERE owner_id = ? AND entity_type = ? AND entity_uuid = ?",
                {
                    bindText(1, ownerId)
                    bindText(2, entityType)
                    bindText(3, entityUuid)
                },
                ::readOutbox,
            )
        }

    suspend fun deleteOutbox(id: Long) = database.transaction { connection ->
        connection.prepare("DELETE FROM outbox WHERE id = ?").use { statement ->
            statement.bindLong(1, id)
            statement.step()
        }
    }

    suspend fun deleteOutboxFor(ownerId: String, entityType: String, entityUuid: String) =
        database.transaction { connection ->
            connection.prepare(
                "DELETE FROM outbox WHERE owner_id = ? AND entity_type = ? AND entity_uuid = ?",
            ).use { statement ->
                statement.bindText(1, ownerId)
                statement.bindText(2, entityType)
                statement.bindText(3, entityUuid)
                statement.step()
            }
        }

    suspend fun markOutboxAttempt(
        id: Long,
        attempts: Int,
        nextAttemptAt: Long,
        error: String?,
    ) = database.transaction { connection ->
        connection.prepare(
            "UPDATE outbox SET attempts = ?, next_attempt_at = ?, last_error = ? WHERE id = ?",
        ).use { statement ->
            statement.bindInt(1, attempts)
            statement.bindLong(2, nextAttemptAt)
            if (error == null) statement.bindNull(3) else statement.bindText(3, error)
            statement.bindLong(4, id)
            statement.step()
        }
    }

    // ---------- sync bookkeeping ----------

    suspend fun syncState(ownerId: String): SyncStateRow? = database.read { connection ->
        connection.queryOne(
            "SELECT * FROM sync_state WHERE owner_id = ?",
            { bindText(1, ownerId) },
            ::readSyncState,
        )
    }

    suspend fun saveSyncState(state: SyncStateRow) = database.transaction { connection ->
        writeSyncState(connection, state)
    }

    /**
     * Returns a strictly increasing timestamp for a local edit and records it.
     * The monotonic guard prevents two edits in the same millisecond from tying.
     */
    suspend fun nextChangedAt(ownerId: String, now: Long): Long = database.transaction { connection ->
        val current = connection.queryOne(
            "SELECT last_issued_at FROM sync_state WHERE owner_id = ?",
            { bindText(1, ownerId) },
        ) { it.getLong(0) } ?: 0L
        val value = maxOf(now, current + 1)
        connection.prepare(
            """
            INSERT INTO sync_state(owner_id, last_issued_at)
            VALUES(?, ?)
            ON CONFLICT(owner_id) DO UPDATE SET last_issued_at = excluded.last_issued_at
            """.trimIndent(),
        ).use { statement ->
            statement.bindText(1, ownerId)
            statement.bindLong(2, value)
            statement.step()
        }
        value
    }

    /**
     * Stable id for this installation, used as the LWW tie-breaker.
     *
     * Read and insert happen in one transaction so two first edits from
     * different coroutines cannot generate competing ids.
     */
    suspend fun deviceId(): String = database.transaction { connection ->
        val existing = connection.queryOne(
            "SELECT value FROM meta WHERE key = 'device_id'",
        ) { it.getText(0) }
        if (!existing.isNullOrBlank()) return@transaction existing

        val generated = Ids.uuid()
        connection.prepare("INSERT INTO meta(key, value) VALUES('device_id', ?)").use { statement ->
            statement.bindText(1, generated)
            statement.step()
        }
        generated
    }

    suspend fun meta(key: String): String? = database.read { connection ->
        connection.queryOne(
            "SELECT value FROM meta WHERE key = ?",
            { bindText(1, key) },
        ) { it.getText(0) }
    }

    suspend fun putMeta(key: String, value: String) = database.transaction { connection ->
        connection.prepare(
            "INSERT INTO meta(key, value) VALUES(?, ?) " +
                "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
        ).use { statement ->
            statement.bindText(1, key)
            statement.bindText(2, value)
            statement.step()
        }
    }

    // ---------- ids ----------

    suspend fun nextLocalId(): Int = database.transaction { connection ->
        connection.prepare("INSERT INTO local_ids DEFAULT VALUES").use { it.step() }
        connection.queryOne("SELECT last_insert_rowid()") { it.getInt(0) } ?: 1
    }

    suspend fun ids(): List<IdRow> = database.read { connection ->
        connection.queryMany("SELECT * FROM id_registry", {}, ::readId)
    }

    suspend fun registerId(uuid: String, localId: Int, legacyId: Int?, entityType: String) =
        database.transaction { connection ->
            writeId(connection, uuid, localId, legacyId, entityType)
        }

    suspend fun localIdFor(uuid: String): Int? = database.read { connection ->
        connection.queryOne(
            "SELECT local_id FROM id_registry WHERE uuid = ?",
            { bindText(1, uuid) },
        ) { it.getInt(0) }
    }

    suspend fun uuidFor(localId: Int): String? = database.read { connection ->
        connection.queryOne(
            "SELECT uuid FROM id_registry WHERE local_id = ?",
            { bindInt(1, localId) },
        ) { it.getText(0) }
    }

    suspend fun legacyIdFor(uuid: String): Int? = database.read { connection ->
        connection.queryOne(
            "SELECT legacy_id FROM id_registry WHERE uuid = ?",
            { bindText(1, uuid) },
        ) { if (it.isNull(0)) null else it.getInt(0) }
    }

    // ---------- private writes ----------

    private fun writeProfile(connection: SQLiteConnection, profile: ProfileRow) {
        connection.prepare(
            """
            INSERT INTO profiles(
                owner_id, local_id, user_uuid, username, name, email, description,
                avatar_id, changed_at, changed_by, remote_changed_at, remote_changed_by,
                synced_at, deleted
            ) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            ON CONFLICT(owner_id) DO UPDATE SET
                local_id = excluded.local_id,
                user_uuid = excluded.user_uuid,
                username = excluded.username,
                name = excluded.name,
                email = excluded.email,
                description = excluded.description,
                avatar_id = excluded.avatar_id,
                changed_at = excluded.changed_at,
                changed_by = excluded.changed_by,
                remote_changed_at = excluded.remote_changed_at,
                remote_changed_by = excluded.remote_changed_by,
                synced_at = excluded.synced_at,
                deleted = excluded.deleted
            """.trimIndent(),
        ).use { statement ->
            statement.bindText(1, profile.ownerId)
            statement.bindInt(2, profile.localId)
            statement.bindText(3, profile.userUuid)
            statement.bindText(4, profile.username)
            statement.bindText(5, profile.name)
            statement.bindText(6, profile.email)
            statement.bindText(7, profile.description)
            statement.bindInt(8, profile.avatarId)
            statement.bindLong(9, profile.changedAt)
            statement.bindText(10, profile.changedBy)
            statement.bindLong(11, profile.remoteChangedAt)
            statement.bindText(12, profile.remoteChangedBy)
            bindNullableLong(statement, 13, profile.syncedAt)
            statement.bindInt(14, if (profile.deleted) 1 else 0)
            statement.step()
        }
    }

    private fun writeCharacter(connection: SQLiteConnection, character: CharacterRow) {
        connection.prepare(
            """
            INSERT INTO characters(
                owner_id, uuid, local_id, name, description, promise, portrait_data_url,
                sheet_json, changed_at, changed_by, remote_changed_at, remote_changed_by,
                synced_at, deleted, deleted_at, remote_known
            ) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            ON CONFLICT(owner_id, uuid) DO UPDATE SET
                local_id = excluded.local_id,
                name = excluded.name,
                description = excluded.description,
                promise = excluded.promise,
                portrait_data_url = excluded.portrait_data_url,
                sheet_json = excluded.sheet_json,
                changed_at = excluded.changed_at,
                changed_by = excluded.changed_by,
                remote_changed_at = excluded.remote_changed_at,
                remote_changed_by = excluded.remote_changed_by,
                synced_at = excluded.synced_at,
                deleted = excluded.deleted,
                deleted_at = excluded.deleted_at,
                remote_known = excluded.remote_known
            """.trimIndent(),
        ).use { statement ->
            statement.bindText(1, character.ownerId)
            statement.bindText(2, character.uuid)
            statement.bindInt(3, character.localId)
            statement.bindText(4, character.name)
            statement.bindText(5, character.description)
            statement.bindInt(6, character.promise)
            if (character.portraitDataUrl == null) {
                statement.bindNull(7)
            } else {
                statement.bindText(7, character.portraitDataUrl)
            }
            statement.bindText(8, character.sheetJson)
            statement.bindLong(9, character.changedAt)
            statement.bindText(10, character.changedBy)
            statement.bindLong(11, character.remoteChangedAt)
            statement.bindText(12, character.remoteChangedBy)
            bindNullableLong(statement, 13, character.syncedAt)
            statement.bindInt(14, if (character.deleted) 1 else 0)
            bindNullableLong(statement, 15, character.deletedAt)
            statement.bindInt(16, if (character.remoteKnown) 1 else 0)
            statement.step()
        }
    }

    private fun upsertOutbox(connection: SQLiteConnection, change: PendingChange) {
        connection.prepare(
            """
            INSERT INTO outbox(
                owner_id, entity_type, entity_uuid, kind, changed_at, changed_by,
                payload, created_at, attempts, next_attempt_at, last_error
            ) VALUES(?,?,?,?,?,?,?,?,0,0,NULL)
            ON CONFLICT(owner_id, entity_type, entity_uuid) DO UPDATE SET
                kind = excluded.kind,
                changed_at = excluded.changed_at,
                changed_by = excluded.changed_by,
                payload = excluded.payload,
                attempts = 0,
                next_attempt_at = 0,
                last_error = NULL
            """.trimIndent(),
        ).use { statement ->
            statement.bindText(1, change.ownerId)
            statement.bindText(2, change.entityType)
            statement.bindText(3, change.entityUuid)
            statement.bindText(4, change.kind)
            statement.bindLong(5, change.changedAt)
            statement.bindText(6, change.changedBy)
            if (change.payload == null) statement.bindNull(7) else statement.bindText(7, change.payload)
            statement.bindLong(8, change.changedAt)
            statement.step()
        }
    }

    private fun writeSyncState(connection: SQLiteConnection, state: SyncStateRow) {
        connection.prepare(
            """
            INSERT INTO sync_state(owner_id, last_issued_at, server_offset_ms, last_sync_at, last_server_time_at)
            VALUES(?,?,?,?,?)
            ON CONFLICT(owner_id) DO UPDATE SET
                last_issued_at = excluded.last_issued_at,
                server_offset_ms = excluded.server_offset_ms,
                last_sync_at = excluded.last_sync_at,
                last_server_time_at = excluded.last_server_time_at
            """.trimIndent(),
        ).use { statement ->
            statement.bindText(1, state.ownerId)
            statement.bindLong(2, state.lastIssuedAt)
            statement.bindLong(3, state.serverOffsetMs)
            bindNullableLong(statement, 4, state.lastSyncAt)
            bindNullableLong(statement, 5, state.lastServerTimeAt)
            statement.step()
        }
    }

    private fun writeId(
        connection: SQLiteConnection,
        uuid: String,
        localId: Int,
        legacyId: Int?,
        entityType: String,
    ) {
        connection.prepare(
            """
            INSERT INTO id_registry(uuid, local_id, legacy_id, entity_type)
            VALUES(?,?,?,?)
            ON CONFLICT(uuid) DO UPDATE SET
                local_id = excluded.local_id,
                legacy_id = COALESCE(excluded.legacy_id, id_registry.legacy_id),
                entity_type = excluded.entity_type
            """.trimIndent(),
        ).use { statement ->
            statement.bindText(1, uuid)
            statement.bindInt(2, localId)
            bindNullableLong(statement, 3, legacyId?.toLong())
            statement.bindText(4, entityType)
            statement.step()
        }
    }

    // ---------- mapping ----------

    private fun readProfile(statement: SQLiteStatement) = ProfileRow(
        ownerId = statement.getText(0),
        localId = statement.getInt(1),
        userUuid = statement.getText(2),
        username = statement.getText(3),
        name = statement.getText(4),
        email = statement.getText(5),
        description = statement.getText(6),
        avatarId = statement.getInt(7),
        changedAt = statement.getLong(8),
        changedBy = statement.getText(9),
        remoteChangedAt = statement.getLong(10),
        remoteChangedBy = statement.getText(11),
        syncedAt = statement.nullableLong(12),
        deleted = statement.getInt(13) != 0,
    )

    private fun readCharacter(statement: SQLiteStatement) = CharacterRow(
        ownerId = statement.getText(0),
        uuid = statement.getText(1),
        localId = statement.getInt(2),
        name = statement.getText(3),
        description = statement.getText(4),
        promise = statement.getInt(5),
        portraitDataUrl = if (statement.isNull(6)) null else statement.getText(6),
        sheetJson = statement.getText(7),
        changedAt = statement.getLong(8),
        changedBy = statement.getText(9),
        remoteChangedAt = statement.getLong(10),
        remoteChangedBy = statement.getText(11),
        syncedAt = statement.nullableLong(12),
        deleted = statement.getInt(13) != 0,
        deletedAt = statement.nullableLong(14),
        remoteKnown = statement.getInt(15) != 0,
    )

    private fun readOutbox(statement: SQLiteStatement) = OutboxRow(
        id = statement.getLong(0),
        ownerId = statement.getText(1),
        entityType = statement.getText(2),
        entityUuid = statement.getText(3),
        kind = statement.getText(4),
        changedAt = statement.getLong(5),
        changedBy = statement.getText(6),
        payload = if (statement.isNull(7)) null else statement.getText(7),
        createdAt = statement.getLong(8),
        attempts = statement.getInt(9),
        nextAttemptAt = statement.getLong(10),
        lastError = if (statement.isNull(11)) null else statement.getText(11),
    )

    private fun readSyncState(statement: SQLiteStatement) = SyncStateRow(
        ownerId = statement.getText(0),
        lastIssuedAt = statement.getLong(1),
        serverOffsetMs = statement.getLong(2),
        lastSyncAt = statement.nullableLong(3),
        lastServerTimeAt = statement.nullableLong(4),
    )

    private fun readId(statement: SQLiteStatement) = IdRow(
        uuid = statement.getText(0),
        localId = statement.getInt(1),
        legacyId = statement.nullableLong(2)?.toInt(),
        entityType = statement.getText(3),
    )
}

private fun SQLiteStatement.nullableLong(index: Int): Long? =
    if (isNull(index)) null else getLong(index)

private fun bindNullableLong(statement: SQLiteStatement, index: Int, value: Long?) {
    if (value == null) statement.bindNull(index) else statement.bindLong(index, value)
}

private fun <T> SQLiteConnection.queryOne(
    sql: String,
    binder: SQLiteStatement.() -> Unit = {},
    mapper: (SQLiteStatement) -> T,
): T? = prepare(sql).use { statement ->
    statement.binder()
    if (statement.step()) mapper(statement) else null
}

private fun <T> SQLiteConnection.queryMany(
    sql: String,
    binder: SQLiteStatement.() -> Unit = {},
    mapper: (SQLiteStatement) -> T,
): List<T> = prepare(sql).use { statement ->
    statement.binder()
    buildList {
        while (statement.step()) add(mapper(statement))
    }
}
