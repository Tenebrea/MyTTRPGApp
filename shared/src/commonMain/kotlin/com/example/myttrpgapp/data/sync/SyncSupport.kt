package com.example.myttrpgapp.data.sync

import com.example.myttrpgapp.data.export.currentTimeMillis
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Clients use this to ask the background machinery for an immediate sync. */
fun interface SyncRequester {
    fun requestSync(ownerId: String)
}

/**
 * Fans out "this owner's local data changed" events.
 *
 * Repositories write to the local database and then emit here; the repository
 * flows reload and [SyncCoordinator] wakes the sync loop. Remote changes applied
 * by the sync loop also emit so the UI converges without a manual refresh.
 */
class LocalChangeNotifier {
    private val _changes = MutableSharedFlow<String>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val changes: SharedFlow<String> = _changes.asSharedFlow()

    suspend fun emit(ownerId: String) {
        _changes.emit(ownerId)
    }

    fun tryEmit(ownerId: String) {
        _changes.tryEmit(ownerId)
    }
}

/** Wall-clock source for local change timestamps; injectable for tests. */
class SyncClock(private val provider: () -> Long = { currentTimeMillis() }) {
    fun now(): Long = provider()
}
