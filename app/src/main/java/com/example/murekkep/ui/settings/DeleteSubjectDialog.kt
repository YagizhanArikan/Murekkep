package com.example.murekkep.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.ui.components.PaperDialog

@Composable
internal fun DeleteSubjectDialog(
    dialog: SubjectDeletion,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    PaperDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.subject_delete_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val impact = dialog.impact
                if (impact != null) {
                    Text(
                        stringResource(
                            R.string.subject_delete_summary,
                            dialog.name,
                            impact.scheduleBlocks,
                            impact.studyRecords
                        )
                    )
                    Text(stringResource(R.string.subject_delete_irreversible))
                } else if (dialog.message == null) {
                    CircularProgressIndicator()
                }
                dialog.message?.let { message ->
                    Text(stringResource(message), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = dialog.impact != null && !dialog.isDeleting,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(stringResource(R.string.subject_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !dialog.isDeleting) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
