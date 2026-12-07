package com.example.murekkep.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.example.murekkep.data.database.DefaultSubjectSeed
import com.example.murekkep.data.database.MurekkepDatabase
import com.example.murekkep.data.database.SubjectDeleteImpact
import com.example.murekkep.data.database.SubjectEntity
import com.example.murekkep.data.database.SubjectSummary
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.flow.Flow

private val turkish = Locale.forLanguageTag("tr-TR")
private const val MAX_SUBJECT_NAME_LENGTH = 40

internal enum class SubjectSaveResult {
    SAVED,
    INVALID_NAME,
    INVALID_COLOR,
    DUPLICATE_NAME,
    UNAVAILABLE
}

internal sealed interface SubjectDeleteResult {
    data object Deleted : SubjectDeleteResult
    data object Unavailable : SubjectDeleteResult
    data class ImpactChanged(val impact: SubjectDeleteImpact) : SubjectDeleteResult
}

internal class SubjectRepository(private val database: MurekkepDatabase) {
    private val subjectDao = database.subjectDao()

    fun observeSubjects(): Flow<List<SubjectSummary>> = subjectDao.observeSubjects()

    suspend fun setDefaultSubjectArchived(id: Int, archived: Boolean): Boolean =
        setArchived(id, archived) { subjectDao.setDefaultSubjectArchived(id, archived) }

    suspend fun setCustomSubjectArchived(id: Int, archived: Boolean): Boolean =
        setArchived(id, archived) { subjectDao.setCustomSubjectArchived(id, archived) }

    private suspend fun setArchived(id: Int, archived: Boolean, update: suspend () -> Int): Boolean =
        database.withTransaction {
            val updated = update() == 1
            if (updated && archived) {
                subjectDao.deleteScheduleBlocks(id)
            }
            updated
        }

    suspend fun getCustomSubjectDeleteImpact(id: Int): SubjectDeleteImpact? =
        database.withTransaction {
            if (isArchivedCustomSubject(id)) subjectDao.getDeleteImpact(id) else null
        }

    suspend fun deleteCustomSubject(id: Int, expectedImpact: SubjectDeleteImpact): SubjectDeleteResult =
        database.withTransaction {
            if (!isArchivedCustomSubject(id)) {
                return@withTransaction SubjectDeleteResult.Unavailable
            }

            val currentImpact = subjectDao.getDeleteImpact(id)
            if (currentImpact != expectedImpact) {
                return@withTransaction SubjectDeleteResult.ImpactChanged(currentImpact)
            }

            subjectDao.deleteScheduleBlocks(id)
            subjectDao.deleteStudyRecords(id)
            if (subjectDao.deleteArchivedCustomSubject(id) != 1) {
                throw SQLiteException("Archived custom subject was not deleted")
            }
            SubjectDeleteResult.Deleted
        }

    private suspend fun isArchivedCustomSubject(id: Int): Boolean {
        val subject = subjectDao.findById(id) ?: return false
        return !subject.isDefault && subject.isArchived
    }

    suspend fun addCustomSubject(name: String, colorKey: Int?): SubjectSaveResult =
        saveCustomSubject(id = null, name = name, colorKey = colorKey)

    suspend fun editCustomSubject(id: Int, name: String, colorKey: Int?): SubjectSaveResult =
        saveCustomSubject(id = id, name = name, colorKey = colorKey)

    private suspend fun saveCustomSubject(id: Int?, name: String, colorKey: Int?): SubjectSaveResult {
        val trimmedName = Normalizer.normalize(name.trim(), Normalizer.Form.NFC)
        if (trimmedName.codePointCount(0, trimmedName.length) !in 1..MAX_SUBJECT_NAME_LENGTH) {
            return SubjectSaveResult.INVALID_NAME
        }
        if (colorKey == null || !DefaultSubjectSeed.hasColor(colorKey)) {
            return SubjectSaveResult.INVALID_COLOR
        }

        val comparableName = comparisonKey(trimmedName)
        return database.withTransaction {
            if (id != null && subjectDao.findById(id)?.isDefault != false) {
                return@withTransaction SubjectSaveResult.UNAVAILABLE
            }

            for (existingName in subjectDao.getNames(excludedId = id)) {
                if (comparisonKey(existingName) == comparableName) {
                    return@withTransaction SubjectSaveResult.DUPLICATE_NAME
                }
            }

            if (id == null) {
                subjectDao.insert(
                    SubjectEntity(
                        name = trimmedName,
                        colorKey = colorKey,
                        isDefault = false,
                        isArchived = false
                    )
                )
            } else if (subjectDao.updateCustomSubject(id, trimmedName, colorKey) != 1) {
                return@withTransaction SubjectSaveResult.UNAVAILABLE
            }
            SubjectSaveResult.SAVED
        }
    }

    private fun comparisonKey(name: String): String =
        Normalizer.normalize(name.trim().lowercase(turkish), Normalizer.Form.NFC)
}
