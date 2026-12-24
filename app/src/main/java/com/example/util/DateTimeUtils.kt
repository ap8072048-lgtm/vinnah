package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object DateTimeUtils {
    private val fullDateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    private val dateYearFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val shortDateTimeFormat = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())

    val isoDayLabels = listOf(
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri",
        6 to "Sat",
        7 to "Sun",
    )

    val isoDayFullNames = mapOf(
        1 to "Monday",
        2 to "Tuesday",
        3 to "Wednesday",
        4 to "Thursday",
        5 to "Friday",
        6 to "Saturday",
        7 to "Sunday",
    )

    fun currentIsoDayOfWeek(): Int {
        val cal = Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun formatMinutesOfDay(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 1439)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, clamped / 60)
            set(Calendar.MINUTE, clamped % 60)
            set(Calendar.SECOND, 0)
        }
        return timeFormat.format(cal.time)
    }

    fun formatMinutesCompact(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 1439)
        val h = clamped / 60
        val m = clamped % 60
        return String.format(Locale.getDefault(), "%02d:%02d", h, m)
    }

    fun formatDuration(minutes: Int): String {
        if (minutes < 60) return "${minutes}m"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }

    fun formatGreetingHeader(strings: AppStrings = EnglishStrings): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> strings.goodMorning
            hour < 17 -> strings.goodAfternoon
            else -> strings.goodEvening
        }
    }

    fun formatTodayLabel(): String = fullDateFormat.format(Date())

    fun formatDateTime(millis: Long): String = shortDateTimeFormat.format(Date(millis))

    fun formatDateWithYear(millis: Long): String = dateYearFormat.format(Date(millis))

    fun formatShortDate(millis: Long): String = shortDateFormat.format(Date(millis))

    fun formatTime(millis: Long): String = timeFormat.format(Date(millis))

    fun formatRelativeDue(
        targetMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        strings: AppStrings = EnglishStrings,
    ): String {
        val diff = targetMillis - nowMillis
        val absDiff = abs(diff)
        val mins = absDiff / 60_000L
        val hours = mins / 60L
        val days = hours / 24L

        return when {
            diff < 0L -> when {
                mins < 60L -> strings.overdueByMin(mins.coerceAtLeast(1))
                hours < 24L -> strings.overdueByHr(hours)
                days == 1L -> strings.overdueByOneDay
                else -> strings.overdueByDays(days)
            }
            mins < 60L -> strings.dueInMin(mins.coerceAtLeast(1))
            hours < 24L -> if (isSameDay(targetMillis, nowMillis)) {
                strings.todayAt(formatTime(targetMillis))
            } else {
                strings.inHrs(hours)
            }
            days == 1L -> strings.tomorrowAt(formatTime(targetMillis))
            days < 7L -> strings.inDays(days)
            else -> formatShortDate(targetMillis)
        }
    }

    fun formatExamCountdownNumber(
        targetMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        strings: AppStrings = EnglishStrings,
    ): Pair<String, String> {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) return strings.liveWord.uppercase() to strings.liveWord
        val hours = diff / 3_600_000L
        val days = diff / 86_400_000L
        return when {
            days >= 1L -> "$days" to if (days == 1L) strings.dayLeft else strings.daysLeft
            hours >= 1L -> "$hours" to if (hours == 1L) strings.hrLeft else strings.hrsLeft
            else -> "${(diff / 60_000L).coerceAtLeast(1)}" to strings.minLeft
        }
    }

    fun formatReminderLead(minutes: Long, strings: AppStrings = EnglishStrings): String = when {
        minutes <= 0L -> strings.atTime
        minutes < 60L -> strings.minBefore(minutes)
        minutes == 60L -> strings.oneHrBefore
        minutes < 1440L -> strings.hrsBefore(minutes / 60)
        minutes == 1440L -> strings.oneDayBefore
        minutes < 10080L -> strings.daysBefore(minutes / 1440)
        else -> strings.wkBefore(minutes / 10080)
    }

    fun nextClassOccurrenceMillis(dayOfWeekIso: Int, startMinutes: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val targetCalDay = when (dayOfWeekIso) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            7 -> Calendar.SUNDAY
            else -> Calendar.MONDAY
        }
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_WEEK, targetCalDay)
            set(Calendar.HOUR_OF_DAY, startMinutes / 60)
            set(Calendar.MINUTE, startMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.WEEK_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun isSameDay(aMillis: Long, bMillis: Long): Boolean {
        val a = Calendar.getInstance().apply { timeInMillis = aMillis }
        val b = Calendar.getInstance().apply { timeInMillis = bMillis }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    fun combineDateAndTime(dateMillisUtcFromPicker: Long, hourOfDay: Int, minute: Int): Long {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = dateMillisUtcFromPicker
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utc.get(Calendar.YEAR))
            set(Calendar.MONTH, utc.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun defaultDateMillis(daysFromNow: Int, hourOfDay: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromNow)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
