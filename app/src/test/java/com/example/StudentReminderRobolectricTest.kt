package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.Assignment
import com.example.data.AssignmentPriority
import com.example.data.AssignmentStatus
import com.example.data.ClassSession
import com.example.data.Exam
import com.example.data.ExamType
import com.example.data.LocalPlannerStore
import com.example.notifications.BootReceiver
import com.example.notifications.ReminderScheduler
import com.example.util.AppLanguage
import com.example.util.SwahiliStrings
import com.example.util.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudentReminderRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("student_reminder_local_store", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("student_reminder_alarms", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `local planner store persists language theme and academic items`() {
        val store = LocalPlannerStore(context)
        store.setLanguage(AppLanguage.SWAHILI)
        store.setThemeMode(ThemeMode.DARK)
        store.saveProfile("Amina", "UDSM", 30L, true)

        val classId = store.saveClass(
            ClassSession(
                courseCode = "CSC 301",
                courseTitle = "Data Structures",
                dayOfWeek = 1L,
                startMinutes = 540L,
                endMinutes = 660L,
            )
        )
        val pendingTaskId = store.saveAssignment(
            Assignment(
                title = "Lab Report",
                dueDateMillis = System.currentTimeMillis() + 86_400_000L,
                priority = AssignmentPriority.HIGH.name,
                status = AssignmentStatus.PENDING.name,
            )
        )
        store.saveAssignment(
            Assignment(
                title = "Old Quiz",
                dueDateMillis = System.currentTimeMillis() - 86_400_000L,
                priority = AssignmentPriority.LOW.name,
                status = AssignmentStatus.COMPLETED.name,
            )
        )
        store.saveExam(
            Exam(
                subject = "Operating Systems",
                examDateMillis = System.currentTimeMillis() + 5L * 86_400_000L,
                examType = ExamType.MIDTERM.name,
            )
        )

        val reloaded = LocalPlannerStore(context)
        assertEquals(AppLanguage.SWAHILI, reloaded.language.value)
        assertEquals(ThemeMode.DARK, reloaded.themeMode.value)
        assertEquals("Amina", reloaded.localProfile.value.displayName)
        assertEquals(1, reloaded.localClasses.value.size)
        assertEquals(classId, reloaded.localClasses.value.first().id)
        assertEquals(2, reloaded.localAssignments.value.size)
        assertEquals(1, reloaded.localExams.value.size)

        val removed = reloaded.clearCompletedAssignments()
        assertEquals(1, removed)
        assertEquals(1, reloaded.localAssignments.value.size)
        assertEquals(pendingTaskId, reloaded.localAssignments.value.first().id)

        reloaded.clearLocalAcademicItems()
        assertTrue(reloaded.localClasses.value.isEmpty())
        assertTrue(reloaded.localAssignments.value.isEmpty())
        assertTrue(reloaded.localExams.value.isEmpty())
    }

    @Test
    fun `scheduler reads saved Swahili language and restores alarms on boot`() {
        val store = LocalPlannerStore(context)
        store.setLanguage(AppLanguage.SWAHILI)

        val strings = ReminderScheduler.readSavedStrings(context)
        assertEquals(SwahiliStrings, strings)

        val scheduler = ReminderScheduler(context)
        val now = System.currentTimeMillis()
        scheduler.syncReminders(
            classes = listOf(
                ClassSession(
                    id = "cls_1",
                    courseCode = "MTH 204",
                    courseTitle = "Statistics",
                    dayOfWeek = 2L,
                    startMinutes = 600L,
                    endMinutes = 720L,
                    reminderEnabled = true,
                    reminderMinutesBefore = 15L,
                )
            ),
            assignments = listOf(
                Assignment(
                    id = "asg_future",
                    title = "Future Task",
                    dueDateMillis = now + 2L * 86_400_000L,
                    reminderEnabled = true,
                    reminderMinutesBefore = 60L,
                ),
                Assignment(
                    id = "asg_past",
                    title = "Past Task",
                    dueDateMillis = now - 86_400_000L,
                    reminderEnabled = true,
                    reminderMinutesBefore = 60L,
                ),
            ),
            exams = listOf(
                Exam(
                    id = "exm_1",
                    subject = "DBMS Final",
                    examDateMillis = now + 7L * 86_400_000L,
                    reminderEnabled = true,
                    reminderMinutesBefore = 1440L,
                )
            ),
            globalEnabled = true,
            strings = strings,
        )

        val rescheduled = scheduler.rescheduleSavedAlarms()
        assertEquals(3, rescheduled)

        // Verify BootReceiver handles BOOT_COMPLETED safely without crashing
        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(3, scheduler.rescheduleSavedAlarms())
    }
}
