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
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DateTimeUtils
import com.example.util.EnglishStrings
import com.example.util.stringsFor
import org.json.JSONArray
import org.json.JSONObject

class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        ensureChannel(appContext, readSavedStrings(appContext))
    }

    fun syncReminders(
        classes: List<ClassSession>,
        assignments: List<Assignment>,
        exams: List<Exam>,
        globalEnabled: Boolean,
        strings: AppStrings = readSavedStrings(appContext),
    ) {
        ensureChannel(appContext, strings)
        val previousIds = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()
        val nextIds = mutableSetOf<String>()
        val persistedRecords = JSONArray()

        if (globalEnabled) {
            val now = System.currentTimeMillis()

            classes.filter { it.reminderEnabled && it.id.isNotBlank() }.forEach { session ->
                val finalTrigger = computeNextClassTrigger(
                    dayOfWeekIso = session.dayOfWeek.toInt(),
                    startMinutes = session.startMinutes.toInt(),
                    leadMinutes = session.reminderMinutesBefore,
                    nowMillis = now,
                )
                val key = "cls_${session.id}"
                val title = "${session.courseCode}: ${session.courseTitle}"
                val message = strings.notifClassMessage(
                    DateTimeUtils.formatMinutesOfDay(session.startMinutes.toInt()),
                    session.location,
                )
                val category = strings.notifClassCategory
                val spec = ScheduledAlarmSpec(
                    key = key,
                    triggerAtMillis = finalTrigger,
                    title = title,
                    message = message,
                    category = category,
                    recurringDayOfWeek = session.dayOfWeek.toInt(),
                    recurringStartMinutes = session.startMinutes.toInt(),
                    recurringLeadMinutes = session.reminderMinutesBefore,
                )
                scheduleAlarm(spec)
                persistedRecords.put(spec.toJson())
                nextIds.add(key)
            }

            assignments.filter { it.reminderEnabled && !it.completed && it.id.isNotBlank() }.forEach { task ->
                val triggerAt = task.dueDateMillis - task.reminderMinutesBefore * 60_000L
                if (triggerAt > now + 10_000L) {
                    val key = "asg_${task.id}"
                    val title = strings.notifTaskTitle(task.title)
                    val message = strings.notifTaskMessage(
                        task.courseCode,
                        DateTimeUtils.formatDateTime(task.dueDateMillis),
                    )
                    val spec = ScheduledAlarmSpec(
                        key = key,
                        triggerAtMillis = triggerAt,
                        title = title,
                        message = message,
                        category = strings.notifTaskCategory,
                    )
                    scheduleAlarm(spec)
                    persistedRecords.put(spec.toJson())
                    nextIds.add(key)
                }
            }

            exams.filter { it.reminderEnabled && it.id.isNotBlank() }.forEach { exam ->
                val triggerAt = exam.examDateMillis - exam.reminderMinutesBefore * 60_000L
                if (triggerAt > now + 10_000L) {
                    val key = "exm_${exam.id}"
                    val venuePart = if (exam.venue.isNotBlank()) " · ${exam.venue}" else ""
                    val seatPart = if (exam.seatInfo.isNotBlank()) " (${exam.seatInfo})" else ""
                    val spec = ScheduledAlarmSpec(
                        key = key,
                        triggerAtMillis = triggerAt,
                        title = strings.notifExamTitle(exam.subject),
                        message = "${DateTimeUtils.formatDateTime(exam.examDateMillis)}$venuePart$seatPart",
                        category = strings.examTypeLabelOf(exam.parsedType),
                    )
                    scheduleAlarm(spec)
                    persistedRecords.put(spec.toJson())
                    nextIds.add(key)
                }
            }
        }

        // Cancel alarms that are no longer active
        (previousIds - nextIds).forEach { staleKey ->
            cancelAlarm(staleKey)
        }
        prefs.edit()
            .putStringSet(KEY_SCHEDULED_IDS, nextIds)
            .putString(KEY_ALARM_SPECS, persistedRecords.toString())
            .apply()
    }

    /**
     * Re-registers all persisted alarms after device reboot or app update without
     * requiring a network call. Weekly class alarms automatically advance to their
     * next future occurrence.
     */
    fun rescheduleSavedAlarms(): Int {
        val raw = prefs.getString(KEY_ALARM_SPECS, null) ?: return 0
        val now = System.currentTimeMillis()
        val updatedRecords = JSONArray()
        val updatedIds = mutableSetOf<String>()
        var count = 0

        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val spec = ScheduledAlarmSpec.fromJson(arr.getJSONObject(i)) ?: continue
                val nextTrigger = if (spec.isRecurringClass) {
                    computeNextClassTrigger(
                        dayOfWeekIso = spec.recurringDayOfWeek,
                        startMinutes = spec.recurringStartMinutes,
                        leadMinutes = spec.recurringLeadMinutes,
                        nowMillis = now,
                    )
                } else {
                    spec.triggerAtMillis
                }
                if (nextTrigger > now + 5_000L) {
                    val rescheduled = spec.copy(triggerAtMillis = nextTrigger)
                    scheduleAlarm(rescheduled)
                    updatedRecords.put(rescheduled.toJson())
                    updatedIds.add(rescheduled.key)
                    count++
                }
            }
        } catch (_: Exception) {
            return 0
        }

        prefs.edit()
            .putStringSet(KEY_SCHEDULED_IDS, updatedIds)
            .putString(KEY_ALARM_SPECS, updatedRecords.toString())
            .apply()
        return count
    }

    fun scheduleNextClassOccurrence(
        key: String,
        title: String,
        message: String,
        category: String,
        dayOfWeekIso: Int,
        startMinutes: Int,
        leadMinutes: Long,
    ) {
        if (key.isBlank() || dayOfWeekIso !in 1..7) return
        val nextTrigger = computeNextClassTrigger(
            dayOfWeekIso = dayOfWeekIso,
            startMinutes = startMinutes,
            leadMinutes = leadMinutes,
            nowMillis = System.currentTimeMillis() + 60_000L,
        )
        val spec = ScheduledAlarmSpec(
            key = key,
            triggerAtMillis = nextTrigger,
            title = title,
            message = message,
            category = category,
            recurringDayOfWeek = dayOfWeekIso,
            recurringStartMinutes = startMinutes,
            recurringLeadMinutes = leadMinutes,
        )
        scheduleAlarm(spec)
        updatePersistedSpec(spec)
    }

    fun cancelAll() {
        val previousIds = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()
        previousIds.forEach { cancelAlarm(it) }
        prefs.edit()
            .remove(KEY_SCHEDULED_IDS)
            .remove(KEY_ALARM_SPECS)
            .apply()
    }

    fun sendTestNotification(strings: AppStrings = readSavedStrings(appContext)): Boolean {
        ensureChannel(appContext, strings)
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
            .setContentTitle(strings.notifTestTitle)
            .setContentText(strings.notifTestMessage)
            .setSubText(strings.notifTestCategory)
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

    private fun updatePersistedSpec(spec: ScheduledAlarmSpec) {
        val raw = prefs.getString(KEY_ALARM_SPECS, null)
        val nextArr = JSONArray()
        if (raw != null) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.optString("key") != spec.key) {
                        nextArr.put(obj)
                    }
                }
            } catch (_: Exception) {
                // ignore malformed cache
            }
        }
        nextArr.put(spec.toJson())
        val ids = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty().toMutableSet()
        ids.add(spec.key)
        prefs.edit()
            .putStringSet(KEY_SCHEDULED_IDS, ids)
            .putString(KEY_ALARM_SPECS, nextArr.toString())
            .apply()
    }

    private fun scheduleAlarm(spec: ScheduledAlarmSpec) {
        val requestCode = spec.key.hashCode()
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_KEY, spec.key)
            putExtra(ReminderReceiver.EXTRA_TITLE, spec.title)
            putExtra(ReminderReceiver.EXTRA_MESSAGE, spec.message)
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(ReminderReceiver.EXTRA_CATEGORY, spec.category)
            if (spec.isRecurringClass) {
                putExtra(ReminderReceiver.EXTRA_RECURRING_DAY, spec.recurringDayOfWeek)
                putExtra(ReminderReceiver.EXTRA_RECURRING_START_MIN, spec.recurringStartMinutes)
                putExtra(ReminderReceiver.EXTRA_RECURRING_LEAD_MIN, spec.recurringLeadMinutes)
            }
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, spec.triggerAtMillis, pendingIntent)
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

    private data class ScheduledAlarmSpec(
        val key: String,
        val triggerAtMillis: Long,
        val title: String,
        val message: String,
        val category: String,
        val recurringDayOfWeek: Int = 0,
        val recurringStartMinutes: Int = -1,
        val recurringLeadMinutes: Long = 0L,
    ) {
        val isRecurringClass: Boolean
            get() = recurringDayOfWeek in 1..7 && recurringStartMinutes >= 0

        fun toJson(): JSONObject = JSONObject().apply {
            put("key", key)
            put("triggerAtMillis", triggerAtMillis)
            put("title", title)
            put("message", message)
            put("category", category)
            put("recurringDayOfWeek", recurringDayOfWeek)
            put("recurringStartMinutes", recurringStartMinutes)
            put("recurringLeadMinutes", recurringLeadMinutes)
        }

        companion object {
            fun fromJson(obj: JSONObject): ScheduledAlarmSpec? {
                val key = obj.optString("key")
                if (key.isBlank()) return null
                return ScheduledAlarmSpec(
                    key = key,
                    triggerAtMillis = obj.optLong("triggerAtMillis", 0L),
                    title = obj.optString("title"),
                    message = obj.optString("message"),
                    category = obj.optString("category"),
                    recurringDayOfWeek = obj.optInt("recurringDayOfWeek", 0),
                    recurringStartMinutes = obj.optInt("recurringStartMinutes", -1),
                    recurringLeadMinutes = obj.optLong("recurringLeadMinutes", 0L),
                )
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "academic_reminders"
        private const val PREFS_NAME = "student_reminder_alarms"
        private const val LOCAL_STORE_PREFS = "student_reminder_local_store"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_SCHEDULED_IDS = "scheduled_ids"
        private const val KEY_ALARM_SPECS = "scheduled_alarm_specs"
        private const val TEST_NOTIFICATION_ID = 990123

        fun computeNextClassTrigger(
            dayOfWeekIso: Int,
            startMinutes: Int,
            leadMinutes: Long,
            nowMillis: Long,
        ): Long {
            val classStart = DateTimeUtils.nextClassOccurrenceMillis(
                dayOfWeekIso = dayOfWeekIso,
                startMinutes = startMinutes,
                nowMillis = nowMillis,
            )
            val triggerAt = classStart - leadMinutes * 60_000L
            return if (triggerAt > nowMillis + 15_000L) {
                triggerAt
            } else {
                DateTimeUtils.nextClassOccurrenceMillis(
                    dayOfWeekIso = dayOfWeekIso,
                    startMinutes = startMinutes,
                    nowMillis = classStart + 60_000L,
                ) - leadMinutes * 60_000L
            }
        }

        fun readSavedStrings(context: Context): AppStrings {
            val localPrefs = context.applicationContext.getSharedPreferences(LOCAL_STORE_PREFS, Context.MODE_PRIVATE)
            return stringsFor(AppLanguage.fromCode(localPrefs.getString(KEY_LANGUAGE, "en")))
        }

        fun ensureChannel(context: Context, strings: AppStrings = EnglishStrings) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    strings.notifChannelName,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = strings.notifChannelDesc
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
