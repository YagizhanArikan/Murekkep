package com.example.murekkep

import android.app.Application
import com.example.murekkep.notification.configureReminderWork
import com.example.murekkep.notification.scheduleLessonChecks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MurekkepApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            container.reminderPreferences.settings.map { it.enabled }.distinctUntilChanged().collectLatest { enabled ->
                configureReminderWork(this@MurekkepApplication, enabled)
                if (enabled) {
                    combine(container.reminderPreferences.settings, container.database.scheduleDao().observeBlocks()) { settings, blocks ->
                        settings to blocks
                    }.collect { (settings, blocks) ->
                        scheduleLessonChecks(this@MurekkepApplication, settings, blocks, System.currentTimeMillis())
                    }
                }
            }
        }
    }

    internal fun recordAppOpened() {
        applicationScope.launch { container.reminderPreferences.markOpened(System.currentTimeMillis()) }
    }

    internal val container: AppContainer by lazy { AppContainer(this) }
}
