package com.example.locknote.data

import java.util.Date

data class DecryptedNote(
    val id: Int = 0,
    val title: String,
    val contentBlocks: List<NoteContentBlock> = emptyList(),
    val reminderTime: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)