package com.example.murekkep.ui.records

import android.database.sqlite.SQLiteException
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.murekkep.R
import com.example.murekkep.data.database.StudyRecordEntity
import com.example.murekkep.data.database.StudyRecordEntry
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.data.repository.RecordWriteResult
import com.example.murekkep.data.repository.StudyRecordRepository
import com.example.murekkep.logic.StudyRecordField
import com.example.murekkep.logic.StudyRecordInput
import com.example.murekkep.logic.isStudyRecordEditable
import com.example.murekkep.logic.localStudyDay
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

private const val UNDO_MILLIS = 5_000L

internal sealed interface RecordsDayState {
    val day: Long
    data class Loading(override val day: Long) : RecordsDayState
    data class Error(override val day: Long) : RecordsDayState
    data class Ready(
        override val day: Long,
        val records: List<StudyRecordEntry>,
        val subjects: List<SubjectSummary>
    ) : RecordsDayState
}

internal data class RecordDraft(val subjectId: Int? = null, val input: StudyRecordInput = StudyRecordInput())

internal data class RecordEditor(
    val id: Int?,
    val initial: RecordDraft,
    val draft: RecordDraft = initial,
    val isSaving: Boolean = false,
    val discardConfirmation: Boolean = false,
    val invalidField: StudyRecordField? = null,
    @get:StringRes val error: Int? = null
)

internal class StudyRecordsViewModel(private val repository: StudyRecordRepository) : ViewModel() {
    private var selectedDay: Long? = null
    private var observation: Job? = null

    private val mutableNow = MutableStateFlow(System.currentTimeMillis())
    val now = mutableNow.asStateFlow()
    private val mutableDay = MutableStateFlow<RecordsDayState>(RecordsDayState.Loading(localStudyDay(now.value)))
    val day = mutableDay.asStateFlow()
    private val mutableEditor = MutableStateFlow<RecordEditor?>(null)
    val editor = mutableEditor.asStateFlow()
    private val mutableNotice = MutableStateFlow<Int?>(null)
    val notice = mutableNotice.asStateFlow()

    private val undoQueue = ArrayDeque<StudyRecordEntity>()
    private val mutableUndo = MutableStateFlow<StudyRecordEntity?>(null)
    val undo = mutableUndo.asStateFlow()
    private var undoDeadline = 0L
    private var undoJob: Job? = null
    private var noticeJob: Job? = null
    private val deleting = mutableSetOf<Int>()

    init { load(day.value.day) }

    fun refreshClock() {
        mutableNow.value = System.currentTimeMillis()
        val today = localStudyDay(now.value)
        val visible = selectedDay?.coerceAtMost(today) ?: today
        if (visible != day.value.day) load(visible)
    }

    fun selectDay(value: Long) {
        val today = localStudyDay(now.value)
        val day = value.coerceAtMost(today)
        selectedDay = day.takeUnless { it == today }
        if (day != this.day.value.day) load(day)
    }

    fun reload() = load(day.value.day)

    private fun load(day: Long) {
        observation?.cancel()
        mutableDay.value = RecordsDayState.Loading(day)
        observation = viewModelScope.launch {
            combine(repository.observeDay(day), repository.subjects) { records, subjects ->
                RecordsDayState.Ready(day, records, subjects.filterNot { it.isArchived })
            }.catch { error ->
                if (error !is SQLiteException && error !is IOException) throw error
                mutableDay.value = RecordsDayState.Error(day)
            }.collect { mutableDay.value = it }
        }
    }

    fun add() {
        refreshClock()
        val state = day.value as? RecordsDayState.Ready ?: return
        if (state.day == localStudyDay(now.value) && state.subjects.isNotEmpty()) {
            mutableEditor.value = RecordEditor(null, RecordDraft())
        }
    }

    fun edit(entry: StudyRecordEntry) {
        refreshClock()
        val record = entry.record
        if (!isStudyRecordEditable(record.createdAt, now.value)) {
            showNotice(R.string.records_edit_locked)
            return
        }
        mutableEditor.value = RecordEditor(
            record.id,
            RecordDraft(
                subjectId = record.subjectId,
                input = StudyRecordInput(
                    record.questionCount?.toString().orEmpty(), record.studyMinutes?.toString().orEmpty(),
                    record.topic.orEmpty(), record.note.orEmpty()
                )
            )
        )
    }

    fun changeDraft(draft: RecordDraft) {
        val form = editor.value ?: return
        if (!form.isSaving) mutableEditor.value = form.copy(draft = draft, invalidField = null, error = null)
    }

    fun dismissEditor() {
        val form = editor.value ?: return
        if (form.isSaving) return
        mutableEditor.value = if (form.draft != form.initial) form.copy(discardConfirmation = true) else null
    }

    fun keepEditing() {
        mutableEditor.value = editor.value?.copy(discardConfirmation = false)
    }

    fun discard() {
        mutableEditor.value = null
    }

    fun save() {
        val form = editor.value ?: return
        if (form.isSaving) return
        val subject = form.draft.subjectId
        if (subject == null) {
            mutableEditor.value = form.copy(error = R.string.records_choose_subject)
            return
        }
        mutableEditor.value = form.copy(isSaving = true, error = null, invalidField = null)
        viewModelScope.launch {
            try {
                val result = repository.save(form.id, subject, form.draft.input)
                when (result) {
                    RecordWriteResult.Saved -> {
                        mutableEditor.value = null
                        if (form.id == null) {
                            refreshClock()
                            selectDay(localStudyDay(now.value))
                        }
                        showNotice(if (form.id == null) R.string.records_saved else R.string.records_updated)
                    }
                    is RecordWriteResult.Invalid -> mutableEditor.value = form.copy(invalidField = result.field, error = null)
                    else -> mutableEditor.value = form.copy(error = messageFor(result), invalidField = null)
                }
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                mutableEditor.value = form.copy(error = R.string.records_save_error)
            }
        }
    }

    fun delete(id: Int) {
        if (!deleting.add(id)) return
        viewModelScope.launch {
            try {
                val deleted = repository.delete(id)
                if (deleted != null) {
                    undoQueue.addLast(deleted)
                    if (undo.value == null) offerNextUndo()
                }
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                showNotice(R.string.records_delete_error)
            } finally {
                deleting.remove(id)
            }
        }
    }

    fun undoDelete() {
        val record = undo.value ?: return
        if (SystemClock.elapsedRealtime() >= undoDeadline) {
            offerNextUndo()
            return
        }
        offerNextUndo()
        viewModelScope.launch {
            try {
                val result = repository.restore(record)
                showNotice(if (result == RecordWriteResult.Saved) R.string.records_restored else R.string.records_restore_error)
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                showNotice(R.string.records_restore_error)
            }
        }
    }

    private fun offerNextUndo() {
        undoJob?.cancel()
        val pending = undoQueue.removeFirstOrNull()
        mutableUndo.value = pending
        if (pending != null) {
            undoDeadline = SystemClock.elapsedRealtime() + UNDO_MILLIS
            undoJob = viewModelScope.launch {
                delay(UNDO_MILLIS)
                offerNextUndo()
            }
        }
    }

    private fun showNotice(@StringRes message: Int) {
        noticeJob?.cancel()
        mutableNotice.value = message
        noticeJob = viewModelScope.launch {
            delay(3_000)
            mutableNotice.value = null
        }
    }

    @StringRes
    private fun messageFor(result: RecordWriteResult): Int = when (result) {
        RecordWriteResult.SubjectUnavailable -> R.string.records_choose_subject
        RecordWriteResult.RecordUnavailable -> R.string.records_unavailable
        RecordWriteResult.Locked -> R.string.records_edit_locked
        RecordWriteResult.DailyLimit -> R.string.records_daily_limit
        else -> R.string.records_save_error
    }
}
