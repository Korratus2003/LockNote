package com.example.locknote.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.locknote.repository.NoteRepository
import com.example.locknote.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed class CalendarEvent {
    data class NoteEvent(val id: Int, val title: String, val time: Long) : CalendarEvent()
    data class TaskEvent(val id: Int, val title: String, val time: Long, val isCompleted: Boolean) : CalendarEvent()
}

class CalendarViewModel(
    private val noteRepository: NoteRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate

    val events: StateFlow<Map<LocalDate, List<CalendarEvent>>> = combine(
        noteRepository.getAllNotes(),
        taskRepository.getAllTasks()
    ) { notes, tasks ->
        val eventMap = mutableMapOf<LocalDate, MutableList<CalendarEvent>>()

        // Process Notes
        notes.forEach { note ->
            note.reminderTime?.let { time ->
                val date = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
                val title = noteRepository.decryptNoteTitle(note)
                val event = CalendarEvent.NoteEvent(note.id, title, time)
                eventMap.getOrPut(date) { mutableListOf() }.add(event)
            }
        }

        // Process Tasks
        tasks.forEach { task ->
            task.dueDate?.let { time ->
                val date = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
                val title = taskRepository.decryptTaskTitle(task)
                val event = CalendarEvent.TaskEvent(task.id, title, time, task.isCompleted)
                eventMap.getOrPut(date) { mutableListOf() }.add(event)
            }
        }

        eventMap
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun toggleTaskCompletion(taskId: Int, isCompleted: Boolean) {
        viewModelScope.launch {
            taskRepository.getTaskById(taskId)?.let { decryptedTask ->
                taskRepository.updateTask(decryptedTask.copy(isCompleted = !isCompleted))
            }
        }
    }
}
