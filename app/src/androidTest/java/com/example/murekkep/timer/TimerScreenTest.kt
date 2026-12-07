package com.example.murekkep.timer

import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.murekkep.ui.theme.MurekkepTheme
import com.example.murekkep.ui.timer.TimerScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimerScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun switchesIdleModeAndControlsOneActiveTimer() {
        val state = mutableStateOf(TimerSnapshot())
        val circular = mutableStateOf(true)
        compose.setContent {
            MurekkepTheme {
                TimerScreen(
                    state.value, null, true, true, {}, {},
                    onMode = { state.value = state.value.copy(mode = it) },
                    onOperation = { state.value = applyTimerOperation(state.value, it, SystemClock.elapsedRealtime(), it.name) },
                    onStart = {
                        state.value = applyTimerOperation(
                            state.value.copy(settings = it), TimerOperation.START, SystemClock.elapsedRealtime(), "start"
                        )
                    },
                    onSave = {}, onRetry = {}, circular = circular.value
                )
            }
        }
        compose.onNode(hasText("Geri sayım") and hasClickAction()).performClick()
        compose.onNode(hasText("Başlat") and hasClickAction()).performClick()
        compose.runOnIdle { circular.value = false }
        compose.onNode(hasText("Sayaç çalışıyor")).assertIsDisplayed()
        compose.onNode(hasText("Pomodoro") and hasClickAction()).assertIsNotEnabled()
        compose.onNode(hasText("Duraklat") and hasClickAction()).performClick()
        compose.onNode(hasText("Duraklatıldı")).assertIsDisplayed()
        compose.onNode(hasText("Devam et") and hasClickAction()).performClick()
        compose.onNode(hasText("Sayaç çalışıyor")).assertIsDisplayed()
        compose.onNode(hasContentDescription("Sonlandır") and hasClickAction()).performClick()
        compose.onNode(hasText("Başlamaya hazır")).assertIsDisplayed()
    }
}
