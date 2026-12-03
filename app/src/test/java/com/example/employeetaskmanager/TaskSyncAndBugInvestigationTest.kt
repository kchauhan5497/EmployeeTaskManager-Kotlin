package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.local.TaskEntity
import com.example.employeetaskmanager.data.remote.TaskApiService
import com.example.employeetaskmanager.data.remote.TaskRequest
import com.example.employeetaskmanager.data.remote.model.TaskResponse
import com.example.employeetaskmanager.data.repository.TaskRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaskSyncAndBugInvestigationTest {

    private lateinit var fakeDao: FakeTaskDao
    private lateinit var repository: TaskRepository

    @Before
    fun setUp() {
        fakeDao = FakeTaskDao()
        repository = TaskRepository(fakeDao)
    }

    @Test
    fun testBugB_syncingStateRecovery_resetsOrphanedSyncingTasksToPending() = runBlocking {
        // Insert a task and manually set its syncState to "SYNCING" (simulating worker interruption/process death)
        val entity = TaskEntity(
            id = "syncing-task-1",
            title = "Orphaned Task",
            description = "Test sync recovery",
            isCompleted = false,
            syncState = "SYNCING"
        )
        fakeDao.insertTask(entity)

        // Verify it is not in pending tasks while in SYNCING state
        assertTrue(fakeDao.getPendingTasks().isEmpty())

        // Run recovery (simulating TaskSyncWorker entry point)
        fakeDao.resetSyncingTasksToPending()

        // Verify task is now recovered to PENDING and included in pending tasks
        val pending = fakeDao.getPendingTasks()
        assertEquals(1, pending.size)
        assertEquals("syncing-task-1", pending.single().id)
        assertEquals("PENDING", pending.single().syncState)
    }

    @Test
    fun testBugA_retryPreservesStableTaskIdAndPreventsDuplicates() = runBlocking {
        // Create a task (gets a stable UUID and PENDING_INSERT state)
        repository.addTask("Task For Retry", "Testing stable ID")
        val initialTasks = repository.tasks.first()
        assertEquals(1, initialTasks.size)
        val stableId = initialTasks.single().id

        // Simulate a sync failure where syncState is temporarily reverted to PENDING (retry flow)
        fakeDao.updateSyncState(stableId, "PENDING")

        // Verify task remains single entity with the exact same stable ID in pending tasks for retry
        val pendingTasks = fakeDao.getPendingTasks()
        assertEquals(1, pendingTasks.size)
        assertEquals(stableId, pendingTasks.single().id)
        assertEquals("PENDING", pendingTasks.single().syncState)

        // Simulate successful retry update using the same stable ID (OnConflictStrategy.REPLACE)
        val updatedEntity = pendingTasks.single().copy(syncState = "SYNCED")
        fakeDao.insertTask(updatedEntity)

        // Verify total task count is still 1 and stable ID is preserved
        val tasksAfterRetry = repository.tasks.first()
        assertEquals(1, tasksAfterRetry.size)
        assertEquals(stableId, tasksAfterRetry.single().id)
    }

    @Test
    fun testBugC_completionStatePersistsAndIsNotOverwrittenByRefresh() = runBlocking {
        // Insert task and mark complete
        repository.addTask("Report Task", "Q3 Report")
        val taskId = repository.tasks.first().single().id
        repository.markTaskComplete(taskId)

        assertTrue(repository.tasks.first().single().isCompleted)

        // Simulate remote refresh where remote task list returns tasks with distinct integer IDs
        val fakeApiService = object : TaskApiService {
            override suspend fun getTasks(): List<TaskResponse> = listOf(
                TaskResponse(userId = 1, id = 999, title = "Remote Task", completed = false)
            )
            override suspend fun createTask(task: TaskRequest): TaskResponse = TaskResponse()
        }

        val testRepository = TaskRepository(fakeDao, fakeApiService)
        testRepository.refreshTasks()

        // Verify local completed task is preserved and not reversed or overwritten by refresh
        val allTasks = repository.tasks.first()
        val localTask = allTasks.find { it.id == taskId }
        assertTrue(localTask != null && localTask.isCompleted)
    }
}
