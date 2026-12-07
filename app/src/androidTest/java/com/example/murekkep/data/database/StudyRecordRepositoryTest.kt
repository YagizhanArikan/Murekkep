package com.example.murekkep.data.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.murekkep.data.repository.RecordWriteResult
import com.example.murekkep.data.repository.StudyRecordRepository
import com.example.murekkep.data.repository.SubjectRepository
import com.example.murekkep.logic.RECORD_EDIT_WINDOW_MILLIS
import com.example.murekkep.logic.StudyRecordInput
import com.example.murekkep.logic.localStudyDay
import java.util.Calendar
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyRecordRepositoryTest {
    private lateinit var database: MurekkepDatabase
    private lateinit var repository: StudyRecordRepository
    private var now = 1_787_840_000_000L
    private val subject = SubjectEntity(1, "Matematik", 1, false, false)

    @Before
    fun setUp() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder<MurekkepDatabase>(context).build()
        database.subjectDao().insert(subject)
        repository = StudyRecordRepository(database) { now }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun editsDoNotExtendWindowAndSubtractOldMinutes() = runBlocking {
        assertEquals(RecordWriteResult.Saved, repository.save(null, subject.id, StudyRecordInput(studyMinutes = "900")))
        val original = repository.observeDay(localStudyDay(now)).first().single().record
        assertEquals(RecordWriteResult.Saved, repository.save(null, subject.id, StudyRecordInput(studyMinutes = "540")))
        now += RECORD_EDIT_WINDOW_MILLIS - 1
        assertEquals(RecordWriteResult.DailyLimit, repository.save(original.id, subject.id, StudyRecordInput(studyMinutes = "901")))
        assertEquals(RecordWriteResult.Saved, repository.save(original.id, subject.id, StudyRecordInput(studyMinutes = "900", topic = "İntegral")))
        val updated = database.studyRecordDao().get(original.id)
        assertEquals(original.copy(topic = "İntegral"), updated)
        now++
        assertEquals(RecordWriteResult.Locked, repository.save(original.id, subject.id, StudyRecordInput("32")))
        assertEquals(updated, repository.delete(original.id))
    }

    @Test
    fun validatesUndoAgainstLaterWritesAndRestoresOriginalIdentity() = runBlocking {
        assertEquals(RecordWriteResult.Saved, repository.save(null, subject.id, StudyRecordInput(studyMinutes = "900")))
        val original = repository.observeDay(localStudyDay(now)).first().single().record
        assertEquals(original, repository.delete(original.id))
        assertEquals(RecordWriteResult.Saved, repository.save(null, subject.id, StudyRecordInput(studyMinutes = "600")))
        val newer = repository.observeDay(localStudyDay(now)).first().single().record
        assertEquals(RecordWriteResult.DailyLimit, repository.restore(original))
        assertNull(database.studyRecordDao().get(original.id))

        repository.delete(newer.id)
        assertTrue(SubjectRepository(database).setCustomSubjectArchived(subject.id, true))
        assertEquals(RecordWriteResult.Saved, repository.restore(original))
        assertEquals(original, database.studyRecordDao().get(original.id))
        assertEquals(RecordWriteResult.RecordUnavailable, repository.restore(original))

        repository.delete(original.id)
        val subjects = SubjectRepository(database)
        val impact = requireNotNull(subjects.getCustomSubjectDeleteImpact(subject.id))
        subjects.deleteCustomSubject(subject.id, impact)
        assertEquals(RecordWriteResult.SubjectUnavailable, repository.restore(original))
    }

    @Test
    fun assignsDateAtSaveAndSerializesConcurrentDurationWrites() = runBlocking {
        val midnight = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        now = midnight - 1
        assertEquals(RecordWriteResult.Saved, repository.save(null, subject.id, StudyRecordInput("10")))
        val yesterday = localStudyDay(now)
        now = midnight
        val first = async { repository.save(null, subject.id, StudyRecordInput(studyMinutes = "800")) }
        val second = async { repository.save(null, subject.id, StudyRecordInput(studyMinutes = "800")) }
        val outcomes = listOf(first.await(), second.await())
        assertTrue(outcomes.contains(RecordWriteResult.Saved))
        assertTrue(outcomes.contains(RecordWriteResult.DailyLimit))
        assertEquals(1, repository.observeDay(yesterday).first().size)
        assertEquals(800, repository.observeDay(localStudyDay(now)).first().single().record.studyMinutes)
    }
}
