package com.example.autotyper.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    companion object {
        val TYPING_DELAY = intPreferencesKey("typing_delay")
        val BULK_MODE = booleanPreferencesKey("bulk_mode")
    }

    val typingDelayFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[TYPING_DELAY] ?: 50 // default 50ms
    }

    val bulkModeFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[BULK_MODE] ?: false // default false (char-by-char)
    }

    suspend fun saveTypingDelay(delayMs: Int) {
        context.dataStore.edit { preferences ->
            preferences[TYPING_DELAY] = delayMs
        }
    }

    suspend fun saveBulkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[BULK_MODE] = enabled
        }
    }
}
