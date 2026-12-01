package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.remote.TaskApiService
import com.example.employeetaskmanager.data.remote.model.TaskResponse
import com.example.employeetaskmanager.data.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TaskRepositoryRefreshTest {

    @Test
    fun refreshTasks_successfulResponse_returnsSuccessResult() = runTest {
        val repository = createRepository(
            responses = listOf(TaskResponse(userId = 7, id = 101, title = "Review report", completed = true))
        )

        val result = repository.refreshTasks()

        assertTrue(result.isSuccess)
        assertEquals(Unit, result.getOrNull())
    }

    @Test
    fun refreshTasks_emptyResponse_returnsSuccessAndKeepsTaskListEmpty() = runTest {
        val repository = createRepository(responses = emptyList())

        val result = repository.refreshTasks()

        assertTrue(result.isSuccess)
        assertTrue(repository.tasks.first().isEmpty())
    }

    @Test
    fun refreshTasks_mapsSupportedResponseFieldsToTask() = runTest {
        val repository = createRepository(
            responses = listOf(
                TaskResponse(userId = 7, id = 102, title = "  Ship update  ", completed = true)
            )
        )

        repository.refreshTasks()
        val task = repository.tasks.first().single()

        assertEquals("102", task.id)
        assertEquals("Ship update", task.title)
        assertEquals("", task.description)
        assertTrue(task.isCompleted)
    }

    @Test
    fun refreshTasks_publishesRefreshedTasksThroughTaskFlow() = runTest {
        val repository = createRepository(
            responses = listOf(
                TaskResponse(id = 201, title = "First", completed = false),
                TaskResponse(id = 202, title = "Second", completed = true)
            )
        )

        repository.refreshTasks()
        val tasks = repository.tasks.first()

        assertEquals(listOf("201", "202"), tasks.map { it.id })
        assertEquals(listOf("First", "Second"), tasks.map { it.title })
        assertFalse(tasks.first().isCompleted)
        assertTrue(tasks.last().isCompleted)
    }

    @Test
    fun refreshTasks_ioFailureReturnsFailureWithOriginalException() = runTest {
        val networkError = IOException("offline")
        val repository = createRepository(error = networkError)

        val result = repository.refreshTasks()

        assertTrue(result.isFailure)
        assertSame(networkError, result.exceptionOrNull())
    }

    @Test
    fun refreshTasks_httpFailureReturnsFailureWithOriginalException() = runTest {
        val serverError = HttpException(
            Response.error<List<TaskResponse>>(
                500,
                okhttp3.ResponseBody.create(null, "Server Error")
            )
        )
        val repository = createRepository(error = serverError)

        val result = repository.refreshTasks()

        assertTrue(result.isFailure)
        assertSame(serverError, result.exceptionOrNull())
        assertEquals(500, (result.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun refreshTasks_cancellationIsRethrown() = runTest {
        val cancellation = CancellationException("cancel refresh")
        val repository = createRepository(error = cancellation)

        try {
            repository.refreshTasks()
            throw AssertionError("Expected cancellation to be rethrown")
        } catch (actual: CancellationException) {
            assertSame(cancellation, actual)
        }
    }

    private fun createRepository(
        responses: List<TaskResponse> = emptyList(),
        error: Exception? = null
    ): TaskRepository {
        val apiService = object : TaskApiService {
            override suspend fun getTasks(): List<TaskResponse> {
                error?.let { throw it }
                return responses
            }

            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): TaskResponse =
                TaskResponse(
                    userId = task.userId,
                    id = task.id?.toIntOrNull(),
                    title = task.title,
                    completed = task.completed
                )
        }
        return TaskRepository(FakeTaskDao(), apiService)
    }
}
