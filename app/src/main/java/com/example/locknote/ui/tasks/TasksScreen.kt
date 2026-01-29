package com.example.locknote.ui.tasks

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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.locknote.data.Task
import com.example.locknote.navigation.Screen
import com.example.locknote.util.HapticFeedbackManager
import com.example.locknote.ui.components.DeleteConfirmationDialog
import com.example.locknote.viewmodel.TaskViewModel
import com.example.locknote.notification.NotificationScheduler
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.example.locknote.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(navController: NavController, taskViewModel: TaskViewModel) {
    val tasks by taskViewModel.allTasks.collectAsState(initial = emptyList())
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
                    // Cancel notifications for all tasks being deleted
                    idsToDelete.forEach { taskId ->
                        notificationScheduler.cancelTaskNotification(taskId)
                    }
                    taskViewModel.deleteTasksByIds(idsToDelete.toList())
                    hapticFeedbackManager.performDeletionFeedback()
                    idsToDelete.clear()
                    showDeleteConfirmation = false
                    clearSelection()
                }
            },
            onDismiss = { showDeleteConfirmation = false },
            title = if (idsToDelete.size > 1) stringResource(R.string.delete_selected_title) else stringResource(R.string.delete_task),
            text = if (idsToDelete.size > 1) stringResource(R.string.delete_selected_message, idsToDelete.size) else stringResource(R.string.delete_task_confirmation)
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
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_selected_tasks))
                        }
                    }
                )
            } else {
                TopAppBar(title = { Text(stringResource(R.string.tasks_title)) })
            }
        },
        floatingActionButton = {
            if (!isInSelectionMode) {
                FloatingActionButton(onClick = { navController.navigate(Screen.TaskDetail.createRoute(null)) }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_task))
                }
            }
        }
    ) { paddingValues ->
        if (tasks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_tasks))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    val isSelected = selectedIds.contains(task.id)

                    var decryptedTitle by remember(task) { mutableStateOf("") }

                    LaunchedEffect(task) {
                        decryptedTitle = taskViewModel.decryptTaskTitle(task)
                    }

                    TaskItem(
                        title = decryptedTitle,
                        dueDate = task.dueDate,
                        isCompleted = task.isCompleted,
                        isSelected = isSelected,
                        onCheckedChange = {
                            if (!isInSelectionMode) {
                                taskViewModel.toggleTaskCompleted(task)
                            }
                        },
                        onClick = {
                            if (isInSelectionMode) {
                                if (isSelected) {
                                    selectedIds.remove(task.id)
                                    if (selectedIds.isEmpty()) {
                                        isInSelectionMode = false
                                    }
                                } else {
                                    selectedIds.add(task.id)
                                }
                            } else {
                                navController.navigate(Screen.TaskDetail.createRoute(task.id))
                            }
                        },
                        onLongClick = {
                            if (!isInSelectionMode) {
                                isInSelectionMode = true
                                selectedIds.add(task.id)
                            }
                        },
                        onDeleteClick = {
                            idsToDelete.clear()
                            idsToDelete.add(task.id)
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
fun TaskItem(
    title: String,
    dueDate: Long?,
    isCompleted: Boolean,
    isSelected: Boolean,
    onCheckedChange: (Boolean) -> Unit,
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
            Checkbox(
                checked = isCompleted,
                onCheckedChange = onCheckedChange,
                enabled = !isSelected // Disable checkbox in selection mode
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                dueDate?.let {
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                    Text(
                        text = stringResource(R.string.due_label, dateFormat.format(Date(it))),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isInSelectionMode) {
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_task))
                }
            }
        }
    }
}
