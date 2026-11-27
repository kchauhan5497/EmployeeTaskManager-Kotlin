package com.example.employeetaskmanager.data.repository

import com.example.employeetaskmanager.data.local.TaskDao
import com.example.employeetaskmanager.data.local.TaskEntity
import com.example.employeetaskmanager.data.local.toEntity
import com.example.employeetaskmanager.data.local.toTask
import com.example.employeetaskmanager.data.model.Task
import com.example.employeetaskmanager.data.remote.TaskApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class TaskRepository(
    private val taskDao: TaskDao,
    private val taskApiService: TaskApiService = TaskApiService.create()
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
    }

    suspend fun markTaskComplete(taskId: String) {
        taskDao.markTaskComplete(taskId)
    }

    suspend fun refreshTasks(): Result<Unit> {
        return try {
            val remoteTasks = taskApiService.getTasks()
            for (remote in remoteTasks) {
                val entity = TaskEntity(
                    id = remote.id.toString(),
                    title = remote.title.trim(),
                    description = "",
                    isCompleted = remote.completed
                )
                taskDao.insertTask(entity)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }
}
