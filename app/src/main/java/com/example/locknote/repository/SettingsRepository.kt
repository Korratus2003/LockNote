package com.example.locknote.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    companion object {
        val SHAKE_TO_LOCK_ENABLED = booleanPreferencesKey("shake_to_lock_enabled")
        val SHAKE_SENSITIVITY = floatPreferencesKey("shake_sensitivity")
    }

    val shakeToLockEnabled: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[SHAKE_TO_LOCK_ENABLED] ?: true
        }

    val shakeSensitivity: Flow<Float> = dataStore.data
        .map { preferences ->
            preferences[SHAKE_SENSITIVITY] ?: 12.0f
        }

    suspend fun setShakeToLockEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHAKE_TO_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setShakeSensitivity(sensitivity: Float) {
        dataStore.edit { preferences ->
            preferences[SHAKE_SENSITIVITY] = sensitivity
        }
    }
}
