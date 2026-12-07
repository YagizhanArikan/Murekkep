package com.example.murekkep

import android.content.Context
import com.example.murekkep.data.exams.ExamRepository
import com.example.murekkep.timer.TimerController
import com.example.murekkep.data.database.MurekkepDatabase
import com.example.murekkep.data.preferences.ReminderPreferences
import com.example.murekkep.data.preferences.ProfilePreferences
import com.example.murekkep.data.preferences.ThemePreferences
import com.example.murekkep.data.repository.ScheduleRepository
import com.example.murekkep.data.repository.StatisticsRepository
import com.example.murekkep.data.repository.SubjectRepository
import com.example.murekkep.data.repository.StudyRecordRepository

internal class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val timerController: TimerController by lazy { TimerController(appContext) }

    val themePreferences = ThemePreferences(appContext)
    val reminderPreferences = ReminderPreferences(appContext)
    val profilePreferences = ProfilePreferences(appContext)

    val database: MurekkepDatabase by lazy {
        MurekkepDatabase.build(appContext, "murekkep.db")
    }

    val examRepository: ExamRepository by lazy { ExamRepository(appContext, database.customExamDao()) }

    val statisticsRepository: StatisticsRepository by lazy { StatisticsRepository(database) }

    val studyRecordRepository: StudyRecordRepository by lazy { StudyRecordRepository(database) }

    val scheduleRepository: ScheduleRepository by lazy { ScheduleRepository(database) }

    val subjectRepository: SubjectRepository by lazy {
        SubjectRepository(database)
    }
}
