package com.example.murekkep.data.exams

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.logic.ExamType
import com.example.murekkep.logic.orderOfficialExams
import com.example.murekkep.logic.parseExamDay
import com.example.murekkep.logic.parseOfficialStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExamCatalogTest {
    @Test
    fun packagedCatalogContainsAllSupportedTypesAndDoesNotInventStartTimes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val raw = context.assets.open("exam_dates.json").bufferedReader().use { it.readText() }
        val catalog = parseCatalog(raw)
        assertEquals(ExamType.entries.toSet(), catalog.exams.map { it.type }.toSet())
        assertEquals(catalog.exams.size, catalog.exams.distinctBy { it.id }.size)
        assertEquals(parseExamDay("2027-06-13"), catalog.exams.single { it.id == "lgs-2027" }.publishedDay)
        assertNull(catalog.exams.single { it.id == "lgs-2027" }.startsAt)
        assertEquals(parseExamDay("2027-03-28"), catalog.exams.single { it.id == "yds-2027-1" }.publishedDay)
        assertEquals(
            parseOfficialStart("2026-06-21T15:45:00+03:00"),
            catalog.exams.single { it.id == "ydt-2026" }.startsAt
        )
        val now = requireNotNull(parseOfficialStart("2026-12-06T12:00:00+03:00"))
        val agenda = orderOfficialExams(catalog.exams, EducationLevel.GRADE_8, now)
        assertEquals("msu-2027", agenda.next?.id)
        assertEquals("lgs-2027", agenda.upcoming.first().id)
        assertTrue(agenda.undated.any { it.type == ExamType.KPSS_ORTAOGRETIM })
        assertTrue(agenda.finished.any { it.id == "kpss-onlisans-2026" })
    }
}
