package com.example.locknote.repository

import com.example.locknote.data.DecryptedTask
import com.example.locknote.data.Task
import com.example.locknote.data.TaskDao
import com.example.locknote.security.DataEncryptor
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao, private val dataEncryptor: DataEncryptor) {

    private val taskEncryptionKey by lazy { dataEncryptor.getTaskEncryptionKey() }

    private suspend fun encryptTask(decryptedTask: DecryptedTask): Task = withContext(Dispatchers.Default) {
        val (encryptedTitle, titleIv) = dataEncryptor.encrypt(decryptedTask.title.toByteArray(Charsets.UTF_8), taskEncryptionKey)

        return@withContext Task(
            id = decryptedTask.id,
            encryptedTitle = encryptedTitle,
            titleIv = titleIv,
            dueDate = decryptedTask.dueDate,
            isCompleted = decryptedTask.isCompleted,
            createdAt = decryptedTask.createdAt,
            updatedAt = decryptedTask.updatedAt
        )
    }

    private suspend fun decryptFullTask(task: Task): DecryptedTask = withContext(Dispatchers.Default) {
        val decryptedTitle = task.encryptedTitle?.let { title ->
            task.titleIv?.let { iv ->
                dataEncryptor.decrypt(title, iv, taskEncryptionKey).toString(Charsets.UTF_8)
            }
        } ?: ""

        return@withContext DecryptedTask(
            id = task.id,
            title = decryptedTitle,
            dueDate = task.dueDate,
            isCompleted = task.isCompleted,
            createdAt = task.createdAt,
            updatedAt = task.updatedAt
        )
    }

    suspend fun decryptTaskTitle(task: Task): String = withContext(Dispatchers.Default) {
        return@withContext task.encryptedTitle?.let { title ->
            task.titleIv?.let { iv ->
                try {
                    dataEncryptor.decrypt(title, iv, taskEncryptionKey).toString(Charsets.UTF_8)
                } catch (e: Exception) {
                    "Decryption Failed"
                }
            }
        } ?: ""
    }

    fun getAllTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks()
    }

    suspend fun getTaskById(id: Int): DecryptedTask? {
        return taskDao.getTaskById(id)?.let { decryptFullTask(it) }
    }

    suspend fun insertTask(decryptedTask: DecryptedTask): Long {
        val taskId = taskDao.getLastTaskId()?.plus(1) ?: 1
        val newTask = decryptedTask.copy(id = taskId.toInt())
        val encryptedTask = encryptTask(newTask)
        taskDao.insertTask(encryptedTask)
        return taskId
    }

    suspend fun updateTask(decryptedTask: DecryptedTask) {
        taskDao.updateTask(encryptTask(decryptedTask))
    }

    suspend fun deleteTask(decryptedTask: DecryptedTask) {
        taskDao.deleteTask(encryptTask(decryptedTask))
    }

    suspend fun deleteTasksByIds(taskIds: List<Int>) {
        taskDao.deleteTasksByIds(taskIds)
    }
}