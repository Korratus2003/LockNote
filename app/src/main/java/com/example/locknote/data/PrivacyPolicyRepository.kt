package com.example.locknote.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PrivacyPolicyRepository(private val dataStore: DataStore<Preferences>) {
    companion object {
        val IS_PRIVACY_POLICY_ACCEPTED = booleanPreferencesKey("is_privacy_policy_accepted")
    }

    val isAccepted: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[IS_PRIVACY_POLICY_ACCEPTED] ?: false
        }

    suspend fun setAccepted(accepted: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_PRIVACY_POLICY_ACCEPTED] = accepted
        }
    }
}
