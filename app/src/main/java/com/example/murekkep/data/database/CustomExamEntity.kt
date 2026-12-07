package com.example.murekkep.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_exams")
internal data class CustomExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val startsAt: Long
)
