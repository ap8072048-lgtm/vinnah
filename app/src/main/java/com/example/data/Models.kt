package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ClassColor(val label: String) {
    TEAL("Teal"),
    COBALT("Cobalt"),
    AMBER("Amber"),
    BERRY("Berry"),
    SAGE("Sage"),
    PLUM("Plum");

    companion object {
        fun fromRaw(raw: String): ClassColor =
            entries.firstOrNull { it.name == raw } ?: TEAL

        fun forCourseCode(courseCode: String): ClassColor {
            val normalized = courseCode.trim().uppercase()
            if (normalized.isEmpty()) return TEAL
            val index = (normalized.hashCode() and Int.MAX_VALUE) % entries.size
            return entries[index]
        }
    }
}

enum class AssignmentPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromRaw(raw: String): AssignmentPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class AssignmentStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): AssignmentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ExamType(val label: String) {
    MIDTERM("Midterm"),
    FINAL("Final"),
    QUIZ("Quiz"),
    LAB("Lab Exam"),
    ORAL("Oral");

    companion object {
        fun fromRaw(raw: String): ExamType =
            entries.firstOrNull { it.name == raw } ?: FINAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val institution: String = "",
    val defaultReminderMinutes: Long = 15L,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClassSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val instructor: String = "",
    val location: String = "",
    val dayOfWeek: Long = 1L, // ISO 1=Mon .. 7=Sun
    val startMinutes: Long = 540L, // 09:00
    val endMinutes: Long = 600L, // 10:00
    val reminderMinutesBefore: Long = 15L,
    val reminderEnabled: Boolean = true,
    val colorKey: String = ClassColor.TEAL.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedColor: ClassColor
        get() = ClassColor.fromRaw(colorKey)
}

@Keep
@IgnoreExtraProperties
data class Assignment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val courseCode: String = "",
    val description: String = "",
    val dueDateMillis: Long = 0L,
    val priority: String = AssignmentPriority.MEDIUM.name,
    val status: String = AssignmentStatus.PENDING.name,
    val reminderMinutesBefore: Long = 1440L,
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedPriority: AssignmentPriority
        get() = AssignmentPriority.fromRaw(priority)

    val parsedStatus: AssignmentStatus
        get() = AssignmentStatus.fromRaw(status)

    val completed: Boolean
        get() = parsedStatus == AssignmentStatus.COMPLETED

    fun overdueAt(nowMillis: Long): Boolean =
        !completed && dueDateMillis > 0L && dueDateMillis < nowMillis
}

@Keep
@IgnoreExtraProperties
data class Exam(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val courseCode: String = "",
    val examDateMillis: Long = 0L,
    val durationMinutes: Long = 120L,
    val venue: String = "",
    val seatInfo: String = "",
    val examType: String = ExamType.FINAL.name,
    val notes: String = "",
    val reminderMinutesBefore: Long = 1440L,
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: ExamType
        get() = ExamType.fromRaw(examType)

    fun pastAt(nowMillis: Long): Boolean =
        examDateMillis > 0L && (examDateMillis + durationMinutes * 60_000L) < nowMillis
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
