package com.example.murekkep.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

internal data class SubjectSummary(
    val id: Int,
    val name: String,
    val colorKey: Int,
    val isDefault: Boolean,
    val isArchived: Boolean
)

internal data class SubjectDeleteImpact(val scheduleBlocks: Int, val studyRecords: Int)

@Dao
internal interface SubjectDao {
    @Insert
    suspend fun insert(subject: SubjectEntity): Long

    @Query("SELECT * FROM subjects ORDER BY id")
    suspend fun getAll(): List<SubjectEntity>

    @Query("SELECT id, name, colorKey, isDefault, isArchived FROM subjects ORDER BY id")
    fun observeSubjects(): Flow<List<SubjectSummary>>

    @Query("UPDATE subjects SET isArchived = :archived WHERE id = :id AND isDefault = 1")
    suspend fun setDefaultSubjectArchived(id: Int, archived: Boolean): Int

    @Query("UPDATE subjects SET isArchived = :archived WHERE id = :id AND isDefault = 0")
    suspend fun setCustomSubjectArchived(id: Int, archived: Boolean): Int

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM schedule_blocks WHERE subjectId = :id) AS scheduleBlocks,
            (SELECT COUNT(*) FROM study_records WHERE subjectId = :id) AS studyRecords
        """
    )
    suspend fun getDeleteImpact(id: Int): SubjectDeleteImpact

    @Query("DELETE FROM schedule_blocks WHERE subjectId = :id")
    suspend fun deleteScheduleBlocks(id: Int)

    @Query("DELETE FROM study_records WHERE subjectId = :id")
    suspend fun deleteStudyRecords(id: Int)

    @Query("DELETE FROM subjects WHERE id = :id AND isDefault = 0 AND isArchived = 1")
    suspend fun deleteArchivedCustomSubject(id: Int): Int

    @Query("SELECT name FROM subjects WHERE :excludedId IS NULL OR id != :excludedId")
    suspend fun getNames(excludedId: Int?): List<String>

    @Query("UPDATE subjects SET name = :name, colorKey = :colorKey WHERE id = :id AND isDefault = 0")
    suspend fun updateCustomSubject(id: Int, name: String, colorKey: Int): Int

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun findById(id: Int): SubjectEntity?
}
