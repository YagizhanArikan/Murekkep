package com.example.murekkep.data.repository

import androidx.room.withTransaction
import com.example.murekkep.data.database.MurekkepDatabase
import com.example.murekkep.data.database.ScheduleBlockEntity
import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.logic.ScheduleValidationError
import com.example.murekkep.logic.validateScheduleBlock

internal sealed interface ScheduleSaveResult {
    data object Saved : ScheduleSaveResult
    data object SubjectUnavailable : ScheduleSaveResult
    data object BlockUnavailable : ScheduleSaveResult
    data class Invalid(val error: ScheduleValidationError) : ScheduleSaveResult
    data class Overlap(val existing: ScheduledBlock) : ScheduleSaveResult
}

internal class ScheduleRepository(private val database: MurekkepDatabase) {
    private val scheduleDao = database.scheduleDao()
    private val subjectDao = database.subjectDao()

    val blocks = scheduleDao.observeBlocks()
    val subjects = subjectDao.observeSubjects()

    suspend fun save(block: ScheduleBlockEntity): ScheduleSaveResult {
        val invalid = validateScheduleBlock(block.dayOfWeek, block.startMinute, block.endMinute, block.questionTarget)
        if (invalid != null) return ScheduleSaveResult.Invalid(invalid)

        return database.withTransaction {
            val subject = subjectDao.findById(block.subjectId)
            if (subject == null || subject.isArchived) return@withTransaction ScheduleSaveResult.SubjectUnavailable

            val conflict = scheduleDao.findConflict(block.dayOfWeek, block.id, block.startMinute, block.endMinute)
            if (conflict != null) return@withTransaction ScheduleSaveResult.Overlap(conflict)

            if (block.id == 0) {
                scheduleDao.insert(block)
            } else if (scheduleDao.update(block) != 1) {
                return@withTransaction ScheduleSaveResult.BlockUnavailable
            }
            ScheduleSaveResult.Saved
        }
    }

    suspend fun delete(id: Int): Boolean = scheduleDao.delete(id) == 1
}
