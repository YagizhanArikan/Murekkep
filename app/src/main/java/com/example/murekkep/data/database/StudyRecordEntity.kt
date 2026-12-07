package com.example.murekkep.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_records",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("subjectId"), Index("studyDate")]
)
internal data class StudyRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val subjectId: Int,
    val studyDate: Long, // Local calendar date as epoch day.
    val createdAt: Long, // Instant as epoch milliseconds.
    val questionCount: Int?,
    val studyMinutes: Int?,
    val topic: String?,
    val note: String?
)
