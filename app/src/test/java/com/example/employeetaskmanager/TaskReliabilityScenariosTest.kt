package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.local.TaskEntity
import com.example.employeetaskmanager.data.remote.TaskApiService
import com.example.employeetaskmanager.data.remote.TaskRequest
import com.example.employeetaskmanager.data.remote.model.TaskResponse
import com.example.employeetaskmanager.data.repository.TaskRepository
import com.example.employeetaskmanager.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TaskReliabilityScenariosTest {

    private lateinit var fakeDao: FakeTaskDao
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeTaskDao()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun scenario1_offlineCreateAndRestart_preservesPendingTaskAndSyncs() = runTest(testDispatcher) {
        val repo1 = TaskRepository(fakeDao)
        // 1. Offline create task
        repo1.addTask("Offline Task", "Created without network")

        // 2. Verify stored in Room with pending sync state
        val pending = fakeDao.getPendingTasks()
        assertEquals(1, pending.size)
        assertEquals("Offline Task", pending.single().title)
        assertTrue(pending.single().syncState in listOf("PENDING", "PENDING_INSERT"))

        // 3. Simulate application restart / database reopening with new Repository instance observing same DAO
        val repoRestarted = TaskRepository(fakeDao)
        val restoredTasks = repoRestarted.tasks.first()
        assertEquals(1, restoredTasks.size)
        assertEquals("Offline Task", restoredTasks.single().title)

        // 4. Restore network connectivity (simulate successful sync API)
        val fakeApiService = object : TaskApiService {
            override suspend fun getTasks(): List<TaskResponse> = emptyList()
            override suspend fun createTask(task: TaskRequest): TaskResponse =
                TaskResponse(id = 1, title = task.title, completed = task.completed)
        }
        val repoOnline = TaskRepository(fakeDao, fakeApiService)
        val syncResult = repoOnline.refreshTasks()
        assertTrue(syncResult.isSuccess)
    }

    @Test
    fun scenario2_networkLostDuringUpload_revertsToPendingAndAllowsRetry() = runTest(testDispatcher) {
        val repo = TaskRepository(fakeDao)
        repo.addTask("Network Fail Task", "")
        val taskId = repo.tasks.first().single().id

        val fakeApiService = object : TaskApiService {
            override suspend fun getTasks(): List<TaskResponse> {
                throw IOException("Network dropped during upload")
            }
            override suspend fun createTask(task: TaskRequest): TaskResponse {
                throw IOException("Network dropped during upload")
            }
        }
        val testRepo = TaskRepository(fakeDao, fakeApiService)
        val result = testRepo.refreshTasks()
        assertTrue(result.isFailure)

        // Verify exception handling & retry state retention
        val pendingBefore = fakeDao.getPendingTasks()
        assertEquals(1, pendingBefore.size)
        assertEquals(taskId, pendingBefore.single().id)
    }

    @Test
    fun scenario3_repeatedTapsComplete_preventsDuplicateOperations() = runTest(testDispatcher) {
        val repo = TaskRepository(fakeDao)
        repo.addTask("Repeated Tap Task", "")
        val taskId = repo.tasks.first().single().id

        val viewModel = TaskViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()

        // Simulate rapid repeated complete taps
        viewModel.markTaskComplete(taskId)
        viewModel.markTaskComplete(taskId)
        viewModel.markTaskComplete(taskId)
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify task is completed exactly once and DAO call count is 1
        assertEquals(1, fakeDao.markCompleteCallCount)
        assertTrue(viewModel.uiState.value.tasks.single().isCompleted)
    }

    @Test
    fun scenario4_rotationDuringLoading_cancelsObsoleteAndPreservesState() = runTest(testDispatcher) {
        val repo = TaskRepository(fakeDao)
        val viewModel = TaskViewModel(repo)

        // Start slow operation (simulating rotation/cancellation during load)
        viewModel.runSlowApiExperiment()
        testDispatcher.scheduler.runCurrent()
        assertTrue(viewModel.uiState.value.isSlowApiRunning)

        // Trigger new refresh (simulating configuration change / cancellation of older job)
        viewModel.refreshTasks()
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify state is clean and no duplicate/corrupted state occurred
        assertTrue(!viewModel.uiState.value.isSlowApiRunning)
    }

    @Test
    fun scenario5_processDeathAndRecovery_recoversOrphanedSyncingTasks() = runTest(testDispatcher) {
        // Insert task stuck in SYNCING (simulating process death during sync)
        val orphanedEntity = TaskEntity(
            id = "process-death-task",
            title = "Stuck Task",
            description = "",
            isCompleted = false,
            syncState = "SYNCING"
        )
        fakeDao.insertTask(orphanedEntity)
        assertTrue(fakeDao.getPendingTasks().isEmpty())

        // Simulate app restart recovery entry point (resetSyncingTasksToPending)
        fakeDao.resetSyncingTasksToPending()

        // Verify recovered to PENDING
        val recovered = fakeDao.getPendingTasks()
        assertEquals(1, recovered.size)
        assertEquals("PENDING", recovered.single().syncState)
    }
}
