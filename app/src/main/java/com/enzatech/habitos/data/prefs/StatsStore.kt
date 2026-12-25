package com.enzatech.habitos.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppStats(
    val xp: Int = 0,
    val streak: Int = 0,
    val freezeTokens: Int = 0,
    val lastSuccessEpochDay: Long = -1L,
    val badDayEpochDay: Long = -1L,
    val achievements: Set<String> = emptySet(),
    val tasksCompleted: Int = 0,
    val focusCompleted: Int = 0,
    val routinesCompleted: Int = 0,
    val successEpochDays: Set<Long> = emptySet(),
)

class StatsStore(private val dataStore: DataStore<Preferences>) {
    private object Keys {
        val XP = intPreferencesKey("xp")
        val STREAK = intPreferencesKey("streak")
        val FREEZE_TOKENS = intPreferencesKey("freezeTokens")
        val LAST_SUCCESS_EPOCH_DAY = longPreferencesKey("lastSuccessEpochDay")
        val BAD_DAY_EPOCH_DAY = longPreferencesKey("badDayEpochDay")
        val ACHIEVEMENTS = stringSetPreferencesKey("achievements")
        val TASKS_COMPLETED = intPreferencesKey("tasksCompleted")
        val FOCUS_COMPLETED = intPreferencesKey("focusCompleted")
        val ROUTINES_COMPLETED = intPreferencesKey("routinesCompleted")
        val SUCCESS_EPOCH_DAYS = stringSetPreferencesKey("successEpochDays")
    }

    val statsFlow: Flow<AppStats> = dataStore.data.map { prefs ->
        AppStats(
            xp = prefs[Keys.XP] ?: 0,
            streak = prefs[Keys.STREAK] ?: 0,
            freezeTokens = prefs[Keys.FREEZE_TOKENS] ?: 0,
            lastSuccessEpochDay = prefs[Keys.LAST_SUCCESS_EPOCH_DAY] ?: -1L,
            badDayEpochDay = prefs[Keys.BAD_DAY_EPOCH_DAY] ?: -1L,
            achievements = prefs[Keys.ACHIEVEMENTS] ?: emptySet(),
            tasksCompleted = prefs[Keys.TASKS_COMPLETED] ?: 0,
            focusCompleted = prefs[Keys.FOCUS_COMPLETED] ?: 0,
            routinesCompleted = prefs[Keys.ROUTINES_COMPLETED] ?: 0,
            successEpochDays = (prefs[Keys.SUCCESS_EPOCH_DAYS] ?: emptySet())
                .mapNotNull { it.toLongOrNull() }
                .toSet(),
        )
    }

    suspend fun updateStats(transform: (AppStats) -> AppStats) {
        dataStore.edit { prefs ->
            val current = AppStats(
                xp = prefs[Keys.XP] ?: 0,
                streak = prefs[Keys.STREAK] ?: 0,
                freezeTokens = prefs[Keys.FREEZE_TOKENS] ?: 0,
                lastSuccessEpochDay = prefs[Keys.LAST_SUCCESS_EPOCH_DAY] ?: -1L,
                badDayEpochDay = prefs[Keys.BAD_DAY_EPOCH_DAY] ?: -1L,
                achievements = prefs[Keys.ACHIEVEMENTS] ?: emptySet(),
                tasksCompleted = prefs[Keys.TASKS_COMPLETED] ?: 0,
                focusCompleted = prefs[Keys.FOCUS_COMPLETED] ?: 0,
                routinesCompleted = prefs[Keys.ROUTINES_COMPLETED] ?: 0,
                successEpochDays = (prefs[Keys.SUCCESS_EPOCH_DAYS] ?: emptySet())
                    .mapNotNull { it.toLongOrNull() }
                    .toSet(),
            )
            val updated = transform(current)
            prefs[Keys.XP] = updated.xp
            prefs[Keys.STREAK] = updated.streak
            prefs[Keys.FREEZE_TOKENS] = updated.freezeTokens
            prefs[Keys.LAST_SUCCESS_EPOCH_DAY] = updated.lastSuccessEpochDay
            prefs[Keys.BAD_DAY_EPOCH_DAY] = updated.badDayEpochDay
            prefs[Keys.ACHIEVEMENTS] = updated.achievements
            prefs[Keys.TASKS_COMPLETED] = updated.tasksCompleted
            prefs[Keys.FOCUS_COMPLETED] = updated.focusCompleted
            prefs[Keys.ROUTINES_COMPLETED] = updated.routinesCompleted
            // Keep the most recent 14 days to keep DataStore tiny
            val trimmedDays = updated.successEpochDays.sortedDescending().take(14)
            prefs[Keys.SUCCESS_EPOCH_DAYS] = trimmedDays.map { it.toString() }.toSet()
        }
    }

    suspend fun setBadDayEpochDay(epochDay: Long) {
        updateStats { it.copy(badDayEpochDay = epochDay) }
    }
}