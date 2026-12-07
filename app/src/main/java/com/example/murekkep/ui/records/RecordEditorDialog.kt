package com.example.murekkep.ui.records

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.logic.StudyRecordField
import com.example.murekkep.ui.components.PaperDialog
import com.example.murekkep.ui.components.ZenSubjectGrid
import com.example.murekkep.ui.components.ZenTaskDialog
import com.example.murekkep.ui.components.ZenTimeRange
import com.example.murekkep.ui.components.QuickValues

@Composable
internal fun RecordEditorDialog(
    editor: RecordEditor,
    subjects: List<SubjectSummary>,
    onChange: (RecordDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit
) {
    if (editor.discardConfirmation) {
        PaperDialog(
            onDismissRequest = onKeepEditing,
            title = { Text(stringResource(R.string.records_discard_title)) },
            text = { Text(stringResource(R.string.records_discard_message)) },
            confirmButton = {
                TextButton(onClick = onDiscard) { Text(stringResource(R.string.records_discard)) }
            },
            dismissButton = {
                TextButton(onClick = onKeepEditing) { Text(stringResource(R.string.records_keep_editing)) }
            }
        )
        return
    }

    val draft = editor.draft
    val input = draft.input
    var rangeStart by rememberSaveable { mutableStateOf<Int?>(null) }
    var rangeEnd by rememberSaveable { mutableStateOf<Int?>(null) }
    val invalidRange = rangeStart != null && rangeEnd != null && requireNotNull(rangeEnd) <= requireNotNull(rangeStart)
    ZenTaskDialog(
        onDismiss = onDismiss,
        enabled = !editor.isSaving,
        title = { Text(stringResource(if (editor.id == null) R.string.records_add else R.string.records_edit)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZenSubjectGrid(subjects, draft.subjectId, !editor.isSaving) {
                    onChange(draft.copy(subjectId = it))
                }
                RecordField(input.questionCount, R.string.records_questions, editor.isSaving,
                    error = R.string.records_questions_error.takeIf { editor.invalidField == StudyRecordField.QUESTIONS },
                    keyboardType = KeyboardType.Number
                ) { onChange(draft.copy(input = input.copy(questionCount = it))) }
                QuickValues(listOf("10", "20", "30", "50"), !editor.isSaving) {
                    onChange(draft.copy(input = input.copy(questionCount = it)))
                }
                ZenTimeRange(rangeStart, rangeEnd, !editor.isSaving) { start, end ->
                    rangeStart = start
                    rangeEnd = end
                    if (start != null && end != null && end > start) {
                        onChange(draft.copy(input = input.copy(studyMinutes = (end - start).toString())))
                    }
                }
                if (invalidRange) {
                    Text(stringResource(R.string.zen_invalid_range), color = MaterialTheme.colorScheme.error)
                } else if (rangeStart == null && rangeEnd == null && input.studyMinutes.isNotBlank()) {
                    Text(stringResource(R.string.zen_saved_duration, input.studyMinutes), style = MaterialTheme.typography.bodySmall)
                }
                if (input.studyMinutes.isNotBlank()) {
                    TextButton(onClick = {
                        rangeStart = null
                        rangeEnd = null
                        onChange(draft.copy(input = input.copy(studyMinutes = "")))
                    }, enabled = !editor.isSaving) { Text(stringResource(R.string.zen_clear_duration)) }
                }
                RecordField(input.topic, R.string.records_topic, editor.isSaving,
                    error = R.string.records_topic_error.takeIf { editor.invalidField == StudyRecordField.TOPIC }
                ) { onChange(draft.copy(input = input.copy(topic = it))) }
                RecordField(input.note, R.string.records_note, editor.isSaving, maxLines = 3,
                    error = R.string.records_note_error.takeIf { editor.invalidField == StudyRecordField.NOTE }
                ) { onChange(draft.copy(input = input.copy(note = it))) }
                val error = editor.error ?: R.string.records_measurement_error.takeIf {
                    editor.invalidField == StudyRecordField.MEASUREMENT
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = !editor.isSaving && !invalidRange && (rangeStart == null || rangeEnd != null),
                shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.save))
            }
        }
    )
}

@Composable
private fun RecordField(
    value: String,
    @StringRes label: Int,
    busy: Boolean,
    @StringRes error: Int?,
    keyboardType: KeyboardType = KeyboardType.Text,
    maxLines: Int = 1,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        enabled = !busy,
        singleLine = maxLines == 1,
        maxLines = maxLines,
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}
