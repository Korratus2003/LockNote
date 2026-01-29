package com.example.locknote.security

import android.content.Context
import androidx.security.crypto.MasterKey
import java.io.IOException
import java.security.GeneralSecurityException

object MasterKeyManager {

    private const val MASTER_KEY_ALIAS = "locknote_master_key"

    @Volatile
    private var masterKey: MasterKey? = null

    fun getOrCreateMasterKey(context: Context): MasterKey {
        return masterKey ?: synchronized(this) {
            masterKey ?: createMasterKey(context).also {
                masterKey = it
            }
        }
    }

    private fun createMasterKey(context: Context): MasterKey {
        try {
            return MasterKey.Builder(context, MASTER_KEY_ALIAS)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
        } catch (e: GeneralSecurityException) {
            // Handle error, e.g., log it or throw a custom exception
            throw RuntimeException("Failed to create or retrieve MasterKey", e)
        } catch (e: IOException) {
            throw RuntimeException("Failed to create or retrieve MasterKey", e)
        }
    }
}
