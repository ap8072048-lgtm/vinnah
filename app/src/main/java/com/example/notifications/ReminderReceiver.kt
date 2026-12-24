package com.example.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val strings = ReminderScheduler.readSavedStrings(context)
        val key = intent.getStringExtra(EXTRA_KEY).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE) ?: strings.notifDefaultTitle
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: strings.notifDefaultMessage
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, title.hashCode())
        val categoryLabel = intent.getStringExtra(EXTRA_CATEGORY) ?: strings.notifDefaultCategory

        ReminderScheduler.ensureChannel(context, strings)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setSubText(categoryLabel)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted on Android 13+
        }

        // Automatically queue next week's alarm for recurring class sessions
        val recurringDay = intent.getIntExtra(EXTRA_RECURRING_DAY, 0)
        val recurringStartMin = intent.getIntExtra(EXTRA_RECURRING_START_MIN, -1)
        val recurringLeadMin = intent.getLongExtra(EXTRA_RECURRING_LEAD_MIN, 0L)
        if (key.isNotBlank() && recurringDay in 1..7 && recurringStartMin >= 0) {
            ReminderScheduler(context).scheduleNextClassOccurrence(
                key = key,
                title = title,
                message = message,
                category = categoryLabel,
                dayOfWeekIso = recurringDay,
                startMinutes = recurringStartMin,
                leadMinutes = recurringLeadMin,
            )
        }
    }

    companion object {
        const val EXTRA_KEY = "extra_key"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_RECURRING_DAY = "extra_recurring_day"
        const val EXTRA_RECURRING_START_MIN = "extra_recurring_start_min"
        const val EXTRA_RECURRING_LEAD_MIN = "extra_recurring_lead_min"
    }
}
