package com.example.murekkep.data.database

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.murekkep.MainActivity
import com.example.murekkep.MurekkepApplication
import com.example.murekkep.data.repository.SubjectDeleteResult
import com.example.murekkep.data.repository.SubjectRepository
import com.example.murekkep.data.repository.SubjectSaveResult
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MurekkepDatabaseTest {
    @Test
    fun recreatedActivityUsesTheSameApplicationDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val app = context.applicationContext as MurekkepApplication
        val database = app.container.database
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            scenario.recreate()
            scenario.onActivity { activity ->
                val activityApp = activity.application as MurekkepApplication
                assertSame(app.container, activityApp.container)
                assertSame(database, activityApp.container.database)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun newDatabaseSeedsDefaultSubjectsOnceAndKeepsArchiveState() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "subjects-seed-test-${UUID.randomUUID()}.db"
        val expectedNames = listOf(
            "Matematik", "Geometri", "Fizik", "Kimya", "Biyoloji", "Türkçe",
            "Edebiyat", "Paragraf", "Tarih", "Coğrafya", "İngilizce", "Felsefe"
        )

        try {
            val database = MurekkepDatabase.build(context, databaseName)
            val firstSubjects = try {
                val subjects = database.subjectDao().getAll()
                assertEquals(expectedNames, subjects.map { it.name })
                assertEquals((1..12).toList(), subjects.map { it.id })
                assertEquals((1..12).toList(), subjects.map { it.colorKey })
                assertTrue(subjects.all { it.isDefault && !it.isArchived })

                withContext(Dispatchers.IO) {
                    database.openHelper.writableDatabase.execSQL(
                        "UPDATE subjects SET isArchived = 1 WHERE id = ?",
                        arrayOf(1)
                    )
                }
                subjects
            } finally {
                database.close()
            }

            val reopened = MurekkepDatabase.build(context, databaseName)
            try {
                val expected = firstSubjects.map { subject ->
                    if (subject.id == 1) subject.copy(isArchived = true) else subject
                }
                assertEquals(expected, reopened.subjectDao().getAll())
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun customSubjectNamesAreValidatedAndDuplicateWritesAreSerialized() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "subject-add-test-${UUID.randomUUID()}.db"
        val database = MurekkepDatabase.build(context, databaseName)
        val repository = SubjectRepository(database)

        try {
            assertEquals(SubjectSaveResult.INVALID_NAME, repository.addCustomSubject("   ", 1))
            assertEquals(SubjectSaveResult.INVALID_NAME, repository.addCustomSubject("a".repeat(41), 1))
            assertEquals(SubjectSaveResult.INVALID_COLOR, repository.addCustomSubject("Astronomi", null))
            assertEquals(SubjectSaveResult.INVALID_COLOR, repository.addCustomSubject("Astronomi", 999))
            assertEquals(SubjectSaveResult.DUPLICATE_NAME, repository.addCustomSubject("  FİZİK  ", 1))
            assertEquals(SubjectSaveResult.SAVED, repository.addCustomSubject("  Astronomi  ", 7))

            val results = listOf("IŞIK", "ışık").map { name ->
                async { repository.addCustomSubject(name, 3) }
            }.awaitAll()
            assertEquals(1, results.count { it == SubjectSaveResult.SAVED })
            assertEquals(1, results.count { it == SubjectSaveResult.DUPLICATE_NAME })

            val customSubjects = database.subjectDao().getAll().filterNot { it.isDefault }
            assertEquals(2, customSubjects.size)
            val astronomy = customSubjects.first { it.name == "Astronomi" }
            assertEquals(7, astronomy.colorKey)
            assertTrue(!astronomy.isArchived)
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun customSubjectCanBeArchivedAndRestoredWithoutChangingItsIdentity() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "subject-archive-test-${UUID.randomUUID()}.db"
        val database = MurekkepDatabase.build(context, databaseName)
        val repository = SubjectRepository(database)

        try {
            assertEquals(SubjectSaveResult.SAVED, repository.addCustomSubject("Astronomi", 7))
            val subject = database.subjectDao().getAll().single { !it.isDefault }
            insertStudyRecord(database, subject.id)
            insertScheduleBlock(database, subject.id)

            assertTrue(repository.setCustomSubjectArchived(subject.id, true))
            assertEquals(SubjectDeleteImpact(0, 1), repository.getCustomSubjectDeleteImpact(subject.id))
            assertEquals(subject.copy(isArchived = true), database.subjectDao().findById(subject.id))
            assertEquals(
                SubjectSaveResult.DUPLICATE_NAME,
                repository.addCustomSubject(" ASTRONOMİ ", 3)
            )

            val defaultSubject = database.subjectDao().getAll().first { it.isDefault }
            assertFalse(repository.setCustomSubjectArchived(defaultSubject.id, true))
            assertEquals(defaultSubject, database.subjectDao().findById(defaultSubject.id))

            assertTrue(repository.setCustomSubjectArchived(subject.id, false))
            assertEquals(subject, database.subjectDao().findById(subject.id))
            assertEquals(SubjectDeleteImpact(0, 1), database.subjectDao().getDeleteImpact(subject.id))
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun permanentDeletionRechecksCountsAndRollsBackOnFailure() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "subject-delete-test-${UUID.randomUUID()}.db"
        val database = MurekkepDatabase.build(context, databaseName)
        val repository = SubjectRepository(database)
        val dao = database.subjectDao()

        try {
            assertEquals(SubjectSaveResult.SAVED, repository.addCustomSubject("Astronomi", 7))
            val subject = dao.getAll().single { !it.isDefault }
            val ready = dao.getAll().first { it.isDefault }
            val empty = SubjectDeleteImpact(0, 0)
            assertEquals(SubjectDeleteResult.Unavailable, repository.deleteCustomSubject(subject.id, empty))
            assertEquals(SubjectDeleteResult.Unavailable, repository.deleteCustomSubject(ready.id, empty))
            assertTrue(repository.setCustomSubjectArchived(subject.id, true))

            val originalImpact = requireNotNull(repository.getCustomSubjectDeleteImpact(subject.id))
            insertStudyRecord(database, subject.id)
            insertScheduleBlock(database, subject.id)
            insertStudyRecord(database, ready.id)
            val updatedImpact = SubjectDeleteImpact(1, 1)

            assertEquals(
                SubjectDeleteResult.ImpactChanged(updatedImpact),
                repository.deleteCustomSubject(subject.id, originalImpact)
            )
            assertEquals(updatedImpact, dao.getDeleteImpact(subject.id))

            withContext(Dispatchers.IO) {
                database.openHelper.writableDatabase.execSQL(
                    """
                    CREATE TRIGGER block_subject_delete BEFORE DELETE ON subjects
                    BEGIN SELECT RAISE(ABORT, 'test rollback'); END
                    """.trimIndent()
                )
            }
            try {
                repository.deleteCustomSubject(subject.id, updatedImpact)
                fail("The trigger should reject deletion")
            } catch (_: SQLiteConstraintException) {
                assertEquals(subject.copy(isArchived = true), dao.findById(subject.id))
                assertEquals(updatedImpact, dao.getDeleteImpact(subject.id))
            }
            withContext(Dispatchers.IO) {
                database.openHelper.writableDatabase.execSQL("DROP TRIGGER block_subject_delete")
            }

            assertEquals(SubjectDeleteResult.Deleted, repository.deleteCustomSubject(subject.id, updatedImpact))
            assertNull(dao.findById(subject.id))
            assertEquals(empty, dao.getDeleteImpact(subject.id))
            assertEquals(SubjectDeleteImpact(0, 1), dao.getDeleteImpact(ready.id))
            assertEquals(ready, dao.findById(ready.id))
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun defaultSubjectCanBeDeactivatedWithoutLosingRecords() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "default-subject-test-${UUID.randomUUID()}.db"
        val database = MurekkepDatabase.build(context, name)
        try {
            val dao = database.subjectDao()
            val subject = dao.getAll().first()
            val repository = SubjectRepository(database)
            insertScheduleBlock(database, subject.id)
            insertStudyRecord(database, subject.id)

            assertTrue(repository.setDefaultSubjectArchived(subject.id, true))
            assertEquals(subject.copy(isArchived = true), dao.findById(subject.id))
            assertEquals(SubjectDeleteImpact(0, 1), dao.getDeleteImpact(subject.id))
            assertEquals(SubjectDeleteResult.Unavailable, repository.deleteCustomSubject(subject.id, SubjectDeleteImpact(0, 1)))
            assertTrue(repository.setDefaultSubjectArchived(subject.id, false))
            assertEquals(subject, dao.findById(subject.id))
            assertEquals(SubjectDeleteImpact(0, 1), dao.getDeleteImpact(subject.id))
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }

    private suspend fun insertStudyRecord(database: MurekkepDatabase, subjectId: Int) {
        withContext(Dispatchers.IO) {
            database.openHelper.writableDatabase.execSQL(
                "INSERT INTO study_records (subjectId, studyDate, createdAt, questionCount) VALUES (?, 20700, 1780000000000, 10)",
                arrayOf(subjectId)
            )
        }
    }

    private suspend fun insertScheduleBlock(database: MurekkepDatabase, subjectId: Int) {
        withContext(Dispatchers.IO) {
            database.openHelper.writableDatabase.execSQL(
                "INSERT INTO schedule_blocks (subjectId, dayOfWeek, startMinute, endMinute) VALUES (?, 1, 540, 600)",
                arrayOf(subjectId)
            )
        }
    }

    @Test
    fun editingCustomSubjectPreservesIdentityArchiveStateAndRelations() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "subject-edit-test-${UUID.randomUUID()}.db"
        val database = MurekkepDatabase.build(context, databaseName)
        val repository = SubjectRepository(database)
        val dao = database.subjectDao()

        try {
            assertEquals(SubjectSaveResult.SAVED, repository.addCustomSubject("Astronomi", 7))
            val subject = dao.getAll().single { !it.isDefault }
            val ready = dao.getAll().first { it.isDefault }
            insertScheduleBlock(database, subject.id)
            insertStudyRecord(database, subject.id)

            assertEquals(SubjectSaveResult.DUPLICATE_NAME, repository.editCustomSubject(subject.id, "FİZİK", 3))
            assertEquals(SubjectSaveResult.UNAVAILABLE, repository.editCustomSubject(ready.id, "Test", 3))
            assertEquals(SubjectSaveResult.INVALID_COLOR, repository.editCustomSubject(subject.id, "Astronomi", 999))
            assertEquals(SubjectSaveResult.SAVED, repository.editCustomSubject(subject.id, "  ASTRONOMİ  ", 3))
            assertEquals(subject.copy(name = "ASTRONOMİ", colorKey = 3), dao.findById(subject.id))
            assertEquals(SubjectDeleteImpact(1, 1), dao.getDeleteImpact(subject.id))
            assertEquals(ready, dao.findById(ready.id))

            assertTrue(repository.setCustomSubjectArchived(subject.id, true))
            assertEquals(SubjectSaveResult.SAVED, repository.editCustomSubject(subject.id, "Uzay", 2))
            assertEquals(
                subject.copy(name = "Uzay", colorKey = 2, isArchived = true),
                dao.findById(subject.id)
            )
            assertEquals(SubjectDeleteImpact(0, 1), dao.getDeleteImpact(subject.id))
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun subjectsAreRestoredWhenTheDatabaseIsReopened() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "subjects-test-${UUID.randomUUID()}.db"
        val defaultSubject = SubjectEntity(
            id = 1,
            name = "Türkçe",
            colorKey = 2,
            isDefault = true,
            isArchived = false
        )
        val customSubject = SubjectEntity(
            name = "İngilizce Konuşma",
            colorKey = 3,
            isDefault = false,
            isArchived = true
        )

        try {
            val database = Room.databaseBuilder<MurekkepDatabase>(context, databaseName).build()
            val generatedId = try {
                val dao = database.subjectDao()
                assertEquals(defaultSubject.id.toLong(), dao.insert(defaultSubject))
                val id = dao.insert(customSubject)
                assertTrue(id > defaultSubject.id)
                id.toInt()
            } finally {
                database.close()
            }

            val reopened = Room.databaseBuilder<MurekkepDatabase>(context, databaseName).build()
            try {
                val dao = reopened.subjectDao()
                assertEquals(defaultSubject, dao.findById(defaultSubject.id))
                assertEquals(customSubject.copy(id = generatedId), dao.findById(generatedId))
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}
