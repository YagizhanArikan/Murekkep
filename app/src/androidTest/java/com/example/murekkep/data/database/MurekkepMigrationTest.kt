package com.example.murekkep.data.database

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MurekkepMigrationTest {
    @Test
    fun migrationFromOneToFourKeepsSubjectsAndEnforcesBothForeignKeys() = runBlocking<Unit> {
        verifyMigration(1, seed = { legacy ->
            legacy.execSQL("INSERT INTO subjects (id, name, colorKey, isDefault, isArchived) VALUES (24, 'Astronomi', 7, 0, 1)")
        }) { migrated ->
            assertEquals(listOf(SubjectEntity(24, "Astronomi", 7, false, true)), migrated.subjectDao().getAll())
            assertEquals(SubjectDeleteImpact(0, 0), migrated.subjectDao().getDeleteImpact(24))
            withContext(Dispatchers.IO) {
                val db = migrated.openHelper.writableDatabase
                assertEquals(4, db.version)
                assertThrows(SQLiteConstraintException::class.java) {
                    db.execSQL(
                        "INSERT INTO schedule_blocks (subjectId, dayOfWeek, startMinute, endMinute) VALUES (999, 1, 540, 600)"
                    )
                }
                assertThrows(SQLiteConstraintException::class.java) {
                    db.execSQL(
                        "INSERT INTO study_records (subjectId, studyDate, createdAt, questionCount) VALUES (999, 20700, 1780000000000, 10)"
                    )
                }
            }
        }
    }

    @Test
    fun migrationFromTwoKeepsExistingDataAndEnablesCustomExams() = runBlocking<Unit> {
        verifyMigration(2, seed = { legacy ->
            legacy.execSQL("INSERT INTO subjects (id, name, colorKey, isDefault, isArchived) VALUES (1, 'Matematik', 1, 1, 0)")
            legacy.execSQL("INSERT INTO schedule_blocks (id, subjectId, dayOfWeek, startMinute, endMinute, questionTarget) VALUES (5, 1, 1, 540, 600, 15)")
            legacy.execSQL("INSERT INTO study_records (id, subjectId, studyDate, createdAt, questionCount) VALUES (9, 1, 20700, 1780000000000, 10)")
        }) { migrated ->
            assertEquals("Matematik", migrated.subjectDao().getAll().single().name)
            assertEquals(15, migrated.scheduleDao().getActiveBlocks().single().block.questionTarget)
            assertEquals(10, migrated.studyRecordDao().get(9)?.questionCount)
            val dao = migrated.customExamDao()
            assertEquals(emptyList<CustomExamEntity>(), dao.observeExams().first())
            dao.insert(CustomExamEntity(name = "Deneme", startsAt = 1_780_000_000_000))
            assertEquals("Deneme", dao.observeExams().first().single().name)
        }
    }

    @Test
    fun migrationFromThreeKeepsCustomExamsAndDeduplicatesReminderHistory() = runBlocking<Unit> {
        verifyMigration(3, seed = { legacy ->
            legacy.execSQL("INSERT INTO custom_exams (id, name, startsAt) VALUES (7, 'Deneme', 1780000000000)")
        }) { migrated ->
            assertEquals("Deneme", migrated.customExamDao().observeExams().first().single().name)
            val dao = migrated.reminderHistoryDao()
            val entry = ReminderHistory(20_700, "lesson-20700-5", false)
            dao.insert(entry)
            assertEquals(-1L, dao.insert(entry))
            assertEquals(listOf(entry), dao.getDay(20_700))
            dao.prune(20_701)
            assertEquals(emptyList<ReminderHistory>(), dao.getDay(20_700))
        }
    }

    @Test
    fun resetOptionsOnlyChangeTheSelectedData() = runBlocking<Unit> {
        verifyMigration(4, seed = { legacy ->
            legacy.execSQL("INSERT INTO subjects (id, name, colorKey, isDefault, isArchived) VALUES (30, 'Astronomi', 7, 0, 0)")
            legacy.execSQL("INSERT INTO schedule_blocks (subjectId, dayOfWeek, startMinute, endMinute) VALUES (30, 1, 540, 600)")
            legacy.execSQL("INSERT INTO study_records (subjectId, studyDate, createdAt, questionCount) VALUES (30, 20700, 1780000000000, 10)")
            legacy.execSQL("INSERT INTO custom_exams (name, startsAt) VALUES ('Deneme', 1780000000000)")
        }) { database ->
            database.studyRecordDao().deleteAll()
            assertEquals(0, database.studyRecordDao().getBetween(20_700, 20_700).size)
            assertEquals("Astronomi", database.subjectDao().getAll().single().name)
            assertEquals(1, database.scheduleDao().getActiveBlocks().size)
            assertEquals(1, database.customExamDao().observeExams().first().size)

            database.reminderHistoryDao().insert(ReminderHistory(20_700, "missing", true))
            resetDatabase(database)
            assertEquals(12, database.subjectDao().getAll().count { it.isDefault && !it.isArchived })
            assertEquals(12, database.subjectDao().getAll().size)
            assertEquals(0, database.scheduleDao().getActiveBlocks().size)
            assertEquals(0, database.customExamDao().observeExams().first().size)
            assertEquals(0, database.reminderHistoryDao().getDay(20_700).size)
        }
    }

    private suspend fun verifyMigration(
        version: Int,
        seed: (SQLiteDatabase) -> Unit,
        check: suspend (MurekkepDatabase) -> Unit
    ) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val name = "migration-test-${UUID.randomUUID()}.db"
        val schemaPath = "${MurekkepDatabase::class.java.name}/$version.json"
        val schema = instrumentation.context.assets.open(schemaPath).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
        try {
            withContext(Dispatchers.IO) {
                val file = context.getDatabasePath(name)
                file.parentFile?.mkdirs()
                SQLiteDatabase.openOrCreateDatabase(file, null).use { legacy ->
                    val entities = schema.getJSONArray("entities")
                    for (index in 0 until entities.length()) {
                        val entity = entities.getJSONObject(index)
                        val table = entity.getString("tableName")
                        legacy.execSQL(entity.getString("createSql").replace("${'$'}{TABLE_NAME}", table))
                        val indices = entity.optJSONArray("indices")
                        for (idx in 0 until (indices?.length() ?: 0)) {
                            legacy.execSQL(requireNotNull(indices).getJSONObject(idx).getString("createSql").replace("${'$'}{TABLE_NAME}", table))
                        }
                    }
                    val setup = schema.getJSONArray("setupQueries")
                    for (index in 0 until setup.length()) legacy.execSQL(setup.getString(index))
                    seed(legacy)
                    legacy.version = version
                }
            }
            val migrated = MurekkepDatabase.build(context, name)
            try {
                check(migrated)
            } finally {
                migrated.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
