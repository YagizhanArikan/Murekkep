package com.example.murekkep.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.os.Build
import android.annotation.SuppressLint
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.murekkep.MainActivity
import com.example.murekkep.MurekkepApplication
import com.example.murekkep.R
import com.example.murekkep.data.database.ReminderHistory
import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.data.preferences.ReminderSettings
import com.example.murekkep.data.preferences.ReminderTone
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.logic.weekdayIndex
import java.io.IOException
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private const val CHANNEL = "study_reminders"
internal const val PERIODIC = "study-reminder-check"
internal const val LESSON_TAG = "study-lesson-check"

internal fun configureReminderWork(context: Context, enabled: Boolean) {
    val manager = WorkManager.getInstance(context)
    if (enabled) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES).build()
        manager.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    } else {
        manager.cancelUniqueWork(PERIODIC)
        manager.cancelAllWorkByTag(LESSON_TAG)
    }
}

internal fun scheduleLessonChecks(context: Context, settings: ReminderSettings, blocks: List<ScheduledBlock>, now: Long) {
    if (!settings.enabled || !settings.lesson) return
    val manager = WorkManager.getInstance(context)
    val date = Calendar.getInstance().apply { timeInMillis = now }
    repeat(2) {
        val day = localStudyDay(date.timeInMillis)
        for ((block) in blocks) {
            if (block.dayOfWeek != weekdayIndex(day)) continue
            val check = (date.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, block.startMinute / 60)
                set(Calendar.MINUTE, block.startMinute % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, -settings.leadMinutes)
            }.timeInMillis
            if (check <= now) continue
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(check - now, TimeUnit.MILLISECONDS)
                .addTag(LESSON_TAG)
                .build()
            manager.enqueueUniqueWork("$LESSON_TAG-${block.id}-$check", ExistingWorkPolicy.KEEP, request)
        }
        date.add(Calendar.DAY_OF_YEAR, 1)
    }
}

internal fun reminderWindowContains(start: Int, end: Int, minute: Int): Boolean = when {
    start == end -> true
    start < end -> minute in start until end
    else -> minute >= start || minute < end
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val app get() = applicationContext as MurekkepApplication

    override suspend fun doWork(): Result = try {
        evaluate()
        Result.success()
    } catch (_: IOException) {
        Result.retry()
    } catch (_: SQLiteException) {
        Result.retry()
    }

    private suspend fun evaluate() {
        val container = app.container
        val settings = container.reminderPreferences.settings.first()
        if (!settings.enabled) return
        val now = System.currentTimeMillis()
        val day = localStudyDay(now)
        val minute = Calendar.getInstance().apply { timeInMillis = now }.let {
            it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
        }
        val database = container.database
        val blocks = database.scheduleDao().getActiveBlocks()
        scheduleLessonChecks(app, settings, blocks, now)
        val history = database.reminderHistoryDao()
        history.prune(day - 6)
        if (!reminderWindowContains(settings.windowStart, settings.windowEnd, minute)) return
        if (!deliveryAvailable()) return

        val today = blocks.filter { it.block.dayOfWeek == weekdayIndex(day) }
        val previousLessons = history.getDay(day - 1).map { it.key }.toSet()
        val tomorrow = blocks.filter { it.block.dayOfWeek == weekdayIndex(day + 1) }
        val records = database.studyRecordDao().getBetween(day, day)
        val tomorrowRecords = if (minute >= 1440 - settings.leadMinutes) {
            database.studyRecordDao().getBetween(day + 1, day + 1)
        } else emptyList()
        val profile = container.reminderPreferences.activity.first()
        val lastActivity = maxOf(profile, records.maxOfOrNull { it.record.createdAt } ?: 0L)

        database.withTransaction {
            val sent = history.getDay(day)
            val pending = mutableListOf<Message>()
            if (settings.lesson) {
                for ((block, name) in today + tomorrow) {
                    val blockDay = if (block.dayOfWeek == weekdayIndex(day)) day else day + 1
                    val until = block.startMinute + (if (blockDay == day) 0 else 1440) - minute
                    val dayRecords = if (blockDay == day) records else tomorrowRecords
                    if (until in 1..settings.leadMinutes && dayRecords.none { it.record.subjectId == block.subjectId }) {
                        pending += Message("lesson-${blockDay}-${block.id}", app.getString(R.string.reminder_message_lesson, name))
                    }
                }
            }
            if (today.isNotEmpty() || settings.emptyDay) {
                if (settings.summary && minute >= 1170 && records.isNotEmpty()) {
                    pending += Message("summary", app.getString(R.string.reminder_message_summary, records.size))
                }
                if (settings.missingRecord && minute >= 960 && records.isEmpty()) {
                    pending += Message("missing", app.getString(R.string.reminder_message_missing), true)
                } else if (settings.inactivity && lastActivity > 0 && now - lastActivity >= settings.inactivityHours * 3_600_000L) {
                    pending += Message("inactive", app.getString(R.string.reminder_message_inactive), true)
                }
            }
            var motivationCount = sent.count { it.motivational }
            for (message in pending) {
                if (sent.any { it.key == message.key } || message.key.startsWith("lesson-") && message.key in previousLessons) continue
                if (message.motivational && motivationCount >= settings.dailyLimit) continue
                if (!deliver(day, message, settings.tone)) continue
                history.insert(ReminderHistory(day, message.key, message.motivational))
                if (message.motivational) motivationCount++
            }
        }
    }

    private fun deliveryAvailable(): Boolean {
        val compat = NotificationManagerCompat.from(app)
        if (!compat.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = app.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, app.getString(R.string.reminder_settings_title), NotificationManager.IMPORTANCE_DEFAULT
            ))
            return manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
        }
        return true
    }

    @SuppressLint("MissingPermission")
    private fun deliver(day: Long, message: Message, tone: ReminderTone): Boolean {
        if (!deliveryAvailable()) return false
        val title = when (tone) {
            ReminderTone.SERIOUS -> R.string.reminder_title_serious
            ReminderTone.FRIENDLY -> R.string.reminder_title_friendly
            ReminderTone.PLAYFUL -> R.string.reminder_title_playful
        }
        val open = PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_records)
            .setContentTitle(app.getString(title))
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        return try {
            NotificationManagerCompat.from(app).notify("reminder-$day-${message.key}", 1, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private data class Message(val key: String, val body: String, val motivational: Boolean = false)
}
