package com.example.locknote.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.locknote.data.DecryptedTask
import com.example.locknote.data.Task
import com.example.locknote.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(private val taskRepository: TaskRepository) : ViewModel() {

    val allTasks: StateFlow<List<Task>> = taskRepository.getAllTasks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun decryptTaskTitle(task: Task): String {
        return taskRepository.decryptTaskTitle(task)
    }

    suspend fun insertTask(task: DecryptedTask): Long {
        return taskRepository.insertTask(task)
    }

    fun updateTask(task: DecryptedTask) {
        viewModelScope.launch {
            taskRepository.updateTask(task)
        }
    }

    fun deleteTask(task: DecryptedTask) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }

    fun deleteTasksByIds(taskIds: List<Int>) {
        viewModelScope.launch {
            taskRepository.deleteTasksByIds(taskIds)
        }
    }

    fun toggleTaskCompleted(task: Task) {
        viewModelScope.launch {
            val decryptedTask = taskRepository.getTaskById(task.id)
            decryptedTask?.let {
                val updatedTask = it.copy(isCompleted = !it.isCompleted)
                taskRepository.updateTask(updatedTask)
            }
        }
    }

    suspend fun getTaskById(taskId: Int): DecryptedTask? {
        return taskRepository.getTaskById(taskId)
    }
}
