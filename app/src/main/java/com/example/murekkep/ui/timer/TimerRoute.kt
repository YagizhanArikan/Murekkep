package com.example.murekkep.ui.timer

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.murekkep.R
import com.example.murekkep.timer.TimerController
import com.example.murekkep.timer.exactAlarmsAllowed
import com.example.murekkep.timer.notificationsAllowed
import com.example.murekkep.ui.components.PaperDialog

@Composable
internal fun TimerRoute(controller: TimerController, activity: ComponentActivity, circular: Boolean = true) {
    val snapshot by controller.state.collectAsStateWithLifecycle()
    val issue by controller.issue.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var permissionsRevision by remember { mutableIntStateOf(0) }
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    var rationale by rememberSaveable { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        askedNotifications = true
        permissionsRevision++
        controller.refresh()
    }
    DisposableEffect(lifecycle, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsRevision++
                controller.refresh(foreground = true)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val notifications = remember(permissionsRevision) { notificationsAllowed(activity) }
    val exactAlarms = remember(permissionsRevision) { exactAlarmsAllowed(activity) }
    val packageUri = Uri.fromParts("package", activity.packageName, null)
    val openSettings: () -> Unit = {
        openSystemSettings(activity, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
    }

    TimerScreen(
        state = snapshot,
        circular = circular,
        issue = issue,
        notifications = notifications,
        exactAlarms = exactAlarms,
        onNotifications = {
            if (!notificationsAllowed(activity)) {
                if (Build.VERSION.SDK_INT < 33) {
                    openSettings()
                } else if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)) {
                    rationale = true
                } else if (askedNotifications) {
                    openSettings()
                } else {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        },
        onExactAlarms = {
            if (Build.VERSION.SDK_INT >= 31 && !exactAlarmsAllowed(activity)) {
                if (!openSystemSettings(activity, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri))) {
                    openSettings()
                }
            }
        },
        onMode = controller::selectMode,
        onOperation = controller::perform,
        onStart = controller::startWithSettings,
        onSave = controller::saveSettings,
        onRetry = { controller.refresh(foreground = true) }
    )

    if (rationale) {
        PaperDialog(
            onDismissRequest = { rationale = false },
            title = { Text(stringResource(R.string.timer_notifications_button)) },
            text = { Text(stringResource(R.string.timer_notifications_hint)) },
            confirmButton = {
                TextButton(onClick = {
                    rationale = false
                    if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text(stringResource(R.string.onboarding_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { rationale = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

private fun openSystemSettings(activity: ComponentActivity, intent: Intent): Boolean = try {
    activity.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
