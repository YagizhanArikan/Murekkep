package com.example.murekkep.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Entity(tableName = "reminder_history", primaryKeys = ["day", "key"])
internal data class ReminderHistory(val day: Long, val key: String, val motivational: Boolean)

@Dao
internal interface ReminderHistoryDao {
    @Query("SELECT * FROM reminder_history WHERE day = :day")
    suspend fun getDay(day: Long): List<ReminderHistory>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: ReminderHistory): Long

    @Query("DELETE FROM reminder_history WHERE day < :firstDay")
    suspend fun prune(firstDay: Long)
}
