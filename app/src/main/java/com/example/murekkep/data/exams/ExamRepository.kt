package com.example.murekkep.data.exams

import android.content.Context
import com.example.murekkep.data.database.CustomExamDao
import com.example.murekkep.data.database.CustomExamEntity
import com.example.murekkep.logic.ExamType
import com.example.murekkep.logic.OfficialExam
import com.example.murekkep.logic.TurkeyTimeZone
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.logic.parseExamDay
import com.example.murekkep.logic.parseOfficialStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

internal data class ExamCatalog(val verifiedDay: Long, val exams: List<OfficialExam>)

internal class ExamRepository(
    private val context: Context,
    private val customDao: CustomExamDao
) {
    val customExams = customDao.observeExams()

    suspend fun loadCatalog(): ExamCatalog = withContext(Dispatchers.IO) {
        val raw = context.assets.open("exam_dates.json").bufferedReader().use { it.readText() }
        parseCatalog(raw)
    }

    suspend fun saveCustom(id: Int?, name: String, startsAt: Long): Boolean {
        val exam = CustomExamEntity(id ?: 0, name, startsAt)
        return if (id == null) {
            customDao.insert(exam)
            true
        } else customDao.update(exam) == 1
    }

    suspend fun deleteCustom(id: Int): Boolean = customDao.delete(id) == 1
}

internal fun parseCatalog(raw: String): ExamCatalog {
    val root = JSONObject(raw)
    val verified = parseExamDay(root.getString("verifiedOn")) ?: throw JSONException("Invalid catalog date")
    val items = root.getJSONArray("exams")
    val ids = mutableSetOf<String>()
    val exams = List(items.length()) { index ->
        val item = items.getJSONObject(index)
        val id = item.getString("id")
        if (id.isBlank() || !ids.add(id)) throw JSONException("Invalid or duplicate exam ID")
        val type = ExamType.entries.firstOrNull { it.name == item.getString("examType") }
            ?: throw JSONException("Unknown exam type")
        val title = item.getString("title")
        val source = item.getString("source")
        if (title.isBlank() || !source.startsWith("https://")) throw JSONException("Missing exam source")
        val day = if (item.isNull("date")) null else parseExamDay(item.getString("date"))
            ?: throw JSONException("Invalid exam day")
        val startsAt = if (item.isNull("startsAt")) null else parseOfficialStart(item.getString("startsAt"))
            ?: throw JSONException("Invalid exam start")
        if (startsAt != null && localStudyDay(startsAt, TurkeyTimeZone) != day) {
            throw JSONException("Exam start does not match the published day")
        }
        OfficialExam(id, type, title, day, startsAt, source)
    }
    return ExamCatalog(verified, exams)
}
