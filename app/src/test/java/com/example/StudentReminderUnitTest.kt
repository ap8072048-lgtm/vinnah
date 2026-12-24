package com.example

import com.example.data.AssignmentPriority
import com.example.data.AssignmentStatus
import com.example.data.ClassColor
import com.example.data.ExamType
import com.example.notifications.ReminderScheduler
import com.example.util.AppLanguage
import com.example.util.DateTimeUtils
import com.example.util.EnglishStrings
import com.example.util.SwahiliStrings
import com.example.util.ThemeMode
import com.example.util.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentReminderUnitTest {

    @Test
    fun `language switching returns matching string bundles`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.SWAHILI, AppLanguage.fromCode("sw"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))

        assertEquals(EnglishStrings, stringsFor(AppLanguage.ENGLISH))
        assertEquals(SwahiliStrings, stringsFor(AppLanguage.SWAHILI))
        assertNotEquals(EnglishStrings.tabTimetable, SwahiliStrings.tabTimetable)
        assertNotEquals(EnglishStrings.notifTestTitle, SwahiliStrings.notifTestTitle)
        assertNotEquals(EnglishStrings.calendarInstructorPrefix, SwahiliStrings.calendarInstructorPrefix)
        assertNotEquals(EnglishStrings.calendarSeatPrefix, SwahiliStrings.calendarSeatPrefix)
    }

    @Test
    fun `all enum labels exist in English and Swahili`() {
        AssignmentPriority.entries.forEach { p ->
            assertTrue(EnglishStrings.priorityLabelOf(p).isNotBlank())
            assertTrue(SwahiliStrings.priorityLabelOf(p).isNotBlank())
        }
        AssignmentStatus.entries.forEach { s ->
            assertTrue(EnglishStrings.statusLabelOf(s).isNotBlank())
            assertTrue(SwahiliStrings.statusLabelOf(s).isNotBlank())
        }
        ExamType.entries.forEach { t ->
            assertTrue(EnglishStrings.examTypeLabelOf(t).isNotBlank())
            assertTrue(SwahiliStrings.examTypeLabelOf(t).isNotBlank())
        }
    }

    @Test
    fun `theme mode parser falls back to system`() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromName("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("INVALID"))
    }

    @Test
    fun `duration and reminder lead time format accurately`() {
        assertEquals("45m", DateTimeUtils.formatDuration(45))
        assertEquals("2h", DateTimeUtils.formatDuration(120))
        assertEquals("1h 30m", DateTimeUtils.formatDuration(90))

        assertEquals("15m before", DateTimeUtils.formatReminderLead(15L, EnglishStrings))
        assertEquals("Dak 15 kabla", DateTimeUtils.formatReminderLead(15L, SwahiliStrings))
        assertEquals("1 day before", DateTimeUtils.formatReminderLead(1440L, EnglishStrings))
        assertEquals("Siku 1 kabla", DateTimeUtils.formatReminderLead(1440L, SwahiliStrings))
    }

    @Test
    fun `relative due and exam countdown format in both languages`() {
        val now = 1_700_000_000_000L
        val twoHoursAgo = now - 2L * 3_600_000L
        val threeDaysAhead = now + 3L * 86_400_000L + 3_600_000L

        assertEquals("Overdue by 2h", DateTimeUtils.formatRelativeDue(twoHoursAgo, now, EnglishStrings))
        assertEquals("Imechelewa saa 2", DateTimeUtils.formatRelativeDue(twoHoursAgo, now, SwahiliStrings))

        val (enNum, enUnit) = DateTimeUtils.formatExamCountdownNumber(threeDaysAhead, now, EnglishStrings)
        assertEquals("3", enNum)
        assertEquals("days left", enUnit)

        val (swNum, swUnit) = DateTimeUtils.formatExamCountdownNumber(threeDaysAhead, now, SwahiliStrings)
        assertEquals("3", swNum)
        assertEquals("siku", swUnit)
    }

    @Test
    fun `next class trigger always lands in the future`() {
        val now = System.currentTimeMillis()
        val trigger = ReminderScheduler.computeNextClassTrigger(
            dayOfWeekIso = DateTimeUtils.currentIsoDayOfWeek(),
            startMinutes = DateTimeUtils.currentMinutesOfDay(),
            leadMinutes = 15L,
            nowMillis = now,
        )
        assertTrue("Expected next class trigger to be in the future", trigger > now + 15_000L)
    }

    @Test
    fun `course color assignment is deterministic and case insensitive`() {
        assertEquals(ClassColor.TEAL, ClassColor.forCourseCode(""))
        assertEquals(
            ClassColor.forCourseCode("csc 301"),
            ClassColor.forCourseCode("  CSC 301 "),
        )
    }
}
