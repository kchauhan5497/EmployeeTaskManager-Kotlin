package com.example.employeetaskmanager.data.repository

import android.content.Context
import com.example.employeetaskmanager.data.local.TaskDao
import com.example.employeetaskmanager.data.local.TaskEntity
import com.example.employeetaskmanager.data.local.toEntity
import com.example.employeetaskmanager.data.local.toTask
import com.example.employeetaskmanager.data.model.Task
import com.example.employeetaskmanager.data.remote.TaskApiService
import com.example.employeetaskmanager.data.sync.TaskSyncManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class TaskRepository(
    private val taskDao: TaskDao,
    private val taskApiService: TaskApiService = TaskApiService.create(),
    private val context: Context? = null
) {
    val tasks: Flow<List<Task>> = taskDao.observeTasks().map { entities ->
        entities.map { it.toTask() }
    }

    suspend fun addTask(title: String, description: String = "") {
        taskDao.insertTask(
            Task(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                description = description.trim(),
                isCompleted = false
            ).toEntity()
        )
        context?.let { TaskSyncManager.scheduleSync(it) }
    }

    suspend fun markTaskComplete(taskId: String) {
        taskDao.markTaskComplete(taskId)
        context?.let { TaskSyncManager.scheduleSync(it) }
    }

    suspend fun refreshTasks(): Result<Unit> {
        return try {
            val remoteTasks = taskApiService.getTasks()
            for (remote in remoteTasks) {
                try {
                    val remoteId = remote.id ?: continue
                    val rawTitle = remote.title?.trim()
                    val title = if (!rawTitle.isNullOrEmpty()) rawTitle else "Untitled Task"
                    val entity = TaskEntity(
                        id = remoteId.toString(),
                        title = title,
                        description = "",
                        isCompleted = remote.completed ?: false,
                        updatedAt = System.currentTimeMillis(),
                        syncState = "SYNCED"
                    )
                    taskDao.insertTask(entity)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }
}
