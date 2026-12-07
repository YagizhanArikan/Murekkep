package com.example.murekkep.data.database

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

internal object DefaultSubjectSeed : RoomDatabase.Callback() {
    // These identifiers and palette keys are persisted and must remain stable.
    private val subjects = listOf(
        subject(id = 1, name = "Matematik", colorKey = 1),
        subject(id = 2, name = "Geometri", colorKey = 2),
        subject(id = 3, name = "Fizik", colorKey = 3),
        subject(id = 4, name = "Kimya", colorKey = 4),
        subject(id = 5, name = "Biyoloji", colorKey = 5),
        subject(id = 6, name = "Türkçe", colorKey = 6),
        subject(id = 7, name = "Edebiyat", colorKey = 7),
        subject(id = 8, name = "Paragraf", colorKey = 8),
        subject(id = 9, name = "Tarih", colorKey = 9),
        subject(id = 10, name = "Coğrafya", colorKey = 10),
        subject(id = 11, name = "İngilizce", colorKey = 11),
        subject(id = 12, name = "Felsefe", colorKey = 12)
    )

    fun hasColor(colorKey: Int): Boolean = subjects.any { it.colorKey == colorKey }

    override fun onCreate(db: SupportSQLiteDatabase) {
        for (subject in subjects) {
            db.execSQL(
                "INSERT INTO subjects (id, name, colorKey, isDefault, isArchived) VALUES (?, ?, ?, 1, 0)",
                arrayOf<Any>(subject.id, subject.name, subject.colorKey)
            )
        }
    }

    private fun subject(id: Int, name: String, colorKey: Int) = SubjectEntity(
        id = id,
        name = name,
        colorKey = colorKey,
        isDefault = true,
        isArchived = false
    )
}
