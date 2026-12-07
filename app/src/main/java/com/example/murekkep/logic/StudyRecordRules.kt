package com.example.murekkep.logic

import java.util.TimeZone

internal const val MILLIS_PER_DAY = 86_400_000L
internal const val RECORD_EDIT_WINDOW_MILLIS = 3 * 60 * 60 * 1000L
internal const val MAX_DAILY_STUDY_MINUTES = 1440

internal data class StudyRecordInput(
    val questionCount: String = "",
    val studyMinutes: String = "",
    val topic: String = "",
    val note: String = ""
)

internal data class StudyRecordValues(
    val questionCount: Int?,
    val studyMinutes: Int?,
    val topic: String?,
    val note: String?
)

internal enum class StudyRecordField { QUESTIONS, MINUTES, TOPIC, NOTE, MEASUREMENT }

internal sealed interface StudyRecordValidation {
    data class Invalid(val field: StudyRecordField) : StudyRecordValidation
    data class Valid(val values: StudyRecordValues) : StudyRecordValidation
}

internal fun validateStudyRecord(input: StudyRecordInput): StudyRecordValidation {
    val questions = input.questionCount.trim()
    val minutes = input.studyMinutes.trim()
    val questionCount = questions.toIntOrNull()
    val studyMinutes = minutes.toIntOrNull()
    val topic = input.topic.trim()
    val note = input.note.trim()
    val invalid = when {
        questions.isNotEmpty() && (questionCount == null || questionCount !in 1..9999) -> StudyRecordField.QUESTIONS
        minutes.isNotEmpty() && (studyMinutes == null || studyMinutes !in 1..MAX_DAILY_STUDY_MINUTES) -> StudyRecordField.MINUTES
        topic.codePointCount(0, topic.length) > 100 -> StudyRecordField.TOPIC
        note.codePointCount(0, note.length) > 500 -> StudyRecordField.NOTE
        questionCount == null && studyMinutes == null -> StudyRecordField.MEASUREMENT
        else -> null
    }
    return if (invalid != null) {
        StudyRecordValidation.Invalid(invalid)
    } else {
        StudyRecordValidation.Valid(StudyRecordValues(questionCount, studyMinutes, topic.ifEmpty { null }, note.ifEmpty { null }))
    }
}

internal fun localStudyDay(now: Long, zone: TimeZone = TimeZone.getDefault()): Long =
    Math.floorDiv(now + zone.getOffset(now), MILLIS_PER_DAY)

internal fun isStudyRecordEditable(createdAt: Long, now: Long): Boolean =
    createdAt in (now - RECORD_EDIT_WINDOW_MILLIS + 1)..now
