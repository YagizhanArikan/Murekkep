package com.example.murekkep.data.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.murekkep.data.repository.ScheduleRepository
import com.example.murekkep.data.repository.StatisticsRepository
import com.example.murekkep.data.repository.StudyRecordRepository
import com.example.murekkep.data.repository.SubjectRepository
import com.example.murekkep.logic.StudyRecordInput
import com.example.murekkep.logic.calculateWeek
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.logic.mondayOf
import com.example.murekkep.logic.weekdayIndex
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatisticsRepositoryTest {
    @Test
    fun observesProgramRecordAndSubjectChangesInAConsistentSnapshot() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder<MurekkepDatabase>(context).build()
        try {
            val now = 1_787_840_000_000L
            val day = localStudyDay(now)
            val monday = mondayOf(day)
            val repository = StatisticsRepository(database)
            database.subjectDao().insert(SubjectEntity(1, "Matematik", 1, false, false))
            val program = ScheduleRepository(database)
            val records = StudyRecordRepository(database) { now }
            val initial = repository.observeWeek(monday).first()
            assertTrue(initial.blocks.isEmpty() && initial.records.isEmpty())

            val active = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(5_000) {
                    repository.observeWeek(monday).first { it.blocks.size == 1 && it.records.size == 1 }
                }
            }
            program.save(ScheduleBlockEntity(subjectId = 1, dayOfWeek = weekdayIndex(day),
                startMinute = 540, endMinute = 600, questionTarget = 20, note = null))
            records.save(null, 1, StudyRecordInput("25", "40"))
            val scheduled = active.await()
            assertEquals(20L, calculateWeek(monday, day, scheduled.blocks, scheduled.records).credited.questions)

            val archived = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(5_000) {
                    repository.observeWeek(monday).first { it.blocks.isEmpty() && it.records.size == 1 }
                }
            }
            assertTrue(SubjectRepository(database).setCustomSubjectArchived(1, true))
            val updated = archived.await()
            val recalculated = calculateWeek(monday, day, updated.blocks, updated.records)
            assertEquals(0L, recalculated.credited.questions)
            assertEquals(25L, recalculated.actual.questions)
            assertEquals("Matematik", recalculated.days[weekdayIndex(day) - 1].unplanned.single().name)
        } finally {
            database.close()
        }
    }
}
