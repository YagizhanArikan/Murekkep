package com.example.murekkep.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
internal interface CustomExamDao {
    @Query("SELECT * FROM custom_exams ORDER BY startsAt, id")
    fun observeExams(): Flow<List<CustomExamEntity>>

    @Insert
    suspend fun insert(exam: CustomExamEntity)

    @Update
    suspend fun update(exam: CustomExamEntity): Int

    @Query("DELETE FROM custom_exams WHERE id = :id")
    suspend fun delete(id: Int): Int
}
