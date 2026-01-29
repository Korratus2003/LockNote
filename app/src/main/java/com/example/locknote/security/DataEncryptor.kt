package com.example.locknote.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class DataEncryptor(val context: Context) {

    private val masterKey: MasterKey = MasterKeyManager.getOrCreateMasterKey(context)

    private val AES_ALGORITHM = "AES/GCM/NoPadding"
    private val AES_KEY_SIZE = 256

    private val sharedPreferences: SharedPreferences by lazy {
        try {
            createEncryptedSharedPreferences()
        } catch (e: Exception) {
            // Delete the corrupted shared preferences file and try again
            // Note: This will result in data loss (keys will be lost), but it prevents the app from crashing permanently
            context.deleteSharedPreferences("locknote_encrypted_prefs")
            createEncryptedSharedPreferences()
        }
    }

    private fun createEncryptedSharedPreferences(): SharedPreferences {
        return EncryptedSharedPreferences.create(
            context,
            "locknote_encrypted_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun generateDataKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance("AES")
        keyGenerator.init(AES_KEY_SIZE)
        return keyGenerator.generateKey()
    }

    fun getNoteEncryptionKey(): SecretKey {
        val encodedKey = sharedPreferences.getString("note_encryption_key", null)
        return if (encodedKey == null) {
            val newKey = generateDataKey()
            sharedPreferences.edit()
                .putString("note_encryption_key", Base64.encodeToString(newKey.encoded, Base64.NO_WRAP))
                .apply()
            newKey
        } else {
            val decodedKey = Base64.decode(encodedKey, Base64.NO_WRAP)
            SecretKeySpec(decodedKey, "AES")
        }
    }

    fun getTaskEncryptionKey(): SecretKey {
        val encodedKey = sharedPreferences.getString("task_encryption_key", null)
        return if (encodedKey == null) {
            val newKey = generateDataKey()
            sharedPreferences.edit()
                .putString("task_encryption_key", Base64.encodeToString(newKey.encoded, Base64.NO_WRAP))
                .apply()
            newKey
        } else {
            val decodedKey = Base64.decode(encodedKey, Base64.NO_WRAP)
            SecretKeySpec(decodedKey, "AES")
        }
    }

    fun encrypt(data: ByteArray, secretKey: SecretKey): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encryptedBytes = cipher.doFinal(data)
        return Pair(encryptedBytes, iv)
    }

    fun decrypt(encryptedData: ByteArray, iv: ByteArray, secretKey: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        val ivSpec = IvParameterSpec(iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)
        return cipher.doFinal(encryptedData)
    }

    fun decryptFile(inputFile: File, outputFile: File): File {
        try {
            val encryptedFile = EncryptedFile.Builder(
                context,
                inputFile,
                masterKey,
                EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
            ).build()

            encryptedFile.openFileInput().use { fis ->
                FileOutputStream(outputFile).use { fos ->
                    fis.copyTo(fos)
                }
            }
            return outputFile
        } catch (e: GeneralSecurityException) {
            throw IOException("Failed to decrypt file", e)
        } catch (e: IOException) {
            throw IOException("Failed to decrypt file", e)
        }
    }

    fun encryptFile(inputFile: File, outputFile: File): File {
        try {
            val encryptedFile = EncryptedFile.Builder(
                context,
                outputFile,
                masterKey,
                EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
            ).build()

            FileInputStream(inputFile).use { fis ->
                encryptedFile.openFileOutput().use { fos ->
                    fis.copyTo(fos)
                }
            }
            return outputFile
        } catch (e: GeneralSecurityException) {
            throw IOException("Failed to encrypt file", e)
        } catch (e: IOException) {
            throw IOException("Failed to encrypt file", e)
        }
    }
}
