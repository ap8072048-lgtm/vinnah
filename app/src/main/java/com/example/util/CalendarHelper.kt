package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.data.Assignment
import com.example.data.ClassSession
import com.example.data.Exam

object CalendarHelper {
    fun exportClassToCalendar(context: Context, session: ClassSession): Boolean {
        val startMillis = DateTimeUtils.nextClassOccurrenceMillis(
            dayOfWeekIso = session.dayOfWeek.toInt(),
            startMinutes = session.startMinutes.toInt(),
        )
        val durationMs = (session.endMinutes - session.startMinutes).coerceAtLeast(15L) * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "${session.courseCode}: ${session.courseTitle}")
            putExtra(CalendarContract.Events.EVENT_LOCATION, session.location)
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                listOfNotNull(
                    session.instructor.takeIf { it.isNotBlank() }?.let { "Instructor: $it" },
                    session.notes.takeIf { it.isNotBlank() },
                ).joinToString("\n"),
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + durationMs)
            putExtra(CalendarContract.Events.RRULE, "FREQ=WEEKLY")
        }
        return launchSafe(context, intent)
    }

    fun exportAssignmentToCalendar(context: Context, assignment: Assignment): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(
                CalendarContract.Events.TITLE,
                listOfNotNull(assignment.courseCode.ifBlank { null }, assignment.title).joinToString(" · "),
            )
            putExtra(CalendarContract.Events.DESCRIPTION, assignment.description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, assignment.dueDateMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, assignment.dueDateMillis + 3_600_000L)
        }
        return launchSafe(context, intent)
    }

    fun exportExamToCalendar(context: Context, exam: Exam): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "${exam.parsedType.label}: ${exam.subject}")
            putExtra(CalendarContract.Events.EVENT_LOCATION, exam.venue)
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                listOfNotNull(
                    exam.courseCode.takeIf { it.isNotBlank() },
                    exam.seatInfo.takeIf { it.isNotBlank() }?.let { "Seat: $it" },
                    exam.notes.takeIf { it.isNotBlank() },
                ).joinToString("\n"),
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, exam.examDateMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, exam.examDateMillis + exam.durationMinutes * 60_000L)
        }
        return launchSafe(context, intent)
    }

    fun shareText(context: Context, subject: String, body: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return launchSafe(context, Intent.createChooser(intent, subject))
    }

    private fun launchSafe(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
