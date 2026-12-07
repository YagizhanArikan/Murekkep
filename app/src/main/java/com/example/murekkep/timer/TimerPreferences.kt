package com.example.murekkep.timer

import android.content.Context
import android.provider.Settings
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.murekkep.data.preferences.murekkepPreferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONException
import org.json.JSONObject

private val timerKey = stringPreferencesKey("timer_snapshot")

internal class TimerPreferences(private val context: Context) {
    private val store = context.murekkepPreferencesDataStore

    suspend fun load(): TimerSnapshot {
        val json = store.data.first()[timerKey] ?: return TimerSnapshot()
        return try {
            readSnapshot(JSONObject(json), bootCount())
        } catch (_: JSONException) {
            TimerSnapshot()
        }
    }

    suspend fun save(state: TimerSnapshot) {
        val settings = state.settings
        val json = JSONObject().apply {
            put("mode", state.mode.name)
            put("boot", bootCount() ?: -1)
            put("settings", JSONObject().apply {
                put("focus", settings.focusMinutes)
                put("short", settings.shortBreakMinutes)
                put("long", settings.longBreakMinutes)
                put("rounds", settings.rounds)
                put("countdown", settings.countdownMinutes)
                put("autoBreak", settings.autoBreak)
                put("autoFocus", settings.autoFocus)
                put("sound", settings.sound)
                put("vibration", settings.vibration)
                put("finish", settings.finishAlert)
            })
            state.session?.let { session ->
                put("session", JSONObject().apply {
                    put("token", session.token)
                    put("phase", session.phase.name)
                    put("status", session.status.name)
                    put("duration", session.durationMillis)
                    put("completed", session.completedRounds)
                    put("deadline", session.deadlineElapsed)
                    put("remaining", session.pausedRemaining)
                })
            }
        }
        store.edit { it[timerKey] = json.toString() }
    }

    private fun bootCount(): Int? = try {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1).takeIf { it >= 0 }
    } catch (_: SecurityException) {
        null
    }
}

internal fun readSnapshot(json: JSONObject, boot: Int?): TimerSnapshot {
    val source = json.optJSONObject("settings") ?: JSONObject()
    val settings = TimerSettings(
        focusMinutes = source.optInt("focus", 25),
        shortBreakMinutes = source.optInt("short", 5),
        longBreakMinutes = source.optInt("long", 15),
        rounds = source.optInt("rounds", 4),
        countdownMinutes = source.optInt("countdown", 25),
        autoBreak = source.optBoolean("autoBreak"),
        autoFocus = source.optBoolean("autoFocus"),
        sound = source.optBoolean("sound", true),
        vibration = source.optBoolean("vibration", true),
        finishAlert = source.optBoolean("finish", true)
    ).takeIf { it.valid() } ?: TimerSettings()
    val mode = enumValues<TimerMode>().firstOrNull { it.name == json.optString("mode") } ?: TimerMode.POMODORO
    val session = json.optJSONObject("session")?.takeIf { boot != null && boot == json.optInt("boot", -1) }
        ?.let(::readSession)
    return TimerSnapshot(mode, settings, session)
}

private fun readSession(json: JSONObject): TimerSession? {
    val phase = enumValues<TimerPhase>().firstOrNull { it.name == json.optString("phase") } ?: return null
    val status = enumValues<TimerStatus>().firstOrNull { it.name == json.optString("status") } ?: return null
    val duration = json.optLong("duration").takeIf { it > 0 } ?: return null
    val token = json.optString("token").takeIf { it.isNotEmpty() } ?: return null
    val deadline = json.optionalLong("deadline")
    val remaining = json.optionalLong("remaining")
    if (status == TimerStatus.RUNNING && deadline == null || status == TimerStatus.PAUSED && remaining == null) return null
    return TimerSession(token, phase, status, duration, json.optInt("completed"), deadline, remaining)
}

private fun JSONObject.optionalLong(key: String): Long? =
    optLong(key, -1L).takeIf { it >= 0 }
