package com.enzatech.habitos.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppSettings(
    val themeMode: String = "SYSTEM",
    val accentKey: String = "INDIGO",
    val bufferMultiplier: Float = 1.5f,
    val reminderLeadMin: Int = 10,
    val onboardingDone: Boolean = false,
)

class SettingsStore(private val dataStore: DataStore<Preferences>) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("themeMode")
        val ACCENT_KEY = stringPreferencesKey("accentKey")
        val BUFFER_MULTIPLIER = floatPreferencesKey("bufferMultiplier")
        val REMINDER_LEAD_MIN = intPreferencesKey("reminderLeadMin")
        val ONBOARDING_DONE = booleanPreferencesKey("onboardingDone")
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            accentKey = prefs[Keys.ACCENT_KEY] ?: "INDIGO",
            bufferMultiplier = prefs[Keys.BUFFER_MULTIPLIER] ?: 1.5f,
            reminderLeadMin = prefs[Keys.REMINDER_LEAD_MIN] ?: 10,
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
        )
    }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setAccentKey(key: String) {
        dataStore.edit { it[Keys.ACCENT_KEY] = key }
    }

    suspend fun setBufferMultiplier(multiplier: Float) {
        dataStore.edit { it[Keys.BUFFER_MULTIPLIER] = multiplier }
    }

    suspend fun setReminderLeadMin(minutes: Int) {
        dataStore.edit { it[Keys.REMINDER_LEAD_MIN] = minutes }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun restoreSettings(settings: AppSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode
            prefs[Keys.ACCENT_KEY] = settings.accentKey
            prefs[Keys.BUFFER_MULTIPLIER] = settings.bufferMultiplier
            prefs[Keys.REMINDER_LEAD_MIN] = settings.reminderLeadMin
            prefs[Keys.ONBOARDING_DONE] = settings.onboardingDone
        }
    }
}