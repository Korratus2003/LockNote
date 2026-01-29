package com.example.locknote.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.graphics.vector.ImageVector

import com.example.locknote.R

sealed class Screen(val route: String, val icon: ImageVector, val titleResId: Int) {
    object Home : Screen("home", Icons.Default.Home, R.string.nav_home)
    object Notes : Screen("notes", Icons.Default.Description, R.string.nav_notes)
    object Tasks : Screen("tasks", Icons.Default.CheckCircle, R.string.nav_tasks)
    object Settings : Screen("settings", Icons.Default.Settings, R.string.nav_settings)
    object PinSetup : Screen("pin_setup", Icons.Default.Lock, R.string.pin_setup_title)
    object Generator : Screen("generator", Icons.Default.Password, R.string.nav_generator)
    object Gallery : Screen("gallery", Icons.Default.PhotoLibrary, R.string.nav_gallery)
    object Calendar : Screen("calendar", androidx.compose.material.icons.Icons.Default.DateRange, R.string.nav_calendar)
    object ImageViewer : Screen("image_viewer/{imageId}", Icons.Default.Edit, R.string.app_name) {
        fun createRoute(imageId: Int) = "image_viewer/$imageId"
    }
    object NoteDetail : Screen("note_detail/{noteId}?date={date}", Icons.Default.Edit, R.string.edit_note) {
        fun createRoute(noteId: Int?, date: Long? = null) = 
            if (noteId == null) "note_detail/-1${if (date != null) "?date=$date" else ""}" 
            else "note_detail/$noteId${if (date != null) "?date=$date" else ""}"
    }
    object TaskDetail : Screen("task_detail/{taskId}?date={date}", Icons.Default.Edit, R.string.edit_task) {
        fun createRoute(taskId: Int?, date: Long? = null) = 
            if (taskId == null) "task_detail/-1${if (date != null) "?date=$date" else ""}" 
            else "task_detail/$taskId${if (date != null) "?date=$date" else ""}"
    }
}
