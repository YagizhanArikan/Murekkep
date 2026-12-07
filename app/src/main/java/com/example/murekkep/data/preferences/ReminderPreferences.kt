package com.example.murekkep.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal enum class ReminderTone { SERIOUS, FRIENDLY, PLAYFUL }

internal data class ReminderSettings(
    val enabled: Boolean = false,
    val windowStart: Int = 480,
    val windowEnd: Int = 1200,
    val lesson: Boolean = true,
    val missingRecord: Boolean = true,
    val inactivity: Boolean = true,
    val summary: Boolean = false,
    val emptyDay: Boolean = true,
    val leadMinutes: Int = 15,
    val inactivityHours: Int = 4,
    val dailyLimit: Int = 2,
    val tone: ReminderTone = ReminderTone.FRIENDLY
)

internal class ReminderPreferences(context: Context) {
    private val store = context.applicationContext.murekkepPreferencesDataStore

    val settings = store.data.map { read(it) }.distinctUntilChanged()

    val activity = store.data.map { it[activityKey] ?: 0L }.distinctUntilChanged()

    suspend fun markOpened(now: Long) {
        store.edit { it[activityKey] = now }
    }

    suspend fun update(change: (ReminderSettings) -> ReminderSettings) {
        store.edit { values ->
            val next = change(read(values))
            values[remindersEnabledKey] = next.enabled
            values[startKey] = next.windowStart
            values[endKey] = next.windowEnd
            values[lessonKey] = next.lesson
            values[missingKey] = next.missingRecord
            values[inactivityKey] = next.inactivity
            values[summaryKey] = next.summary
            values[emptyDayKey] = next.emptyDay
            values[leadKey] = next.leadMinutes
            values[hoursKey] = next.inactivityHours
            values[limitKey] = next.dailyLimit
            values[toneKey] = next.tone.name
        }
    }

    private fun read(values: Preferences) = ReminderSettings(
        enabled = values[remindersEnabledKey] ?: false,
        windowStart = values[startKey] ?: 480,
        windowEnd = values[endKey] ?: 1200,
        lesson = values[lessonKey] ?: true,
        missingRecord = values[missingKey] ?: true,
        inactivity = values[inactivityKey] ?: true,
        summary = values[summaryKey] ?: false,
        emptyDay = values[emptyDayKey] ?: true,
        leadMinutes = values[leadKey] ?: 15,
        inactivityHours = values[hoursKey] ?: 4,
        dailyLimit = values[limitKey] ?: 2,
        tone = ReminderTone.entries.firstOrNull { it.name == values[toneKey] } ?: ReminderTone.FRIENDLY
    )

    private companion object {
        val activityKey = longPreferencesKey("reminder_last_app_open")
        val startKey = intPreferencesKey("reminder_window_start")
        val endKey = intPreferencesKey("reminder_window_end")
        val lessonKey = booleanPreferencesKey("reminder_lesson")
        val missingKey = booleanPreferencesKey("reminder_missing_record")
        val inactivityKey = booleanPreferencesKey("reminder_inactivity")
        val summaryKey = booleanPreferencesKey("reminder_summary")
        val emptyDayKey = booleanPreferencesKey("reminder_empty_day")
        val leadKey = intPreferencesKey("reminder_lead_minutes")
        val hoursKey = intPreferencesKey("reminder_inactivity_hours")
        val limitKey = intPreferencesKey("reminder_daily_limit")
        val toneKey = stringPreferencesKey("reminder_tone")
    }
}

