package com.example.locknote.repository

import android.util.Log
import com.example.locknote.data.DecryptedNote
import com.example.locknote.data.Note
import com.example.locknote.data.NoteContentBlock
import com.example.locknote.data.NoteDao
import com.example.locknote.security.DataEncryptor
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class NoteRepository(
    private val noteDao: NoteDao, 
    private val dataEncryptor: DataEncryptor,
    private val context: android.content.Context
) {

    private data class NoteBlockDto(val id: String, val type: String, val value: String)

    private val noteEncryptionKey by lazy { dataEncryptor.getNoteEncryptionKey() }
    private val gson = Gson()

    suspend fun copyImageToInternalStorage(uri: android.net.Uri): String = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri)
        val fileName = "NOTE_IMG_${java.util.UUID.randomUUID()}.jpg"
        val file = java.io.File(context.filesDir, "note_images")
        if (!file.exists()) {
            file.mkdirs()
        }
        val outputFile = java.io.File(file, fileName)
        
        // Create a temporary file to copy the stream to, then encrypt it
        val tempFile = java.io.File(context.cacheDir, "temp_upload_${java.util.UUID.randomUUID()}")
        
        inputStream?.use { input ->
            java.io.FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        }
        
        // Encrypt the temp file to the output file
        dataEncryptor.encryptFile(tempFile, outputFile)
        
        // Delete temp file
        tempFile.delete()
        
        return@withContext outputFile.absolutePath
    }

    suspend fun getDecryptedImageFile(encryptedPath: String): java.io.File = withContext(Dispatchers.IO) {
        val encryptedFile = java.io.File(encryptedPath)
        val decryptedFile = java.io.File(context.cacheDir, "decrypted_${encryptedFile.name}")
        
        if (decryptedFile.exists()) {
            return@withContext decryptedFile
        }
        
        return@withContext dataEncryptor.decryptFile(encryptedFile, decryptedFile)
    }

    suspend fun processAudioAttachment(tempFile: java.io.File): String = withContext(Dispatchers.IO) {
        val fileName = "NOTE_AUDIO_${java.util.UUID.randomUUID()}.mp4"
        val file = java.io.File(context.filesDir, "note_audio")
        if (!file.exists()) {
            file.mkdirs()
        }
        val outputFile = java.io.File(file, fileName)
        
        // Encrypt the temp file to the output file
        dataEncryptor.encryptFile(tempFile, outputFile)
        
        // Delete temp file
        if (tempFile.exists()) {
            tempFile.delete()
        }
        
        return@withContext outputFile.absolutePath
    }

    suspend fun getDecryptedAudioFile(encryptedPath: String): java.io.File = withContext(Dispatchers.IO) {
        val encryptedFile = java.io.File(encryptedPath)
        val decryptedFile = java.io.File(context.cacheDir, "decrypted_${encryptedFile.name}")
        
        if (decryptedFile.exists()) {
            return@withContext decryptedFile
        }
        
        return@withContext dataEncryptor.decryptFile(encryptedFile, decryptedFile)
    }

    private suspend fun encryptNote(decryptedNote: DecryptedNote): Note = withContext(Dispatchers.Default) {
        Log.d("NoteRepository", "Encrypting note: ${decryptedNote.id}")
        val (encryptedTitle, titleIv) = dataEncryptor.encrypt(decryptedNote.title.toByteArray(Charsets.UTF_8), noteEncryptionKey)

        val blocksDto = decryptedNote.contentBlocks.map { block ->
            when (block) {
                is NoteContentBlock.Text -> NoteBlockDto(block.id, "TEXT", block.text)
                is NoteContentBlock.Image -> NoteBlockDto(block.id, "IMAGE", block.uri)
                is NoteContentBlock.Audio -> NoteBlockDto(block.id, "AUDIO", block.path)
            }
        }
        val contentJson = gson.toJson(blocksDto)
        val (encryptedContent, contentIv) = dataEncryptor.encrypt(contentJson.toByteArray(Charsets.UTF_8), noteEncryptionKey)

        // Attachments are now inline, so we pass empty list for legacy field
        val (encryptedAttachments, attachmentsIv) = dataEncryptor.encrypt("[]".toByteArray(Charsets.UTF_8), noteEncryptionKey)
        
        val fullText = decryptedNote.contentBlocks
            .filterIsInstance<NoteContentBlock.Text>()
            .joinToString("\n") { it.text }

        val previewText = if (fullText.length > 100) {
            fullText.substring(0, 100) + "..."
        } else {
            fullText
        }
        val (encryptedPreview, previewIv) = dataEncryptor.encrypt(previewText.toByteArray(Charsets.UTF_8), noteEncryptionKey)

        return@withContext Note(
            id = decryptedNote.id,
            encryptedTitle = encryptedTitle,
            titleIv = titleIv,
            encryptedContent = encryptedContent,
            contentIv = contentIv,
            encryptedAttachments = encryptedAttachments,
            attachmentsIv = attachmentsIv,
            encryptedPreview = encryptedPreview,
            previewIv = previewIv,
            reminderTime = decryptedNote.reminderTime,
            createdAt = decryptedNote.createdAt,
            updatedAt = decryptedNote.updatedAt
        )
    }

    private suspend fun decryptFullNote(note: Note): DecryptedNote = withContext(Dispatchers.Default) {
        Log.d("NoteRepository", "Decrypting full note: ${note.id}")
        val decryptedTitle = note.encryptedTitle?.let { title ->
            note.titleIv?.let { iv ->
                dataEncryptor.decrypt(title, iv, noteEncryptionKey).toString(Charsets.UTF_8)
            }
        } ?: ""

        val contentBlocks = note.encryptedContent?.let { content ->
            note.contentIv?.let { iv ->
                try {
                    val json = dataEncryptor.decrypt(content, iv, noteEncryptionKey).toString(Charsets.UTF_8)
                    val type = object : TypeToken<List<NoteBlockDto>>() {}.type
                    val dtos: List<NoteBlockDto> = gson.fromJson(json, type)
                    dtos.map { dto ->
                        when (dto.type) {
                            "TEXT" -> NoteContentBlock.Text(dto.id, dto.value)
                            "IMAGE" -> NoteContentBlock.Image(dto.id, dto.value)
                            "AUDIO" -> NoteContentBlock.Audio(dto.id, dto.value)
                            else -> NoteContentBlock.Text(dto.id, "") // Unknown type fallback
                        }
                    }
                } catch (e: Exception) {
                    Log.e("NoteRepository", "Error decrypting content for note ${note.id}: ${e.message}")
                    emptyList()
                }
            }
        } ?: emptyList()

        return@withContext DecryptedNote(
            id = note.id,
            title = decryptedTitle,
            contentBlocks = contentBlocks,
            reminderTime = note.reminderTime,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt
        )
    }

    suspend fun decryptNoteTitle(note: Note): String = withContext(Dispatchers.Default) {
        Log.d("NoteRepository", "Decrypting note title: ${note.id}")
        return@withContext note.encryptedTitle?.let { title ->
            note.titleIv?.let { iv ->
                try {
                    dataEncryptor.decrypt(title, iv, noteEncryptionKey).toString(Charsets.UTF_8)
                } catch (e: Exception) {
                    Log.e("NoteRepository", "Error decrypting title for note ${note.id}: ${e.message}")
                    "Decryption Failed"
                }
            }
        } ?: ""
    }

    suspend fun decryptNoteContent(note: Note): String = withContext(Dispatchers.Default) {
        Log.d("NoteRepository", "Decrypting note content preview: ${note.id}")
        
        // Try to use the optimized preview column first
        if (note.encryptedPreview != null && note.previewIv != null) {
            return@withContext try {
                dataEncryptor.decrypt(note.encryptedPreview, note.previewIv, noteEncryptionKey).toString(Charsets.UTF_8)
            } catch (e: Exception) {
                Log.e("NoteRepository", "Error decrypting preview for note ${note.id}: ${e.message}")
                ""
            }
        }

        // Fallback to full content decryption for legacy notes
        return@withContext note.encryptedContent?.let { content ->
            note.contentIv?.let { iv ->
                try {
                    val json = dataEncryptor.decrypt(content, iv, noteEncryptionKey).toString(Charsets.UTF_8)
                    val type = object : TypeToken<List<NoteBlockDto>>() {}.type
                    val dtos: List<NoteBlockDto> = gson.fromJson(json, type)
                    val fullText = dtos
                        .filter { it.type == "TEXT" }
                        .joinToString("\n") { it.value }
                    
                    if (fullText.length > 100) {
                        fullText.substring(0, 100) + "..."
                    } else {
                        fullText
                    }
                } catch (e: Exception) {
                    Log.e("NoteRepository", "Error decrypting content preview for note ${note.id}: ${e.message}")
                    "" // Return empty string if preview can't be generated
                }
            }
        } ?: ""
    }

    fun getAllNotes(): Flow<List<Note>> {
        return noteDao.getAllNotes()
    }

    suspend fun getNoteById(id: Int): DecryptedNote? {
        return noteDao.getNoteById(id)?.let { decryptFullNote(it) }
    }

    suspend fun insertNote(decryptedNote: DecryptedNote): Long {
        val noteId = noteDao.getLastNoteId()?.plus(1) ?: 1
        val newNote = decryptedNote.copy(id = noteId.toInt())
        val encryptedNote = encryptNote(newNote)
        noteDao.insertNote(encryptedNote)
        return noteId
    }

    suspend fun updateNote(decryptedNote: DecryptedNote) {
        noteDao.updateNote(encryptNote(decryptedNote))
    }

    suspend fun deleteNote(decryptedNote: DecryptedNote) {
        noteDao.deleteNote(encryptNote(decryptedNote))
    }

    suspend fun deleteNotesByIds(noteIds: List<Int>) {
        noteDao.deleteNotesByIds(noteIds)
    }
}