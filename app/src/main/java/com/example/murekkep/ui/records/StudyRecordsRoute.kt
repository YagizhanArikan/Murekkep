package com.example.murekkep.ui.records

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
internal fun StudyRecordsRoute(model: StudyRecordsViewModel) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, model) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                model.refreshClock()
                delay(1_000)
            }
        }
    }

    val day by model.day.collectAsStateWithLifecycle()
    val now by model.now.collectAsStateWithLifecycle()
    val notice by model.notice.collectAsStateWithLifecycle()
    val undo by model.undo.collectAsStateWithLifecycle()
    val editor by model.editor.collectAsStateWithLifecycle()

    StudyRecordsScreen(
        state = day, now = now, notice = notice, canUndo = undo != null,
        onDayChange = model::selectDay, onRetry = model::reload, onAdd = model::add,
        onEdit = model::edit, onDelete = model::delete, onUndo = model::undoDelete
    )
    editor?.let {
        RecordEditorDialog(
            editor = it, subjects = (day as? RecordsDayState.Ready)?.subjects.orEmpty(),
            onChange = model::changeDraft, onSave = model::save, onDismiss = model::dismissEditor,
            onKeepEditing = model::keepEditing, onDiscard = model::discard
        )
    }
}
