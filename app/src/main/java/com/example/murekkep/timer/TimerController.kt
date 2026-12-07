package com.example.murekkep.timer

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.example.murekkep.R
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class TimerController(context: Context) {
    private val prefs = TimerPreferences(context.applicationContext)
    private val delivery = TimerDelivery(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutex = Mutex()
    private var localWake: Job? = null
    private val mutableState = MutableStateFlow<TimerSnapshot?>(null)
    val state = mutableState.asStateFlow()
    private val mutableIssue = MutableStateFlow<Int?>(null)
    val issue = mutableIssue.asStateFlow()

    init {
        refresh()
    }

    suspend fun clearForReset() = mutex.withLock {
        val empty = TimerSnapshot()
        prefs.save(empty)
        mutableState.value = empty
        mutableIssue.value = null
        localWake?.cancel()
        delivery.arm(null)
        delivery.showStatus(null)
    }

    fun refresh(foreground: Boolean = false) {
        scope.launch { update(ensureDelivery = true, foreground = foreground) }
    }

    fun perform(operation: TimerOperation) {
        scope.launch { receive(operation, null) }
    }

    suspend fun receive(operation: TimerOperation, token: String?) {
        val foreground = when (operation) {
            TimerOperation.START, TimerOperation.RESUME, TimerOperation.NEXT -> true
            TimerOperation.PAUSE, TimerOperation.STOP -> false
        }
        update(token, foreground = foreground) { state, now, revision ->
            applyTimerOperation(state, operation, now, revision)
        }
    }

    suspend fun alarm(token: String) {
        update(token, ensureDelivery = true)
    }

    fun startWithSettings(settings: TimerSettings) {
        scope.launch {
            update(foreground = true) { state, now, revision ->
                if (!state.active && settings.valid()) {
                    applyTimerOperation(state.copy(settings = settings), TimerOperation.START, now, revision)
                } else state
            }
        }
    }

    fun selectMode(mode: TimerMode) {
        scope.launch {
            update { state, _, _ ->
                if (!state.active && state.mode != mode) state.copy(mode = mode, session = null) else state
            }
        }
    }

    fun setAlertPreferences(sound: Boolean? = null, vibration: Boolean? = null) {
        scope.launch {
            update { state, _, _ ->
                state.copy(settings = state.settings.copy(
                    sound = sound ?: state.settings.sound,
                    vibration = vibration ?: state.settings.vibration
                ))
            }
        }
    }

    fun saveSettings(settings: TimerSettings) {
        scope.launch {
            update { state, _, _ ->
                if (!state.active && settings.valid()) state.copy(settings = settings) else state
            }
        }
    }

    private suspend fun update(
        expected: String? = null,
        ensureDelivery: Boolean = false,
        foreground: Boolean = false,
        reduce: (TimerSnapshot, Long, String) -> TimerSnapshot = { state, _, _ -> state }
    ) = mutex.withLock {
        val previous = mutableState.value
        try {
            val current = previous ?: prefs.load()
            val now = SystemClock.elapsedRealtime()
            val revision = UUID.randomUUID().toString()
            val tick = advanceTimer(current, now, revision)
            val accepts = expected == null || expected == tick.snapshot.session?.token
            val updated = if (accepts) reduce(tick.snapshot, now, revision) else tick.snapshot
            if (updated != current) prefs.save(updated)

            if (previous == null || previous != updated || ensureDelivery && accepts) {
                mutableState.value = updated
                delivery.arm(updated.session)
                delivery.showStatus(updated.session)
                scheduleLocalWake(updated.session)
            }
            if (tick.signal != null && tick.signalPhase != null) {
                delivery.signal(tick.signalPhase, current.settings)
            }
            val shouldStart = foreground && accepts && updated.session?.status == TimerStatus.RUNNING
            val started = !shouldStart || delivery.startService()
            mutableIssue.value = if (started) null else R.string.timer_background_start_error
        } catch (error: IOException) {
            Log.e("TimerController", "Could not read or save the timer", error)
            mutableIssue.value = R.string.timer_storage_error
            if (previous?.session?.nextWake()?.let { it <= SystemClock.elapsedRealtime() } == true) {
                scheduleLocalWake(previous.session, minDelay = 2_000)
            }
        }
    }

    private fun scheduleLocalWake(session: TimerSession?, minDelay: Long = 1) {
        localWake?.cancel()
        val deadline = session?.nextWake() ?: return
        localWake = scope.launch {
            delay((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(minDelay))
            update(ensureDelivery = true)
        }
    }
}
