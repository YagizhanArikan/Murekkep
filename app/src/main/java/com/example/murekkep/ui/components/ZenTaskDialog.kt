package com.example.murekkep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.murekkep.R
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.ui.theme.subjectColor

@Composable
internal fun ZenTaskDialog(
    onDismiss: () -> Unit,
    subtitle: String? = null,
    enabled: Boolean,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = { if (enabled) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss, enabled = enabled) {
                        Icon(painterResource(R.drawable.ic_zen_close), stringResource(R.string.cancel))
                    }
                    Box(Modifier.weight(1f)) { title() }
                    subtitle?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { text() }
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { confirmButton() }
            }
        }
    }
}

@Composable
internal fun ZenSubjectGrid(subjects: List<SubjectSummary>, selected: Int?, enabled: Boolean, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.stitch_select_subject), style = MaterialTheme.typography.labelSmall)
        for (group in subjects.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (subject in group) {
                    val active = subject.id == selected
                    OutlinedButton(
                        onClick = { onSelect(subject.id) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(6.dp),
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Box(Modifier.size(7.dp).background(subjectColor(subject.colorKey), MaterialTheme.shapes.extraSmall))
                        Spacer(Modifier.width(4.dp))
                        Text(subject.name, style = MaterialTheme.typography.labelSmall)
                    }
                }
                repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
