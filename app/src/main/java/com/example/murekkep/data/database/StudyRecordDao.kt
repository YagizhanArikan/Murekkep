package com.example.murekkep.data.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

internal data class StudyRecordEntry(
    @Embedded val record: StudyRecordEntity,
    val subjectName: String,
    val subjectColorKey: Int
)

@Dao
internal interface StudyRecordDao {
    @Query(
        """
        SELECT r.*, s.name AS subjectName, s.colorKey AS subjectColorKey
        FROM study_records r JOIN subjects s ON r.subjectId = s.id
        WHERE r.studyDate = :day
        ORDER BY r.createdAt DESC, r.id DESC
        """
    )
    fun observeDay(day: Long): Flow<List<StudyRecordEntry>>

    @Query(
        """
        SELECT r.*, s.name AS subjectName, s.colorKey AS subjectColorKey
        FROM study_records r JOIN subjects s ON r.subjectId = s.id
        WHERE r.studyDate BETWEEN :firstDay AND :lastDay
        ORDER BY r.studyDate, r.createdAt, r.id
        """
    )
    suspend fun getBetween(firstDay: Long, lastDay: Long): List<StudyRecordEntry>

    @Query("SELECT * FROM study_records WHERE id = :id")
    suspend fun get(id: Int): StudyRecordEntity?

    @Query("SELECT COALESCE(SUM(studyMinutes), 0) FROM study_records WHERE studyDate = :day AND id != :excludedId")
    suspend fun totalMinutes(day: Long, excludedId: Int = 0): Long

    @Insert
    suspend fun insert(record: StudyRecordEntity)

    @Update
    suspend fun update(record: StudyRecordEntity): Int

    @Query("DELETE FROM study_records")
    suspend fun deleteAll()

    @Query("DELETE FROM study_records WHERE id = :id")
    suspend fun delete(id: Int): Int
}
