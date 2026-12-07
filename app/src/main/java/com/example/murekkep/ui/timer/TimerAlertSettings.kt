package com.example.murekkep.ui.timer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.murekkep.R
import com.example.murekkep.timer.TimerController
import com.example.murekkep.ui.components.PaperPanel

@Composable
internal fun TimerAlertSettings(controller: TimerController) {
    val snapshot by controller.state.collectAsStateWithLifecycle()
    val settings = snapshot?.settings ?: return
    PaperPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp)) {
            TimerToggle(R.string.timer_sound, settings.sound, true) { controller.setAlertPreferences(sound = it) }
            TimerToggle(R.string.timer_vibration, settings.vibration, true) { controller.setAlertPreferences(vibration = it) }
        }
    }
}
