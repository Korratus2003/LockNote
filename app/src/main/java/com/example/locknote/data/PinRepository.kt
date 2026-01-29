package com.example.locknote.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class PinRepository(context: Context) {

    private val sharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "secret_pin_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback for devices where Keystore might be broken or during dev
        context.getSharedPreferences("secret_pin_prefs_insecure", Context.MODE_PRIVATE)
    }



    fun hasPin(): Boolean {
        return sharedPreferences.contains(KEY_PIN)
    }

    fun savePin(pin: String) {
        sharedPreferences.edit().putString(KEY_PIN, pin).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val storedPin = sharedPreferences.getString(KEY_PIN, null)
        return storedPin == pin
    }

    fun clearPin() {
        sharedPreferences.edit().remove(KEY_PIN).remove(KEY_PIN_PREFERRED).apply()
    }

    fun isPinPreferred(): Boolean {
        return sharedPreferences.getBoolean(KEY_PIN_PREFERRED, false)
    }

    fun setPinPreferred(preferred: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_PIN_PREFERRED, preferred).apply()
    }

    companion object {
        private const val KEY_PIN = "app_pin"
        private const val KEY_PIN_PREFERRED = "app_pin_preferred"
    }
}
