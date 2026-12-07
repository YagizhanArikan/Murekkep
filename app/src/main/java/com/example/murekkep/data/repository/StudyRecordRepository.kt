package com.example.murekkep.data.repository

import androidx.room.withTransaction
import com.example.murekkep.data.database.MurekkepDatabase
import com.example.murekkep.data.database.StudyRecordEntity
import com.example.murekkep.logic.MAX_DAILY_STUDY_MINUTES
import com.example.murekkep.logic.StudyRecordField
import com.example.murekkep.logic.StudyRecordInput
import com.example.murekkep.logic.StudyRecordValidation
import com.example.murekkep.logic.isStudyRecordEditable
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.logic.validateStudyRecord

internal sealed interface RecordWriteResult {
    data object Saved : RecordWriteResult
    data object SubjectUnavailable : RecordWriteResult
    data object RecordUnavailable : RecordWriteResult
    data object Locked : RecordWriteResult
    data object DailyLimit : RecordWriteResult
    data class Invalid(val field: StudyRecordField) : RecordWriteResult
}

internal class StudyRecordRepository(
    private val database: MurekkepDatabase,
    private val nowMillis: () -> Long = System::currentTimeMillis
) {
    private val records = database.studyRecordDao()
    private val subjectDao = database.subjectDao()

    val subjects = subjectDao.observeSubjects()
    fun observeDay(day: Long) = records.observeDay(day)

    suspend fun save(id: Int?, subjectId: Int, input: StudyRecordInput): RecordWriteResult {
        val validation = validateStudyRecord(input)
        if (validation is StudyRecordValidation.Invalid) return RecordWriteResult.Invalid(validation.field)
        val values = (validation as StudyRecordValidation.Valid).values
        return database.withTransaction {
            val now = nowMillis()
            val previous = if (id == null) null else records.get(id) ?: return@withTransaction RecordWriteResult.RecordUnavailable
            if (previous != null && !isStudyRecordEditable(previous.createdAt, now)) return@withTransaction RecordWriteResult.Locked
            val subject = subjectDao.findById(subjectId)
            if (subject == null || subject.isArchived) return@withTransaction RecordWriteResult.SubjectUnavailable

            val day = previous?.studyDate ?: localStudyDay(now)
            if (exceedsDailyLimit(day, previous?.id ?: 0, values.studyMinutes)) return@withTransaction RecordWriteResult.DailyLimit

            val record = StudyRecordEntity(
                id = previous?.id ?: 0,
                subjectId = subjectId, studyDate = day, createdAt = previous?.createdAt ?: now,
                questionCount = values.questionCount, studyMinutes = values.studyMinutes,
                topic = values.topic, note = values.note
            )
            if (previous == null) records.insert(record)
            else if (records.update(record) != 1) return@withTransaction RecordWriteResult.RecordUnavailable
            RecordWriteResult.Saved
        }
    }

    suspend fun delete(id: Int): StudyRecordEntity? = database.withTransaction {
        val record = records.get(id) ?: return@withTransaction null
        if (records.delete(id) == 1) record else null
    }

    suspend fun restore(record: StudyRecordEntity): RecordWriteResult = database.withTransaction {
        if (subjectDao.findById(record.subjectId) == null) return@withTransaction RecordWriteResult.SubjectUnavailable
        if (records.get(record.id) != null) return@withTransaction RecordWriteResult.RecordUnavailable
        if (exceedsDailyLimit(record.studyDate, 0, record.studyMinutes)) return@withTransaction RecordWriteResult.DailyLimit
        records.insert(record)
        RecordWriteResult.Saved
    }

    private suspend fun exceedsDailyLimit(day: Long, excludedId: Int, minutes: Int?): Boolean =
        records.totalMinutes(day, excludedId) + (minutes ?: 0) > MAX_DAILY_STUDY_MINUTES
}
