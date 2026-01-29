package com.example.locknote.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.locknote.data.Note
import com.example.locknote.data.Task
import com.example.locknote.repository.NoteRepository
import com.example.locknote.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class HomeItem {
    abstract val id: Int
    abstract val updatedAt: Long
    
    data class NoteItem(override val id: Int, val title: String, override val updatedAt: Long, val preview: String, val reminderTime: Long?) : HomeItem()
    data class TaskItem(override val id: Int, val title: String, override val updatedAt: Long, val isCompleted: Boolean, val dueDate: Long?) : HomeItem()
}

enum class HomeFilter {
    ALL, NOTES, TASKS
}

class HomeViewModel(
    private val noteRepository: NoteRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(HomeFilter.ALL)
    val filter: StateFlow<HomeFilter> = _filter

    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode

    data class SelectionKey(val id: Int, val type: String)

    private val _selectedItems = MutableStateFlow<Set<SelectionKey>>(emptySet())
    val selectedItems: StateFlow<Set<SelectionKey>> = _selectedItems

    val items: StateFlow<List<HomeItem>> = combine(
        noteRepository.getAllNotes(),
        taskRepository.getAllTasks(),
        _filter
    ) { notes, tasks, currentFilter ->
        val noteItems = if (currentFilter == HomeFilter.ALL || currentFilter == HomeFilter.NOTES) {
            notes.map { note ->
                HomeItem.NoteItem(
                    id = note.id,
                    title = noteRepository.decryptNoteTitle(note),
                    updatedAt = note.updatedAt,
                    preview = noteRepository.decryptNoteContent(note),
                    reminderTime = note.reminderTime
                )
            }
        } else {
            emptyList()
        }

        val taskItems = if (currentFilter == HomeFilter.ALL || currentFilter == HomeFilter.TASKS) {
            tasks.map { task ->
                HomeItem.TaskItem(
                    id = task.id,
                    title = taskRepository.decryptTaskTitle(task),
                    updatedAt = task.updatedAt,
                    isCompleted = task.isCompleted,
                    dueDate = task.dueDate
                )
            }
        } else {
            emptyList()
        }

        (noteItems + taskItems).sortedByDescending { 
            when (it) {
                is HomeItem.NoteItem -> it.updatedAt
                is HomeItem.TaskItem -> it.updatedAt
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(newFilter: HomeFilter) {
        _filter.value = newFilter
    }
    
    suspend fun toggleTaskCompletion(item: HomeItem.TaskItem) {
        taskRepository.getTaskById(item.id)?.let { decryptedTask ->
             taskRepository.updateTask(decryptedTask.copy(isCompleted = !item.isCompleted))
        }
    }

    fun toggleSelection(item: HomeItem) {
        val key = when (item) {
            is HomeItem.NoteItem -> SelectionKey(item.id, "NOTE")
            is HomeItem.TaskItem -> SelectionKey(item.id, "TASK")
        }
        
        val currentSelection = _selectedItems.value.toMutableSet()
        if (currentSelection.contains(key)) {
            currentSelection.remove(key)
        } else {
            currentSelection.add(key)
        }
        _selectedItems.value = currentSelection
        
        if (currentSelection.isEmpty()) {
            _selectionMode.value = false
        } else {
            _selectionMode.value = true
        }
    }

    fun clearSelection() {
        _selectedItems.value = emptySet()
        _selectionMode.value = false
    }

    fun deleteSelectedItems(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val selectedKeys = _selectedItems.value
            
            selectedKeys.forEach { key ->
                when (key.type) {
                    "NOTE" -> {
                        noteRepository.getNoteById(key.id)?.let { noteRepository.deleteNote(it) }
                    }
                    "TASK" -> {
                        taskRepository.getTaskById(key.id)?.let { taskRepository.deleteTask(it) }
                    }
                }
            }
            clearSelection()
            onSuccess()
        }
    }
}
