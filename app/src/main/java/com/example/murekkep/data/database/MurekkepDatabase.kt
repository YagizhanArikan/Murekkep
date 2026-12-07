package com.example.murekkep.data.database

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SubjectEntity::class, ScheduleBlockEntity::class, StudyRecordEntity::class, CustomExamEntity::class, ReminderHistory::class],
    version = 4,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)]
)
internal abstract class MurekkepDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun studyRecordDao(): StudyRecordDao
    abstract fun reminderHistoryDao(): ReminderHistoryDao
    abstract fun customExamDao(): CustomExamDao

    companion object {
        fun build(context: Context, name: String): MurekkepDatabase =
            Room.databaseBuilder<MurekkepDatabase>(context.applicationContext, name)
                .addCallback(DefaultSubjectSeed)
                .build()
    }
}
