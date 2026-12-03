package com.example.myttrpgapp.data.sync

private object NoopSyncScheduler : SyncScheduler {
    override fun requestSync() = Unit
}

actual fun createSyncScheduler(): SyncScheduler = NoopSyncScheduler
