package com.example.data

import android.content.Context
import com.example.util.AppLanguage
import com.example.util.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Device-local JSON store backing Student Reminder when signed out, plus app-wide
 * language and theme preferences. Allows immediate offline use before optional
 * Google Sign-In in Settings.
 */
class LocalPlannerStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, "en")))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.fromName(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _localProfile = MutableStateFlow(readProfile())
    val localProfile: StateFlow<UserProfile> = _localProfile.asStateFlow()

    private val _localClasses = MutableStateFlow(readClasses())
    val localClasses: StateFlow<List<ClassSession>> = _localClasses.asStateFlow()

    private val _localAssignments = MutableStateFlow(readAssignments())
    val localAssignments: StateFlow<List<Assignment>> = _localAssignments.asStateFlow()

    private val _localExams = MutableStateFlow(readExams())
    val localExams: StateFlow<List<Exam>> = _localExams.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun saveProfile(
        displayName: String,
        institution: String,
        defaultReminderMinutes: Long,
        notificationsEnabled: Boolean,
    ) {
        val next = UserProfile(
            id = "local",
            userId = "local",
            displayName = displayName.trim().ifBlank { "Student" }.take(80),
            email = null,
            institution = institution.trim().take(100),
            defaultReminderMinutes = defaultReminderMinutes.coerceIn(0L, 10080L),
            notificationsEnabled = notificationsEnabled,
        )
        val obj = JSONObject().apply {
            put("displayName", next.displayName)
            put("institution", next.institution)
            put("defaultReminderMinutes", next.defaultReminderMinutes)
            put("notificationsEnabled", next.notificationsEnabled)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
        _localProfile.value = next
    }

    fun saveClass(session: ClassSession): String {
        val id = session.id.ifBlank { "cls_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val normalized = session.copy(id = id, userId = "local")
        val updated = (_localClasses.value.filterNot { it.id == id } + normalized)
            .sortedWith(compareBy<ClassSession> { it.dayOfWeek }.thenBy { it.startMinutes })
        writeClasses(updated)
        return id
    }

    fun toggleClassReminder(classId: String, enabled: Boolean) {
        val updated = _localClasses.value.map {
            if (it.id == classId) it.copy(reminderEnabled = enabled) else it
        }
        writeClasses(updated)
    }

    fun deleteClass(classId: String) {
        writeClasses(_localClasses.value.filterNot { it.id == classId })
    }

    fun saveAssignment(assignment: Assignment): String {
        val id = assignment.id.ifBlank { "asg_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val normalized = assignment.copy(id = id, userId = "local")
        val updated = (_localAssignments.value.filterNot { it.id == id } + normalized)
            .sortedBy { it.dueDateMillis }
        writeAssignments(updated)
        return id
    }

    fun updateAssignmentStatus(assignmentId: String, status: AssignmentStatus) {
        val updated = _localAssignments.value.map {
            if (it.id == assignmentId) it.copy(status = status.name) else it
        }
        writeAssignments(updated)
    }

    fun toggleAssignmentReminder(assignmentId: String, enabled: Boolean) {
        val updated = _localAssignments.value.map {
            if (it.id == assignmentId) it.copy(reminderEnabled = enabled) else it
        }
        writeAssignments(updated)
    }

    fun deleteAssignment(assignmentId: String) {
        writeAssignments(_localAssignments.value.filterNot { it.id == assignmentId })
    }

    fun clearCompletedAssignments(): Int {
        val before = _localAssignments.value
        val remaining = before.filterNot { it.completed }
        writeAssignments(remaining)
        return before.size - remaining.size
    }

    fun saveExam(exam: Exam): String {
        val id = exam.id.ifBlank { "exm_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val normalized = exam.copy(id = id, userId = "local")
        val updated = (_localExams.value.filterNot { it.id == id } + normalized)
            .sortedBy { it.examDateMillis }
        writeExams(updated)
        return id
    }

    fun toggleExamReminder(examId: String, enabled: Boolean) {
        val updated = _localExams.value.map {
            if (it.id == examId) it.copy(reminderEnabled = enabled) else it
        }
        writeExams(updated)
    }

    fun deleteExam(examId: String) {
        writeExams(_localExams.value.filterNot { it.id == examId })
    }

    fun clearLocalAcademicItems() {
        prefs.edit()
            .remove(KEY_CLASSES)
            .remove(KEY_ASSIGNMENTS)
            .remove(KEY_EXAMS)
            .apply()
        _localClasses.value = emptyList()
        _localAssignments.value = emptyList()
        _localExams.value = emptyList()
    }

    private fun readProfile(): UserProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return UserProfile(
            id = "local",
            userId = "local",
            displayName = "Student",
            institution = "",
            defaultReminderMinutes = 15L,
            notificationsEnabled = true,
        )
        return try {
            val obj = JSONObject(raw)
            UserProfile(
                id = "local",
                userId = "local",
                displayName = obj.optString("displayName", "Student").ifBlank { "Student" },
                institution = obj.optString("institution", ""),
                defaultReminderMinutes = obj.optLong("defaultReminderMinutes", 15L),
                notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
            )
        } catch (_: Exception) {
            UserProfile(id = "local", userId = "local", displayName = "Student")
        }
    }

    private fun readClasses(): List<ClassSession> {
        val raw = prefs.getString(KEY_CLASSES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ClassSession(
                    id = o.optString("id"),
                    userId = "local",
                    courseCode = o.optString("courseCode"),
                    courseTitle = o.optString("courseTitle"),
                    instructor = o.optString("instructor"),
                    location = o.optString("location"),
                    dayOfWeek = o.optLong("dayOfWeek", 1L),
                    startMinutes = o.optLong("startMinutes", 540L),
                    endMinutes = o.optLong("endMinutes", 600L),
                    reminderMinutesBefore = o.optLong("reminderMinutesBefore", 15L),
                    reminderEnabled = o.optBoolean("reminderEnabled", true),
                    colorKey = o.optString("colorKey", ClassColor.TEAL.name),
                    notes = o.optString("notes"),
                )
            }.sortedWith(compareBy<ClassSession> { it.dayOfWeek }.thenBy { it.startMinutes })
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeClasses(list: List<ClassSession>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("courseCode", s.courseCode)
                    put("courseTitle", s.courseTitle)
                    put("instructor", s.instructor)
                    put("location", s.location)
                    put("dayOfWeek", s.dayOfWeek)
                    put("startMinutes", s.startMinutes)
                    put("endMinutes", s.endMinutes)
                    put("reminderMinutesBefore", s.reminderMinutesBefore)
                    put("reminderEnabled", s.reminderEnabled)
                    put("colorKey", s.colorKey)
                    put("notes", s.notes)
                }
            )
        }
        prefs.edit().putString(KEY_CLASSES, arr.toString()).apply()
        _localClasses.value = list
    }

    private fun readAssignments(): List<Assignment> {
        val raw = prefs.getString(KEY_ASSIGNMENTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Assignment(
                    id = o.optString("id"),
                    userId = "local",
                    title = o.optString("title"),
                    courseCode = o.optString("courseCode"),
                    description = o.optString("description"),
                    dueDateMillis = o.optLong("dueDateMillis", 0L),
                    priority = o.optString("priority", AssignmentPriority.MEDIUM.name),
                    status = o.optString("status", AssignmentStatus.PENDING.name),
                    reminderMinutesBefore = o.optLong("reminderMinutesBefore", 1440L),
                    reminderEnabled = o.optBoolean("reminderEnabled", true),
                )
            }.sortedBy { it.dueDateMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeAssignments(list: List<Assignment>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("courseCode", a.courseCode)
                    put("description", a.description)
                    put("dueDateMillis", a.dueDateMillis)
                    put("priority", a.priority)
                    put("status", a.status)
                    put("reminderMinutesBefore", a.reminderMinutesBefore)
                    put("reminderEnabled", a.reminderEnabled)
                }
            )
        }
        prefs.edit().putString(KEY_ASSIGNMENTS, arr.toString()).apply()
        _localAssignments.value = list
    }

    private fun readExams(): List<Exam> {
        val raw = prefs.getString(KEY_EXAMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Exam(
                    id = o.optString("id"),
                    userId = "local",
                    subject = o.optString("subject"),
                    courseCode = o.optString("courseCode"),
                    examDateMillis = o.optLong("examDateMillis", 0L),
                    durationMinutes = o.optLong("durationMinutes", 120L),
                    venue = o.optString("venue"),
                    seatInfo = o.optString("seatInfo"),
                    examType = o.optString("examType", ExamType.FINAL.name),
                    notes = o.optString("notes"),
                    reminderMinutesBefore = o.optLong("reminderMinutesBefore", 1440L),
                    reminderEnabled = o.optBoolean("reminderEnabled", true),
                )
            }.sortedBy { it.examDateMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeExams(list: List<Exam>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("subject", e.subject)
                    put("courseCode", e.courseCode)
                    put("examDateMillis", e.examDateMillis)
                    put("durationMinutes", e.durationMinutes)
                    put("venue", e.venue)
                    put("seatInfo", e.seatInfo)
                    put("examType", e.examType)
                    put("notes", e.notes)
                    put("reminderMinutesBefore", e.reminderMinutesBefore)
                    put("reminderEnabled", e.reminderEnabled)
                }
            )
        }
        prefs.edit().putString(KEY_EXAMS, arr.toString()).apply()
        _localExams.value = list
    }

    companion object {
        private const val PREFS_NAME = "student_reminder_local_store"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PROFILE = "local_profile"
        private const val KEY_CLASSES = "local_classes"
        private const val KEY_ASSIGNMENTS = "local_assignments"
        private const val KEY_EXAMS = "local_exams"
    }
}
