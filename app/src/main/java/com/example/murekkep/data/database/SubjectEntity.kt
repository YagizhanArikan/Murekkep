package com.example.murekkep.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
internal data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val colorKey: Int,
    val isDefault: Boolean,
    val isArchived: Boolean
)
