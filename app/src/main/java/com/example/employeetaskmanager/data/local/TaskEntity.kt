package com.example.employeetaskmanager.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.employeetaskmanager.data.model.Task

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = 0L,
    @ColumnInfo(defaultValue = "'SYNCED'")
    val syncState: String = "SYNCED"
)

fun TaskEntity.toTask() = Task(
    id = id,
    title = title,
    description = description,
    isCompleted = isCompleted
)

fun Task.toEntity() = TaskEntity(
    id = id,
    title = title,
    description = description,
    isCompleted = isCompleted,
    updatedAt = System.currentTimeMillis(),
    syncState = "PENDING_INSERT"
)
