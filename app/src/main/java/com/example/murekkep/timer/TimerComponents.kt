package com.example.murekkep.timer

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.murekkep.MurekkepApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class TimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controller by lazy { (application as MurekkepApplication).container.timerController }
    private val delivery by lazy { TimerDelivery(this) }
    private var observer: Job? = null
    private var latestStartId = 0
    private val timeChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val session = controller.state.value?.session
            if (session?.status == TimerStatus.RUNNING) foreground(session)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(this, timeChanges, IntentFilter(Intent.ACTION_TIME_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        latestStartId = startId
        if (!foreground(controller.state.value?.session)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (observer == null) {
            observer = scope.launch {
                controller.state.combine(controller.issue) { snapshot, issue -> snapshot to issue }
                    .collect { (snapshot, issue) ->
                        if (snapshot == null) {
                            if (issue != null) stopTracking(keepNotification = false)
                            return@collect
                        }
                        when (val session = snapshot.session) {
                            null -> stopTracking(keepNotification = false)
                            else -> when (session.status) {
                                TimerStatus.RUNNING -> if (!foreground(session)) {
                                    stopTracking(keepNotification = true)
                                }
                                TimerStatus.PAUSED -> stopTracking(keepNotification = true)
                                TimerStatus.FINISHED -> stopTracking(keepNotification = false)
                            }
                        }
                    }
            }
        }
        return START_STICKY
    }

    private fun foreground(session: TimerSession?): Boolean = try {
        ServiceCompat.startForeground(
            this, TIMER_ONGOING_ID, delivery.statusNotification(session),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        )
        true
    } catch (_: IllegalStateException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun stopTracking(keepNotification: Boolean) {
        ServiceCompat.stopForeground(
            this, if (keepNotification) ServiceCompat.STOP_FOREGROUND_DETACH else ServiceCompat.STOP_FOREGROUND_REMOVE
        )
        stopSelf(latestStartId)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterReceiver(timeChanges)
        scope.cancel()
        super.onDestroy()
    }
}

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val token = intent.getStringExtra(TIMER_TOKEN) ?: return
        val operation = when (intent.action) {
            "com.example.murekkep.timer.PAUSE" -> TimerOperation.PAUSE
            "com.example.murekkep.timer.RESUME" -> TimerOperation.RESUME
            "com.example.murekkep.timer.STOP" -> TimerOperation.STOP
            else -> null
        }
        val alarm = intent.action == TIMER_ALARM
        if (!alarm && operation == null) return
        val result = goAsync()
        val app = context.applicationContext as MurekkepApplication
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                if (alarm) app.container.timerController.alarm(token)
                else if (operation != null) app.container.timerController.receive(operation, token)
            } finally {
                result.finish()
            }
        }
    }
}
