package com.example.locknote.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.locknote.data.DecryptedNote
import com.example.locknote.data.Note
import com.example.locknote.repository.NoteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NoteViewModel(private val noteRepository: NoteRepository) : ViewModel() {

    val allNotes: StateFlow<List<Note>> = noteRepository.getAllNotes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun decryptNoteTitle(note: Note): String {
        return noteRepository.decryptNoteTitle(note)
    }

    suspend fun decryptNoteContent(note: Note): String {
        return noteRepository.decryptNoteContent(note)
    }

    suspend fun insertNote(note: DecryptedNote): Long {
        return noteRepository.insertNote(note)
    }

    fun updateNote(note: DecryptedNote) {
        viewModelScope.launch {
            noteRepository.updateNote(note)
        }
    }

    fun deleteNote(note: DecryptedNote) {
        viewModelScope.launch {
            noteRepository.deleteNote(note)
        }
    }

    fun deleteNotesByIds(noteIds: List<Int>) {
        viewModelScope.launch {
            noteRepository.deleteNotesByIds(noteIds)
        }
    }

    suspend fun getNoteById(noteId: Int): DecryptedNote? {
        return noteRepository.getNoteById(noteId)
    }

    suspend fun processImageAttachment(uri: android.net.Uri): String {
        return noteRepository.copyImageToInternalStorage(uri)
    }

    suspend fun getDecryptedImageFile(path: String): java.io.File {
        return noteRepository.getDecryptedImageFile(path)
    }

    suspend fun processAudioAttachment(file: java.io.File): String {
        return noteRepository.processAudioAttachment(file)
    }

    suspend fun getDecryptedAudioFile(path: String): java.io.File {
        return noteRepository.getDecryptedAudioFile(path)
    }
}