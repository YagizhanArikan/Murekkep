package com.example.murekkep.data.database

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.edit
import androidx.room.withTransaction
import androidx.work.WorkManager
import com.example.murekkep.AppContainer
import com.example.murekkep.notification.PERIODIC
import com.example.murekkep.notification.LESSON_TAG
import com.example.murekkep.data.preferences.murekkepPreferencesDataStore
import com.example.murekkep.timer.TimerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun resetAllData(context: Context, container: AppContainer) = withContext(Dispatchers.IO) {
    val app = context.applicationContext
    container.reminderPreferences.update { it.copy(enabled = false) }
    val workManager = WorkManager.getInstance(app)
    workManager.cancelUniqueWork(PERIODIC).result.get()
    workManager.cancelAllWorkByTag(LESSON_TAG).result.get()
    container.timerController.clearForReset()
    app.stopService(Intent(app, TimerService::class.java))
    resetDatabase(container.database)
    app.getSystemService(NotificationManager::class.java).cancelAll()
    app.murekkepPreferencesDataStore.edit { it.clear() }
    Unit
}

internal suspend fun resetDatabase(database: MurekkepDatabase) {
    database.withTransaction {
        val connection = database.openHelper.writableDatabase
        connection.execSQL("DELETE FROM study_records")
        connection.execSQL("DELETE FROM schedule_blocks")
        connection.execSQL("DELETE FROM custom_exams")
        connection.execSQL("DELETE FROM reminder_history")
        connection.execSQL("DELETE FROM subjects")
        DefaultSubjectSeed.onCreate(connection)
    }
}
