package com.example.murekkep.data.repository

import androidx.room.withTransaction
import com.example.murekkep.data.database.MurekkepDatabase
import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.data.database.StudyRecordEntry
import kotlinx.coroutines.flow.map

internal data class StatisticsSnapshot(val blocks: List<ScheduledBlock>, val records: List<StudyRecordEntry>)

internal class StatisticsRepository(private val database: MurekkepDatabase) {
    fun observeWeek(firstDay: Long) =
        database.invalidationTracker.createFlow("schedule_blocks", "study_records", "subjects")
            .map {
                database.withTransaction {
                    StatisticsSnapshot(
                        database.scheduleDao().getActiveBlocks(),
                        database.studyRecordDao().getBetween(firstDay, firstDay + 6)
                    )
                }
            }
}
