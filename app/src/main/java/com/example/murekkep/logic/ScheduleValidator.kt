package com.example.murekkep.logic

internal const val MINUTES_PER_HOUR = 60
internal const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
internal const val SCHEDULE_MINUTE_STEP = 5

internal enum class ScheduleValidationError { DAY, TIME, QUESTION_TARGET }

internal fun validateScheduleBlock(
    day: Int,
    start: Int,
    end: Int,
    questionTarget: Int?
): ScheduleValidationError? = when {
    day !in 1..7 -> ScheduleValidationError.DAY
    start !in 0 until MINUTES_PER_DAY || end !in 1..MINUTES_PER_DAY || start >= end ||
        start % SCHEDULE_MINUTE_STEP != 0 || end % SCHEDULE_MINUTE_STEP != 0 -> ScheduleValidationError.TIME
    questionTarget != null && questionTarget !in 1..9999 -> ScheduleValidationError.QUESTION_TARGET
    else -> null
}

internal fun parseScheduleTime(text: String): Int? {
    val parts = text.trim().split(':')
    if (parts.size != 2 || parts[0].length !in 1..2 || parts[1].length != 2) return null
    if (parts.any { part -> part.any { it !in '0'..'9' } }) return null
    val hours = parts[0].toIntOrNull() ?: return null
    val minutes = parts[1].toIntOrNull() ?: return null
    if (hours !in 0..24 || minutes !in 0..59 || (hours == 24 && minutes != 0)) return null
    return hours * MINUTES_PER_HOUR + minutes
}

internal fun formatScheduleTime(minute: Int): String {
    val hours = (minute / MINUTES_PER_HOUR).toString().padStart(2, '0')
    val minutes = (minute % MINUTES_PER_HOUR).toString().padStart(2, '0')
    return "$hours:$minutes"
}
