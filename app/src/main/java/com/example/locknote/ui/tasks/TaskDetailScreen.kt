package com.example.locknote.ui.tasks

import com.example.locknote.util.showDateTimePicker
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.locknote.data.DecryptedTask
import com.example.locknote.navigation.Screen
import com.example.locknote.notification.NotificationScheduler
import com.example.locknote.util.HapticFeedbackManager // Import HapticFeedbackManager
import com.example.locknote.viewmodel.TaskViewModel
import androidx.compose.ui.res.stringResource
import com.example.locknote.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.locknote.ui.components.DeleteConfirmationDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    taskId: Int?,
    initialDate: Long? = null,
    navController: NavController,
    taskViewModel: TaskViewModel
) {
    var title by remember { mutableStateOf("") }
    var dueDate: Long? by remember { mutableStateOf(initialDate) }
    var isCompleted by remember { mutableStateOf(false) } // Keep for saving, but not shown
    var currentTask: DecryptedTask? by remember { mutableStateOf(null) }

    val context = LocalContext.current
    val hapticFeedbackManager = remember { HapticFeedbackManager(context) }
    val scope = rememberCoroutineScope()
    val notificationScheduler = remember { NotificationScheduler(context) }
    var showDeleteDialog by remember { mutableStateOf(false) }


    LaunchedEffect(taskId) {
        if (taskId != null && taskId != -1) {
            taskViewModel.getTaskById(taskId)?.let { task ->
                currentTask = task
                title = task.title
                dueDate = task.dueDate
                isCompleted = task.isCompleted
            }
        }
    }





    val saveAndExit = {
        scope.launch {
            if (title.isNotBlank()) {
                val currentTime = System.currentTimeMillis()
                val newOrUpdatedTask = DecryptedTask(
                    id = currentTask?.id ?: 0,
                    title = title,
                    dueDate = dueDate,
                    isCompleted = currentTask?.isCompleted ?: false, // Preserve existing status
                    createdAt = currentTask?.createdAt ?: currentTime,
                    updatedAt = currentTime
                )
                if (currentTask == null) {
                    val newId = taskViewModel.insertTask(newOrUpdatedTask)
                    dueDate?.let {
                        if (it > currentTime) {
                            notificationScheduler.scheduleTaskNotification(newId.toInt(), title, it)
                        }
                    }
                } else {
                    taskViewModel.updateTask(newOrUpdatedTask)
                    dueDate?.let {
                        if (it > currentTime) {
                            notificationScheduler.scheduleTaskNotification(newOrUpdatedTask.id, title, it)
                        } else {
                            notificationScheduler.cancelTaskNotification(newOrUpdatedTask.id)
                        }
                    } ?: notificationScheduler.cancelTaskNotification(newOrUpdatedTask.id)
                }
            }
            navController.popBackStack()
        }
    }

    BackHandler {
        saveAndExit()
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(text = if (taskId == null || taskId == -1) stringResource(R.string.new_task) else stringResource(R.string.edit_task)) },
                navigationIcon = {
                    IconButton(onClick = { saveAndExit() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (taskId != null && taskId != -1) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_task))
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FloatingActionButton(
                    onClick = { showDateTimePicker(context, dueDate) { dueDate = it } },
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = stringResource(R.string.set_reminder))
                }

                FloatingActionButton(onClick = { saveAndExit() }) {
                    Icon(Icons.Default.Done, contentDescription = stringResource(R.string.save))
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.title)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (dueDate != null) {
                 Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.due_label, SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(dueDate!!))),
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = {
                        currentTask?.let { task ->
                            notificationScheduler.cancelTaskNotification(task.id)
                        }
                        dueDate = null
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear_reminder))
                    }
                }
            }
        }
    }


    if (showDeleteDialog) {
        DeleteConfirmationDialog(
            title = stringResource(R.string.delete_task),
            text = stringResource(R.string.delete_task_confirmation),
            onConfirm = {
                showDeleteDialog = false
                currentTask?.let { taskToDelete ->
                    val scheduler = NotificationScheduler(context)
                    scheduler.cancelTaskNotification(taskToDelete.id)
                    taskViewModel.deleteTask(taskToDelete)
                    hapticFeedbackManager.performHapticFeedback()
                    navController.popBackStack()
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
