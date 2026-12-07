package com.example.murekkep.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.ui.components.PaperDialog
import com.example.murekkep.ui.theme.subjectColor
import com.example.murekkep.ui.theme.subjectColorKeys

@Composable
internal fun SubjectEditorDialog(
    form: SubjectEditorForm,
    onChangeName: (String) -> Unit,
    onSelectColor: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorNames = stringArrayResource(R.array.subject_color_names)

    PaperDialog(
        onDismissRequest = onDismiss,
        title = {
            val title = if (form.subjectId == null) R.string.custom_subject_add
                else R.string.custom_subject_edit
            Text(stringResource(title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = onChangeName,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !form.isSaving,
                    label = { Text(stringResource(R.string.subject_name_label)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small
                )
                form.error?.let { error ->
                    Text(stringResource(error), color = MaterialTheme.colorScheme.error)
                }
                Text(stringResource(R.string.subject_color_label))
                Column(Modifier.selectableGroup()) {
                    for (row in subjectColorKeys.chunked(4)) {
                        Row(Modifier.fillMaxWidth()) {
                            for (colorKey in row) {
                                val selected = colorKey == form.colorKey
                                val label = colorNames[colorKey - 1]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .selectable(
                                            selected = selected,
                                            enabled = !form.isSaving,
                                            role = Role.RadioButton,
                                            onClick = { onSelectColor(colorKey) }
                                        )
                                        .semantics { contentDescription = label },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        Modifier
                                            .size(28.dp)
                                            .background(subjectColor(colorKey), CircleShape)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = !form.isSaving, shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !form.isSaving) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
