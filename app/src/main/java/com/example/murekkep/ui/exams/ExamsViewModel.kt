package com.example.murekkep.ui.exams

import android.database.sqlite.SQLiteException
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.murekkep.R
import com.example.murekkep.data.database.CustomExamEntity
import com.example.murekkep.data.exams.ExamCatalog
import com.example.murekkep.data.exams.ExamRepository
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.data.preferences.ProfilePreferences
import com.example.murekkep.logic.customExamStart
import com.example.murekkep.logic.formatExamDateTime
import com.example.murekkep.logic.localStudyDay
import java.io.IOException
import java.util.TimeZone
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONException

internal sealed interface CatalogState {
    data object Loading : CatalogState
    data object Error : CatalogState
    data class Ready(val catalog: ExamCatalog) : CatalogState
}

internal sealed interface CustomExamsState {
    data object Loading : CustomExamsState
    data object Error : CustomExamsState
    data class Ready(val exams: List<CustomExamEntity>) : CustomExamsState
}

internal data class ExamDraft(val id: Int? = null, val name: String = "", val day: Long, val time: String = "")
internal data class ExamEditor(
    val draft: ExamDraft,
    val initial: ExamDraft = draft,
    val originalStart: Long? = null,
    val busy: Boolean = false,
    @get:StringRes val error: Int? = null
)
internal data class ExamDeletion(val exam: CustomExamEntity, val busy: Boolean = false, val error: Boolean = false)

internal class ExamsViewModel(
    private val repository: ExamRepository,
    profile: ProfilePreferences
) : ViewModel() {
    private val mutableCatalog = MutableStateFlow<CatalogState>(CatalogState.Loading)
    val catalog = mutableCatalog.asStateFlow()
    private val mutableCustom = MutableStateFlow<CustomExamsState>(CustomExamsState.Loading)
    val custom = mutableCustom.asStateFlow()
    private val mutableEducation = MutableStateFlow<EducationLevel?>(null)
    val education = mutableEducation.asStateFlow()
    private val mutableEditor = MutableStateFlow<ExamEditor?>(null)
    val editor = mutableEditor.asStateFlow()
    private val mutableDeletion = MutableStateFlow<ExamDeletion?>(null)
    val deletion = mutableDeletion.asStateFlow()
    private var catalogJob: Job? = null
    private var customJob: Job? = null

    init {
        loadCatalog()
        observeCustom()
        viewModelScope.launch {
            profile.setup.map { it.educationLevel }.distinctUntilChanged().catch {
                if (it !is IOException) throw it
                emit(null)
            }.collect { mutableEducation.value = it }
        }
    }

    fun loadCatalog() {
        catalogJob?.cancel()
        mutableCatalog.value = CatalogState.Loading
        catalogJob = viewModelScope.launch {
            mutableCatalog.value = try {
                CatalogState.Ready(repository.loadCatalog())
            } catch (error: Exception) {
                if (error !is IOException && error !is JSONException) throw error
                CatalogState.Error
            }
        }
    }

    fun observeCustom() {
        customJob?.cancel()
        mutableCustom.value = CustomExamsState.Loading
        customJob = viewModelScope.launch {
            repository.customExams.catch {
                if (it !is SQLiteException && it !is IOException) throw it
                mutableCustom.value = CustomExamsState.Error
            }.collect { mutableCustom.value = CustomExamsState.Ready(it) }
        }
    }

    fun add() {
        mutableEditor.value = ExamEditor(ExamDraft(day = localStudyDay(System.currentTimeMillis())))
    }

    fun edit(exam: CustomExamEntity) {
        val zone = TimeZone.getDefault()
        val draft = ExamDraft(
            id = exam.id, name = exam.name, day = localStudyDay(exam.startsAt, zone),
            time = formatExamDateTime(exam.startsAt, zone, includeDate = false)
        )
        mutableEditor.value = ExamEditor(draft, originalStart = exam.startsAt)
    }

    fun change(draft: ExamDraft) {
        val form = editor.value ?: return
        if (!form.busy) mutableEditor.value = form.copy(draft = draft, error = null)
    }

    fun dismissEditor() {
        if (editor.value?.busy == false) mutableEditor.value = null
    }

    fun save() {
        val form = editor.value ?: return
        if (form.busy) return
        val draft = form.draft
        val name = draft.name.trim()
        if (name.isEmpty() || name.codePointCount(0, name.length) > 100) {
            mutableEditor.value = form.copy(error = R.string.exams_name_error)
            return
        }
        val start = if (form.originalStart != null && draft.day == form.initial.day && draft.time == form.initial.time) {
            form.originalStart
        } else {
            customExamStart(draft.day, draft.time)
        }
        if (start == null) {
            mutableEditor.value = form.copy(error = R.string.exams_time_error)
            return
        }
        mutableEditor.value = form.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                mutableEditor.value = if (repository.saveCustom(draft.id, name, start)) {
                    null
                } else {
                    form.copy(error = R.string.exams_unavailable)
                }
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                mutableEditor.value = form.copy(error = R.string.exams_save_error)
            }
        }
    }

    fun requestDelete(exam: CustomExamEntity) {
        mutableDeletion.value = ExamDeletion(exam)
    }

    fun dismissDeletion() {
        if (deletion.value?.busy == false) mutableDeletion.value = null
    }

    fun delete() {
        val pending = deletion.value ?: return
        if (pending.busy) return
        mutableDeletion.value = pending.copy(busy = true, error = false)
        viewModelScope.launch {
            try {
                repository.deleteCustom(pending.exam.id)
                mutableDeletion.value = null
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                mutableDeletion.value = pending.copy(error = true)
            }
        }
    }
}
