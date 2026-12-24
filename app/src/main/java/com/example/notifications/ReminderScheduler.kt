package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Assignment
import com.example.data.ClassSession
import com.example.data.Exam
import com.example.util.DateTimeUtils

class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        ensureChannel(appContext)
    }

    fun syncReminders(
        classes: List<ClassSession>,
        assignments: List<Assignment>,
        exams: List<Exam>,
        globalEnabled: Boolean,
    ) {
        val previousIds = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()
        val nextIds = mutableSetOf<String>()

        if (globalEnabled) {
            val now = System.currentTimeMillis()

            classes.filter { it.reminderEnabled && it.id.isNotBlank() }.forEach { session ->
                val classStart = DateTimeUtils.nextClassOccurrenceMillis(
                    dayOfWeekIso = session.dayOfWeek.toInt(),
                    startMinutes = session.startMinutes.toInt(),
                    nowMillis = now,
                )
                val triggerAt = classStart - session.reminderMinutesBefore * 60_000L
                val finalTrigger = if (triggerAt > now + 15_000L) triggerAt else {
                    DateTimeUtils.nextClassOccurrenceMillis(
                        dayOfWeekIso = session.dayOfWeek.toInt(),
                        startMinutes = session.startMinutes.toInt(),
                        nowMillis = classStart + 60_000L,
                    ) - session.reminderMinutesBefore * 60_000L
                }
                val key = "cls_${session.id}"
                val roomText = if (session.location.isNotBlank()) " · ${session.location}" else ""
                scheduleAlarm(
                    key = key,
                    triggerAtMillis = finalTrigger,
                    title = "${session.courseCode}: ${session.courseTitle}",
                    message = "Starts at ${DateTimeUtils.formatMinutesOfDay(session.startMinutes.toInt())}$roomText",
                    category = "Class Reminder",
                )
                nextIds.add(key)
            }

            assignments.filter { it.reminderEnabled && !it.completed && it.id.isNotBlank() }.forEach { task ->
                val triggerAt = task.dueDateMillis - task.reminderMinutesBefore * 60_000L
                if (triggerAt > now + 10_000L) {
                    val key = "asg_${task.id}"
                    val coursePrefix = if (task.courseCode.isNotBlank()) "${task.courseCode} · " else ""
                    scheduleAlarm(
                        key = key,
                        triggerAtMillis = triggerAt,
                        title = "Deadline: ${task.title}",
                        message = "${coursePrefix}Due ${DateTimeUtils.formatDateTime(task.dueDateMillis)}",
                        category = "Assignment",
                    )
                    nextIds.add(key)
                }
            }

            exams.filter { it.reminderEnabled && it.id.isNotBlank() }.forEach { exam ->
                val triggerAt = exam.examDateMillis - exam.reminderMinutesBefore * 60_000L
                if (triggerAt > now + 10_000L) {
                    val key = "exm_${exam.id}"
                    val venuePart = if (exam.venue.isNotBlank()) " at ${exam.venue}" else ""
                    val seatPart = if (exam.seatInfo.isNotBlank()) " (${exam.seatInfo})" else ""
                    scheduleAlarm(
                        key = key,
                        triggerAtMillis = triggerAt,
                        title = "Exam: ${exam.subject}",
                        message = "${DateTimeUtils.formatDateTime(exam.examDateMillis)}$venuePart$seatPart",
                        category = exam.parsedType.label,
                    )
                    nextIds.add(key)
                }
            }
        }

        // Cancel alarms that are no longer active
        (previousIds - nextIds).forEach { staleKey ->
            cancelAlarm(staleKey)
        }
        prefs.edit().putStringSet(KEY_SCHEDULED_IDS, nextIds).apply()
    }

    fun cancelAll() {
        val previousIds = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()
        previousIds.forEach { cancelAlarm(it) }
        prefs.edit().remove(KEY_SCHEDULED_IDS).apply()
    }

    fun sendTestNotification(): Boolean {
        ensureChannel(appContext)
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            TEST_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle("Student Reminder is active")
            .setContentText("You'll receive timely alerts for classes, assignments, and exams.")
            .setSubText("Test Alert")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(appContext).notify(TEST_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun scheduleAlarm(
        key: String,
        triggerAtMillis: Long,
        title: String,
        message: String,
        category: String,
    ) {
        val requestCode = key.hashCode()
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_MESSAGE, message)
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(ReminderReceiver.EXTRA_CATEGORY, category)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }

    private fun cancelAlarm(key: String) {
        val requestCode = key.hashCode()
        val intent = Intent(appContext, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    companion object {
        const val CHANNEL_ID = "academic_reminders"
        private const val PREFS_NAME = "student_reminder_alarms"
        private const val KEY_SCHEDULED_IDS = "scheduled_ids"
        private const val TEST_NOTIFICATION_ID = 990123

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val existing = manager.getNotificationChannel(CHANNEL_ID)
                if (existing == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Academic Reminders",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Notifications for upcoming classes, assignment deadlines, and exam schedules."
                        enableVibration(true)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
