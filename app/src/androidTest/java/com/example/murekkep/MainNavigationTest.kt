package com.example.murekkep

import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.murekkep.data.database.ScheduleBlockEntity
import com.example.murekkep.data.database.StudyRecordEntity
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.data.preferences.educationLevelKey
import com.example.murekkep.data.preferences.murekkepPreferencesDataStore
import com.example.murekkep.data.preferences.nameStepCompletedKey
import com.example.murekkep.data.repository.RecordWriteResult
import com.example.murekkep.data.repository.ScheduleSaveResult
import com.example.murekkep.data.repository.SubjectSaveResult
import com.example.murekkep.logic.formatScheduleTime
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.logic.mondayOf
import com.example.murekkep.logic.weekdayIndex
import com.example.murekkep.logic.StudyRecordInput
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val preferences get() = InstrumentationRegistry.getInstrumentation()
        .targetContext.applicationContext.murekkepPreferencesDataStore
    private var previousNameStep: Boolean? = null
    private var previousEducation: String? = null

    @Before
    fun openAppPastOnboarding() {
        runBlocking {
            preferences.edit {
                previousNameStep = it[nameStepCompletedKey]
                it[nameStepCompletedKey] = true
                previousEducation = it[educationLevelKey]
                it[educationLevelKey] = EducationLevel.OTHER.key
            }
        }
        val homeTab = hasText("Ana Sayfa") and hasClickAction()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(homeTab).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @After
    fun restoreOnboardingState() {
        runBlocking {
            preferences.edit {
                val previous = previousNameStep
                if (previous == null) it.remove(nameStepCompletedKey)
                else it[nameStepCompletedKey] = previous
                val education = previousEducation
                if (education == null) it.remove(educationLevelKey)
                else it[educationLevelKey] = education
            }
        }
    }

    @Test
    fun opensHomeAndShowsTheHeadingForEachSelectedTab() {
        assertDestination("Ana Sayfa")

        val titles = listOf("Zaman", "Program", "Ana Sayfa", "Kayıtlar", "Sınavlar")
        val tabWidths = titles.map { title ->
            compose.onNode(hasText(title) and hasClickAction()).fetchSemanticsNode().boundsInRoot.width
        }
        assertTrue("Tab widths should match: $tabWidths", tabWidths.max() - tabWidths.min() <= 1f)

        for (title in titles) {
            compose.onNode(hasText(title) and hasClickAction()).performClick()
            assertDestination(title)
        }

        compose.activityRule.scenario.recreate()
        assertDestination("Sınavlar")

        compose.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        assertDestination("Ana Sayfa")
    }

    @Test
    fun opensSettingsFromEveryTabAndReturnsToTheSameTab() {
        for (title in listOf("Zaman", "Program", "Ana Sayfa", "Kayıtlar", "Sınavlar")) {
            val tab = hasText(title) and hasClickAction()
            compose.onNode(tab).performClick()
            compose.onNode(hasContentDescription("Ayarlar")).performClick()
            assertHeading("Ayarlar")
            compose.onNode(tab).assertDoesNotExist()

            if (title == "Sınavlar") {
                compose.activityRule.scenario.onActivity { activity ->
                    activity.onBackPressedDispatcher.onBackPressed()
                }
            } else {
                compose.onNode(hasContentDescription("Geri")).performClick()
            }
            assertDestination(title)
        }
    }

    @Test
    fun themeSelectionIsRetainedWhenLeavingSettingsAndRecreatingTheActivity() {
        val settings = hasContentDescription("Ayarlar")
        compose.onNode(settings).performClick()
        for (title in listOf("Sistem", "Koyu", "Açık", "Sistem", "Koyu")) {
            val option = compose.onNode(hasText(title) and hasClickAction())
            option.performClick()
            waitForSelectedTheme(title)
            if (title != "Sistem") {
                assertLightStatusBar(title == "Açık")
            }
        }

        compose.onNode(hasContentDescription("Geri")).performClick()
        compose.activityRule.scenario.recreate()
        assertDestination("Ana Sayfa")
        compose.onNode(settings).performClick()
        waitForSelectedTheme("Koyu")
        assertLightStatusBar(false)
    }

    @Test
    fun settingsShowsAllDefaultSubjectsAndReturnsToTheStartingTab() {
        compose.onNode(hasText("Program") and hasClickAction()).performClick()
        compose.onNode(hasContentDescription("Ayarlar")).performClick()
        compose.onNode(hasText("Açık") and hasClickAction()).performScrollTo().performClick()
        waitForSelectedTheme("Açık")
        compose.onNode(hasText("Dersler") and hasClickAction()).performScrollTo().performClick()
        assertHeading("Dersler")

        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText("Matematik")).fetchSemanticsNodes().isNotEmpty()
        }
        val subjects = listOf(
            "Matematik", "Geometri", "Fizik", "Kimya", "Biyoloji", "Türkçe",
            "Edebiyat", "Paragraf", "Tarih", "Coğrafya", "İngilizce", "Felsefe"
        )
        for ((index, name) in subjects.withIndex()) {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(name))
            compose.onNode(hasText(name)).assertIsDisplayed()
            compose.onNodeWithTag("subject-color-${index + 1}", useUnmergedTree = true)
                .assertIsDisplayed()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertSubjectColor(subjectId = 3, expectedArgb = 0xFF5BA8E0.toInt())
        }

        compose.onNode(hasContentDescription("Geri")).performClick()
        assertHeading("Ayarlar")
        compose.onNode(hasText("Koyu") and hasClickAction()).performScrollTo().performClick()
        waitForSelectedTheme("Koyu")
        compose.onNode(hasText("Dersler") and hasClickAction()).performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText("Matematik")).fetchSemanticsNodes().isNotEmpty()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertSubjectColor(subjectId = 3, expectedArgb = 0xFF405D73.toInt())
        }

        compose.onNode(hasContentDescription("Geri")).performClick()
        assertHeading("Ayarlar")
        compose.onNode(hasContentDescription("Geri")).performClick()
        assertDestination("Program")
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun assertSubjectColor(subjectId: Int, expectedArgb: Int) {
        val swatch = hasTestTag("subject-color-$subjectId")
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Fizik"))
        val pixels = compose.onNode(swatch, useUnmergedTree = true).captureToImage().toPixelMap()
        assertEquals(expectedArgb, pixels[pixels.width / 2, pixels.height / 2].toArgb())
    }

    @Test
    fun customSubjectCanBeEditedArchivedRestoredAndDeleted() {
        val name = "Ders ${UUID.randomUUID().toString().take(8)}"
        val updatedName = "$name güncel"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val app = context.applicationContext as MurekkepApplication
        try {
            compose.onNode(hasContentDescription("Ayarlar")).performClick()
            compose.onNode(hasText("Dersler") and hasClickAction()).performScrollTo().performClick()
            val add = hasText("Özel ders ekle") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(add).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(add).performClick()
            val input = compose.onNode(hasSetTextAction())
            input.performTextReplacement("FİZİK")
            compose.onNode(hasContentDescription("Mavi")).performScrollTo().performClick()
            compose.onNode(hasText("Kaydet") and hasClickAction()).performClick()
            val duplicate = hasText("Bu ders adı zaten kullanılıyor.")
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(duplicate).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(duplicate).assertIsDisplayed()

            input.performTextReplacement("  $name  ")
            compose.onNode(hasText("Kaydet") and hasClickAction()).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasText(name)).assertIsDisplayed()

            val id = runBlocking(Dispatchers.IO) {
                val database = app.container.database
                val subjectId = database.subjectDao().getAll().single { it.name == name }.id
                database.openHelper.writableDatabase.execSQL(
                    "INSERT INTO study_records (subjectId, studyDate, createdAt, questionCount) VALUES (?, 20700, 1780000000000, 10)",
                    arrayOf(subjectId)
                )
                subjectId
            }
            compose.onNode(hasTestTag("subject-edit-$id") and hasContentDescription("Düzenle"))
                .performClick()
            input.assertTextContains(name)
            compose.onNode(hasContentDescription("Mavi")).assertIsSelected()
            input.performTextReplacement(updatedName)
            compose.onNode(hasContentDescription("Lacivert")).performScrollTo().performClick()
            compose.onNode(hasText("Kaydet") and hasClickAction()).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText(updatedName) and !hasSetTextAction())
                    .fetchSemanticsNodes().isNotEmpty()
            }
            val edited = runBlocking(Dispatchers.IO) {
                app.container.database.subjectDao().findById(id)
            }
            assertEquals(updatedName, edited?.name)
            assertEquals(1, edited?.colorKey)

            val archiveAction = hasTestTag("subject-archive-$id")
            val archive = archiveAction and hasContentDescription("Arşivle")
            val restore = archiveAction and hasContentDescription("Geri yükle")
            compose.onNode(archive).performClick()
            compose.onNode(hasText("Arşivlemeyi onayla") and hasClickAction()).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(restore).fetchSemanticsNodes().isNotEmpty()
            }
            assertHeading("Arşivlenen özel dersler")
            compose.onNode(restore).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(archive).fetchSemanticsNodes().isNotEmpty()
            }
            assertHeading("Özel dersler")
            compose.onNode(hasText(updatedName)).assertIsDisplayed()

            compose.onNode(archive).performClick()
            compose.onNode(hasText("Arşivlemeyi onayla") and hasClickAction()).performClick()
            val delete = hasTestTag("subject-delete-$id") and hasContentDescription("Kalıcı sil")
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(delete).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(delete).performClick()
            val impactText = hasText("“$updatedName” dersi, 0 program bloğu ve 1 çalışma kaydı kalıcı olarak silinecek.")
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(impactText).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(impactText).assertIsDisplayed()
            compose.onNode(hasText("Vazgeç") and hasClickAction()).performClick()
            compose.onNode(delete).assertIsDisplayed()

            compose.onNode(delete).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(impactText).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasText("Sil") and hasClickAction()).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText(updatedName)).fetchSemanticsNodes().isEmpty()
            }
            compose.onNode(hasText("Fizik")).assertIsDisplayed()
        } finally {
            runBlocking(Dispatchers.IO) {
                val database = app.container.database
                val fixture = database.subjectDao().getAll().firstOrNull {
                    !it.isDefault && (it.name == name || it.name == updatedName)
                }
                if (fixture != null) {
                    database.subjectDao().deleteStudyRecords(fixture.id)
                    database.openHelper.writableDatabase.execSQL(
                        "DELETE FROM subjects WHERE id = ?",
                        arrayOf(fixture.id)
                    )
                }
            }
        }
    }

    @Test
    fun weeklyScheduleAddsEditsAndDeletesABlock() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
            .applicationContext as MurekkepApplication
        val container = app.container
        val subjectName = "Program ${UUID.randomUUID().toString().take(8)}"
        val repository = container.scheduleRepository
        val start = runBlocking {
            val monday = repository.blocks.first().filter { it.block.dayOfWeek == 1 }
            (0..1380 step 60).first { hour ->
                monday.none { it.block.startMinute < hour + 60 && it.block.endMinute > hour }
            }
        }
        assertEquals(SubjectSaveResult.SAVED, runBlocking {
            container.subjectRepository.addCustomSubject(subjectName, 3)
        })

        try {
            compose.onNode(hasText("Program") and hasClickAction()).performClick()
            compose.onNode(hasContentDescription("Pazartesi") and hasClickAction()).performClick()
            val add = hasContentDescription("Program bloğu ekle") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(add).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(add).performClick()
            compose.onNode(hasText(subjectName) and hasClickAction()).performScrollTo().performClick()
            selectZenTime("Başlangıç saati", start / 60)
            selectZenTime("Bitiş saati", start / 60 + 1)
            val save = compose.onNode(hasText("Kaydet") and hasClickAction())
            save.performClick()

            val time = "${formatScheduleTime(start)}–${formatScheduleTime(start + 60)}"
            val card = hasContentDescription("$subjectName, $time") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(card).performScrollTo().performClick()
            compose.onNode(hasText("20") and hasClickAction()).performScrollTo().performClick()
            save.performClick()

            val edited = hasContentDescription("$subjectName, $time · 20 soru") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(edited).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(edited).performScrollTo().performClick()
            compose.onNode(hasText("Program bloğunu sil") and hasClickAction()).assertIsDisplayed().performClick()
            val confirmDelete = hasText("Sil") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(confirmDelete).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(confirmDelete).performClick()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(edited).fetchSemanticsNodes().isEmpty() }
        } finally {
            runBlocking(Dispatchers.IO) {
                val dao = container.database.subjectDao()
                val fixture = dao.getAll().firstOrNull { !it.isDefault && it.name == subjectName }
                if (fixture != null) {
                    container.subjectRepository.setCustomSubjectArchived(fixture.id, true)
                    val impact = container.subjectRepository.getCustomSubjectDeleteImpact(fixture.id)
                    if (impact != null) container.subjectRepository.deleteCustomSubject(fixture.id, impact)
                }
            }
        }
    }

    @Test
    fun recordsSupportsEditingHistoryAndUndo() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
            .applicationContext as MurekkepApplication
        val container = app.container
        val subjectName = "Kayıt ${UUID.randomUUID().toString().take(8)}"
        assertEquals(SubjectSaveResult.SAVED, runBlocking {
            container.subjectRepository.addCustomSubject(subjectName, 1)
        })
        try {
            val now = System.currentTimeMillis()
            val fixture = runBlocking { container.database.subjectDao().getAll().first { it.name == subjectName } }
            runBlocking {
                container.database.studyRecordDao().insert(
                    StudyRecordEntity(subjectId = fixture.id, studyDate = localStudyDay(now) - 1,
                        createdAt = now - 86_400_000, questionCount = 15, studyMinutes = null,
                        topic = "Geçmiş çalışma", note = null)
                )
            }
            compose.onNode(hasText("Kayıtlar") and hasClickAction()).performClick()
            val add = hasContentDescription("Yeni kayıt") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(add).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(add).performClick()
            compose.onNode(hasText(subjectName) and hasClickAction()).performScrollTo().performClick()
            selectZenTime("Başlangıç saati", 8)
            selectZenTime("Bitiş saati", 9, 5)
            val questions = compose.onNode(hasText("Soru sayısı") and hasSetTextAction())
            questions.performScrollTo().performTextReplacement("42")
            compose.onNode(hasContentDescription("Vazgeç") and hasClickAction()).performClick()
            compose.onNode(hasText("Değişiklikler silinsin mi?")).assertIsDisplayed()
            compose.onNode(hasText("Düzenlemeye devam et") and hasClickAction()).performClick()
            val save = compose.onNode(hasText("Kaydet") and hasClickAction())
            save.performClick()
            val edit = hasContentDescription("$subjectName kaydını düzenle")
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(edit).fetchSemanticsNodes().isNotEmpty() }

            compose.onNode(hasContentDescription("Takvimi aç")).performClick()
            compose.onNode(hasText("Tarihi seç") and hasClickAction()).assertIsDisplayed()
            compose.onNode(hasText("Vazgeç") and hasClickAction()).performClick()
            compose.onNode(hasContentDescription("Önceki gün")).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText("Geçmiş çalışma")).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(add).assertDoesNotExist()
            compose.onNode(edit).assertDoesNotExist()
            val lock = hasContentDescription("Üç saatlik düzenleme süresi doldu.")
            assertTrue(compose.onAllNodes(lock).fetchSemanticsNodes().isNotEmpty())
            compose.onNode(hasContentDescription("Sonraki gün")).performClick()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(edit).fetchSemanticsNodes().isNotEmpty() }

            compose.onNode(edit).performScrollTo().performClick()
            questions.performScrollTo().performTextReplacement("43")
            save.performClick()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(hasText("43 soru", substring = true)).fetchSemanticsNodes().isNotEmpty() }
            val original = runBlocking {
                container.studyRecordRepository.observeDay(localStudyDay(System.currentTimeMillis()))
                    .first().single { it.subjectName == subjectName }.record
            }
            assertEquals(65, original.studyMinutes)
            val remove = hasContentDescription("$subjectName kaydını sil")
            compose.onNode(remove).performScrollTo().performClick()
            val undo = hasText("Geri al") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(undo).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(undo).performClick()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(remove).fetchSemanticsNodes().isNotEmpty() }
            assertEquals(original, runBlocking { container.database.studyRecordDao().get(original.id) })
            compose.onNode(remove).performScrollTo().performClick()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(undo).fetchSemanticsNodes().isNotEmpty() }
            compose.waitUntil(timeoutMillis = 7_000) { compose.onAllNodes(undo).fetchSemanticsNodes().isEmpty() }
            assertEquals(null, runBlocking { container.database.studyRecordDao().get(original.id) })
        } finally {
            runBlocking(Dispatchers.IO) {
                val dao = container.database.subjectDao()
                val fixture = dao.getAll().firstOrNull { !it.isDefault && it.name == subjectName }
                if (fixture != null) {
                    container.subjectRepository.setCustomSubjectArchived(fixture.id, true)
                    val impact = container.subjectRepository.getCustomSubjectDeleteImpact(fixture.id)
                    if (impact != null) container.subjectRepository.deleteCustomSubject(fixture.id, impact)
                }
            }
        }
    }

    @Test
    fun homeAndWeeklyStatisticsUseLiveProgramAndRecordData() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
            .applicationContext as MurekkepApplication
        val container = app.container
        val name = "İstatistik ${UUID.randomUUID().toString().take(8)}"
        assertEquals(SubjectSaveResult.SAVED, runBlocking { container.subjectRepository.addCustomSubject(name, 1) })
        val fixture = runBlocking { container.database.subjectDao().getAll().first { it.name == name } }

        try {
            val day = localStudyDay(System.currentTimeMillis())
            val monday = mondayOf(day)
            val weekday = weekdayIndex(day)
            val existing = runBlocking { container.statisticsRepository.observeWeek(monday).first().blocks }
                .filter { it.block.dayOfWeek == weekday }
            val minute = (0..1435 step 5).first { start ->
                existing.none { it.block.startMinute < start + 5 && it.block.endMinute > start }
            }
            assertEquals(ScheduleSaveResult.Saved, runBlocking {
                container.scheduleRepository.save(
                    ScheduleBlockEntity(subjectId = fixture.id, dayOfWeek = weekday, startMinute = minute,
                        endMinute = minute + 5, questionTarget = 10, note = null)
                )
            })
            assertEquals(RecordWriteResult.Saved, runBlocking {
                container.studyRecordRepository.save(null, fixture.id, StudyRecordInput("6"))
            })
            val subject = hasText(name) and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(subject).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(subject).performScrollTo().performClick()
            val initial = hasText("6 / 10 soru · 0 / 5 dk")
            compose.onNode(initial).assertIsDisplayed()
            val id = runBlocking {
                container.studyRecordRepository.observeDay(day).first().single { it.record.subjectId == fixture.id }.record.id
            }
            assertEquals(RecordWriteResult.Saved, runBlocking {
                container.studyRecordRepository.save(id, fixture.id, StudyRecordInput("12"))
            })
            val updated = hasText("12 / 10 soru · 0 / 5 dk")
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(updated).fetchSemanticsNodes().isNotEmpty() }

            val questionChart = hasText("Soru") and hasClickAction()
            compose.onNode(questionChart).performScrollTo().assertIsSelected()
            compose.onNode(hasText("Süre") and hasClickAction()).performClick().assertIsSelected()
            compose.onNode(hasText("Haftalık istatistikler")).performScrollTo().assertIsDisplayed()
            compose.onNode(hasText("Hafta toplamı", substring = true)).performScrollTo().assertIsDisplayed()
            compose.onNode(hasTestTag("home_greeting")).performScrollTo()
            assertDestination("Ana Sayfa")

            compose.onNode(hasContentDescription("Önceki gün")).performScrollTo().performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(hasText("Sıradaki")).fetchSemanticsNodes().isEmpty()
            }
            compose.onNode(hasContentDescription("Sonraki gün")).performScrollTo().performClick()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(subject).fetchSemanticsNodes().isNotEmpty() }
            if (compose.onAllNodes(updated).fetchSemanticsNodes().isEmpty()) compose.onNode(subject).performScrollTo().performClick()
            compose.onNode(updated).performScrollTo().assertIsDisplayed()
        } finally {
            runBlocking(Dispatchers.IO) {
                container.subjectRepository.setCustomSubjectArchived(fixture.id, true)
                val impact = container.subjectRepository.getCustomSubjectDeleteImpact(fixture.id)
                if (impact != null) container.subjectRepository.deleteCustomSubject(fixture.id, impact)
            }
        }
    }

    @Test
    fun reminderSettingsAreSharedWithProfileAndPersisted() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
            .applicationContext as MurekkepApplication
        val reminders = app.container.reminderPreferences
        val original = runBlocking { reminders.settings.first() }

        try {
            runBlocking { reminders.update { it.copy(enabled = false, leadMinutes = 15) } }
            compose.onNode(hasContentDescription("Ayarlar")).performClick()
            assertHeading("Ayarlar")
            val master = hasText("Çalışma hatırlatmaları") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(master).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(master).performScrollTo().performClick()
            val lead = hasText("Dersten önce") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(lead).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(lead).performScrollTo().performClick()
            compose.onNode(hasText("5 dakika") and hasClickAction()).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                runBlocking { reminders.settings.first().leadMinutes == 5 }
            }
            assertTrue(runBlocking { app.container.profilePreferences.setup.first().remindersEnabled })
            compose.activityRule.scenario.recreate()
            assertHeading("Ayarlar")
            compose.onNode(lead and hasText("5 dakika")).performScrollTo().assertIsDisplayed()
        } finally {
            runBlocking { reminders.update { original } }
        }
    }

    @Test
    fun customExamCanBeCreatedEditedAndDeleted() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
            .applicationContext as MurekkepApplication
        val dao = app.container.database.customExamDao()
        val name = "Deneme ${UUID.randomUUID().toString().take(8)}"
        val updatedName = "$name güncel"

        try {
            compose.onNode(hasText("Sınavlar") and hasClickAction()).performClick()
            val add = hasContentDescription("Özel sınav ekle") and hasClickAction()
            compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodes(add).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(add).performClick()
            val title = compose.onNode(hasText("Sınav adı") and hasSetTextAction())
            title.performTextReplacement(name)
            val date = com.example.murekkep.ui.components.formatStudyDate(localStudyDay(System.currentTimeMillis()))
            compose.onNode(hasText(date) and hasClickAction()).performClick()
            compose.onNode(hasText("Tarihi seç") and hasClickAction()).performClick()
            val time = compose.onNode(hasText("Saat (SS:DD)") and hasSetTextAction())
            time.performTextReplacement("24:00")
            val save = compose.onNode(hasText("Kaydet") and hasClickAction())
            save.performClick()
            compose.onNode(hasText("Cihazın saat dilimine uygun bir saat gir (ör. 10:15).")).performScrollTo().assertIsDisplayed()
            time.performScrollTo().performTextReplacement("10:15")
            save.performClick()
            compose.waitUntil("Özel sınav veritabanında görünmeli", 5_000) {
                runBlocking { dao.observeExams().first().any { it.name == name } }
            }
            compose.waitUntil("Ekleme penceresi kapanmalı", 5_000) {
                compose.onAllNodes(hasText("Kaydet") and hasClickAction()).fetchSemanticsNodes().isEmpty()
            }
            val original = runBlocking { dao.observeExams().first().single { it.name == name } }

            val edit = hasContentDescription("$name sınavını düzenle") and hasClickAction()
            val list = compose.onNode(hasScrollAction())
            list.performScrollToNode(edit)
            compose.onNode(edit).performClick()
            compose.onNode(hasText("Özel sınavı düzenle")).assertIsDisplayed()
            title.performTextReplacement(updatedName)
            title.assertTextContains(updatedName)
            save.assertIsDisplayed().performClick()
            compose.waitUntil("Özel sınav adı güncellenmeli", 5_000) {
                runBlocking { dao.observeExams().first().any { it.name == updatedName } }
            }
            compose.waitUntil("Düzenleme penceresi kapanmalı", 5_000) {
                compose.onAllNodes(hasText("Kaydet") and hasClickAction()).fetchSemanticsNodes().isEmpty()
            }
            val updated = runBlocking { dao.observeExams().first().single { it.name == updatedName } }
            assertEquals(original.copy(name = updatedName), updated)

            val remove = hasContentDescription("$updatedName sınavını sil") and hasClickAction()
            list.performScrollToNode(remove)
            compose.onNode(remove).performClick()
            compose.onNode(hasText("“$updatedName” takvimden silinecek.")).assertIsDisplayed()
            compose.onNode(hasText("Sil") and hasClickAction()).performClick()
            compose.waitUntil("Özel sınav silinmeli", 5_000) {
                runBlocking { dao.observeExams().first().none { it.id == original.id } }
            }
        } finally {
            runBlocking {
                for (exam in dao.observeExams().first().filter { it.name == name || it.name == updatedName }) {
                    dao.delete(exam.id)
                }
            }
        }
    }

    private fun waitForSelectedTheme(title: String) {
        val option = compose.onNode(hasText(title) and hasClickAction())
        compose.waitUntil(timeoutMillis = 5_000) {
            option.fetchSemanticsNode().config[SemanticsProperties.Selected]
        }
    }

    private fun assertLightStatusBar(expected: Boolean) {
        compose.activityRule.scenario.onActivity { activity ->
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            assertEquals(expected, controller.isAppearanceLightStatusBars)
        }
    }

    private fun selectZenTime(label: String, hour: Int, minute: Int = 0) {
        compose.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithTag("zen_hours").performScrollToIndex(hour)
        if (hour < 24) compose.onNodeWithTag("zen_minutes").performScrollToIndex(minute / 5)
        compose.onNode(hasText("Tamam") and hasClickAction()).performClick()
    }

    private fun assertDestination(title: String) {
        compose.onNode(hasText(title) and hasClickAction()).assertIsSelected()
        if (title == "Ana Sayfa") {
            compose.onNode(hasTestTag("home_greeting") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertIsDisplayed()
        } else {
            assertHeading(title)
        }
    }

    private fun assertHeading(title: String) {
        compose.onNode(
            hasText(title) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        ).assertIsDisplayed()
    }
}


