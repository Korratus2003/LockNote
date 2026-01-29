package com.example.locknote.repository

import android.content.Context
import android.net.Uri
import com.example.locknote.data.LockNoteDatabase
import com.example.locknote.data.SecureImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

class ImageRepository(private val context: Context) {

    private val secureImageDao = LockNoteDatabase.getDatabase(context).secureImageDao()

    fun getAllImages(): Flow<List<SecureImage>> = secureImageDao.getAllImages()

    suspend fun addImage(uri: Uri) {
        withContext(Dispatchers.IO) {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            inputStream?.use { input ->
                val fileName = "SECURE_${UUID.randomUUID()}.jpg"
                val file = File(context.filesDir, "secure_images")
                if (!file.exists()) {
                    file.mkdirs()
                }
                val outputFile = File(file, fileName)
                FileOutputStream(outputFile).use { output ->
                    input.copyTo(output)
                }

                val secureImage = SecureImage(
                    uri = outputFile.absolutePath,
                    timestamp = System.currentTimeMillis()
                )
                secureImageDao.insertImage(secureImage)
            }
        }
    }

    suspend fun deleteImage(image: SecureImage) {
        withContext(Dispatchers.IO) {
            val file = File(image.uri)
            if (file.exists()) {
                file.delete()
            }
            secureImageDao.deleteImage(image)
        }
    }
}
