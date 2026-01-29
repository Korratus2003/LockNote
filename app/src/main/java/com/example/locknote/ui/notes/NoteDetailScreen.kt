package com.example.locknote.ui.notes

import android.Manifest
import android.media.MediaPlayer
import android.net.Uri
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.locknote.R
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.locknote.data.DecryptedNote
import com.example.locknote.data.NoteContentBlock
import com.example.locknote.multimedia.AudioRecorder
import com.example.locknote.multimedia.ImageCapture
import com.example.locknote.notification.NotificationScheduler
import com.example.locknote.ui.theme.LockNoteTheme
import com.example.locknote.util.HapticFeedbackManager
import com.example.locknote.util.showDateTimePicker
import com.example.locknote.viewmodel.NoteViewModel
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.locknote.ui.components.DeleteConfirmationDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteDetailScreen(
    noteId: Int?,
    initialDate: Long? = null,
    navController: NavController,
    noteViewModel: NoteViewModel
) {
    var title by rememberSaveable { mutableStateOf("") }
    // We use a list of blocks now
    val blocks = remember { mutableStateListOf<NoteContentBlock>() }
    // Ensure there's at least one text block to start with
    if (blocks.isEmpty()) {
        blocks.add(NoteContentBlock.Text(text = ""))
    }

    var reminderTime by rememberSaveable { mutableStateOf<Long?>(initialDate) }
    var currentNote: DecryptedNote? by remember { mutableStateOf(null) }

    val context = LocalContext.current
    val audioRecorder = remember { AudioRecorder(context) }
    val imageCapture = remember { ImageCapture(context) }
    val hapticFeedbackManager = remember { HapticFeedbackManager(context) }
    val notificationScheduler = remember { NotificationScheduler(context) }
    val focusRequester = remember { FocusRequester() }
    
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var focusRequestForId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Track active block and selection for splitting
    var activeBlockId by remember { mutableStateOf<String?>(null) }
    var currentSelection by remember { mutableStateOf<TextRange?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun addContentAtCursor(contentBlock: NoteContentBlock) {
        val index = blocks.indexOfFirst { it.id == activeBlockId }
        if (index != -1 && index < blocks.size) {
            val block = blocks[index]
            if (block is NoteContentBlock.Text) {
                val text = block.text
                val selection = currentSelection ?: TextRange(text.length)
                
                val part1 = text.substring(0, selection.start)
                val part2 = text.substring(selection.end)

                blocks.removeAt(index)
                
                val newBlock2 = NoteContentBlock.Text(text = part2)
                blocks.add(index, newBlock2) // Add part 2 first (will be pushed down)
                blocks.add(index, contentBlock) // Add content
                blocks.add(index, NoteContentBlock.Text(block.id, part1)) // Add part 1 (keeps original ID)
                
                // Update activeBlockId to the new text block
                activeBlockId = newBlock2.id
                // Focus the text block after the content
                focusRequestForId = newBlock2.id
                return
            }
        }
        
        // Fallback: Add to end
        blocks.add(contentBlock)
        val newTextBlock = NoteContentBlock.Text(text = "")
        blocks.add(newTextBlock)
        activeBlockId = newTextBlock.id
        focusRequestForId = newTextBlock.id
    }

    fun removeBlockWithMerge(index: Int) {
        if (index in blocks.indices) {
            blocks.removeAt(index)
            // Check if we need to merge text blocks
            if (index > 0 && index < blocks.size) {
                val prevBlock = blocks[index - 1]
                val nextBlock = blocks[index]
                if (prevBlock is NoteContentBlock.Text && nextBlock is NoteContentBlock.Text) {
                    // Merge next into prev
                    blocks[index - 1] = NoteContentBlock.Text(prevBlock.id, prevBlock.text + nextBlock.text)
                    blocks.removeAt(index)
                    // Focus the merged block
                    focusRequestForId = prevBlock.id
                }
            }
        }
    }

    LaunchedEffect(focusRequestForId) {
        focusRequestForId?.let { id ->
            val index = blocks.indexOfFirst { it.id == id }
            if (index != -1) {
                listState.animateScrollToItem(index)
                delay(100) // Wait for scroll and composition
                focusRequesters[id]?.requestFocus()
            }
            focusRequestForId = null
        }
    }

    var isRecording by rememberSaveable { mutableStateOf(false) }
    var mediaPlayer: MediaPlayer? by remember { mutableStateOf(null) }
    var playingAudioPath by remember { mutableStateOf<String?>(null) }
    var tempImageUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var currentAudioFile by remember { mutableStateOf<File?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                tempImageUriString?.let { uriString ->
                    val uri = Uri.parse(uriString)
                    coroutineScope.launch {
                        // Process (encrypt) the image
                        val savedPath = noteViewModel.processImageAttachment(uri)
                        addContentAtCursor(NoteContentBlock.Image(uri = savedPath))
                        
                        // Delete the temp file
                        try {
                            val tempFile = File(Uri.parse(uriString).path!!)
                            if (tempFile.exists()) {
                                tempFile.delete()
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                coroutineScope.launch {
                    val savedPath = noteViewModel.processImageAttachment(it)
                    addContentAtCursor(NoteContentBlock.Image(uri = savedPath))
                }
            }
        }
    )

    val requestCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted: Boolean ->
            if (isGranted) {
                try {
                    val uri = imageCapture.createImageUri()
                    tempImageUriString = uri.toString()
                    uri?.let { takePictureLauncher.launch(it) }
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        }
    )

    var showImageSourceDialog by remember { mutableStateOf(false) }

    if (showImageSourceDialog) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showImageSourceDialog = false },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.add_photo),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Gallery Option
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                showImageSourceDialog = false
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = stringResource(R.string.cd_gallery),
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = stringResource(R.string.label_gallery), style = MaterialTheme.typography.labelLarge)
                    }

                    // Camera Option
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                showImageSourceDialog = false
                                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = stringResource(R.string.cd_camera),
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = stringResource(R.string.label_camera), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }



    val requestRecordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Use cache dir for temp recording
            val audioFile = File(context.cacheDir, "temp_audio_${System.currentTimeMillis()}.mp4")
            try {
                audioRecorder.startRecording(audioFile)
                currentAudioFile = audioFile
                isRecording = true
            }
            catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    LaunchedEffect(noteId) {
        if (noteId != null && noteId != -1) {
            noteViewModel.getNoteById(noteId)?.let { note ->
                currentNote = note
                title = note.title
                blocks.clear()
                if (note.contentBlocks.isNotEmpty()) {
                    blocks.addAll(note.contentBlocks)
                } else {
                    blocks.add(NoteContentBlock.Text(text = ""))
                }
                reminderTime = note.reminderTime
            }
        }
    }

    LaunchedEffect(Unit) {
        if (noteId == null || noteId == -1) {
            focusRequester.requestFocus()
        }
    }

    val scope = rememberCoroutineScope()

    val saveAndExit = {
        scope.launch {
            if (title.isNotBlank() || blocks.isNotEmpty()) {
                val currentTime = System.currentTimeMillis()
                val newNote = DecryptedNote(
                    id = currentNote?.id ?: 0,
                    title = title,
                    contentBlocks = blocks.toList(),
                    reminderTime = reminderTime,
                    createdAt = currentNote?.createdAt ?: currentTime,
                    updatedAt = currentTime
                )

                if (currentNote == null) {
                    val newId = noteViewModel.insertNote(newNote)
                    reminderTime?.let {
                        if (it > currentTime) {
                            notificationScheduler.scheduleNoteNotification(newId.toInt(), newNote.title, it)
                        }
                    }
                } else {
                    noteViewModel.updateNote(newNote)
                    reminderTime?.let {
                        if (it > currentTime) {
                            notificationScheduler.scheduleNoteNotification(newNote.id, newNote.title, it)
                        } else {
                            notificationScheduler.cancelNoteNotification(newNote.id)
                        }
                    } ?: notificationScheduler.cancelNoteNotification(newNote.id)
                }
            }
            navController.popBackStack()
        }
    }

    BackHandler {
        saveAndExit()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = if (noteId == null || noteId == -1) stringResource(R.string.new_note) else stringResource(R.string.edit_note)) },
                navigationIcon = {
                    IconButton(onClick = { saveAndExit() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (noteId != null && noteId != -1) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_note))
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.imePadding()
            ) {
                // Reminder Button
                FloatingActionButton(
                    onClick = { showDateTimePicker(context, reminderTime) { reminderTime = it } },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = stringResource(R.string.set_reminder))
                }

                // Photo Button
                FloatingActionButton(
                    onClick = { 
                        if (!isRecording) {
                            showImageSourceDialog = true
                        }
                    },
                    containerColor = if (isRecording) 
                        MaterialTheme.colorScheme.surfaceVariant 
                    else 
                        MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(
                        Icons.Default.AddAPhoto, 
                        contentDescription = stringResource(R.string.add_photo),
                        tint = if (isRecording) Color.Gray else androidx.compose.material3.LocalContentColor.current
                    )
                }

                // Voice Button
                FloatingActionButton(
                    onClick = {
                        if (isRecording) {
                            audioRecorder.stopRecording()
                            isRecording = false
                            currentAudioFile?.let { file ->
                                coroutineScope.launch {
                                    // Encrypt the audio file
                                    val savedPath = noteViewModel.processAudioAttachment(file)
                                    addContentAtCursor(NoteContentBlock.Audio(path = savedPath))
                                }
                            }
                            currentAudioFile = null
                        } else {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                // Use cache dir for temp recording
                                val audioFile = File(context.cacheDir, "temp_audio_${System.currentTimeMillis()}.mp4")
                                try {
                                    audioRecorder.startRecording(audioFile)
                                    currentAudioFile = audioFile
                                    isRecording = true
                                } catch (e: IOException) {
                                    e.printStackTrace()
                                }
                            } else {
                                requestRecordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = if (isRecording) stringResource(R.string.cd_stop_audio) else stringResource(R.string.cd_record_audio))
                }

                // Save Button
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
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
                .imePadding()
        ) {
            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text(stringResource(R.string.title), style = MaterialTheme.typography.headlineMedium.copy(color = Color.Gray)) },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            if (reminderTime != null) {
                 Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.reminder_label, SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(reminderTime!!))),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = {
                        currentNote?.let { note ->
                            notificationScheduler.cancelNoteNotification(note.id)
                        }
                        reminderTime = null
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear_reminder))
                    }
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp), // Add padding for FABs and horizontal
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            if (blocks.isNotEmpty()) {
                                val lastBlock = blocks.last()
                                if (lastBlock is NoteContentBlock.Text) {
                                    focusRequestForId = lastBlock.id
                                } else {
                                    val newBlock = NoteContentBlock.Text(text = "")
                                    blocks.add(newBlock)
                                    focusRequestForId = newBlock.id
                                }
                            }
                        })
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(blocks, key = { _, block -> block.id }) { index, block ->
                    when (block) {
                        is NoteContentBlock.Text -> {
                            val requester = focusRequesters.getOrPut(block.id) { FocusRequester() }
                            val bringIntoViewRequester = remember { BringIntoViewRequester() }
                            
                            // Use TextFieldValue to track selection
                            var textFieldValue by remember(block.text) {
                                mutableStateOf(TextFieldValue(text = block.text, selection = if (activeBlockId == block.id && currentSelection != null) currentSelection!! else TextRange(block.text.length)))
                            }
                            var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { newValue ->
                                    textFieldValue = newValue
                                    if (block.text != newValue.text) {
                                        blocks[index] = NoteContentBlock.Text(block.id, newValue.text)
                                    }
                                    activeBlockId = block.id
                                    currentSelection = newValue.selection
                                },
                                onTextLayout = { layoutResult -> 
                                    textLayoutResult = layoutResult
                                    if (activeBlockId == block.id) {
                                        coroutineScope.launch {
                                            val cursorIndex = textFieldValue.selection.start
                                            if (cursorIndex <= layoutResult.layoutInput.text.length) {
                                                val cursorRect = layoutResult.getCursorRect(cursorIndex)
                                                bringIntoViewRequester.bringIntoView(cursorRect)
                                            }
                                        }
                                    }
                                },
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                decorationBox = { innerTextField ->
                                    Box {
                                        if (textFieldValue.text.isEmpty() && index == 0 && blocks.size == 1) {
                                            Text(stringResource(R.string.new_note), style = MaterialTheme.typography.bodyLarge.copy(color = Color.Gray))
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(bringIntoViewRequester)
                                    .focusRequester(requester)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            activeBlockId = block.id
                                        }
                                    }
                            )
                        }
                        is NoteContentBlock.Image -> {
                            var decryptedPath by remember { mutableStateOf<String?>(null) }
                            
                            LaunchedEffect(block.uri) {
                                // If it's a content URI (newly picked), use it directly for preview
                                if (block.uri.startsWith("content://")) {
                                    decryptedPath = block.uri
                                } else {
                                    // It's a file path (saved), decrypt it
                                    val file = noteViewModel.getDecryptedImageFile(block.uri)
                                    decryptedPath = file.absolutePath
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (decryptedPath != null) {
                                    Image(
                                        painter = rememberAsyncImagePainter(
                                            if (decryptedPath!!.startsWith("content://")) 
                                                Uri.parse(decryptedPath) 
                                            else 
                                                File(decryptedPath!!)
                                        ),
                                        contentDescription = stringResource(R.string.cd_attached_image),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(250.dp)
                                    )
                                } else {
                                    // Loading placeholder
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(250.dp)
                                            .background(Color.LightGray)
                                    )
                                }
                                IconButton(
                                    onClick = { removeBlockWithMerge(index) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), shape = androidx.compose.foundation.shape.CircleShape)
                                        .size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.cd_remove_image),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        is NoteContentBlock.Audio -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = androidx.compose.material3.CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Audiotrack, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.label_audio_recording), style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            if (playingAudioPath == block.path) {
                                                // Stop playing
                                                mediaPlayer?.stop()
                                                mediaPlayer?.release()
                                                mediaPlayer = null
                                                playingAudioPath = null
                                            } else {
                                                // Start playing new file
                                                mediaPlayer?.release() // Release previous if any
                                                
                                                coroutineScope.launch {
                                                    val decryptedFile = noteViewModel.getDecryptedAudioFile(block.path)
                                                    
                                                    mediaPlayer = MediaPlayer().apply {
                                                        try {
                                                            setDataSource(decryptedFile.absolutePath)
                                                            prepare()
                                                            start()
                                                            playingAudioPath = block.path
                                                            setOnCompletionListener { mp ->
                                                                mp.release()
                                                                mediaPlayer = null
                                                                playingAudioPath = null
                                                            }
                                                        } catch (e: IOException) {
                                                            e.printStackTrace()
                                                            mediaPlayer = null
                                                            playingAudioPath = null
                                                        }
                                                    }
                                                }
                                            }
                                        }) {
                                            Icon(
                                                if (playingAudioPath == block.path) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                contentDescription = if (playingAudioPath == block.path) stringResource(R.string.cd_stop_audio) else stringResource(R.string.cd_play_audio),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = {
                                            if (playingAudioPath == block.path) {
                                                mediaPlayer?.stop()
                                                mediaPlayer?.release()
                                                mediaPlayer = null
                                                playingAudioPath = null
                                            }
                                            removeBlockWithMerge(index)
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_audio), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    if (showDeleteDialog) {
    if (showDeleteDialog) {
        DeleteConfirmationDialog(
            title = stringResource(R.string.delete_note),
            text = stringResource(R.string.delete_note_confirmation),
            onConfirm = {
                showDeleteDialog = false
                currentNote?.let { noteToDelete ->
                    notificationScheduler.cancelNoteNotification(noteToDelete.id)
                    noteViewModel.deleteNote(noteToDelete)
                    hapticFeedbackManager.performHapticFeedback()
                    navController.popBackStack()
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
    }
}