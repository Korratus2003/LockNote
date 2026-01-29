package com.example.locknote

import android.app.Application
import com.example.locknote.data.LockNoteDatabase
import com.example.locknote.repository.ImageRepository
import com.example.locknote.repository.NoteRepository
import com.example.locknote.repository.SettingsRepository
import com.example.locknote.repository.TaskRepository
import com.example.locknote.security.DataEncryptor
import com.example.locknote.security.MasterKeyManager
import com.example.locknote.viewmodel.LockNoteViewModelFactory
import com.example.locknote.notification.NotificationManager

import androidx.datastore.preferences.preferencesDataStore

val android.content.Context.dataStore by preferencesDataStore(name = "settings")

class LockNoteApplication : Application() {

    val database: LockNoteDatabase by lazy {
        LockNoteDatabase.getDatabase(this)
    }

    val dataEncryptor: DataEncryptor by lazy {
        DataEncryptor(applicationContext)
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepository(database.noteDao(), dataEncryptor, applicationContext)
    }

    val taskRepository: TaskRepository by lazy {
        TaskRepository(database.taskDao(), dataEncryptor)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(dataStore)
    }

    val pinRepository: com.example.locknote.data.PinRepository by lazy {
        com.example.locknote.data.PinRepository(applicationContext)
    }

    val imageRepository: com.example.locknote.repository.ImageRepository by lazy {
        com.example.locknote.repository.ImageRepository(applicationContext)
    }

    val viewModelFactory: LockNoteViewModelFactory by lazy {
        LockNoteViewModelFactory(noteRepository, taskRepository, pinRepository, imageRepository, settingsRepository)
    }

    val notificationManager: NotificationManager by lazy {
        NotificationManager(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()
        // Initialize MasterKey
        MasterKeyManager.getOrCreateMasterKey(applicationContext)
        // Create notification channel
        notificationManager.createNotificationChannel()
    }
}
