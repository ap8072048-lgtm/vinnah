package com.example.util

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.AssignmentPriority
import com.example.data.AssignmentStatus
import com.example.data.ExamType

enum class AppLanguage(val code: String, val nativeLabel: String, val shortLabel: String) {
    ENGLISH("en", "English", "EN"),
    SWAHILI("sw", "Kiswahili", "SW");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ThemeMode(val labelKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

@Immutable
interface AppStrings {
    val language: AppLanguage
    // App & Nav
    val appName: String
    val tabToday: String
    val tabTimetable: String
    val tabTasks: String
    val tabExams: String
    val tabSettings: String
    val addItem: String
    val addClass: String
    val addTask: String
    val addExam: String
    val cancel: String
    val save: String
    val update: String
    val delete: String
    val edit: String
    val ok: String
    val muted: String
    val searchPlaceholder: String
    val clearSearch: String
    val alertsTitle: String
    val focusTimerTitle: String
    val loadingSchedule: String
    val loadingTimetable: String
    val loadingAssignments: String
    val loadingExams: String
    // Greetings
    val goodMorning: String
    val goodAfternoon: String
    val goodEvening: String
    val defaultStudentName: String
    // Days
    val dayShortLabels: List<Pair<Int, String>>
    val dayFullNames: Map<Int, String>
    // Dashboard / Today
    val classesToday: String
    val pendingTasks: String
    val overdueWord: String
    val nextExam: String
    val inSessionNow: String
    val upNextToday: String
    val nextDeadline: String
    val getStarted: String
    val buildSemesterTitle: String
    val buildSemesterSubtitle: String
    val todaysTimetable: String
    val fullWeek: String
    val urgentDeadlines: String
    val allTasks: String
    val upcomingExams: String
    val viewAll: String
    val noClassesTodayTitle: String
    val noClassesTodayDesc: String
    val allCaughtUpTitle: String
    val allCaughtUpDesc: String
    val noExamsTitle: String
    val noExamsDesc: String
    val statusNow: String
    val statusDone: String
    val statusUpNext: String
    val addToCalendar: String
    val shareSchedule: String
    // Timetable
    val timetableTitle: String
    val dayView: String
    val weekView: String
    val todayTag: String
    val freeDay: String
    val noClassesFreeDesc: String
    val weeklyHoursLabel: (String) -> String
    val recurringCount: (Int) -> String
    val classesCount: (Int) -> String
    val overlapWarning: String
    // Assignments
    val assignmentsTitle: String
    val filterAll: String
    val filterPending: String
    val filterInProgress: String
    val filterOverdue: String
    val filterDone: String
    val sortDueDate: String
    val sortPriority: String
    val sortCourse: String
    val completedProgress: (Int, Int) -> String
    val noAssignmentsYet: String
    val noMatchingAssignments: String
    val noAssignmentsDesc: String
    val noMatchingDesc: String
    val completedPrefix: String
    val dueWord: String
    val markComplete: String
    val markIncomplete: String
    // Exams
    val examScheduleTitle: String
    val examSubtitle: String
    val upcoming: String
    val past: String
    val noPastExams: String
    val noUpcomingExams: String
    val noPastExamsDesc: String
    val noUpcomingExamsDesc: String
    val scheduleExam: String
    val nextBadgePrefix: String
    // Quick Add
    val quickAddTitle: String
    val quickAddSubtitle: String
    val quickAddClassTitle: String
    val quickAddClassDesc: String
    val quickAddTaskTitle: String
    val quickAddTaskDesc: String
    val quickAddExamTitle: String
    val quickAddExamDesc: String
    // Forms
    val addClassTitle: String
    val editClassTitle: String
    val courseCodeLabel: String
    val courseTitleLabel: String
    val dayOfWeekLabel: String
    val startTimeLabel: String
    val endTimeLabel: String
    val roomLabel: String
    val instructorLabel: String
    val colorAccentLabel: String
    val classReminderLabel: String
    val notesOptionalLabel: String
    val saveClassBtn: String
    val updateClassBtn: String
    val addAssignmentTitle: String
    val editAssignmentTitle: String
    val assignmentTitleLabel: String
    val dueDateTimeLabel: String
    val priorityLabel: String
    val statusLabel: String
    val detailsLabel: String
    val deadlineReminderLabel: String
    val saveAssignmentBtn: String
    val updateAssignmentBtn: String
    val scheduleExamTitle: String
    val editExamTitle: String
    val examSubjectLabel: String
    val seatRowLabel: String
    val venueLabel: String
    val examTypeLabel: String
    val dateStartTimeLabel: String
    val durationLabel: String
    val studyTopicsLabel: String
    val examReminderLabel: String
    val saveExamBtn: String
    val updateExamBtn: String
    // Settings
    val settingsTitle: String
    val accountSyncSection: String
    val signedOutBannerTitle: String
    val signedOutBannerDesc: String
    val signInWithGoogle: String
    val signingIn: String
    val syncedWithGoogle: String
    val syncNowButton: String
    val localItemsWaiting: (Int) -> String
    val signOut: String
    val languageSection: String
    val languageDesc: String
    val appearanceSection: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val profileSection: String
    val displayNameLabel: String
    val institutionLabel: String
    val remindersSection: String
    val deviceAlertsLabel: String
    val permissionGranted: String
    val permissionNeeded: String
    val allowNotifications: String
    val defaultLeadTimeLabel: String
    val testAlertButton: String
    val saveSettingsButton: String
    val toolsDataSection: String
    val shareScheduleDesc: String
    val clearCompletedTitle: String
    val clearCompletedDesc: String
    val openFocusTimerTitle: String
    val openFocusTimerDesc: String
    val modeLocalBadge: String
    val modeCloudBadge: String
    // Alerts sheet
    val alertsSubtitle: String
    val noAlertsTitle: String
    val noAlertsDesc: String
    val overdueAssignmentsHeader: String
    val upcomingClassesHeader: String
    val approachingExamsHeader: String
    // Focus timer
    val focusSubtitle: String
    val focusPresetQuick: String
    val focusPresetPomodoro: String
    val focusPresetDeep: String
    val focusPresetCustom: String
    val focusStudyMinutesLabel: String
    val focusBreakMinutesLabel: String
    val focusMinutesUnit: String
    val focusPhaseStudy: String
    val focusPhaseBreak: String
    val focusStart: String
    val focusPause: String
    val focusReset: String
    val focusLabelPlaceholder: String
    val focusCompleteMsg: String
    // Confirm dialogs
    val deleteClassTitle: String
    val deleteTaskTitle: String
    val deleteExamTitle: String
    val clearCompletedDialogTitle: String
    val clearCompletedDialogMsg: (Int) -> String
    val confirmDeleteMsg: (String) -> String
    // Feedback / validation
    val enterCourseCodeErr: String
    val enterCourseTitleErr: String
    val endAfterStartErr: String
    val enterAssignmentTitleErr: String
    val enterExamSubjectErr: String
    val enterNameErr: String
    val testSentMsg: String
    val grantNotifErr: String
    val prefsSavedMsg: String
    val clearedCompletedMsg: (Int) -> String
    val syncedToCloudMsg: (Int) -> String
    val reminderEnabledMsg: String
    val reminderMutedMsg: String
    val noCalendarAppMsg: String
    val localModeShort: String
    val cloudModeShort: String
    // Enums
    val priorityLabelOf: (AssignmentPriority) -> String
    val statusLabelOf: (AssignmentStatus) -> String
    val examTypeLabelOf: (ExamType) -> String
    // Relative / time helpers
    val atTime: String
    val minBefore: (Long) -> String
    val oneHrBefore: String
    val hrsBefore: (Long) -> String
    val oneDayBefore: String
    val daysBefore: (Long) -> String
    val wkBefore: (Long) -> String
    val dayLeft: String
    val daysLeft: String
    val hrLeft: String
    val hrsLeft: String
    val minLeft: String
    val liveWord: String
    val overdueByMin: (Long) -> String
    val overdueByHr: (Long) -> String
    val overdueByOneDay: String
    val overdueByDays: (Long) -> String
    val dueInMin: (Long) -> String
    val inHrs: (Long) -> String
    val tomorrowAt: (String) -> String
    val todayAt: (String) -> String
    val inDays: (Long) -> String
    // Notifications & Calendar export
    val notifChannelName: String
    val notifChannelDesc: String
    val notifDefaultTitle: String
    val notifDefaultMessage: String
    val notifDefaultCategory: String
    val notifClassCategory: String
    val notifClassMessage: (String, String) -> String
    val notifTaskTitle: (String) -> String
    val notifTaskMessage: (String, String) -> String
    val notifTaskCategory: String
    val notifExamTitle: (String) -> String
    val notifTestTitle: String
    val notifTestMessage: String
    val notifTestCategory: String
    val calendarInstructorPrefix: String
    val calendarSeatPrefix: String
    val removedItemMsg: (String) -> String
    val loadErrorMsg: String
    val saveErrorMsg: String
    val updateErrorMsg: String
    val deleteErrorMsg: String
}

object EnglishStrings : AppStrings {
    override val language = AppLanguage.ENGLISH
    override val appName = "Student Reminder"
    override val tabToday = "Today"
    override val tabTimetable = "Timetable"
    override val tabTasks = "Tasks"
    override val tabExams = "Exams"
    override val tabSettings = "Settings"
    override val addItem = "Add item"
    override val addClass = "Add Class"
    override val addTask = "Add Task"
    override val addExam = "Add Exam"
    override val cancel = "Cancel"
    override val save = "Save"
    override val update = "Update"
    override val delete = "Delete"
    override val edit = "Edit"
    override val ok = "OK"
    override val muted = "Muted"
    override val searchPlaceholder = "Search by title or course code"
    override val clearSearch = "Clear search"
    override val alertsTitle = "Alerts"
    override val focusTimerTitle = "Focus Timer"
    override val loadingSchedule = "Loading your schedule…"
    override val loadingTimetable = "Loading your timetable…"
    override val loadingAssignments = "Loading assignments…"
    override val loadingExams = "Loading exam schedule…"
    override val goodMorning = "Good morning"
    override val goodAfternoon = "Good afternoon"
    override val goodEvening = "Good evening"
    override val defaultStudentName = "Student"
    override val dayShortLabels = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    override val dayFullNames = mapOf(
        1 to "Monday", 2 to "Tuesday", 3 to "Wednesday", 4 to "Thursday",
        5 to "Friday", 6 to "Saturday", 7 to "Sunday",
    )
    override val classesToday = "Classes Today"
    override val pendingTasks = "Pending Tasks"
    override val overdueWord = "Overdue"
    override val nextExam = "Next Exam"
    override val inSessionNow = "IN SESSION NOW"
    override val upNextToday = "UP NEXT TODAY"
    override val nextDeadline = "NEXT DEADLINE"
    override val getStarted = "GET STARTED"
    override val buildSemesterTitle = "Build your semester plan"
    override val buildSemesterSubtitle = "Tap here to add your first class, assignment, or exam and let reminders keep you on track."
    override val todaysTimetable = "Today's Timetable"
    override val fullWeek = "Full week"
    override val urgentDeadlines = "Urgent Deadlines"
    override val allTasks = "All tasks"
    override val upcomingExams = "Upcoming Exams"
    override val viewAll = "View all"
    override val noClassesTodayTitle = "No classes scheduled today"
    override val noClassesTodayDesc = "Enjoy a clear study block or add your recurring lectures to build your daily timetable."
    override val allCaughtUpTitle = "You're all caught up"
    override val allCaughtUpDesc = "Add assignments and due dates so you get reminded well before submission deadlines."
    override val noExamsTitle = "No exams on the calendar"
    override val noExamsDesc = "Record midterms, finals, and lab tests to track countdowns, halls, and seat numbers."
    override val statusNow = "Now"
    override val statusDone = "Done"
    override val statusUpNext = "Up next"
    override val addToCalendar = "Add to Calendar"
    override val shareSchedule = "Share Schedule"
    override val timetableTitle = "Class Timetable"
    override val dayView = "Day"
    override val weekView = "Week"
    override val todayTag = "TODAY"
    override val freeDay = "Free"
    override val noClassesFreeDesc = "No lectures scheduled yet. Add a class session with its time, room, and reminder alert."
    override val weeklyHoursLabel: (String) -> String = { "$it / week" }
    override val recurringCount: (Int) -> String = { if (it == 1) "1 recurring class" else "$it recurring classes" }
    override val classesCount: (Int) -> String = { if (it == 1) "1 class" else "$it classes" }
    override val overlapWarning = "This time overlaps another class on the same day."
    override val assignmentsTitle = "Assignments"
    override val filterAll = "All"
    override val filterPending = "Pending"
    override val filterInProgress = "In Progress"
    override val filterOverdue = "Overdue"
    override val filterDone = "Done"
    override val sortDueDate = "Due date"
    override val sortPriority = "Priority"
    override val sortCourse = "Course"
    override val completedProgress: (Int, Int) -> String = { done, total -> "$done of $total completed" }
    override val noAssignmentsYet = "No assignments yet"
    override val noMatchingAssignments = "No matching assignments"
    override val noAssignmentsDesc = "Track essays, labs, and problem sets with priorities and automatic deadline alerts."
    override val noMatchingDesc = "Try clearing your search or switching the filter chip above."
    override val completedPrefix = "Completed"
    override val dueWord = "Due"
    override val markComplete = "Mark complete"
    override val markIncomplete = "Mark incomplete"
    override val examScheduleTitle = "Exam Schedule"
    override val examSubtitle = "Countdowns, halls, and seat details"
    override val upcoming = "Upcoming"
    override val past = "Past"
    override val noPastExams = "No past exams recorded"
    override val noUpcomingExams = "No upcoming exams"
    override val noPastExamsDesc = "Completed exams move here automatically once their scheduled time finishes."
    override val noUpcomingExamsDesc = "Add midterms, finals, quizzes, and lab tests to keep exam dates, venues, and seats in one place."
    override val scheduleExam = "Schedule exam"
    override val nextBadgePrefix = "NEXT"
    override val quickAddTitle = "Add to your planner"
    override val quickAddSubtitle = "Stay ahead with synced schedules and automatic reminders."
    override val quickAddClassTitle = "Class Session"
    override val quickAddClassDesc = "Add a recurring weekly lecture, lab, or tutorial"
    override val quickAddTaskTitle = "Assignment Deadline"
    override val quickAddTaskDesc = "Track coursework, due dates, priority, and progress"
    override val quickAddExamTitle = "Examination"
    override val quickAddExamDesc = "Schedule midterms, finals, quizzes with venue & seat"
    override val addClassTitle = "Add Class Session"
    override val editClassTitle = "Edit Class Session"
    override val courseCodeLabel = "Code *"
    override val courseTitleLabel = "Course title *"
    override val dayOfWeekLabel = "Day of week"
    override val startTimeLabel = "Start"
    override val endTimeLabel = "End"
    override val roomLabel = "Room / Hall"
    override val instructorLabel = "Instructor"
    override val colorAccentLabel = "Color accent"
    override val classReminderLabel = "Class reminder"
    override val notesOptionalLabel = "Notes (optional)"
    override val saveClassBtn = "Save Class"
    override val updateClassBtn = "Update Class"
    override val addAssignmentTitle = "Add Assignment"
    override val editAssignmentTitle = "Edit Assignment"
    override val assignmentTitleLabel = "Assignment title *"
    override val dueDateTimeLabel = "Due date & time"
    override val priorityLabel = "Priority"
    override val statusLabel = "Progress status"
    override val detailsLabel = "Details & instructions"
    override val deadlineReminderLabel = "Deadline reminder"
    override val saveAssignmentBtn = "Save Assignment"
    override val updateAssignmentBtn = "Update Assignment"
    override val scheduleExamTitle = "Schedule Exam"
    override val editExamTitle = "Edit Exam"
    override val examSubjectLabel = "Subject / Paper title *"
    override val seatRowLabel = "Seat / Row"
    override val venueLabel = "Venue / Examination Hall"
    override val examTypeLabel = "Exam type"
    override val dateStartTimeLabel = "Date & start time"
    override val durationLabel = "Duration"
    override val studyTopicsLabel = "Study topics & allowed items"
    override val examReminderLabel = "Exam reminder"
    override val saveExamBtn = "Save Exam"
    override val updateExamBtn = "Update Exam"
    override val settingsTitle = "Settings"
    override val accountSyncSection = "Google Account & Cloud Sync"
    override val signedOutBannerTitle = "Back up & sync your planner"
    override val signedOutBannerDesc = "You are using local mode right now. Sign in with Google to back up your classes, assignments, and exams across devices."
    override val signInWithGoogle = "Sign in with Google"
    override val signingIn = "Signing in…"
    override val syncedWithGoogle = "Synced to your Google account"
    override val syncNowButton = "Sync Local Data"
    override val localItemsWaiting: (Int) -> String = { if (it == 1) "1 local item ready to sync" else "$it local items ready to sync" }
    override val signOut = "Sign out"
    override val languageSection = "Language · Lugha"
    override val languageDesc = "Switch instantly between English and Kiswahili."
    override val appearanceSection = "Appearance"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val profileSection = "Student Profile"
    override val displayNameLabel = "Display name"
    override val institutionLabel = "School / University"
    override val remindersSection = "Reminders & Notifications"
    override val deviceAlertsLabel = "Device reminder alerts"
    override val permissionGranted = "Notifications allowed"
    override val permissionNeeded = "Permission needed on Android 13+"
    override val allowNotifications = "Allow Notifications"
    override val defaultLeadTimeLabel = "Default class reminder lead time"
    override val testAlertButton = "Test Alert"
    override val saveSettingsButton = "Save Settings"
    override val toolsDataSection = "Study Tools & Schedule Data"
    override val shareScheduleDesc = "Export a clean text summary of your classes, tasks, and exams."
    override val clearCompletedTitle = "Clear Completed Tasks"
    override val clearCompletedDesc = "Remove all finished assignments from your task list."
    override val openFocusTimerTitle = "Study Focus Timer"
    override val openFocusTimerDesc = "Launch a customizable Pomodoro study session with breaks."
    override val modeLocalBadge = "LOCAL"
    override val modeCloudBadge = "SYNCED"
    override val alertsSubtitle = "Overdue deadlines, today's classes, and approaching exams."
    override val noAlertsTitle = "No urgent alerts"
    override val noAlertsDesc = "Everything looks calm right now. You'll see overdue tasks and upcoming exams here."
    override val overdueAssignmentsHeader = "Overdue Assignments"
    override val upcomingClassesHeader = "Today's Remaining Classes"
    override val approachingExamsHeader = "Exams Within 7 Days"
    override val focusSubtitle = "Pick a preset or set your own study and break durations."
    override val focusPresetQuick = "15 / 3"
    override val focusPresetPomodoro = "25 / 5"
    override val focusPresetDeep = "50 / 10"
    override val focusPresetCustom = "Custom"
    override val focusStudyMinutesLabel = "Study"
    override val focusBreakMinutesLabel = "Break"
    override val focusMinutesUnit = "min"
    override val focusPhaseStudy = "STUDY FOCUS"
    override val focusPhaseBreak = "SHORT BREAK"
    override val focusStart = "Start"
    override val focusPause = "Pause"
    override val focusReset = "Reset"
    override val focusLabelPlaceholder = "What are you studying? (e.g., CSC 301 revision)"
    override val focusCompleteMsg = "Session complete! Great work."
    override val deleteClassTitle = "Delete class?"
    override val deleteTaskTitle = "Delete assignment?"
    override val deleteExamTitle = "Delete exam?"
    override val clearCompletedDialogTitle = "Clear completed tasks?"
    override val clearCompletedDialogMsg: (Int) -> String = { "Remove $it completed assignment(s) from your list?" }
    override val confirmDeleteMsg: (String) -> String = { "Remove \"$it\" and cancel its reminder?" }
    override val enterCourseCodeErr = "Please enter a course code."
    override val enterCourseTitleErr = "Please enter a course title."
    override val endAfterStartErr = "End time must be after start time."
    override val enterAssignmentTitleErr = "Please enter an assignment title."
    override val enterExamSubjectErr = "Please enter the exam subject."
    override val enterNameErr = "Please enter your name."
    override val testSentMsg = "Test notification sent"
    override val grantNotifErr = "Please grant notification permission in system settings."
    override val prefsSavedMsg = "Preferences saved"
    override val clearedCompletedMsg: (Int) -> String = { "Removed $it completed task(s)" }
    override val syncedToCloudMsg: (Int) -> String = { "Synced $it item(s) to Google Cloud" }
    override val reminderEnabledMsg = "Reminder enabled"
    override val reminderMutedMsg = "Reminder muted"
    override val noCalendarAppMsg = "No calendar app available on this device."
    override val localModeShort = "Local Mode"
    override val cloudModeShort = "Google Synced"
    override val priorityLabelOf: (AssignmentPriority) -> String = {
        when (it) {
            AssignmentPriority.HIGH -> "High"
            AssignmentPriority.MEDIUM -> "Medium"
            AssignmentPriority.LOW -> "Low"
        }
    }
    override val statusLabelOf: (AssignmentStatus) -> String = {
        when (it) {
            AssignmentStatus.PENDING -> "Pending"
            AssignmentStatus.IN_PROGRESS -> "In Progress"
            AssignmentStatus.COMPLETED -> "Completed"
        }
    }
    override val examTypeLabelOf: (ExamType) -> String = {
        when (it) {
            ExamType.MIDTERM -> "Midterm"
            ExamType.FINAL -> "Final"
            ExamType.QUIZ -> "Quiz"
            ExamType.LAB -> "Lab Exam"
            ExamType.ORAL -> "Oral"
        }
    }
    override val atTime = "At time"
    override val minBefore: (Long) -> String = { "${it}m before" }
    override val oneHrBefore = "1 hr before"
    override val hrsBefore: (Long) -> String = { "$it hrs before" }
    override val oneDayBefore = "1 day before"
    override val daysBefore: (Long) -> String = { "$it days before" }
    override val wkBefore: (Long) -> String = { "$it wk before" }
    override val dayLeft = "day left"
    override val daysLeft = "days left"
    override val hrLeft = "hr left"
    override val hrsLeft = "hrs left"
    override val minLeft = "min left"
    override val liveWord = "live"
    override val overdueByMin: (Long) -> String = { "Overdue by ${it}m" }
    override val overdueByHr: (Long) -> String = { "Overdue by ${it}h" }
    override val overdueByOneDay = "Overdue by 1 day"
    override val overdueByDays: (Long) -> String = { "Overdue by $it days" }
    override val dueInMin: (Long) -> String = { "Due in ${it}m" }
    override val inHrs: (Long) -> String = { "In ${it}h" }
    override val tomorrowAt: (String) -> String = { "Tomorrow · $it" }
    override val todayAt: (String) -> String = { "Today · $it" }
    override val inDays: (Long) -> String = { "In $it days" }
    override val notifChannelName = "Academic Reminders"
    override val notifChannelDesc = "Notifications for upcoming classes, assignment deadlines, and exam schedules."
    override val notifDefaultTitle = "Academic Reminder"
    override val notifDefaultMessage = "You have an upcoming academic activity."
    override val notifDefaultCategory = "Reminder"
    override val notifClassCategory = "Class Reminder"
    override val notifClassMessage: (String, String) -> String = { startTime, room ->
        if (room.isNotBlank()) "Starts at $startTime · $room" else "Starts at $startTime"
    }
    override val notifTaskTitle: (String) -> String = { "Deadline: $it" }
    override val notifTaskMessage: (String, String) -> String = { course, due ->
        if (course.isNotBlank()) "$course · Due $due" else "Due $due"
    }
    override val notifTaskCategory = "Assignment"
    override val notifExamTitle: (String) -> String = { "Exam: $it" }
    override val notifTestTitle = "Student Reminder is active"
    override val notifTestMessage = "You'll receive timely alerts for classes, assignments, and exams."
    override val notifTestCategory = "Test Alert"
    override val calendarInstructorPrefix = "Instructor"
    override val calendarSeatPrefix = "Seat"
    override val removedItemMsg: (String) -> String = { "Removed $it" }
    override val loadErrorMsg = "Unable to load your data right now."
    override val saveErrorMsg = "Couldn't save changes. Please try again."
    override val updateErrorMsg = "Couldn't update item. Please try again."
    override val deleteErrorMsg = "Couldn't delete item. Please try again."
}

object SwahiliStrings : AppStrings {
    override val language = AppLanguage.SWAHILI
    override val appName = "Student Reminder"
    override val tabToday = "Leo"
    override val tabTimetable = "Ratiba"
    override val tabTasks = "Kazi"
    override val tabExams = "Mitihani"
    override val tabSettings = "Mipangilio"
    override val addItem = "Ongeza"
    override val addClass = "Ongeza Kipindi"
    override val addTask = "Ongeza Kazi"
    override val addExam = "Ongeza Mtihani"
    override val cancel = "Ghairi"
    override val save = "Hifadhi"
    override val update = "Sasisha"
    override val delete = "Futa"
    override val edit = "Hariri"
    override val ok = "Sawa"
    override val muted = "Imezimwa"
    override val searchPlaceholder = "Tafuta kwa jina au msimbo wa kozi"
    override val clearSearch = "Futa utafutaji"
    override val alertsTitle = "Taarifa"
    override val focusTimerTitle = "Kipima Muda"
    override val loadingSchedule = "Inapakia ratiba yako…"
    override val loadingTimetable = "Inapakia ratiba ya vipindi…"
    override val loadingAssignments = "Inapakia kazi za masomo…"
    override val loadingExams = "Inapakia ratiba ya mitihani…"
    override val goodMorning = "Habari za asubuhi"
    override val goodAfternoon = "Habari za mchana"
    override val goodEvening = "Habari za jioni"
    override val defaultStudentName = "Mwanafunzi"
    override val dayShortLabels = listOf(1 to "Jtt", 2 to "Jnn", 3 to "Jtn", 4 to "Alh", 5 to "Ijm", 6 to "Jms", 7 to "Jpl")
    override val dayFullNames = mapOf(
        1 to "Jumatatu", 2 to "Jumanne", 3 to "Jumatano", 4 to "Alhamisi",
        5 to "Ijumaa", 6 to "Jumamosi", 7 to "Jumapili",
    )
    override val classesToday = "Vipindi vya Leo"
    override val pendingTasks = "Kazi Zinazosubiri"
    override val overdueWord = "Zimechelewa"
    override val nextExam = "Mtihani Ujao"
    override val inSessionNow = "KINAENDELEA SASA"
    override val upNextToday = "KINACHOFUATA LEO"
    override val nextDeadline = "MWISHO UJAO"
    override val getStarted = "ANZA SASA"
    override val buildSemesterTitle = "Jenga mpango wa muhula wako"
    override val buildSemesterSubtitle = "Gusa hapa kuongeza kipindi, kazi, au mtihani wako wa kwanza ili upate vikumbusho kwa wakati."
    override val todaysTimetable = "Ratiba ya Leo"
    override val fullWeek = "Wiki nzima"
    override val urgentDeadlines = "Kazi za Haraka"
    override val allTasks = "Kazi zote"
    override val upcomingExams = "Mitihani Ijayo"
    override val viewAll = "Ona yote"
    override val noClassesTodayTitle = "Hakuna vipindi leo"
    override val noClassesTodayDesc = "Tumia muda huu kujisomea au ongeza vipindi vyako vya kila wiki."
    override val allCaughtUpTitle = "Umekamilisha kazi zote"
    override val allCaughtUpDesc = "Ongeza kazi za masomo na tarehe za mwisho ili upate ukumbusho mapema."
    override val noExamsTitle = "Hakuna mitihani kwenye kalenda"
    override val noExamsDesc = "Weka mitihani ya kati, ya mwisho, na ya maabara kufuatilia muda na kumbi."
    override val statusNow = "Sasa"
    override val statusDone = "Imepita"
    override val statusUpNext = "Kijacho"
    override val addToCalendar = "Weka Kalendani"
    override val shareSchedule = "Shiriki Ratiba"
    override val timetableTitle = "Ratiba ya Vipindi"
    override val dayView = "Siku"
    override val weekView = "Wiki"
    override val todayTag = "LEO"
    override val freeDay = "Huru"
    override val noClassesFreeDesc = "Hakuna vipindi bado. Ongeza kipindi pamoja na muda, chumba, na kikumbusho."
    override val weeklyHoursLabel: (String) -> String = { "$it / wiki" }
    override val recurringCount: (Int) -> String = { if (it == 1) "Kipindi 1 cha wiki" else "Vipindi $it vya wiki" }
    override val classesCount: (Int) -> String = { if (it == 1) "Kipindi 1" else "Vipindi $it" }
    override val overlapWarning = "Muda huu unaingiliana na kipindi kingine siku hiyohiyo."
    override val assignmentsTitle = "Kazi za Masomo"
    override val filterAll = "Zote"
    override val filterPending = "Zinasubiri"
    override val filterInProgress = "Zinaendelea"
    override val filterOverdue = "Zimechelewa"
    override val filterDone = "Kamili"
    override val sortDueDate = "Tarehe"
    override val sortPriority = "Kipaumbele"
    override val sortCourse = "Kozi"
    override val completedProgress: (Int, Int) -> String = { done, total -> "$done kati ya $total zimekamilika" }
    override val noAssignmentsYet = "Hakuna kazi bado"
    override val noMatchingAssignments = "Hakuna kazi zinazolingana"
    override val noAssignmentsDesc = "Fuatilia insha, maabara, na mazoezi yenye vipaumbele na vikumbusho vya mwisho."
    override val noMatchingDesc = "Jaribu kufuta utafutaji au kubadilisha kichujio hapo juu."
    override val completedPrefix = "Imekamilika"
    override val dueWord = "Mwisho"
    override val markComplete = "Weka imekamilika"
    override val markIncomplete = "Rudisha haijakamilika"
    override val examScheduleTitle = "Ratiba ya Mitihani"
    override val examSubtitle = "Muda uliobaki, kumbi, na namba ya kiti"
    override val upcoming = "Ijayo"
    override val past = "Iliyopita"
    override val noPastExams = "Hakuna mitihani iliyopita"
    override val noUpcomingExams = "Hakuna mitihani ijayo"
    override val noPastExamsDesc = "Mitihani iliyopita huonekana hapa baada ya muda wake kumalizika."
    override val noUpcomingExamsDesc = "Ongeza mitihani yako kufuatilia tarehe, ukumbi, na namba ya kiti."
    override val scheduleExam = "Panga mtihani"
    override val nextBadgePrefix = "UJAO"
    override val quickAddTitle = "Ongeza kwenye mpangilio"
    override val quickAddSubtitle = "Kaa mbele kwa ratiba iliyopangwa na vikumbusho otomatiki."
    override val quickAddClassTitle = "Kipindi cha Darasa"
    override val quickAddClassDesc = "Ongeza mhadhara, maabara, au semina ya kila wiki"
    override val quickAddTaskTitle = "Kazi ya Masomo"
    override val quickAddTaskDesc = "Fuatilia tarehe ya mwisho, kipaumbele, na maendeleo"
    override val quickAddExamTitle = "Mtihani"
    override val quickAddExamDesc = "Panga mitihani ya kati, ya mwisho, na majaribio"
    override val addClassTitle = "Ongeza Kipindi"
    override val editClassTitle = "Hariri Kipindi"
    override val courseCodeLabel = "Msimbo *"
    override val courseTitleLabel = "Jina la kozi *"
    override val dayOfWeekLabel = "Siku ya wiki"
    override val startTimeLabel = "Kuanza"
    override val endTimeLabel = "Kumaliza"
    override val roomLabel = "Chumba / Ukumbi"
    override val instructorLabel = "Mwalimu"
    override val colorAccentLabel = "Rangi ya utambulisho"
    override val classReminderLabel = "Kikumbusho cha kipindi"
    override val notesOptionalLabel = "Maelezo (si lazima)"
    override val saveClassBtn = "Hifadhi Kipindi"
    override val updateClassBtn = "Sasisha Kipindi"
    override val addAssignmentTitle = "Ongeza Kazi"
    override val editAssignmentTitle = "Hariri Kazi"
    override val assignmentTitleLabel = "Jina la kazi *"
    override val dueDateTimeLabel = "Tarehe na saa ya mwisho"
    override val priorityLabel = "Kipaumbele"
    override val statusLabel = "Hali ya maendeleo"
    override val detailsLabel = "Maelekezo na maelezo"
    override val deadlineReminderLabel = "Kikumbusho cha mwisho"
    override val saveAssignmentBtn = "Hifadhi Kazi"
    override val updateAssignmentBtn = "Sasisha Kazi"
    override val scheduleExamTitle = "Panga Mtihani"
    override val editExamTitle = "Hariri Mtihani"
    override val examSubjectLabel = "Somo / Jina la mtihani *"
    override val seatRowLabel = "Kiti / Mstari"
    override val venueLabel = "Ukumbi wa Mtihani"
    override val examTypeLabel = "Aina ya mtihani"
    override val dateStartTimeLabel = "Tarehe na saa ya kuanza"
    override val durationLabel = "Muda"
    override val studyTopicsLabel = "Mada za kusoma na vifaa"
    override val examReminderLabel = "Kikumbusho cha mtihani"
    override val saveExamBtn = "Hifadhi Mtihani"
    override val updateExamBtn = "Sasisha Mtihani"
    override val settingsTitle = "Mipangilio"
    override val accountSyncSection = "Akaunti ya Google na Hifadhi"
    override val signedOutBannerTitle = "Hifadhi na sawazisha ratiba yako"
    override val signedOutBannerDesc = "Unatumia hali ya kifaa kwa sasa. Ingia na Google kuhifadhi vipindi, kazi, na mitihani yako mtandaoni kwenye vifaa vyote."
    override val signInWithGoogle = "Ingia na Google"
    override val signingIn = "Inaingia…"
    override val syncedWithGoogle = "Imesawazishwa na akaunti yako ya Google"
    override val syncNowButton = "Sawazisha Data"
    override val localItemsWaiting: (Int) -> String = { if (it == 1) "Kipengee 1 kipo tayari kusawazishwa" else "Vipengee $it vipo tayari kusawazishwa" }
    override val signOut = "Toka"
    override val languageSection = "Lugha · Language"
    override val languageDesc = "Badilisha mara moja kati ya Kiswahili na Kiingereza."
    override val appearanceSection = "Muonekano"
    override val themeSystem = "Mfumo"
    override val themeLight = "Mwangaza"
    override val themeDark = "Giza"
    override val profileSection = "Wasifu wa Mwanafunzi"
    override val displayNameLabel = "Jina lako"
    override val institutionLabel = "Shule / Chuo Kikuu"
    override val remindersSection = "Vikumbusho na Arifa"
    override val deviceAlertsLabel = "Arifa za kikumbusho"
    override val permissionGranted = "Arifa zimeruhusiwa"
    override val permissionNeeded = "Ruhusa inahitajika kwenye Android 13+"
    override val allowNotifications = "Ruhusu Arifa"
    override val defaultLeadTimeLabel = "Muda wa kawaida wa kikumbusho"
    override val testAlertButton = "Jaribu Arifa"
    override val saveSettingsButton = "Hifadhi Mipangilio"
    override val toolsDataSection = "Zana za Masomo na Data"
    override val shareScheduleDesc = "Tuma muhtasari wa ratiba, kazi, na mitihani yako."
    override val clearCompletedTitle = "Futa Kazi Zilizokamilika"
    override val clearCompletedDesc = "Ondoa kazi zote zilizokwisha kwenye orodha yako."
    override val openFocusTimerTitle = "Kipima Muda cha Kusoma"
    override val openFocusTimerDesc = "Anza kipindi cha umakini (Pomodoro) unachoweza kupanga muda wake."
    override val modeLocalBadge = "KIFAA"
    override val modeCloudBadge = "WINGU"
    override val alertsSubtitle = "Kazi zilizochelewa, vipindi vya leo, na mitihani iliyo karibu."
    override val noAlertsTitle = "Hakuna taarifa za haraka"
    override val noAlertsDesc = "Kila kitu kipo shwari. Kazi zilizochelewa na mitihani ijayo itaonekana hapa."
    override val overdueAssignmentsHeader = "Kazi Zilizochelewa"
    override val upcomingClassesHeader = "Vipindi Vilivyobaki Leo"
    override val approachingExamsHeader = "Mitihani Ndani ya Siku 7"
    override val focusSubtitle = "Chagua muda au panga dakika zako za kusoma na mapumziko."
    override val focusPresetQuick = "15 / 3"
    override val focusPresetPomodoro = "25 / 5"
    override val focusPresetDeep = "50 / 10"
    override val focusPresetCustom = "Binafsi"
    override val focusStudyMinutesLabel = "Kusoma"
    override val focusBreakMinutesLabel = "Mapumziko"
    override val focusMinutesUnit = "dak"
    override val focusPhaseStudy = "MUDA WA KUSOMA"
    override val focusPhaseBreak = "MAPUMZIKO MAFUPI"
    override val focusStart = "Anza"
    override val focusPause = "Simama"
    override val focusReset = "Anza Upya"
    override val focusLabelPlaceholder = "Unasoma nini? (mfano, Marudio ya CSC 301)"
    override val focusCompleteMsg = "Kipindi kimekamilika! Kazi nzuri."
    override val deleteClassTitle = "Futa kipindi?"
    override val deleteTaskTitle = "Futa kazi?"
    override val deleteExamTitle = "Futa mtihani?"
    override val clearCompletedDialogTitle = "Futa kazi zilizokamilika?"
    override val clearCompletedDialogMsg: (Int) -> String = { "Ondoa kazi $it zilizokamilika kwenye orodha yako?" }
    override val confirmDeleteMsg: (String) -> String = { "Ondoa \"$it\" na ghairi kikumbusho chake?" }
    override val enterCourseCodeErr = "Tafadhali weka msimbo wa kozi."
    override val enterCourseTitleErr = "Tafadhali weka jina la kozi."
    override val endAfterStartErr = "Muda wa kumaliza lazima uwe baada ya muda wa kuanza."
    override val enterAssignmentTitleErr = "Tafadhali weka jina la kazi."
    override val enterExamSubjectErr = "Tafadhali weka jina la somo la mtihani."
    override val enterNameErr = "Tafadhali weka jina lako."
    override val testSentMsg = "Arifa ya majaribio imetumwa"
    override val grantNotifErr = "Tafadhali ruhusu arifa kwenye mipangilio ya simu."
    override val prefsSavedMsg = "Mipangilio imehifadhiwa"
    override val clearedCompletedMsg: (Int) -> String = { "Kazi $it zilizokamilika zimeondolewa" }
    override val syncedToCloudMsg: (Int) -> String = { "Vipengee $it vimesawazishwa na Google" }
    override val reminderEnabledMsg = "Kikumbusho kimewashwa"
    override val reminderMutedMsg = "Kikumbusho kimezimwa"
    override val noCalendarAppMsg = "Hakuna programu ya kalenda kwenye kifaa hiki."
    override val localModeShort = "Hali ya Kifaa"
    override val cloudModeShort = "Google Cloud"
    override val priorityLabelOf: (AssignmentPriority) -> String = {
        when (it) {
            AssignmentPriority.HIGH -> "Juu"
            AssignmentPriority.MEDIUM -> "Kati"
            AssignmentPriority.LOW -> "Chini"
        }
    }
    override val statusLabelOf: (AssignmentStatus) -> String = {
        when (it) {
            AssignmentStatus.PENDING -> "Inasubiri"
            AssignmentStatus.IN_PROGRESS -> "Inaendelea"
            AssignmentStatus.COMPLETED -> "Kamili"
        }
    }
    override val examTypeLabelOf: (ExamType) -> String = {
        when (it) {
            ExamType.MIDTERM -> "Kati ya Muhula"
            ExamType.FINAL -> "Mtihani wa Mwisho"
            ExamType.QUIZ -> "Jaribio"
            ExamType.LAB -> "Maabara"
            ExamType.ORAL -> "Mdomo"
        }
    }
    override val atTime = "Wakati huo"
    override val minBefore: (Long) -> String = { "Dak $it kabla" }
    override val oneHrBefore = "Saa 1 kabla"
    override val hrsBefore: (Long) -> String = { "Saa $it kabla" }
    override val oneDayBefore = "Siku 1 kabla"
    override val daysBefore: (Long) -> String = { "Siku $it kabla" }
    override val wkBefore: (Long) -> String = { "Wiki $it kabla" }
    override val dayLeft = "siku"
    override val daysLeft = "siku"
    override val hrLeft = "saa"
    override val hrsLeft = "saa"
    override val minLeft = "dak"
    override val liveWord = "sasa"
    override val overdueByMin: (Long) -> String = { "Imechelewa dak $it" }
    override val overdueByHr: (Long) -> String = { "Imechelewa saa $it" }
    override val overdueByOneDay = "Imechelewa siku 1"
    override val overdueByDays: (Long) -> String = { "Imechelewa siku $it" }
    override val dueInMin: (Long) -> String = { "Imebaki dak $it" }
    override val inHrs: (Long) -> String = { "Baada ya saa $it" }
    override val tomorrowAt: (String) -> String = { "Kesho · $it" }
    override val todayAt: (String) -> String = { "Leo · $it" }
    override val inDays: (Long) -> String = { "Baada ya siku $it" }
    override val notifChannelName = "Vikumbusho vya Masomo"
    override val notifChannelDesc = "Arifa za vipindi vijavyo, tarehe za mwisho za kazi, na ratiba za mitihani."
    override val notifDefaultTitle = "Kikumbusho cha Masomo"
    override val notifDefaultMessage = "Una shughuli ya masomo inayokaribia."
    override val notifDefaultCategory = "Kikumbusho"
    override val notifClassCategory = "Kikumbusho cha Kipindi"
    override val notifClassMessage: (String, String) -> String = { startTime, room ->
        if (room.isNotBlank()) "Kinaanza saa $startTime · $room" else "Kinaanza saa $startTime"
    }
    override val notifTaskTitle: (String) -> String = { "Mwisho: $it" }
    override val notifTaskMessage: (String, String) -> String = { course, due ->
        if (course.isNotBlank()) "$course · Mwisho $due" else "Mwisho $due"
    }
    override val notifTaskCategory = "Kazi"
    override val notifExamTitle: (String) -> String = { "Mtihani: $it" }
    override val notifTestTitle = "Student Reminder inafanya kazi"
    override val notifTestMessage = "Utapokea arifa kwa wakati kwa vipindi, kazi, na mitihani."
    override val notifTestCategory = "Arifa ya Majaribio"
    override val calendarInstructorPrefix = "Mwalimu"
    override val calendarSeatPrefix = "Kiti"
    override val removedItemMsg: (String) -> String = { "$it imeondolewa" }
    override val loadErrorMsg = "Imeshindwa kupakia data yako kwa sasa."
    override val saveErrorMsg = "Imeshindwa kuhifadhi mabadiliko. Jaribu tena."
    override val updateErrorMsg = "Imeshindwa kusasisha kipengee. Jaribu tena."
    override val deleteErrorMsg = "Imeshindwa kufuta kipengee. Jaribu tena."
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.SWAHILI -> SwahiliStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
