package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.local.TaskEntity
import com.example.employeetaskmanager.data.repository.TaskRepository
import com.example.employeetaskmanager.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskConcurrencyTest {

    private lateinit var fakeDao: FakeTaskDao
    private lateinit var repository: TaskRepository
    private lateinit var viewModel: TaskViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeTaskDao()
        val fakeApiService = object : com.example.employeetaskmanager.data.remote.TaskApiService {
            override suspend fun getTasks(): List<com.example.employeetaskmanager.data.remote.model.TaskResponse> = emptyList()
            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): com.example.employeetaskmanager.data.remote.model.TaskResponse =
                com.example.employeetaskmanager.data.remote.model.TaskResponse(id = 1, title = task.title, completed = task.completed)
        }
        repository = TaskRepository(fakeDao, fakeApiService)
        viewModel = TaskViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun test1_repeatedCompletionRequests_preventDuplicateOperations() = runTest(testDispatcher) {
        fakeDao.insertTask(
            TaskEntity(
                id = "task-conc-1",
                title = "Concurrent Completion Task",
                description = "Test duplicate completion prevention",
                isCompleted = false
            )
        )
        viewModel.refreshTasks()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.tasks.size)
        assertFalse(viewModel.uiState.value.tasks.first().isCompleted)

        val deferreds = (1..5).map {
            async {
                viewModel.markTaskComplete("task-conc-1")
            }
        }
        deferreds.awaitAll()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.completedTasks)
        assertEquals(0, state.pendingTasks)
        assertTrue(state.tasks.first().isCompleted)
        assertEquals(1, fakeDao.markCompleteCallCount)
    }

    @Test
    fun test2_obsoleteRequestCancellation_doesNotOverwriteNewerState() = runTest(testDispatcher) {
        fakeDao.insertTask(
            TaskEntity(
                id = "task-obs-1",
                title = "Initial Task",
                description = "",
                isCompleted = false
            )
        )
        viewModel.refreshTasks()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.runSlowApiExperiment()
        testDispatcher.scheduler.runCurrent()
        assertTrue(viewModel.uiState.value.isSlowApiRunning)

        viewModel.refreshTasks()
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSlowApiRunning)
    }

    @Test
    fun test3_olderRefreshCancellation_doesNotClearNewerRefreshLoadingState() = runTest(testDispatcher) {
        viewModel.refreshTasks(delayMillis = 2000L)
        testDispatcher.scheduler.runCurrent()
        assertTrue(viewModel.uiState.value.isLoading)

        testDispatcher.scheduler.advanceTimeBy(500L)

        viewModel.refreshTasks(delayMillis = 1000L)
        testDispatcher.scheduler.runCurrent()
        assertTrue(viewModel.uiState.value.isLoading)

        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }
}
