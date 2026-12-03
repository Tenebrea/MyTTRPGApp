package com.example.myttrpgapp.data.sync

/**
 * Hands a sync attempt to a platform scheduler.
 *
 * Android uses WorkManager so an in-flight sync still finishes when the app is
 * backgrounded. Desktop runs the sync directly on its coroutine scope, so the
 * implementation is a no-op there.
 */
interface SyncScheduler {
    fun requestSync()
}

expect fun createSyncScheduler(): SyncScheduler
