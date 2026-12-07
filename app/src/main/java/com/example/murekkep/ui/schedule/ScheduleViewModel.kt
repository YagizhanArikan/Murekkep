package com.example.murekkep.ui.schedule

import android.database.sqlite.SQLiteException
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.murekkep.R
import com.example.murekkep.data.database.ScheduleBlockEntity
import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.data.repository.ScheduleRepository
import com.example.murekkep.data.repository.ScheduleSaveResult
import com.example.murekkep.logic.ScheduleValidationError
import com.example.murekkep.logic.formatScheduleTime
import com.example.murekkep.logic.parseScheduleTime
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal sealed interface ScheduleUiState {
    data object Loading : ScheduleUiState
    data object Error : ScheduleUiState
    data class Ready(val blocks: List<ScheduledBlock>, val activeSubjects: List<SubjectSummary>) : ScheduleUiState
}

internal data class ScheduleDraft(
    val original: ScheduledBlock? = null,
    val day: Int,
    val subjectId: Int? = null,
    val start: String = "",
    val end: String = "",
    val questions: String = "",
    val note: String = ""
)

internal data class ScheduleEditor(
    val draft: ScheduleDraft,
    val isSaving: Boolean = false,
    @get:StringRes val error: Int? = null,
    val conflict: ScheduledBlock? = null
)

internal data class ScheduleDeletion(
    val block: ScheduledBlock,
    val isDeleting: Boolean = false,
    val hasError: Boolean = false
)

internal class ScheduleViewModel(private val repository: ScheduleRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<ScheduleUiState>(ScheduleUiState.Loading)
    val state = mutableState.asStateFlow()

    private val mutableEditor = MutableStateFlow<ScheduleEditor?>(null)
    val editor = mutableEditor.asStateFlow()

    private val mutableDeletion = MutableStateFlow<ScheduleDeletion?>(null)
    val deletion = mutableDeletion.asStateFlow()

    private var observation: Job? = null

    init { load() }

    fun load() {
        observation?.cancel()
        mutableState.value = ScheduleUiState.Loading
        observation = viewModelScope.launch {
            combine(repository.blocks, repository.subjects) { blocks, subjects ->
                ScheduleUiState.Ready(blocks, subjects.filterNot { it.isArchived })
            }.catch { error ->
                if (error !is SQLiteException && error !is IOException) throw error
                mutableState.value = ScheduleUiState.Error
            }.collect { mutableState.value = it }
        }
    }

    fun add(day: Int) {
        mutableEditor.value = ScheduleEditor(ScheduleDraft(day = day))
    }

    fun edit(selected: ScheduledBlock) {
        val block = selected.block
        mutableEditor.value = ScheduleEditor(
            ScheduleDraft(
                original = selected,
                day = block.dayOfWeek,
                subjectId = block.subjectId,
                start = formatScheduleTime(block.startMinute),
                end = formatScheduleTime(block.endMinute),
                questions = block.questionTarget?.toString().orEmpty(),
                note = block.note.orEmpty()
            )
        )
    }

    fun changeDraft(draft: ScheduleDraft) {
        if (editor.value?.isSaving == false) mutableEditor.value = ScheduleEditor(draft)
    }

    fun closeEditor() {
        if (editor.value?.isSaving == false) mutableEditor.value = null
    }

    fun save() {
        val form = editor.value ?: return
        if (form.isSaving) return
        val draft = form.draft
        val subjectId = draft.subjectId
        val start = parseScheduleTime(draft.start)
        val end = parseScheduleTime(draft.end)
        val questions = draft.questions.trim().toIntOrNull()
        val error = when {
            subjectId == null -> R.string.schedule_subject_required
            start == null || end == null -> R.string.schedule_invalid_time
            draft.questions.isNotBlank() && questions == null -> R.string.schedule_questions_error
            else -> null
        }
        if (error != null || subjectId == null || start == null || end == null) {
            mutableEditor.value = form.copy(error = error)
            return
        }

        val block = ScheduleBlockEntity(
            id = draft.original?.block?.id ?: 0,
            subjectId = subjectId,
            dayOfWeek = draft.day,
            startMinute = start,
            endMinute = end,
            questionTarget = questions,
            note = draft.note.trim().ifEmpty { null }
        )
        mutableEditor.value = form.copy(isSaving = true, error = null, conflict = null)
        viewModelScope.launch {
            try {
                mutableEditor.value = when (val result = repository.save(block)) {
                    ScheduleSaveResult.Saved -> null
                    ScheduleSaveResult.SubjectUnavailable -> form.copy(error = R.string.schedule_subject_required)
                    ScheduleSaveResult.BlockUnavailable -> form.copy(error = R.string.schedule_block_unavailable)
                    is ScheduleSaveResult.Invalid -> form.copy(error = when (result.error) {
                        ScheduleValidationError.DAY -> R.string.schedule_save_error
                        ScheduleValidationError.TIME -> R.string.schedule_invalid_time
                        ScheduleValidationError.QUESTION_TARGET -> R.string.schedule_questions_error
                    })
                    is ScheduleSaveResult.Overlap -> form.copy(error = null, conflict = result.existing)
                }
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                mutableEditor.value = form.copy(error = R.string.schedule_save_error, conflict = null)
            }
        }
    }

    fun requestDelete() {
        val form = editor.value ?: return
        val original = form.draft.original ?: return
        if (!form.isSaving) mutableDeletion.value = ScheduleDeletion(original)
    }

    fun closeDeletion() {
        if (deletion.value?.isDeleting == false) mutableDeletion.value = null
    }

    fun confirmDelete() {
        val request = deletion.value ?: return
        if (request.isDeleting) return
        mutableDeletion.value = request.copy(isDeleting = true, hasError = false)
        viewModelScope.launch {
            try {
                repository.delete(request.block.block.id)
                mutableEditor.value = null
                mutableDeletion.value = null
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                mutableDeletion.value = request.copy(hasError = true)
            }
        }
    }
}
