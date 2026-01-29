package com.example.locknote.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "secure_images")
data class SecureImage(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val uri: String, // Path to the file in internal storage
    val timestamp: Long,
    val title: String? = null
)
