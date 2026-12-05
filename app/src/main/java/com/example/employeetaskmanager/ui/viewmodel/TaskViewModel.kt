package com.example.employeetaskmanager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.employeetaskmanager.data.model.Task
import com.example.employeetaskmanager.data.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.time.Duration.Companion.milliseconds

data class TaskListUiState(
    val tasks: List<Task> = emptyList(),
    val titleInput: String = "",
    val descriptionInput: String = "",
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val completingTaskIds: Set<String> = emptySet(),
    val isSlowApiRunning: Boolean = false
) {
    val totalTasks: Int get() = tasks.size
    val completedTasks: Int get() = tasks.count(Task::isCompleted)
    val pendingTasks: Int get() = totalTasks - completedTasks
    val isEmpty: Boolean get() = tasks.isEmpty() && !isLoading
}

private data class TaskStateWrapper(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val titleInput: String = "",
    val descriptionInput: String = "",
    val completingTaskIds: Set<String> = emptySet(),
    val isSlowApiRunning: Boolean = false
)

class TaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val _stateWrapper = MutableStateFlow(TaskStateWrapper())
    private var refreshJob: Job? = null
    private var refreshGeneration: Long = 0

    val uiState: StateFlow<TaskListUiState> = combine(
        repository.tasks,
        _stateWrapper
    ) { tasks, wrapper ->
        TaskListUiState(
            tasks = tasks,
            titleInput = wrapper.titleInput,
            descriptionInput = wrapper.descriptionInput,
            errorMessage = wrapper.errorMessage,
            isLoading = wrapper.isLoading,
            completingTaskIds = wrapper.completingTaskIds,
            isSlowApiRunning = wrapper.isSlowApiRunning
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TaskListUiState()
    )

    init {
        refreshTasks()
    }

    fun refreshTasks(forceSlow: Boolean = false, delayMillis: Long = 0L) {
        refreshJob?.cancel()
        val requestGeneration = ++refreshGeneration
        refreshJob = viewModelScope.launch {
            _stateWrapper.value = _stateWrapper.value.copy(
                isLoading = !forceSlow,
                isSlowApiRunning = forceSlow,
                errorMessage = null
            )

            try {
                if (delayMillis > 0L) {
                    delay(delayMillis.milliseconds)
                }
                val result = repository.refreshTasks()
                result.fold(
                    onSuccess = {
                        // Success
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        if (requestGeneration == refreshGeneration) {
                            val msg = when (error) {
                                is HttpException -> "Server error (${error.code()}). Showing cached tasks."
                                is SocketTimeoutException -> "Connection timed out. Showing cached tasks."
                                is IOException -> "Network connection unavailable. Showing cached tasks."
                                else -> "Unable to sync tasks (${error.localizedMessage ?: "Network error"}). Showing cached tasks."
                            }
                            _stateWrapper.value = _stateWrapper.value.copy(errorMessage = msg)
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (requestGeneration == refreshGeneration) {
                    _stateWrapper.value = _stateWrapper.value.copy(
                        isLoading = false,
                        isSlowApiRunning = false
                    )
                }
            }
        }
    }

    fun runSlowApiExperiment() {
        refreshTasks(forceSlow = true, delayMillis = 6000L)
    }

    fun onTitleInputChanged(newTitle: String) {
        _stateWrapper.value = _stateWrapper.value.copy(
            titleInput = newTitle,
            errorMessage = null
        )
    }

    fun onDescriptionInputChanged(newDescription: String) {
        _stateWrapper.value = _stateWrapper.value.copy(descriptionInput = newDescription)
    }

    fun addTask() {
        val currentTitle = _stateWrapper.value.titleInput
        if (currentTitle.trim().isEmpty()) {
            _stateWrapper.value = _stateWrapper.value.copy(errorMessage = "Task title cannot be empty")
            return
        }

        val currentDescription = _stateWrapper.value.descriptionInput
        viewModelScope.launch {
            repository.addTask(currentTitle, currentDescription)
            _stateWrapper.value = _stateWrapper.value.copy(
                titleInput = "",
                descriptionInput = "",
                errorMessage = null
            )
        }
    }

    fun markTaskComplete(taskId: String) {
        val currentCompleting = _stateWrapper.value.completingTaskIds
        if (taskId in currentCompleting) return

        val task = uiState.value.tasks.find { id -> id.id == taskId }
        if (task == null || task.isCompleted) return

        _stateWrapper.value = _stateWrapper.value.copy(
            completingTaskIds = currentCompleting + taskId
        )
        viewModelScope.launch {
            try {
                repository.markTaskComplete(taskId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                val updatedCompleting = _stateWrapper.value.completingTaskIds - taskId
                _stateWrapper.value = _stateWrapper.value.copy(
                    completingTaskIds = updatedCompleting
                )
            }
        }
    }
}
