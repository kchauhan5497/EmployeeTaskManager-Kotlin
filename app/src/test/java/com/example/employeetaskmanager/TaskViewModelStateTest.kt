package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.local.TaskEntity
import com.example.employeetaskmanager.data.remote.TaskApiService
import com.example.employeetaskmanager.data.remote.model.TaskResponse
import com.example.employeetaskmanager.data.repository.TaskRepository
import com.example.employeetaskmanager.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModelStateTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun refreshTasks_loadingRemainsTrueWhileRepositoryRefreshIsSuspended() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val refreshGate = CompletableDeferred<List<TaskResponse>>()
        val viewModel = createViewModel(refreshGate)

        runCurrent()

        assertTrue(viewModel.uiState.value.isLoading)
        assertTrue(refreshGate.isActive)

        refreshGate.complete(emptyList())
        advanceUntilIdle()
    }

    @Test
    fun refreshTasks_successfulRefreshSetsLoadingFalse() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val refreshGate = CompletableDeferred<List<TaskResponse>>()
        val viewModel = createViewModel(refreshGate)

        runCurrent()
        assertTrue(viewModel.uiState.value.isLoading)

        refreshGate.complete(emptyList())
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun refreshTasks_failedRefreshSetsLoadingFalse() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val refreshGate = CompletableDeferred<List<TaskResponse>>()
        val viewModel = createViewModel(refreshGate)

        runCurrent()
        assertTrue(viewModel.uiState.value.isLoading)

        refreshGate.completeExceptionally(java.io.IOException("offline"))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(
            "Network connection unavailable. Showing cached tasks.",
            viewModel.uiState.value.errorMessage
        )
    }

    @Test
    fun refreshTasks_emptyApiResponseLeavesTaskListEmpty() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val refreshGate = CompletableDeferred<List<TaskResponse>>()
        val viewModel = createViewModel(refreshGate)

        runCurrent()
        refreshGate.complete(emptyList())
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.tasks.isEmpty())
        assertEquals(0, viewModel.uiState.value.totalTasks)
    }

    @Test
    fun refreshTasks_failureKeepsCachedTasksAvailable() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val refreshGate = CompletableDeferred<List<TaskResponse>>()
        val dao = FakeTaskDao()
        dao.insertTask(
            TaskEntity(
                id = "cached-id",
                title = "Cached task",
                description = "Saved locally",
                isCompleted = false
            )
        )
        val viewModel = createViewModel(refreshGate, dao)

        runCurrent()
        refreshGate.completeExceptionally(java.io.IOException("offline"))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.tasks.size)
        assertEquals("cached-id", viewModel.uiState.value.tasks.single().id)
        assertEquals("Cached task", viewModel.uiState.value.tasks.single().title)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    private fun createViewModel(
        refreshGate: CompletableDeferred<List<TaskResponse>>,
        dao: FakeTaskDao = FakeTaskDao()
    ): TaskViewModel {
        val apiService = object : TaskApiService {
            override suspend fun getTasks(): List<TaskResponse> = refreshGate.await()

            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): TaskResponse =
                TaskResponse(
                    userId = task.userId,
                    id = task.id?.toIntOrNull(),
                    title = task.title,
                    completed = task.completed
                )
        }
        return TaskViewModel(TaskRepository(dao, apiService))
    }
}
