package com.example.locknote.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SecureImageDao {
    @Query("SELECT * FROM secure_images ORDER BY timestamp DESC")
    fun getAllImages(): Flow<List<SecureImage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(image: SecureImage)

    @Delete
    suspend fun deleteImage(image: SecureImage)
    
    @Query("SELECT * FROM secure_images WHERE id = :id")
    suspend fun getImageById(id: Int): SecureImage?
}
