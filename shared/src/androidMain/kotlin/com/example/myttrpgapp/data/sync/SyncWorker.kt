package com.example.myttrpgapp.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.repository.AuthRepository
import org.koin.core.context.GlobalContext

/**
 * Executes a sync attempt inside WorkManager so it can finish after the app is
 * backgrounded. [SyncScheduler] enqueues this with a "connected" constraint, so
 * WorkManager also retries when connectivity returns.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): ListenableWorker.Result {
        val koin = runCatching { GlobalContext.get() }.getOrNull()
            ?: return ListenableWorker.Result.success()
        val manager = runCatching { koin.get<SyncManager>() }.getOrNull()
            ?: return ListenableWorker.Result.success()
        val auth = runCatching { koin.get<AuthRepository>() }.getOrNull()
            ?: return ListenableWorker.Result.success()
        val ownerId = auth.authState.value?.uid ?: return ListenableWorker.Result.success()

        val error = manager.sync(ownerId).exceptionOrNull() ?: return ListenableWorker.Result.success()
        return when (error) {
            is AppException.Network -> ListenableWorker.Result.retry()
            else -> ListenableWorker.Result.success()
        }
    }
}
