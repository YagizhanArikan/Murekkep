package com.example.murekkep.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import com.example.murekkep.logic.parseScheduleTime
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.ZenSubjectGrid
import com.example.murekkep.ui.components.ZenTaskDialog
import com.example.murekkep.ui.components.ZenTimeRange
import com.example.murekkep.ui.components.QuickValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.logic.formatScheduleTime
import com.example.murekkep.ui.components.PaperDialog

@Composable
internal fun ScheduleEditorDialog(
    editor: ScheduleEditor,
    subjects: List<SubjectSummary>,
    onChange: (ScheduleDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val draft = editor.draft
    val days = stringArrayResource(R.array.schedule_days)
    ZenTaskDialog(
        onDismiss = onDismiss,
        subtitle = days[draft.day - 1],
        enabled = !editor.isSaving,
        title = {
            Text(stringResource(if (draft.original == null) R.string.schedule_add else R.string.schedule_edit))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZenSubjectGrid(subjects, draft.subjectId, !editor.isSaving) {
                    onChange(draft.copy(subjectId = it))
                }
                SchedulePicker(days[draft.day - 1], days.mapIndexed { index, day -> index + 1 to day }, !editor.isSaving) {
                    onChange(draft.copy(day = it))
                }
                ZenTimeRange(parseScheduleTime(draft.start), parseScheduleTime(draft.end), !editor.isSaving) { start, end ->
                    onChange(draft.copy(start = start?.let(::formatScheduleTime).orEmpty(),
                        end = end?.let(::formatScheduleTime).orEmpty()))
                }
                PaperPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        ScheduleField(draft.questions, R.string.schedule_questions, editor.isSaving, KeyboardType.Number) {
                            onChange(draft.copy(questions = it))
                        }
                        QuickValues(listOf(stringResource(R.string.stitch_no_target), "20", "30", "50", "75"), !editor.isSaving) {
                            onChange(draft.copy(questions = it.toIntOrNull()?.toString().orEmpty()))
                        }
                    }
                }
                OutlinedTextField(
                    value = draft.note,
                    onValueChange = { onChange(draft.copy(note = it)) },
                    label = { Text(stringResource(R.string.schedule_note)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    enabled = !editor.isSaving
                )
                editor.error?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
                editor.conflict?.let {
                    Text(
                        stringResource(
                            R.string.schedule_overlap, it.subjectName,
                            formatScheduleTime(it.block.startMinute), formatScheduleTime(it.block.endMinute)
                        ),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth()) {
                if (draft.original != null) {
                    TextButton(onClick = onDelete, enabled = !editor.isSaving, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.schedule_delete_action), color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(onClick = onSave, enabled = !editor.isSaving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MaterialTheme.shapes.small) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    )
}

@Composable
private fun ScheduleField(
    value: String,
    label: Int,
    busy: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        enabled = !busy,
        singleLine = true
    )
}

@Composable
private fun SchedulePicker(title: String, options: List<Pair<Int, String>>, enabled: Boolean, onSelect: (Int) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled && options.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small
        ) { Text(title) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for ((id, label) in options) {
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onSelect(id)
                    }
                )
            }
        }
    }
}

@Composable
internal fun ScheduleDeleteDialog(deletion: ScheduleDeletion, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    PaperDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.schedule_delete_action)) },
        text = {
            Column {
                Text(stringResource(R.string.schedule_delete_message, deletion.block.subjectName))
                if (deletion.hasError) {
                    Text(stringResource(R.string.schedule_delete_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = !deletion.isDeleting, shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.subject_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deletion.isDeleting) { Text(stringResource(R.string.cancel)) }
        }
    )
}

