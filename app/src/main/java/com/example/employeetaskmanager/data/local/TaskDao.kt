package com.example.employeetaskmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY rowid ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Query("UPDATE tasks SET isCompleted = 1, updatedAt = :timestamp, syncState = CASE WHEN syncState = 'PENDING_INSERT' THEN 'PENDING_INSERT' ELSE 'PENDING_UPDATE' END WHERE id = :taskId AND isCompleted = 0")
    suspend fun markTaskComplete(taskId: String, timestamp: Long = System.currentTimeMillis())

    @Query("SELECT * FROM tasks WHERE syncState IN ('PENDING', 'PENDING_INSERT', 'PENDING_UPDATE')")
    suspend fun getPendingTasks(): List<TaskEntity>

    @Query("UPDATE tasks SET syncState = 'PENDING' WHERE syncState = 'SYNCING'")
    suspend fun resetSyncingTasksToPending()

    @Query("UPDATE tasks SET syncState = :syncState WHERE id = :taskId")
    suspend fun updateSyncState(taskId: String, syncState: String)
}
