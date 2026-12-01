package com.example.employeetaskmanager

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaskRepositoryTest {
    private lateinit var dao: FakeTaskDao
    private lateinit var repository: com.example.employeetaskmanager.data.repository.TaskRepository

    @Before
    fun setUp() {
        dao = FakeTaskDao()
        repository = com.example.employeetaskmanager.data.repository.TaskRepository(dao)
    }

    @Test
    fun initialState_isEmpty() = runBlocking {
        assertTrue(repository.tasks.first().isEmpty())
    }

    @Test
    fun addTask_validTitle_addsTaskToList() = runBlocking {
        repository.addTask("Task 1", "Description 1")
        val task = repository.tasks.first().single()

        assertEquals("Task 1", task.title)
        assertEquals("Description 1", task.description)
        assertFalse(task.isCompleted)
    }

    @Test
    fun addTask_whitespaceTrimming_trimsInput() = runBlocking {
        repository.addTask("   Task Trim   ", "   Desc Trim   ")
        val task = repository.tasks.first().single()

        assertEquals("Task Trim", task.title)
        assertEquals("Desc Trim", task.description)
    }

    @Test
    fun addTask_duplicateTitles_assignsUniqueIds() = runBlocking {
        repository.addTask("Duplicate Title")
        repository.addTask("Duplicate Title")
        val tasks = repository.tasks.first()

        assertEquals(2, tasks.size)
        assertEquals(tasks[0].title, tasks[1].title)
        assertNotEquals(tasks[0].id, tasks[1].id)
    }

    @Test
    fun markTaskComplete_isOneWayAndIdempotent() = runBlocking {
        repository.addTask("Task 1")
        val taskId = repository.tasks.first().single().id

        repository.markTaskComplete(taskId)
        repository.markTaskComplete(taskId)

        val tasks = repository.tasks.first()
        assertEquals(1, tasks.size)
        assertTrue(tasks.single().isCompleted)
    }

    @Test
    fun refreshTasks_missingTitle_usesUntitledTaskFallback() = runBlocking {
        val json = """[{"userId": 1, "id": 100, "completed": true}]"""
        val gson = com.google.gson.Gson()
        val remoteTasks = gson.fromJson(json, Array<com.example.employeetaskmanager.data.remote.model.TaskResponse>::class.java).toList()

        val fakeApiService = object : com.example.employeetaskmanager.data.remote.TaskApiService {
            override suspend fun getTasks(): List<com.example.employeetaskmanager.data.remote.model.TaskResponse> = remoteTasks

            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): com.example.employeetaskmanager.data.remote.model.TaskResponse =
                com.example.employeetaskmanager.data.remote.model.TaskResponse(
                    userId = task.userId,
                    id = task.id?.toIntOrNull(),
                    title = task.title,
                    completed = task.completed
                )
        }

        val testRepository = com.example.employeetaskmanager.data.repository.TaskRepository(dao, fakeApiService)
        val result = testRepository.refreshTasks()

        assertTrue(result.isSuccess)
        val cached = dao.observeTasks().first().single()
        assertEquals("100", cached.id)
        assertEquals("Untitled Task", cached.title)
        assertTrue(cached.isCompleted)
    }

    @Test
    fun refreshTasks_missingId_skipsRecordWithoutGeneratingRandomId() = runBlocking {
        val json = """
            [
                {"userId": 1, "title": "No ID Task", "completed": false},
                {"userId": 1, "id": 200, "title": "Valid ID Task", "completed": false}
            ]
        """.trimIndent()
        val gson = com.google.gson.Gson()
        val remoteTasks = gson.fromJson(json, Array<com.example.employeetaskmanager.data.remote.model.TaskResponse>::class.java).toList()

        val fakeApiService = object : com.example.employeetaskmanager.data.remote.TaskApiService {
            override suspend fun getTasks(): List<com.example.employeetaskmanager.data.remote.model.TaskResponse> = remoteTasks

            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): com.example.employeetaskmanager.data.remote.model.TaskResponse =
                com.example.employeetaskmanager.data.remote.model.TaskResponse(
                    userId = task.userId,
                    id = task.id?.toIntOrNull(),
                    title = task.title,
                    completed = task.completed
                )
        }

        val testRepository = com.example.employeetaskmanager.data.repository.TaskRepository(dao, fakeApiService)
        val result = testRepository.refreshTasks()

        assertTrue(result.isSuccess)
        val cached = dao.observeTasks().first()
        assertEquals(1, cached.size)
        assertEquals("200", cached.single().id)
        assertEquals("Valid ID Task", cached.single().title)
    }

    @Test
    fun refreshTasks_missingCompleted_defaultsToFalse() = runBlocking {
        val json = """[{"userId": 1, "id": 300, "title": "Task Without Completed"}]"""
        val gson = com.google.gson.Gson()
        val remoteTasks = gson.fromJson(json, Array<com.example.employeetaskmanager.data.remote.model.TaskResponse>::class.java).toList()

        val fakeApiService = object : com.example.employeetaskmanager.data.remote.TaskApiService {
            override suspend fun getTasks(): List<com.example.employeetaskmanager.data.remote.model.TaskResponse> = remoteTasks

            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): com.example.employeetaskmanager.data.remote.model.TaskResponse =
                com.example.employeetaskmanager.data.remote.model.TaskResponse(
                    userId = task.userId,
                    id = task.id?.toIntOrNull(),
                    title = task.title,
                    completed = task.completed
                )
        }

        val testRepository = com.example.employeetaskmanager.data.repository.TaskRepository(dao, fakeApiService)
        val result = testRepository.refreshTasks()

        assertTrue(result.isSuccess)
        val cached = dao.observeTasks().first().single()
        assertEquals("300", cached.id)
        assertFalse(cached.isCompleted)
    }

    @Test
    fun refreshTasks_oneRecordWithMissingFields_doesNotStopOtherValidRecords() = runBlocking {
        val json = """
            [
                {"userId": 1, "id": 1, "title": "First Task", "completed": false},
                {"userId": 1, "title": "Skipped Task No ID", "completed": true},
                {"userId": 1, "id": 3, "completed": true}
            ]
        """.trimIndent()
        val gson = com.google.gson.Gson()
        val remoteTasks = gson.fromJson(json, Array<com.example.employeetaskmanager.data.remote.model.TaskResponse>::class.java).toList()

        val fakeApiService = object : com.example.employeetaskmanager.data.remote.TaskApiService {
            override suspend fun getTasks(): List<com.example.employeetaskmanager.data.remote.model.TaskResponse> = remoteTasks

            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): com.example.employeetaskmanager.data.remote.model.TaskResponse =
                com.example.employeetaskmanager.data.remote.model.TaskResponse(
                    userId = task.userId,
                    id = task.id?.toIntOrNull(),
                    title = task.title,
                    completed = task.completed
                )
        }

        val testRepository = com.example.employeetaskmanager.data.repository.TaskRepository(dao, fakeApiService)
        val result = testRepository.refreshTasks()

        assertTrue(result.isSuccess)
        val cached = dao.observeTasks().first()
        assertEquals(2, cached.size)
        assertEquals("First Task", cached[0].title)
        assertEquals("3", cached[1].id)
        assertEquals("Untitled Task", cached[1].title)
    }

    @Test
    fun refreshTasks_malformedJsonSyntax_returnsFailureResult() = runBlocking {
        val fakeApiService = object : com.example.employeetaskmanager.data.remote.TaskApiService {
            override suspend fun getTasks(): List<com.example.employeetaskmanager.data.remote.model.TaskResponse> {
                throw com.google.gson.JsonSyntaxException("Malformed JSON syntax")
            }

            override suspend fun createTask(task: com.example.employeetaskmanager.data.remote.TaskRequest): com.example.employeetaskmanager.data.remote.model.TaskResponse =
                com.example.employeetaskmanager.data.remote.model.TaskResponse(
                    userId = task.userId,
                    id = task.id?.toIntOrNull(),
                    title = task.title,
                    completed = task.completed
                )
        }

        val testRepository = com.example.employeetaskmanager.data.repository.TaskRepository(dao, fakeApiService)
        val result = testRepository.refreshTasks()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is com.google.gson.JsonSyntaxException)
    }
}
