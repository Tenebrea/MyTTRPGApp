package com.example.myttrpgapp.data.mapper

import com.example.myttrpgapp.domain.error.AppException

/**
 * Bridges Data Connect UUIDs with the Int ids used by the immutable domain models.
 *
 * Every read registers the server-assigned `legacyId`. Newly inserted rows are
 * read back before their Int id is handed to the UI, so ids stay stable across
 * devices and app restarts. Negative ids are temporary placeholders for rows
 * that have not been persisted yet.
 */
class IdRegistry {

    private val lock = Any()
    private val intByUuid = HashMap<String, Int>()
    private val uuidByInt = HashMap<Int, String>()
    private val parentByUuid = HashMap<String, String>()
    private var nextTempId = -1

    /** Registers a row; returns the domain id (server value or temporary one). */
    fun register(uuid: String, legacyId: Int?): Int = synchronized(lock) {
        val key = normalize(uuid)
        if (key.isBlank()) return@synchronized newTempIdLocked()
        val id = if (legacyId != null && legacyId > 0) {
            // A previously temporary id may be replaced once the server value is known.
            uuidByInt.entries.firstOrNull { it.key < 0 && it.value == key }?.let { uuidByInt.remove(it.key) }
            legacyId
        } else {
            intByUuid[key] ?: newTempIdLocked()
        }
        intByUuid[key] = id
        uuidByInt[id] = key
        id
    }

    fun uuidFor(id: Int): String? = synchronized(lock) { uuidByInt[id] }

    fun intFor(uuid: String): Int? = synchronized(lock) { intByUuid[normalize(uuid)] }

    fun requireUuid(id: Int): String = uuidFor(id)
        ?: throw AppException.NotFound("Row with id $id")

    /** Records a row's parent. A Character is its own parent, ending the walk. */
    fun registerParent(rowUuid: String, parentUuid: String) = synchronized(lock) {
        parentByUuid[normalize(rowUuid)] = normalize(parentUuid)
    }

    /** Walks up the tree to the owning Character UUID. */
    fun characterUuidFor(rowUuid: String): String? = synchronized(lock) {
        var current = normalize(rowUuid)
        repeat(6) {
            val parent = parentByUuid[current] ?: return@synchronized null
            if (parent == current) return@synchronized current
            current = parent
        }
        null
    }

    fun newTempId(): Int = synchronized(lock) { newTempIdLocked() }

    private fun newTempIdLocked(): Int {
        val id = nextTempId--
        return id
    }

    companion object {
        /**
         * Data Connect serializes UUIDs as 32 hex digits without dashes, while the
         * mutation input uses the canonical dashed form. Normalize both so a row
         * created locally can be found after it is read back.
         *
         * Firebase Auth UIDs are not UUIDs and are returned unchanged.
         */
        fun normalize(value: String): String {
            val hex = value.filter { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
            if (hex.length != 32) return value
            val lower = hex.lowercase()
            return "${lower.substring(0, 8)}-${lower.substring(8, 12)}-" +
                "${lower.substring(12, 16)}-${lower.substring(16, 20)}-${lower.substring(20)}"
        }
    }
}
