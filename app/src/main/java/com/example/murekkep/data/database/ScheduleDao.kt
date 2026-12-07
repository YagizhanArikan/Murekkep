package com.example.murekkep.data.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

internal data class ScheduledBlock(
    @Embedded val block: ScheduleBlockEntity,
    val subjectName: String,
    val subjectColorKey: Int
)

private const val ACTIVE_SCHEDULE = """
    SELECT b.*, s.name AS subjectName, s.colorKey AS subjectColorKey
    FROM schedule_blocks b JOIN subjects s ON b.subjectId = s.id
    WHERE s.isArchived = 0
    ORDER BY b.startMinute, b.id
"""

@Dao
internal interface ScheduleDao {
    @Query(ACTIVE_SCHEDULE)
    fun observeBlocks(): Flow<List<ScheduledBlock>>

    @Query(ACTIVE_SCHEDULE)
    suspend fun getActiveBlocks(): List<ScheduledBlock>

    @Query(
        """
        SELECT b.*, s.name AS subjectName, s.colorKey AS subjectColorKey
        FROM schedule_blocks b JOIN subjects s ON b.subjectId = s.id
        WHERE b.dayOfWeek = :day AND b.id != :id AND b.startMinute < :end AND b.endMinute > :start
        ORDER BY b.startMinute, b.id
        LIMIT 1
        """
    )
    suspend fun findConflict(day: Int, id: Int, start: Int, end: Int): ScheduledBlock?

    @Insert
    suspend fun insert(block: ScheduleBlockEntity)

    @Update
    suspend fun update(block: ScheduleBlockEntity): Int

    @Query("DELETE FROM schedule_blocks WHERE id = :id")
    suspend fun delete(id: Int): Int
}
