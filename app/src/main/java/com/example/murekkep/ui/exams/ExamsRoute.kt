package com.example.murekkep.ui.exams

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
internal fun ExamsRoute(model: ExamsViewModel) {
    val catalog by model.catalog.collectAsStateWithLifecycle()
    val custom by model.custom.collectAsStateWithLifecycle()
    val education by model.education.collectAsStateWithLifecycle()
    val editor by model.editor.collectAsStateWithLifecycle()
    val deletion by model.deletion.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(System.currentTimeMillis(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                val time = System.currentTimeMillis()
                value = time
                delay(1_000 - Math.floorMod(time, 1_000L))
            }
        }
    }
    ExamsScreen(
        catalog, custom, education, now,
        model::loadCatalog, model::observeCustom, model::add, model::edit, model::requestDelete
    )
    editor?.let { ExamEditorDialog(it, model::change, model::save, model::dismissEditor) }
    deletion?.let { ExamDeleteDialog(it, model::delete, model::dismissDeletion) }
}
