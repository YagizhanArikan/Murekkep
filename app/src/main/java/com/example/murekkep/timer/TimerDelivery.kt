package com.example.murekkep.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.murekkep.MainActivity
import com.example.murekkep.R

internal const val OPEN_TIMER = "com.example.murekkep.OPEN_TIMER"
internal const val TIMER_ALARM = "com.example.murekkep.timer.ALARM"
internal const val TIMER_TOKEN = "timer_token"
internal const val TIMER_ONGOING_ID = 710
private const val TIMER_FINISH_ID = 711
private const val STATUS_CHANNEL = "timer_status"

internal val TimerPhase.label: Int
    @StringRes get() = when (this) {
        TimerPhase.FOCUS -> R.string.timer_focus
        TimerPhase.SHORT_BREAK -> R.string.timer_short_break
        TimerPhase.LONG_BREAK -> R.string.timer_long_break
        TimerPhase.COUNTDOWN -> R.string.timer_countdown
    }

internal fun formatTimerDuration(remaining: Long): String {
    val seconds = ((remaining + 999) / 1000).coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds / 60 % 60).toString().padStart(2, '0')
    val tail = (seconds % 60).toString().padStart(2, '0')
    return if (hours > 0) "$hours:$minutes:$tail" else "$minutes:$tail"
}

internal fun notificationsAllowed(context: Context): Boolean =
    (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()

internal fun exactAlarmsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

internal class TimerDelivery(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(context)

    @SuppressLint("ScheduleExactAlarm")
    fun arm(session: TimerSession?) {
        val intent = Intent(context, TimerReceiver::class.java).setAction(TIMER_ALARM)
            .putExtra(TIMER_TOKEN, session?.token)
        val operation = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val deadline = session?.nextWake()
        if (deadline == null) {
            alarms.cancel(operation)
            return
        }
        val trigger = deadline.coerceAtLeast(SystemClock.elapsedRealtime() + 1)
        if (exactAlarmsAllowed(context)) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, operation)
                return
            } catch (_: SecurityException) {
                // User can revoke the special access between the check and scheduling.
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, operation)
    }

    fun startService(): Boolean = try {
        ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
        true
    } catch (_: IllegalStateException) {
        false
    } catch (_: SecurityException) {
        false
    }

    fun showStatus(session: TimerSession?) {
        if (session == null || session.status == TimerStatus.FINISHED) {
            notifications.cancel(TIMER_ONGOING_ID)
        } else {
            post(TIMER_ONGOING_ID, statusNotification(session))
        }
    }

    fun statusNotification(session: TimerSession?): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                STATUS_CHANNEL, context.getString(R.string.timer_status_channel), NotificationManager.IMPORTANCE_LOW
            ).apply { setSound(null, null) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val builder = base(STATUS_CHANNEL)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentTitle(context.getString(session?.phase?.label ?: R.string.nav_timer))
        when (session?.status) {
            TimerStatus.RUNNING -> {
                builder.setContentText(context.getString(R.string.timer_running))
                    .setWhen(System.currentTimeMillis() + session.remaining(SystemClock.elapsedRealtime()))
                    .setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
                addAction(builder, TimerOperation.PAUSE, session.token, R.string.timer_pause)
                addAction(builder, TimerOperation.STOP, session.token, R.string.timer_stop)
            }
            TimerStatus.PAUSED -> {
                builder.setContentText(context.getString(R.string.timer_paused_time, formatTimerDuration(session.pausedRemaining ?: 0)))
                addAction(builder, TimerOperation.RESUME, session.token, R.string.timer_resume)
                addAction(builder, TimerOperation.STOP, session.token, R.string.timer_stop)
            }
            else -> builder.setContentText(context.getString(R.string.timer_loading))
        }
        return builder.build()
    }

    fun signal(phase: TimerPhase, settings: TimerSettings) {
        if (!settings.finishAlert || !notificationsAllowed(context)) return
        val channel = "timer_alert_${settings.sound}_${settings.vibration}"
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val vibration = longArrayOf(0, 220, 120, 220)
        if (Build.VERSION.SDK_INT >= 26) {
            val notificationChannel = NotificationChannel(
                channel, context.getString(R.string.timer_alert_channel),
                if (settings.sound || settings.vibration) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW
            ).apply {
                setSound(
                    if (settings.sound) sound else null,
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build()
                )
                if (settings.vibration) vibrationPattern = vibration
                enableVibration(settings.vibration)
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(notificationChannel)
        }
        val builder = base(channel)
            .setContentTitle(context.getString(R.string.timer_alert_finish))
            .setContentText(context.getString(phase.label))
            .setAutoCancel(true)
        if (Build.VERSION.SDK_INT < 26) {
            builder.setPriority(if (settings.sound || settings.vibration) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            if (settings.sound) builder.setSound(sound)
            if (settings.vibration) builder.setVibrate(vibration)
        }
        post(TIMER_FINISH_ID, builder.build())
    }

    private fun base(channel: String): NotificationCompat.Builder {
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_TIMER)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val open = PendingIntent.getActivity(context, 1, intent, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
    }

    private fun addAction(builder: NotificationCompat.Builder, operation: TimerOperation, token: String, @StringRes label: Int) {
        val intent = Intent(context, TimerReceiver::class.java)
            .setAction("com.example.murekkep.timer.${operation.name}")
            .setData(android.net.Uri.parse("murekkep-timer://session/$token"))
            .putExtra(TIMER_TOKEN, token)
        val action = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        builder.addAction(0, context.getString(label), action)
    }

    private fun post(id: Int, notification: Notification) {
        if (notificationsAllowed(context)) {
            try {
                notifications.notify(id, notification)
            } catch (_: SecurityException) {
                // Notification permission can change while a timer is active.
            }
        }
    }
}
