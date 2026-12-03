package com.example.myttrpgapp.data.local

/** Local cache row for the signed-in profile. */
data class ProfileRow(
    val ownerId: String,
    val localId: Int,
    val userUuid: String,
    val username: String,
    val name: String,
    val email: String,
    val description: String,
    val avatarId: Int,
    val changedAt: Long,
    val changedBy: String,
    val remoteChangedAt: Long = 0,
    val remoteChangedBy: String = "",
    val syncedAt: Long? = null,
    val deleted: Boolean = false,
)

/** Local cache row for a character. [sheetJson] holds the whole serialized sheet. */
data class CharacterRow(
    val ownerId: String,
    val uuid: String,
    val localId: Int,
    val name: String,
    val description: String,
    val promise: Int,
    val portraitDataUrl: String?,
    val sheetJson: String,
    val changedAt: Long,
    val changedBy: String,
    val remoteChangedAt: Long = 0,
    val remoteChangedBy: String = "",
    val syncedAt: Long? = null,
    val deleted: Boolean = false,
    val deletedAt: Long? = null,
    val remoteKnown: Boolean = false,
)

/** One pending local change. There is at most one row per entity. */
data class OutboxRow(
    val id: Long,
    val ownerId: String,
    val entityType: String,
    val entityUuid: String,
    val kind: String,
    val changedAt: Long,
    val changedBy: String,
    val payload: String?,
    val createdAt: Long,
    val attempts: Int,
    val nextAttemptAt: Long,
    val lastError: String?,
)

data class SyncStateRow(
    val ownerId: String,
    val lastIssuedAt: Long,
    val serverOffsetMs: Long,
    val lastSyncAt: Long?,
    val lastServerTimeAt: Long?,
)

data class IdRow(
    val uuid: String,
    val localId: Int,
    val legacyId: Int?,
    val entityType: String,
)

object EntityTypes {
    const val PROFILE = "PROFILE"
    const val CHARACTER = "CHARACTER"
}

object OutboxKinds {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"
}
