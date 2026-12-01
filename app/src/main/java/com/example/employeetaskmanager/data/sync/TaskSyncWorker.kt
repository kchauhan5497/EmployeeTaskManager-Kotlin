package com.example.employeetaskmanager.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.employeetaskmanager.data.local.TaskDatabase
import com.example.employeetaskmanager.data.remote.TaskApiService
import com.example.employeetaskmanager.data.remote.TaskRequest
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class TaskSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val database = TaskDatabase.getInstance(applicationContext)
        val taskDao = database.taskDao()
        val apiService = TaskApiService.create()

        try {
            // Recover interrupted SYNCING tasks by resetting them to PENDING
            taskDao.resetSyncingTasksToPending()

            val pendingTasks = taskDao.getPendingTasks()
            if (pendingTasks.isEmpty()) {
                return Result.success()
            }

            for (task in pendingTasks) {
                try {
                    // Transition state: PENDING -> SYNCING
                    taskDao.updateSyncState(task.id, "SYNCING")

                    // Perform real API request using stable task UUID
                    // Note: JSONPlaceholder is a mock backend and does not guarantee
                    // permanent server-side persistence or custom UUID idempotency,
                    // but we transmit the stable ID as required.
                    apiService.createTask(
                        TaskRequest(
                            id = task.id,
                            title = task.title,
                            completed = task.isCompleted
                        )
                    )

                    // Only mark SYNCED after a successful server response
                    taskDao.updateSyncState(task.id, "SYNCED")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    when (e) {
                        is IOException, is HttpException -> {
                            val code = (e as? HttpException)?.code() ?: 0
                            if (code in 500..599 || code == 408 || code == 429 || e is IOException) {
                                // Transient network/server error: revert to PENDING and trigger retry with backoff
                                taskDao.updateSyncState(task.id, "PENDING")
                                return Result.retry()
                            } else {
                                // Permanent client error (4xx): mark FAILED, do not retry endlessly
                                taskDao.updateSyncState(task.id, "FAILED")
                            }
                        }
                        else -> {
                            taskDao.updateSyncState(task.id, "FAILED")
                        }
                    }
                }
            }
            return Result.success()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            return Result.retry()
        }
    }
}
