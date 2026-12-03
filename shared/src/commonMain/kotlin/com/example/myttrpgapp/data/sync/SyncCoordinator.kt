package com.example.myttrpgapp.data.sync

import com.example.myttrpgapp.domain.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Wires authentication, connectivity and local changes to [SyncManager].
 *
 * Local writes and foreground refreshes trigger a sync in a background scope;
 * the platform [SyncScheduler] additionally enqueues WorkManager work on Android
 * so a sync can complete after the app leaves the foreground.
 */
class SyncCoordinator(
    private val authRepository: AuthRepository,
    private val networkMonitor: NetworkMonitor,
    private val manager: SyncManager,
    private val scheduler: SyncScheduler,
) : SyncRequester {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    fun start() {
        if (started) return
        started = true
        networkMonitor.start()

        scope.launch {
            authRepository.authState
                .map { it?.uid }
                .distinctUntilChanged()
                .collect { ownerId ->
                    if (ownerId != null && networkMonitor.isOnline.value) runSync(ownerId)
                }
        }

        scope.launch {
            networkMonitor.isOnline.collect { online ->
                val ownerId = authRepository.authState.value?.uid
                if (online && ownerId != null) runSync(ownerId)
            }
        }

    }

    override fun requestSync(ownerId: String) {
        scheduler.requestSync()
        scope.launch {
            if (networkMonitor.isOnline.value) manager.sync(ownerId)
        }
    }

    private fun runSync(ownerId: String) {
        scheduler.requestSync()
        scope.launch { manager.sync(ownerId) }
    }
}
