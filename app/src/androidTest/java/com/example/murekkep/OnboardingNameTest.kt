package com.example.murekkep

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.data.preferences.ProfileSetupPreferences
import com.example.murekkep.data.preferences.ThemeMode
import com.example.murekkep.data.preferences.displayNameKey
import com.example.murekkep.data.preferences.educationLevelKey
import com.example.murekkep.data.preferences.murekkepPreferencesDataStore
import com.example.murekkep.data.preferences.nameStepCompletedKey
import com.example.murekkep.data.preferences.onboardingPreferencesPendingKey
import com.example.murekkep.data.preferences.remindersEnabledKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingNameTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app get() = InstrumentationRegistry.getInstrumentation()
        .targetContext.applicationContext as MurekkepApplication
    private var previousCompleted: Boolean? = null
    private var previousName: String? = null
    private var previousEducation: String? = null
    private var previousPending: Boolean? = null
    private var previousReminders: Boolean? = null
    private var previousTheme = ThemeMode.SYSTEM

    @Before
    fun prepareFirstLaunch() {
        runBlocking {
            previousTheme = app.container.themePreferences.themeMode.first()
            app.murekkepPreferencesDataStore.edit { preferences ->
                previousCompleted = preferences[nameStepCompletedKey]
                previousName = preferences[displayNameKey]
                preferences.remove(nameStepCompletedKey)
                preferences.remove(displayNameKey)
                previousEducation = preferences[educationLevelKey]
                preferences.remove(educationLevelKey)
                previousPending = preferences.remove(onboardingPreferencesPendingKey)
                previousReminders = preferences.remove(remindersEnabledKey)
            }
        }
        waitForText("Sana nasıl hitap edelim?")
    }

    @After
    fun restoreProfile() {
        runBlocking {
            app.murekkepPreferencesDataStore.edit { preferences ->
                val completed = previousCompleted
                val name = previousName
                if (completed == null) preferences.remove(nameStepCompletedKey)
                else preferences[nameStepCompletedKey] = completed
                if (name == null) preferences.remove(displayNameKey)
                else preferences[displayNameKey] = name
                val education = previousEducation
                if (education == null) preferences.remove(educationLevelKey)
                else preferences[educationLevelKey] = education
                val pending = previousPending
                if (pending == null) preferences.remove(onboardingPreferencesPendingKey)
                else preferences[onboardingPreferencesPendingKey] = pending
                val reminders = previousReminders
                if (reminders == null) preferences.remove(remindersEnabledKey)
                else preferences[remindersEnabledKey] = reminders
            }
            app.container.themePreferences.setThemeMode(previousTheme)
        }
    }

    @Test
    fun nameAndGradeAreSavedAndSetupDoesNotReappear() {
        val nameField = compose.onNode(hasSetTextAction())
        val next = compose.onNode(hasText("Devam et") and hasClickAction())

        nameField.performTextReplacement("a".repeat(41))
        next.performClick()
        compose.onNode(hasText("Hitap adı 1–40 karakter olmalı.")).assertIsDisplayed()

        val turkishName = "İşıl ÇAĞRI ÜŞEN ÖĞÜT"
        nameField.performTextReplacement("")
        nameField.performTextInput("  $turkishName  ")
        next.performClick()
        waitForText("Eğitim durumun nedir?")
        assertProfile(ProfileSetupPreferences(true, turkishName, null))
        compose.onNode(hasText("Devam et") and hasClickAction()).assertIsNotEnabled()
        val dateBeforeOpening = todayInTurkish()
        selectEducation("5. sınıf")
        waitForText("Tercihlerini seç")
        assertProfile(ProfileSetupPreferences(true, turkishName, EducationLevel.GRADE_5, preferencesPending = true))
        compose.activityRule.scenario.recreate()
        waitForText("Tercihlerini seç")
        compose.onNode(hasText("Koyu") and hasClickAction()).performClick().assertIsSelected()
        compose.onNode(hasText("Çalışma hatırlatmaları") and hasClickAction()).performClick()
        finishSetup()
        waitForText("Merhaba, $turkishName.")
        compose.onNode(hasText("Merhaba, $turkishName.")).assertIsDisplayed()
        compose.onNode(hasText(dateBeforeOpening) or hasText(todayInTurkish())).assertIsDisplayed()
        assertProfile(ProfileSetupPreferences(true, turkishName, EducationLevel.GRADE_5, remindersEnabled = true))
        assertEquals(ThemeMode.DARK, runBlocking { app.container.themePreferences.themeMode.first() })

        compose.activityRule.scenario.close()
        val reopened = ActivityScenario.launch(MainActivity::class.java)
        try {
            waitForText("Merhaba, $turkishName.")
            compose.onNode(hasText("Sana nasıl hitap edelim?")).assertDoesNotExist()
            compose.onNode(hasText("Eğitim durumun nedir?")).assertDoesNotExist()
            compose.onNode(hasText("Tercihlerini seç")).assertDoesNotExist()
        } finally {
            reopened.close()
        }
    }

    @Test
    fun skippingNameStillAllowsChoosingOtherEducation() {
        compose.onNode(hasText("Atla") and hasClickAction()).performClick()
        waitForText("Eğitim durumun nedir?")
        compose.onNode(hasText("Diğer eğitim durumları")).performScrollTo().assertIsDisplayed()
        selectEducation("Diğer")
        finishSetup()
        waitForText("Merhaba.")
        compose.onNode(hasText("Merhaba.")).assertIsDisplayed()
        assertProfile(ProfileSetupPreferences(true, null, EducationLevel.OTHER))
    }

    @Test
    fun existingNameStepOpensEducationDirectly() {
        runBlocking {
            app.container.profilePreferences.completeNameStep("Deniz")
        }
        waitForText("Eğitim durumun nedir?")
        compose.onNode(hasText("Sana nasıl hitap edelim?")).assertDoesNotExist()
        selectEducation("Üniversite")
        finishSetup()
        waitForText("Ana Sayfa")
        assertProfile(ProfileSetupPreferences(true, "Deniz", EducationLevel.UNIVERSITY))
    }

    @Test
    fun profileCanBeUpdatedFromSettings() {
        compose.onNode(hasText("Atla") and hasClickAction()).performClick()
        waitForText("Eğitim durumun nedir?")
        selectEducation("5. sınıf")
        finishSetup()
        waitForText("Merhaba.")

        compose.onNode(hasContentDescription("Ayarlar")).performClick()
        compose.onNode(hasText("Hitap ismi") and hasClickAction()).performClick()
        val profileDialog = hasAnyAncestor(isDialog())
        val turkishName = "Çağrı Şükrü Özçelik"
        compose.onNode(hasSetTextAction()).performTextInput("  $turkishName  ")
        compose.onNode(hasText("5. sınıf") and hasClickAction() and profileDialog).performScrollTo().performClick()
        compose.onNode(hasText("6. sınıf") and hasClickAction()).performScrollTo().performClick()
        compose.onNode(hasText("Çalışma hatırlatmaları") and hasClickAction() and profileDialog).performScrollTo().performClick()
        compose.onNode(hasText("Kaydet") and hasClickAction()).performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText("Kaydet") and hasClickAction()).fetchSemanticsNodes().isEmpty()
        }
        assertProfile(ProfileSetupPreferences(true, turkishName, EducationLevel.GRADE_6, remindersEnabled = true))
        compose.onNode(hasContentDescription("Geri")).performClick()
        waitForText("Merhaba, $turkishName.")
    }

    private fun finishSetup() {
        waitForText("Tercihlerini seç")
        compose.onNode(hasText("Başla") and hasClickAction()).performScrollTo().performClick()
    }

    private fun selectEducation(label: String) {
        val option = compose.onNode(hasText(label) and hasClickAction())
        option.performScrollTo().performClick()
        option.assertIsSelected()
        compose.onNode(hasText("Devam et") and hasClickAction()).performClick()
    }

    private fun assertProfile(expected: ProfileSetupPreferences) {
        assertEquals(expected, runBlocking { app.container.profilePreferences.setup.first() })
    }

    private fun todayInTurkish(): String =
        SimpleDateFormat("d MMMM, EEE", Locale.forLanguageTag("tr-TR")).format(Date())

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
