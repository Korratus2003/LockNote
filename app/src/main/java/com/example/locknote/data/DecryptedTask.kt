package com.example.locknote.data

data class DecryptedTask(
    val id: Int = 0,
    val title: String,
    val dueDate: Long?,
    val isCompleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)
