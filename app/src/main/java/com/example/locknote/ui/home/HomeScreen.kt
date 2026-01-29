package com.example.locknote.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.locknote.R
import com.example.locknote.navigation.Screen
import com.example.locknote.viewmodel.HomeFilter
import com.example.locknote.viewmodel.HomeItem
import com.example.locknote.viewmodel.HomeViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel
) {
    val homeItems by viewModel.items.collectAsState()
    val currentFilter by viewModel.filter.collectAsState()
    val selectionMode by viewModel.selectionMode.collectAsState()
    val selectedItems by viewModel.selectedItems.collectAsState()
    
    var showAddSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val hapticFeedbackManager = remember { com.example.locknote.util.HapticFeedbackManager(context) }

    if (showDeleteDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_selected_title)) },
            text = { Text(stringResource(R.string.delete_selected_message, selectedItems.size)) },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.deleteSelectedItems {
                            hapticFeedbackManager.performDeletionFeedback()
                        }
                        showDeleteDialog = false
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            if (selectionMode) {
                androidx.compose.material3.TopAppBar(
                    title = { Text(stringResource(R.string.selected_count, selectedItems.size)) },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                        }
                    },
                    actions = {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        },
        floatingActionButton = {
            if (!selectionMode) {
                FloatingActionButton(onClick = { showAddSheet = true }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_add))
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (!selectionMode) {
                // Filters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = currentFilter == HomeFilter.ALL,
                        onClick = { viewModel.setFilter(HomeFilter.ALL) },
                        label = { Text(stringResource(R.string.filter_all)) }
                    )
                    FilterChip(
                        selected = currentFilter == HomeFilter.NOTES,
                        onClick = { viewModel.setFilter(HomeFilter.NOTES) },
                        label = { Text(stringResource(R.string.nav_notes)) }
                    )
                    FilterChip(
                        selected = currentFilter == HomeFilter.TASKS,
                        onClick = { viewModel.setFilter(HomeFilter.TASKS) },
                        label = { Text(stringResource(R.string.nav_tasks)) }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    count = homeItems.size,
                    key = { index -> 
                        val item = homeItems[index]
                        when (item) {
                            is HomeItem.NoteItem -> "note_${item.id}"
                            is HomeItem.TaskItem -> "task_${item.id}"
                            else -> "unknown_${item.id}"
                        }
                    }
                ) { index ->
                    val item = homeItems[index]
                    val type = when (item) {
                        is HomeItem.NoteItem -> "NOTE"
                        is HomeItem.TaskItem -> "TASK"
                        else -> "UNKNOWN"
                    }
                    HomeItemCard(
                        item = item,
                        navController = navController,
                        viewModel = viewModel,
                        isSelectionMode = selectionMode,
                        isSelected = selectedItems.any { it.id == item.id && it.type == type }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.create_new_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Note Option
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                showAddSheet = false
                                navController.navigate(Screen.NoteDetail.createRoute(-1))
                            }
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = stringResource(R.string.action_note),
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = stringResource(R.string.action_note), style = MaterialTheme.typography.labelLarge)
                    }

                    // Task Option
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                showAddSheet = false
                                navController.navigate(Screen.TaskDetail.createRoute(-1))
                            }
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.action_task),
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = stringResource(R.string.action_task), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeItemCard(
    item: HomeItem,
    navController: NavController,
    viewModel: HomeViewModel,
    isSelectionMode: Boolean,
    isSelected: Boolean
) {
    val scope = rememberCoroutineScope()
    val isCompleted = item is HomeItem.TaskItem && item.isCompleted
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) {
                        viewModel.toggleSelection(item)
                    } else {
                        when (item) {
                            is HomeItem.NoteItem -> navController.navigate(Screen.NoteDetail.createRoute(item.id))
                            is HomeItem.TaskItem -> navController.navigate(Screen.TaskDetail.createRoute(item.id))
                        }
                    }
                },
                onLongClick = {
                    viewModel.toggleSelection(item)
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .alpha(if (isCompleted) 0.5f else 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                androidx.compose.material3.Checkbox(
                    checked = isSelected,
                    onCheckedChange = { viewModel.toggleSelection(item) }
                )
                Spacer(modifier = Modifier.width(16.dp))
            }

            when (item) {
                is HomeItem.NoteItem -> {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                is HomeItem.TaskItem -> {
                    if (!isSelectionMode) {
                        IconButton(onClick = { 
                            scope.launch {
                                viewModel.toggleTaskCompletion(item) 
                            }
                        }) {
                            Icon(
                                imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = if (item.isCompleted) MaterialTheme.colorScheme.primary else Color.Gray
                            )
                        }
                    } else {
                         Icon(
                            imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (item.isCompleted) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (item) {
                        is HomeItem.NoteItem -> item.title.ifBlank { stringResource(R.string.new_note) }
                        is HomeItem.TaskItem -> item.title.ifBlank { stringResource(R.string.new_task) }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
                
                if (item is HomeItem.NoteItem && item.preview.isNotBlank()) {
                    Text(
                        text = item.preview,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.Gray
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.label_edited) + SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(
                            when (item) {
                                is HomeItem.NoteItem -> item.updatedAt
                                is HomeItem.TaskItem -> item.updatedAt
                            }
                        )),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    
                    val reminderOrDueDate = when (item) {
                        is HomeItem.NoteItem -> item.reminderTime
                        is HomeItem.TaskItem -> item.dueDate
                    }
                    
                    if (reminderOrDueDate != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = stringResource(R.string.notification_channel_name),
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(reminderOrDueDate)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
