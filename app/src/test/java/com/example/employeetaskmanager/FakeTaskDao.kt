package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.local.TaskDao
import com.example.employeetaskmanager.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeTaskDao : TaskDao {
    private val taskEntities = MutableStateFlow<List<TaskEntity>>(emptyList())
    var markCompleteCallCount = 0

    override fun observeTasks(): Flow<List<TaskEntity>> = taskEntities.asStateFlow()

    override suspend fun insertTask(task: TaskEntity) {
        taskEntities.update { current ->
            current.filterNot { it.id == task.id } + task
        }
    }

    override suspend fun markTaskComplete(taskId: String, timestamp: Long) {
        markCompleteCallCount++
        taskEntities.update { current ->
            current.map { task ->
                if (task.id == taskId) task.copy(
                    isCompleted = true,
                    updatedAt = timestamp,
                    syncState = if (task.syncState == "PENDING_INSERT") "PENDING_INSERT" else "PENDING_UPDATE"
                ) else task
            }
        }
    }

    override suspend fun getPendingTasks(): List<TaskEntity> {
        return taskEntities.value.filter { it.syncState in listOf("PENDING", "PENDING_INSERT", "PENDING_UPDATE") }
    }

    override suspend fun resetSyncingTasksToPending() {
        taskEntities.update { current ->
            current.map { task ->
                if (task.syncState == "SYNCING") task.copy(syncState = "PENDING") else task
            }
        }
    }

    override suspend fun updateSyncState(taskId: String, syncState: String) {
        taskEntities.update { current ->
            current.map { task ->
                if (task.id == taskId) task.copy(syncState = syncState) else task
            }
        }
    }
}
