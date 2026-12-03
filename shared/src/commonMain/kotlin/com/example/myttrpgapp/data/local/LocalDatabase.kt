package com.example.myttrpgapp.data.local

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thin, hand-written wrapper around the bundled SQLite driver.
 *
 * There is no code generation in this module: KSP currently cannot analyse this
 * Kotlin 2.4 multiplatform project, so the schema and statements are explicit.
 * A single connection is shared and every access is serialised through [mutex],
 * because an SQLite connection is not safe for concurrent use.
 */
class LocalDatabase(private val path: String) {

    private val driver = BundledSQLiteDriver()
    private val mutex = Mutex()

    private val connection: SQLiteConnection by lazy {
        driver.open(path).also { open ->
            open.execSQL("PRAGMA journal_mode=WAL")
            open.execSQL("PRAGMA foreign_keys=ON")
            createSchema(open)
        }
    }

    suspend fun <T> read(block: (SQLiteConnection) -> T): T =
        mutex.withLock { block(connection) }

    suspend fun <T> transaction(block: (SQLiteConnection) -> T): T = mutex.withLock {
        val connection = connection
        connection.execSQL("BEGIN IMMEDIATE")
        try {
            val result = block(connection)
            connection.execSQL("COMMIT")
            result
        } catch (error: Throwable) {
            runCatching { connection.execSQL("ROLLBACK") }
            throw error
        }
    }

    private fun createSchema(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS profiles (
                owner_id TEXT NOT NULL PRIMARY KEY,
                local_id INTEGER NOT NULL,
                user_uuid TEXT NOT NULL,
                username TEXT NOT NULL,
                name TEXT NOT NULL,
                email TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                avatar_id INTEGER NOT NULL DEFAULT 1,
                changed_at INTEGER NOT NULL DEFAULT 0,
                changed_by TEXT NOT NULL DEFAULT '',
                remote_changed_at INTEGER NOT NULL DEFAULT 0,
                remote_changed_by TEXT NOT NULL DEFAULT '',
                synced_at INTEGER,
                deleted INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS characters (
                owner_id TEXT NOT NULL,
                uuid TEXT NOT NULL,
                local_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                promise INTEGER NOT NULL DEFAULT 0,
                portrait_data_url TEXT,
                sheet_json TEXT NOT NULL DEFAULT '{}',
                changed_at INTEGER NOT NULL DEFAULT 0,
                changed_by TEXT NOT NULL DEFAULT '',
                remote_changed_at INTEGER NOT NULL DEFAULT 0,
                remote_changed_by TEXT NOT NULL DEFAULT '',
                synced_at INTEGER,
                deleted INTEGER NOT NULL DEFAULT 0,
                deleted_at INTEGER,
                remote_known INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (owner_id, uuid)
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS characters_owner_local_id " +
                "ON characters(owner_id, local_id)",
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS outbox (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                owner_id TEXT NOT NULL,
                entity_type TEXT NOT NULL,
                entity_uuid TEXT NOT NULL,
                kind TEXT NOT NULL,
                changed_at INTEGER NOT NULL,
                changed_by TEXT NOT NULL,
                payload TEXT,
                created_at INTEGER NOT NULL,
                attempts INTEGER NOT NULL DEFAULT 0,
                next_attempt_at INTEGER NOT NULL DEFAULT 0,
                last_error TEXT,
                UNIQUE(owner_id, entity_type, entity_uuid)
            )
            """.trimIndent(),
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS sync_state (
                owner_id TEXT NOT NULL PRIMARY KEY,
                last_issued_at INTEGER NOT NULL DEFAULT 0,
                server_offset_ms INTEGER NOT NULL DEFAULT 0,
                last_sync_at INTEGER,
                last_server_time_at INTEGER
            )
            """.trimIndent(),
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS id_registry (
                uuid TEXT NOT NULL PRIMARY KEY,
                local_id INTEGER NOT NULL,
                legacy_id INTEGER,
                entity_type TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS id_registry_local_id ON id_registry(local_id)",
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_ids (
                id INTEGER PRIMARY KEY AUTOINCREMENT
            )
            """.trimIndent(),
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS meta (
                key TEXT NOT NULL PRIMARY KEY,
                value TEXT NOT NULL
            )
            """.trimIndent(),
        )
    }
}
