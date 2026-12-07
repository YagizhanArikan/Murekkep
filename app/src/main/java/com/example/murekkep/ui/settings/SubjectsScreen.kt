package com.example.murekkep.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.ui.components.PaperDialog
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.PaperSectionTitle
import com.example.murekkep.ui.theme.subjectColor

@Composable
internal fun SubjectsScreen(
    state: SubjectsUiState,
    onRetry: () -> Unit,
    onAddSubject: () -> Unit,
    onEditSubject: (SubjectSummary) -> Unit,
    archiveState: SubjectArchiveState,
    onSetArchived: (SubjectSummary, Boolean) -> Unit,
    onDeleteSubject: (SubjectSummary) -> Unit
) {
    var pendingArchiveId by rememberSaveable { mutableStateOf<Int?>(null) }
    when (state) {
        SubjectsUiState.Loading -> Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
        }

        SubjectsUiState.Error -> Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.subjects_load_error))
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }

        is SubjectsUiState.Loaded -> Column(Modifier.fillMaxSize()) {
            Button(
                onClick = onAddSubject,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Text(stringResource(R.string.custom_subject_add))
            }
            if (archiveState.hasError) {
                Text(
                    text = stringResource(R.string.subject_archive_error),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (state.subjects.isEmpty()) {
                Text(
                    text = stringResource(R.string.subjects_empty),
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                val customSubjects = state.subjects.filterNot { it.isDefault }.asReversed()
                val activeCustomSubjects = customSubjects.filterNot { it.isArchived }
                val sections = listOf(
                    R.string.custom_subjects_title to activeCustomSubjects,
                    R.string.archived_custom_subjects_title to customSubjects.filter { it.isArchived },
                    R.string.default_subjects_title to state.subjects.filter { it.isDefault }
                )
                val listState = rememberLazyListState()
                val newestCustomId = activeCustomSubjects.firstOrNull()?.id
                LaunchedEffect(newestCustomId) {
                    if (newestCustomId != null) {
                        listState.requestScrollToItem(0)
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for ((title, subjects) in sections) {
                        if (subjects.isEmpty()) continue

                        item(key = "section-$title") {
                            PaperSectionTitle(
                                text = stringResource(title),
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                        items(subjects, key = { it.id }) { subject ->
                            PaperPanel(Modifier.fillMaxWidth()) {
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                                    headlineContent = { Text(subject.name) },
                                    leadingContent = {
                                        Box(
                                            Modifier
                                                .size(20.dp)
                                                .background(subjectColor(subject.colorKey), CircleShape)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                                .testTag("subject-color-${subject.id}")
                                        )
                                    },
                                    supportingContent = if (subject.isDefault && subject.isArchived) {
                                        { Text(stringResource(R.string.subject_inactive)) }
                                    } else null,
                                    trailingContent = {
                                        Row {
                                            if (!subject.isDefault) {
                                                IconButton(
                                                    onClick = { onEditSubject(subject) },
                                                    enabled = !archiveState.isUpdating,
                                                    modifier = Modifier.size(48.dp)
                                                        .testTag("subject-edit-${subject.id}"),
                                                    colors = IconButtonDefaults.iconButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.primary
                                                    )
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_edit),
                                                        contentDescription = stringResource(R.string.subject_edit_action)
                                                    )
                                                }
                                            }
                                            val (icon, label) = if (subject.isArchived) {
                                                R.drawable.ic_restore to R.string.subject_restore
                                            } else {
                                                R.drawable.ic_archive to R.string.subject_archive
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (subject.isArchived) {
                                                        onSetArchived(subject, false)
                                                    } else {
                                                        pendingArchiveId = subject.id
                                                    }
                                                },
                                                enabled = !archiveState.isUpdating,
                                                modifier = Modifier.size(48.dp)
                                                    .testTag("subject-archive-${subject.id}"),
                                                colors = IconButtonDefaults.iconButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.primary
                                                )
                                            ) {
                                                Icon(
                                                    painter = painterResource(icon),
                                                    contentDescription = stringResource(label)
                                                )
                                            }
                                            if (!subject.isDefault && subject.isArchived) {
                                                IconButton(
                                                    onClick = { onDeleteSubject(subject) },
                                                    enabled = !archiveState.isUpdating,
                                                    modifier = Modifier.size(48.dp)
                                                        .testTag("subject-delete-${subject.id}"),
                                                    colors = IconButtonDefaults.iconButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.error
                                                    )
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_delete),
                                                        contentDescription = stringResource(R.string.subject_delete_action)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingSubject = (state as? SubjectsUiState.Loaded)?.subjects
        ?.firstOrNull { it.id == pendingArchiveId && !it.isArchived }
    pendingSubject?.let { subject ->
        PaperDialog(
            onDismissRequest = { pendingArchiveId = null },
            title = { Text(stringResource(R.string.subject_archive_title)) },
            text = { Text(stringResource(R.string.subject_archive_notice)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingArchiveId = null
                    onSetArchived(subject, true)
                }) {
                    Text(stringResource(R.string.subject_archive_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchiveId = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
