package com.example.locknote.ui.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.locknote.data.Note
import com.example.locknote.navigation.Screen
import com.example.locknote.util.HapticFeedbackManager
import com.example.locknote.viewmodel.NoteViewModel
import com.example.locknote.ui.components.DeleteConfirmationDialog
import com.example.locknote.notification.NotificationScheduler
import androidx.compose.ui.res.stringResource
import com.example.locknote.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(navController: NavController, noteViewModel: NoteViewModel) {
    val notes by noteViewModel.allNotes.collectAsState(initial = emptyList())
    var isInSelectionMode by rememberSaveable { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Int>() }
    val context = LocalContext.current
    val hapticFeedbackManager = remember { HapticFeedbackManager(context) }
    val scope = rememberCoroutineScope()
    val notificationScheduler = remember { NotificationScheduler(context) }

    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val idsToDelete = remember { mutableStateListOf<Int>() }

    fun clearSelection() {
        isInSelectionMode = false
        selectedIds.clear()
    }

    if (showDeleteConfirmation) {
        DeleteConfirmationDialog(
            onConfirm = {
                scope.launch {
                    // Cancel notifications for all notes being deleted
                    idsToDelete.forEach { noteId ->
                        notificationScheduler.cancelNoteNotification(noteId)
                    }
                    noteViewModel.deleteNotesByIds(idsToDelete.toList())
                    hapticFeedbackManager.performDeletionFeedback()
                    idsToDelete.clear()
                    showDeleteConfirmation = false
                    clearSelection()
                }
            },
            onDismiss = { showDeleteConfirmation = false },
            title = if (idsToDelete.size > 1) stringResource(R.string.delete_selected_title) else stringResource(R.string.delete_note),
            text = if (idsToDelete.size > 1) stringResource(R.string.delete_selected_message, idsToDelete.size) else stringResource(R.string.delete_note_confirmation)
        )
    }

    Scaffold(
        topBar = {
            if (isInSelectionMode) {
                TopAppBar(
                    title = { Text(stringResource(R.string.selected_count, selectedIds.size)) },
                    navigationIcon = {
                        IconButton(onClick = { clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            idsToDelete.clear()
                            idsToDelete.addAll(selectedIds)
                            showDeleteConfirmation = true
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_selected_notes))
                        }
                    }
                )
            } else {
                TopAppBar(title = { Text(stringResource(R.string.notes_title)) })
            }
        },
        floatingActionButton = {
            if (!isInSelectionMode) {
                FloatingActionButton(onClick = { navController.navigate(Screen.NoteDetail.createRoute(null)) }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_note))
                }
            }
        }
    ) { paddingValues ->
        if (notes.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_notes))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    val isSelected = selectedIds.contains(note.id)

                    var decryptedTitle by remember(note) { mutableStateOf("") }
                    var decryptedContent by remember(note) { mutableStateOf("") }

                    LaunchedEffect(note) {
                        decryptedTitle = noteViewModel.decryptNoteTitle(note)
                        decryptedContent = noteViewModel.decryptNoteContent(note)
                    }

                    NoteItem(
                        title = decryptedTitle,
                        content = decryptedContent,
                        isSelected = isSelected,
                        onClick = {
                            if (isInSelectionMode) {
                                if (isSelected) {
                                    selectedIds.remove(note.id)
                                    if (selectedIds.isEmpty()) {
                                        isInSelectionMode = false
                                    }
                                } else {
                                    selectedIds.add(note.id)
                                }
                            } else {
                                navController.navigate(Screen.NoteDetail.createRoute(note.id))
                            }
                        },
                        onLongClick = {
                            if (!isInSelectionMode) {
                                isInSelectionMode = true
                                selectedIds.add(note.id)
                            }
                        },
                        onDeleteClick = {
                            idsToDelete.clear()
                            idsToDelete.add(note.id)
                            showDeleteConfirmation = true
                        },
                        isInSelectionMode = isInSelectionMode
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteItem(
    title: String,
    content: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDeleteClick: () -> Unit,
    isInSelectionMode: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = content,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isInSelectionMode) {
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                }
            }
        }
    }
}
