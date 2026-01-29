package com.example.locknote.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class NoteType {
    TEXT,
    AUDIO,
    PHOTO
}

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val encryptedTitle: ByteArray?,
    val titleIv: ByteArray?,
    val encryptedContent: ByteArray?,
    val contentIv: ByteArray?,
    val encryptedAttachments: ByteArray?,
    val attachmentsIv: ByteArray?,
    val encryptedPreview: ByteArray? = null,
    val previewIv: ByteArray? = null,
    val reminderTime: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)