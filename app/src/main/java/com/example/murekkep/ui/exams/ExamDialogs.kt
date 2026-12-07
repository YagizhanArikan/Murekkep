package com.example.murekkep.ui.exams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.ui.components.PaperDialog
import com.example.murekkep.ui.components.ZenTaskDialog
import com.example.murekkep.ui.components.QuickValues
import com.example.murekkep.ui.components.StudyDatePicker
import com.example.murekkep.ui.components.formatStudyDate

@Composable
internal fun ExamEditorDialog(editor: ExamEditor, onChange: (ExamDraft) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    val draft = editor.draft
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    if (calendarOpen) {
        StudyDatePicker(draft.day, onSelect = {
            calendarOpen = false
            onChange(draft.copy(day = it))
        }, onDismiss = { calendarOpen = false })
        return
    }
    ZenTaskDialog(
        onDismiss = onDismiss,
        enabled = !editor.busy,
        title = { Text(stringResource(if (draft.id == null) R.string.exams_add else R.string.exams_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.name, onValueChange = { onChange(draft.copy(name = it)) },
                    label = { Text(stringResource(R.string.exams_name)) },
                    modifier = Modifier.fillMaxWidth(), enabled = !editor.busy, singleLine = true,
                    isError = editor.error == R.string.exams_name_error
                )
                Text(stringResource(R.string.exams_date))
                OutlinedButton(
                    onClick = { calendarOpen = true }, enabled = !editor.busy,
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small
                ) { Text(formatStudyDate(draft.day)) }
                OutlinedTextField(
                    value = draft.time, onValueChange = { onChange(draft.copy(time = it)) },
                    label = { Text(stringResource(R.string.exams_time)) },
                    modifier = Modifier.fillMaxWidth(), enabled = !editor.busy, singleLine = true,
                    isError = editor.error == R.string.exams_time_error
                )
                QuickValues(listOf("09:00", "10:00", "13:00", "15:00"), !editor.busy) {
                    onChange(draft.copy(time = it))
                }
                editor.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = !editor.busy, shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.save))
            }
        }
    )
}

@Composable
internal fun ExamDeleteDialog(deletion: ExamDeletion, onDelete: () -> Unit, onDismiss: () -> Unit) {
    PaperDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.exams_delete)) },
        text = {
            Column {
                Text(stringResource(R.string.exams_delete_prompt, deletion.exam.name))
                if (deletion.error) Text(stringResource(R.string.exams_delete_error), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(
                onClick = onDelete, enabled = !deletion.busy, shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError
                )
            ) { Text(stringResource(R.string.subject_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deletion.busy) { Text(stringResource(R.string.cancel)) }
        }
    )
}
