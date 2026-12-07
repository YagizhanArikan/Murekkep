package com.example.murekkep.ui.settings

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.murekkep.R
import com.example.murekkep.data.database.SubjectDeleteImpact
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.data.repository.SubjectDeleteResult
import com.example.murekkep.data.repository.SubjectRepository
import com.example.murekkep.data.repository.SubjectSaveResult
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

internal sealed interface SubjectsUiState {
    data object Loading : SubjectsUiState
    data class Loaded(val subjects: List<SubjectSummary>) : SubjectsUiState
    data object Error : SubjectsUiState
}

internal data class SubjectEditorForm(
    val subjectId: Int? = null,
    val name: String = "",
    val colorKey: Int? = null,
    @get:StringRes val error: Int? = null,
    val isSaving: Boolean = false
)

internal data class SubjectArchiveState(
    val isUpdating: Boolean = false,
    val hasError: Boolean = false
)

internal data class SubjectDeletion(
    val subjectId: Int,
    val name: String,
    val impact: SubjectDeleteImpact? = null,
    val isDeleting: Boolean = false,
    @get:StringRes val message: Int? = null
)

internal class SubjectsViewModel(private val repository: SubjectRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<SubjectsUiState>(SubjectsUiState.Loading)
    val state = mutableState.asStateFlow()

    private val mutableEditor = MutableStateFlow<SubjectEditorForm?>(null)
    val editor = mutableEditor.asStateFlow()

    private val mutableArchiveState = MutableStateFlow(SubjectArchiveState())
    val archiveState = mutableArchiveState.asStateFlow()

    private val mutableDeletion = MutableStateFlow<SubjectDeletion?>(null)
    val deletion = mutableDeletion.asStateFlow()

    init {
        observeSubjects()
    }

    fun retry() {
        if (mutableState.value == SubjectsUiState.Error) {
            observeSubjects()
        }
    }

    fun openAddForm() {
        if (mutableEditor.value == null) {
            mutableEditor.value = SubjectEditorForm()
        }
    }

    fun openEditForm(subject: SubjectSummary) {
        if (subject.isDefault || mutableEditor.value != null) return
        mutableEditor.value = SubjectEditorForm(
            subjectId = subject.id,
            name = subject.name,
            colorKey = subject.colorKey
        )
    }

    fun closeEditor() {
        if (mutableEditor.value?.isSaving == false) {
            mutableEditor.value = null
        }
    }

    fun changeSubjectName(name: String) {
        val form = mutableEditor.value ?: return
        if (!form.isSaving) {
            mutableEditor.value = form.copy(name = name, error = null)
        }
    }

    fun selectSubjectColor(colorKey: Int) {
        val form = mutableEditor.value ?: return
        if (!form.isSaving) {
            mutableEditor.value = form.copy(colorKey = colorKey, error = null)
        }
    }

    fun saveSubject() {
        val form = mutableEditor.value ?: return
        if (form.isSaving) return
        mutableEditor.value = form.copy(error = null, isSaving = true)

        viewModelScope.launch {
            try {
                val subjectId = form.subjectId
                val result = if (subjectId == null) {
                    repository.addCustomSubject(form.name, form.colorKey)
                } else {
                    repository.editCustomSubject(subjectId, form.name, form.colorKey)
                }
                val error = when (result) {
                    SubjectSaveResult.SAVED -> null
                    SubjectSaveResult.INVALID_NAME -> R.string.subject_name_length_error
                    SubjectSaveResult.INVALID_COLOR -> R.string.subject_color_required
                    SubjectSaveResult.DUPLICATE_NAME -> R.string.subject_name_duplicate
                    SubjectSaveResult.UNAVAILABLE -> R.string.subject_edit_unavailable
                }
                mutableEditor.value = if (error == null) null else form.copy(error = error)
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                Log.e("SubjectsViewModel", "Could not save custom subject", error)
                mutableEditor.value = form.copy(error = R.string.subject_save_error)
            }
        }
    }

    fun setSubjectArchived(subject: SubjectSummary, archived: Boolean) {
        if (mutableArchiveState.value.isUpdating) return
        mutableArchiveState.value = SubjectArchiveState(isUpdating = true)

        viewModelScope.launch {
            val updated = try {
                if (subject.isDefault) {
                    repository.setDefaultSubjectArchived(subject.id, archived)
                } else {
                    repository.setCustomSubjectArchived(subject.id, archived)
                }
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                Log.e("SubjectsViewModel", "Could not update subject archive state", error)
                false
            }
            mutableArchiveState.value = SubjectArchiveState(hasError = !updated)
        }
    }

    fun openDeleteDialog(subject: SubjectSummary) {
        if (subject.isDefault || !subject.isArchived || mutableDeletion.value != null) return
        val dialog = SubjectDeletion(subjectId = subject.id, name = subject.name)
        mutableDeletion.value = dialog

        viewModelScope.launch {
            val loaded = try {
                val impact = repository.getCustomSubjectDeleteImpact(subject.id)
                if (impact == null) {
                    dialog.copy(message = R.string.subject_delete_unavailable)
                } else {
                    dialog.copy(impact = impact)
                }
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                Log.e("SubjectsViewModel", "Could not read subject deletion impact", error)
                dialog.copy(message = R.string.subject_delete_error)
            }
            if (mutableDeletion.value === dialog) {
                mutableDeletion.value = loaded
            }
        }
    }

    fun closeDeleteDialog() {
        if (mutableDeletion.value?.isDeleting == false) {
            mutableDeletion.value = null
        }
    }

    fun confirmDeleteSubject() {
        val dialog = mutableDeletion.value ?: return
        val expectedImpact = dialog.impact ?: return
        if (dialog.isDeleting) return
        mutableDeletion.value = dialog.copy(isDeleting = true, message = null)

        viewModelScope.launch {
            mutableDeletion.value = try {
                when (val result = repository.deleteCustomSubject(dialog.subjectId, expectedImpact)) {
                    SubjectDeleteResult.Deleted -> null
                    SubjectDeleteResult.Unavailable -> dialog.copy(
                        impact = null,
                        message = R.string.subject_delete_unavailable
                    )
                    is SubjectDeleteResult.ImpactChanged -> dialog.copy(
                        impact = result.impact,
                        message = R.string.subject_delete_counts_changed
                    )
                }
            } catch (error: Exception) {
                if (error !is SQLiteException && error !is IOException) throw error
                Log.e("SubjectsViewModel", "Could not delete custom subject", error)
                dialog.copy(message = R.string.subject_delete_error)
            }
        }
    }

    private fun observeSubjects() {
        mutableState.value = SubjectsUiState.Loading
        viewModelScope.launch {
            repository.observeSubjects()
                .catch { error ->
                    if (error !is SQLiteException && error !is IOException) {
                        throw error
                    }
                    Log.e("SubjectsViewModel", "Could not read subjects", error)
                    mutableState.value = SubjectsUiState.Error
                }
                .collect { subjects ->
                    mutableState.value = SubjectsUiState.Loaded(subjects)
                }
        }
    }
}
