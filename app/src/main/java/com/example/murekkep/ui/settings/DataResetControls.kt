package com.example.murekkep.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.murekkep.R
import com.example.murekkep.ui.components.PaperDialog
import com.example.murekkep.ui.components.PaperSectionTitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun DataResetControls(reset: suspend (Boolean) -> Unit) {
    var selected by remember { mutableStateOf<Boolean?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var recordsCleared by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PaperSectionTitle(stringResource(R.string.reset_title))
        OutlinedButton(
            onClick = { recordsCleared = false; error = false; selected = false },
            enabled = !busy, shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(stringResource(R.string.reset_records))
        }
        Button(
            onClick = { recordsCleared = false; error = false; selected = true },
            enabled = !busy, shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError)
        ) {
            Text(stringResource(R.string.reset_all))
        }
        if (recordsCleared) Text(stringResource(R.string.reset_records_done))
    }

    val all = selected ?: return
    PaperDialog(
        onDismissRequest = { if (!busy) selected = null },
        title = { Text(stringResource(if (all) R.string.reset_all else R.string.reset_records)) },
        text = {
            Column {
                Text(stringResource(if (all) R.string.reset_all_prompt else R.string.reset_records_prompt))
                if (error) Text(stringResource(R.string.reset_error), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(enabled = !busy, onClick = {
                busy = true
                error = false
                scope.launch {
                    try {
                        withContext(NonCancellable) { reset(all) }
                        recordsCleared = !all
                        selected = null
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        error = true
                    } finally {
                        busy = false
                    }
                }
            }) { Text(stringResource(R.string.reset_confirm)) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { selected = null }) { Text(stringResource(R.string.cancel)) }
        }
    )
}
