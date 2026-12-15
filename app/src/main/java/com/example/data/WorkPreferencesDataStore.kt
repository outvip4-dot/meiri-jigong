package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.workPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "work_settings")

data class WorkPreferences(
    val hoursPerDay: Int = 8,
    val dailyWage: Int = 0,
)

class WorkPreferencesDataStore(context: Context) {
    private val dataStore = context.applicationContext.workPrefsDataStore

    private object Keys {
        val HOURS_PER_DAY = intPreferencesKey("hours_per_day")
        val DAILY_WAGE = intPreferencesKey("daily_wage")
    }

    val preferences: Flow<WorkPreferences> = dataStore.data.map { prefs ->
        WorkPreferences(
            hoursPerDay = (prefs[Keys.HOURS_PER_DAY] ?: 8).coerceIn(1, 24),
            dailyWage = (prefs[Keys.DAILY_WAGE] ?: 0).coerceIn(0, 100000),
        )
    }

    suspend fun updateHoursPerDay(hours: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.HOURS_PER_DAY] = hours.coerceIn(1, 24)
        }
    }

    suspend fun updateDailyWage(wage: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.DAILY_WAGE] = wage.coerceIn(0, 100000)
        }
    }
}
