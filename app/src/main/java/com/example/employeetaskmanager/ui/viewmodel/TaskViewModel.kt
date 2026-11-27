package com.example.employeetaskmanager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.employeetaskmanager.data.model.Task
import com.example.employeetaskmanager.data.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

data class TaskListUiState(
    val tasks: List<Task> = emptyList(),
    val titleInput: String = "",
    val descriptionInput: String = "",
    val errorMessage: String? = null,
    val isLoading: Boolean = false
) {
    val totalTasks: Int get() = tasks.size
    val completedTasks: Int get() = tasks.count(Task::isCompleted)
    val pendingTasks: Int get() = totalTasks - completedTasks
}

class TaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _titleInput = MutableStateFlow("")
    private val _descriptionInput = MutableStateFlow("")

    val uiState: StateFlow<TaskListUiState> = combine(
        repository.tasks,
        _isLoading,
        _errorMessage,
        _titleInput,
        _descriptionInput
    ) { tasks, isLoading, errorMessage, titleInput, descriptionInput ->
        TaskListUiState(
            tasks = tasks,
            titleInput = titleInput,
            descriptionInput = descriptionInput,
            errorMessage = errorMessage,
            isLoading = isLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TaskListUiState()
    )

    init {
        refreshTasks()
    }

    fun refreshTasks() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val result = repository.refreshTasks()
            result.fold(
                onSuccess = {
                    _isLoading.value = false
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    _errorMessage.value = when (error) {
                        is HttpException -> "Server error (${error.code()}). Showing cached tasks."
                        is SocketTimeoutException -> "Connection timed out. Showing cached tasks."
                        is IOException -> "Network connection unavailable. Showing cached tasks."
                        else -> "Unable to sync tasks (${error.localizedMessage ?: "Network error"}). Showing cached tasks."
                    }
                    _isLoading.value = false
                }
            )
        }
    }

    fun onTitleInputChanged(newTitle: String) {
        _titleInput.value = newTitle
        _errorMessage.value = null
    }

    fun onDescriptionInputChanged(newDescription: String) {
        _descriptionInput.value = newDescription
    }

    fun addTask() {
        val currentTitle = _titleInput.value
        if (currentTitle.trim().isEmpty()) {
            _errorMessage.value = "Task title cannot be empty"
            return
        }

        val currentDescription = _descriptionInput.value
        viewModelScope.launch {
            repository.addTask(currentTitle, currentDescription)
            _titleInput.value = ""
            _descriptionInput.value = ""
            _errorMessage.value = null
        }
    }

    fun markTaskComplete(taskId: String) {
        viewModelScope.launch {
            repository.markTaskComplete(taskId)
        }
    }
}
