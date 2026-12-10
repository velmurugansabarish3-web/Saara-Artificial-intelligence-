package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.saaraDataStore: DataStore<Preferences> by preferencesDataStore(name = "saara_settings")

data class LocalAppSettings(
    val speechRate: Float = 1.0f,
    val hapticFeedback: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }

    val settingsFlow: Flow<LocalAppSettings> = context.saaraDataStore.data.map { prefs ->
        LocalAppSettings(
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.7f, 1.5f),
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true
        )
    }

    suspend fun setSpeechRate(rate: Float) {
        context.saaraDataStore.edit { prefs ->
            prefs[Keys.SPEECH_RATE] = rate.coerceIn(0.7f, 1.5f)
        }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.saaraDataStore.edit { prefs ->
            prefs[Keys.HAPTIC_FEEDBACK] = enabled
        }
    }

    suspend fun resetDefaults() {
        context.saaraDataStore.edit { it.clear() }
    }
}
