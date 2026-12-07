package com.example.murekkep.data.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.murekkep.data.repository.ScheduleRepository
import com.example.murekkep.data.repository.ScheduleSaveResult
import com.example.murekkep.data.repository.SubjectRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScheduleRepositoryTest {
    private lateinit var database: MurekkepDatabase
    private lateinit var repository: ScheduleRepository
    private val math = SubjectEntity(1, "Matematik", 1, true, false)
    private val physics = SubjectEntity(2, "Fizik", 3, false, false)

    @Before
    fun setUp() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder<MurekkepDatabase>(context).build()
        database.subjectDao().insert(math)
        database.subjectDao().insert(physics)
        repository = ScheduleRepository(database)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun permitsAdjacentAndDifferentDayBlocksButRejectsOverlappingBlocks() = runBlocking {
        val first = ScheduleBlockEntity(subjectId = math.id, dayOfWeek = 1, startMinute = 540,
            endMinute = 600, questionTarget = null, note = null)
        assertEquals(ScheduleSaveResult.Saved, repository.save(first))
        assertEquals(ScheduleSaveResult.Saved, repository.save(first.copy(dayOfWeek = 2)))
        assertEquals(ScheduleSaveResult.Saved, repository.save(first.copy(startMinute = 600, endMinute = 630)))

        val saved = repository.blocks.first().first { it.block.dayOfWeek == 1 }
        val conflict = repository.save(first.copy(subjectId = physics.id, startMinute = 550, endMinute = 570))
        assertEquals(ScheduleSaveResult.Overlap(saved), conflict)
        assertEquals(ScheduleSaveResult.Saved, repository.save(saved.block.copy(note = "Tekrar")))
        assertEquals("Tekrar", repository.blocks.first().first { it.block.id == saved.block.id }.block.note)
        assertTrue(repository.delete(saved.block.id))
        assertEquals(2, repository.blocks.first().size)
    }

    @Test
    fun serializesConflictingSavesAndRejectsArchivedSubjects() = runBlocking {
        val block = ScheduleBlockEntity(subjectId = physics.id, dayOfWeek = 3, startMinute = 1435,
            endMinute = 1440, questionTarget = 1, note = null)
        val first = async { repository.save(block) }
        val second = async { repository.save(block) }
        val results = listOf(first.await(), second.await())
        assertEquals(1, results.count { it == ScheduleSaveResult.Saved })
        assertEquals(1, results.count { it is ScheduleSaveResult.Overlap })

        assertTrue(SubjectRepository(database).setCustomSubjectArchived(physics.id, true))
        assertTrue(repository.blocks.first().isEmpty())
        assertEquals(ScheduleSaveResult.SubjectUnavailable, repository.save(block))
    }
}
