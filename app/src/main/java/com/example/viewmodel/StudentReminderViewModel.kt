package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Assignment
import com.example.data.AssignmentPriority
import com.example.data.AssignmentStatus
import com.example.data.ClassColor
import com.example.data.ClassSession
import com.example.data.Exam
import com.example.data.ExamType
import com.example.data.LocalPlannerStore
import com.example.data.StudentReminderRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.notifications.ReminderScheduler
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DateTimeUtils
import com.example.util.ThemeMode
import com.example.util.stringsFor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudentReminderViewModel(
    private val repository: StudentReminderRepository,
    private val localStore: LocalPlannerStore,
    private val reminderScheduler: ReminderScheduler,
    private val auth: FirebaseAuth = Firebase.auth,
) : ViewModel() {

    private val _currentUser = MutableStateFlow(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    val language: StateFlow<AppLanguage> = localStore.language
    val themeMode: StateFlow<ThemeMode> = localStore.themeMode

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isSyncingLocal = MutableStateFlow(false)
    val isSyncingLocal: StateFlow<Boolean> = _isSyncingLocal.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val localItemCount: StateFlow<Int> = combine(
        localStore.localClasses,
        localStore.localAssignments,
        localStore.localExams,
    ) { c, a, e -> c.size + a.size + e.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val prevUid = _currentUser.value?.uid
        val nextUser = firebaseAuth.currentUser
        _currentUser.value = nextUser
        if (nextUser != null && nextUser.uid != prevUid) {
            onUserSignedIn(nextUser)
        }
    }

    private fun <T> Flow<T>.asCloudUiState(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: currentStrings().loadErrorMsg))
            }

    val profileState: StateFlow<UiState<UserProfile?>> = _currentUser
        .flatMapLatest { user ->
            if (user == null) {
                localStore.localProfile.map<UserProfile, UiState<UserProfile?>> { UiState.Success(it) }
            } else {
                repository.observeProfile(user.uid).asCloudUiState("profile")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(localStore.localProfile.value),
        )

    val classesState: StateFlow<UiState<List<ClassSession>>> = _currentUser
        .flatMapLatest { user ->
            if (user == null) {
                localStore.localClasses.map<List<ClassSession>, UiState<List<ClassSession>>> { UiState.Success(it) }
            } else {
                repository.observeClasses(user.uid).asCloudUiState("classes")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(localStore.localClasses.value),
        )

    val assignmentsState: StateFlow<UiState<List<Assignment>>> = _currentUser
        .flatMapLatest { user ->
            if (user == null) {
                localStore.localAssignments.map<List<Assignment>, UiState<List<Assignment>>> { UiState.Success(it) }
            } else {
                repository.observeAssignments(user.uid).asCloudUiState("assignments")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(localStore.localAssignments.value),
        )

    val examsState: StateFlow<UiState<List<Exam>>> = _currentUser
        .flatMapLatest { user ->
            if (user == null) {
                localStore.localExams.map<List<Exam>, UiState<List<Exam>>> { UiState.Success(it) }
            } else {
                repository.observeExams(user.uid).asCloudUiState("exams")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(localStore.localExams.value),
        )

    private fun currentStrings(): AppStrings = stringsFor(language.value)

    init {
        auth.addAuthStateListener(authStateListener)
        auth.currentUser?.let { existing -> onUserSignedIn(existing) }

        // Keep device AlarmManager reminders synced in both Local and Cloud modes
        // and immediately re-label scheduled notifications when language switches
        viewModelScope.launch {
            combine(
                profileState,
                classesState,
                assignmentsState,
                examsState,
                language,
            ) { profile, classes, assignments, exams, lang ->
                if (classes is UiState.Success && assignments is UiState.Success && exams is UiState.Success) {
                    val globalEnabled = (profile as? UiState.Success)?.data?.notificationsEnabled ?: true
                    SyncPayload(classes.data, assignments.data, exams.data, globalEnabled, stringsFor(lang))
                } else {
                    null
                }
            }.collect { payload ->
                if (payload != null) {
                    reminderScheduler.syncReminders(
                        classes = payload.classes,
                        assignments = payload.assignments,
                        exams = payload.exams,
                        globalEnabled = payload.globalEnabled,
                        strings = payload.strings,
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
    }

    private fun onUserSignedIn(user: FirebaseUser) {
        viewModelScope.launch {
            val fallbackName = user.displayName.orEmpty()
                .ifBlank { user.email?.substringBefore("@").orEmpty() }
                .ifBlank { localStore.localProfile.value.displayName }
                .ifBlank { "Student" }
            repository.ensureUserProfile(
                userId = user.uid,
                displayName = fallbackName,
                email = user.email,
            )
            // Automatically migrate any items entered before signing in so zero effort is lost
            val pendingCount = localStore.localClasses.value.size +
                localStore.localAssignments.value.size +
                localStore.localExams.value.size
            if (pendingCount > 0) {
                syncLocalDataToCloud()
            }
        }
    }

    fun syncLocalDataToCloud() {
        val user = _currentUser.value ?: return
        if (_isSyncingLocal.value) return
        val localClasses = localStore.localClasses.value
        val localAssignments = localStore.localAssignments.value
        val localExams = localStore.localExams.value
        if (localClasses.isEmpty() && localAssignments.isEmpty() && localExams.isEmpty()) return

        viewModelScope.launch {
            _isSyncingLocal.value = true
            var uploaded = 0
            localClasses.forEach { session ->
                if (repository.saveClassSession(user.uid, session.copy(id = "", userId = user.uid)).isSuccess) {
                    uploaded++
                }
            }
            localAssignments.forEach { task ->
                if (repository.saveAssignment(user.uid, task.copy(id = "", userId = user.uid)).isSuccess) {
                    uploaded++
                }
            }
            localExams.forEach { exam ->
                if (repository.saveExam(user.uid, exam.copy(id = "", userId = user.uid)).isSuccess) {
                    uploaded++
                }
            }
            val totalAttempted = localClasses.size + localAssignments.size + localExams.size
            if (uploaded == totalAttempted) {
                localStore.clearLocalAcademicItems()
            }
            _isSyncingLocal.value = false
            if (uploaded > 0) {
                _events.tryEmit(currentStrings().syncedToCloudMsg(uploaded))
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        localStore.setLanguage(lang)
    }

    fun setThemeMode(mode: ThemeMode) {
        localStore.setThemeMode(mode)
    }

    fun findClassConflict(candidate: ClassSession): ClassSession? {
        val currentList = (classesState.value as? UiState.Success)?.data.orEmpty()
        return currentList.firstOrNull { existing ->
            existing.id != candidate.id &&
                existing.dayOfWeek == candidate.dayOfWeek &&
                candidate.startMinutes < existing.endMinutes &&
                candidate.endMinutes > existing.startMinutes
        }
    }

    fun saveProfile(
        displayName: String,
        institution: String,
        defaultReminderMinutes: Long,
        notificationsEnabled: Boolean,
        onComplete: () -> Unit = {},
    ) {
        val user = _currentUser.value
        if (user == null) {
            localStore.saveProfile(displayName, institution, defaultReminderMinutes, notificationsEnabled)
            _events.tryEmit(currentStrings().prefsSavedMsg)
            onComplete()
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateProfilePreferences(
                userId = user.uid,
                displayName = displayName,
                institution = institution,
                defaultReminderMinutes = defaultReminderMinutes,
                notificationsEnabled = notificationsEnabled,
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit(currentStrings().prefsSavedMsg)
                    onComplete()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: currentStrings().saveErrorMsg)
                },
            )
        }
    }

    fun saveClassSession(session: ClassSession, onSuccess: () -> Unit = {}) {
        val user = _currentUser.value
        if (user == null) {
            localStore.saveClass(session)
            _events.tryEmit("${session.courseCode.trim()} ✓")
            onSuccess()
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveClassSession(user.uid, session)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("${session.courseCode.trim()} ✓")
                    onSuccess()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: currentStrings().saveErrorMsg)
                },
            )
        }
    }

    fun toggleClassReminder(session: ClassSession) {
        val next = !session.reminderEnabled
        val user = _currentUser.value
        if (user == null) {
            localStore.toggleClassReminder(session.id, next)
            _events.tryEmit(if (next) currentStrings().reminderEnabledMsg else currentStrings().reminderMutedMsg)
            return
        }
        viewModelScope.launch {
            val result = repository.toggleClassReminder(user.uid, session.id, next)
            result.fold(
                onSuccess = {
                    _events.tryEmit(if (next) currentStrings().reminderEnabledMsg else currentStrings().reminderMutedMsg)
                },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().updateErrorMsg) },
            )
        }
    }

    fun deleteClassSession(session: ClassSession) {
        val user = _currentUser.value
        if (user == null) {
            localStore.deleteClass(session.id)
            _events.tryEmit(currentStrings().removedItemMsg(session.courseCode))
            return
        }
        viewModelScope.launch {
            val result = repository.deleteClassSession(user.uid, session.id)
            result.fold(
                onSuccess = { _events.tryEmit(currentStrings().removedItemMsg(session.courseCode)) },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().deleteErrorMsg) },
            )
        }
    }

    fun saveAssignment(assignment: Assignment, onSuccess: () -> Unit = {}) {
        val user = _currentUser.value
        if (user == null) {
            localStore.saveAssignment(assignment)
            _events.tryEmit("${assignment.title.trim()} ✓")
            onSuccess()
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveAssignment(user.uid, assignment)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("${assignment.title.trim()} ✓")
                    onSuccess()
                },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().saveErrorMsg) },
            )
        }
    }

    fun toggleAssignmentCompleted(assignment: Assignment) {
        val nextStatus = if (assignment.completed) AssignmentStatus.PENDING else AssignmentStatus.COMPLETED
        val user = _currentUser.value
        if (user == null) {
            localStore.updateAssignmentStatus(assignment.id, nextStatus)
            _events.tryEmit(
                if (nextStatus == AssignmentStatus.COMPLETED) "${currentStrings().completedPrefix}: ${assignment.title}"
                else assignment.title
            )
            return
        }
        viewModelScope.launch {
            val result = repository.updateAssignmentStatus(user.uid, assignment.id, nextStatus)
            result.fold(
                onSuccess = {
                    _events.tryEmit(
                        if (nextStatus == AssignmentStatus.COMPLETED) "${currentStrings().completedPrefix}: ${assignment.title}"
                        else assignment.title
                    )
                },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().updateErrorMsg) },
            )
        }
    }

    fun cycleAssignmentStatus(assignment: Assignment) {
        val nextStatus = when (assignment.parsedStatus) {
            AssignmentStatus.PENDING -> AssignmentStatus.IN_PROGRESS
            AssignmentStatus.IN_PROGRESS -> AssignmentStatus.COMPLETED
            AssignmentStatus.COMPLETED -> AssignmentStatus.PENDING
        }
        val user = _currentUser.value
        if (user == null) {
            localStore.updateAssignmentStatus(assignment.id, nextStatus)
            _events.tryEmit(currentStrings().statusLabelOf(nextStatus))
            return
        }
        viewModelScope.launch {
            repository.updateAssignmentStatus(user.uid, assignment.id, nextStatus).fold(
                onSuccess = { _events.tryEmit(currentStrings().statusLabelOf(nextStatus)) },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().updateErrorMsg) },
            )
        }
    }

    fun toggleAssignmentReminder(assignment: Assignment) {
        val next = !assignment.reminderEnabled
        val user = _currentUser.value
        if (user == null) {
            localStore.toggleAssignmentReminder(assignment.id, next)
            _events.tryEmit(if (next) currentStrings().reminderEnabledMsg else currentStrings().reminderMutedMsg)
            return
        }
        viewModelScope.launch {
            repository.toggleAssignmentReminder(user.uid, assignment.id, next).fold(
                onSuccess = {
                    _events.tryEmit(if (next) currentStrings().reminderEnabledMsg else currentStrings().reminderMutedMsg)
                },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().updateErrorMsg) },
            )
        }
    }

    fun deleteAssignment(assignment: Assignment) {
        val user = _currentUser.value
        if (user == null) {
            localStore.deleteAssignment(assignment.id)
            _events.tryEmit(currentStrings().removedItemMsg(assignment.title))
            return
        }
        viewModelScope.launch {
            repository.deleteAssignment(user.uid, assignment.id).fold(
                onSuccess = { _events.tryEmit(currentStrings().removedItemMsg(assignment.title)) },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().deleteErrorMsg) },
            )
        }
    }

    fun clearCompletedAssignments() {
        val user = _currentUser.value
        if (user == null) {
            val count = localStore.clearCompletedAssignments()
            _events.tryEmit(currentStrings().clearedCompletedMsg(count))
            return
        }
        val completed = (assignmentsState.value as? UiState.Success)?.data.orEmpty().filter { it.completed }
        if (completed.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            completed.forEach { task ->
                if (repository.deleteAssignment(user.uid, task.id).isSuccess) count++
            }
            _events.tryEmit(currentStrings().clearedCompletedMsg(count))
        }
    }

    fun saveExam(exam: Exam, onSuccess: () -> Unit = {}) {
        val user = _currentUser.value
        if (user == null) {
            localStore.saveExam(exam)
            _events.tryEmit("${exam.subject.trim()} ✓")
            onSuccess()
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveExam(user.uid, exam)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("${exam.subject.trim()} ✓")
                    onSuccess()
                },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().saveErrorMsg) },
            )
        }
    }

    fun toggleExamReminder(exam: Exam) {
        val next = !exam.reminderEnabled
        val user = _currentUser.value
        if (user == null) {
            localStore.toggleExamReminder(exam.id, next)
            _events.tryEmit(if (next) currentStrings().reminderEnabledMsg else currentStrings().reminderMutedMsg)
            return
        }
        viewModelScope.launch {
            repository.toggleExamReminder(user.uid, exam.id, next).fold(
                onSuccess = {
                    _events.tryEmit(if (next) currentStrings().reminderEnabledMsg else currentStrings().reminderMutedMsg)
                },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().updateErrorMsg) },
            )
        }
    }

    fun deleteExam(exam: Exam) {
        val user = _currentUser.value
        if (user == null) {
            localStore.deleteExam(exam.id)
            _events.tryEmit(currentStrings().removedItemMsg(exam.subject))
            return
        }
        viewModelScope.launch {
            repository.deleteExam(user.uid, exam.id).fold(
                onSuccess = { _events.tryEmit(currentStrings().removedItemMsg(exam.subject)) },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: currentStrings().deleteErrorMsg) },
            )
        }
    }

    fun addSampleSchedule() {
        val today = DateTimeUtils.currentIsoDayOfWeek()
        val tomorrow = if (today == 7) 1 else today + 1
        val classes = listOf(
            ClassSession(
                courseCode = "CSC 301",
                courseTitle = "Data Structures & Algorithms",
                instructor = "Dr. A. Juma",
                location = "Block B · Room 204",
                dayOfWeek = today.toLong(),
                startMinutes = 540L,
                endMinutes = 660L,
                reminderMinutesBefore = 15L,
                reminderEnabled = true,
                colorKey = ClassColor.TEAL.name,
                notes = "Bring laptop for tree traversal lab",
            ),
            ClassSession(
                courseCode = "MTH 204",
                courseTitle = "Probability & Statistics",
                instructor = "Prof. K. Mwangi",
                location = "Lecture Theatre 2",
                dayOfWeek = today.toLong(),
                startMinutes = 840L,
                endMinutes = 930L,
                reminderMinutesBefore = 15L,
                reminderEnabled = true,
                colorKey = ClassColor.COBALT.name,
            ),
            ClassSession(
                courseCode = "CSC 305",
                courseTitle = "Database Management Systems",
                instructor = "Dr. F. Hassan",
                location = "IT Lab 3",
                dayOfWeek = tomorrow.toLong(),
                startMinutes = 600L,
                endMinutes = 720L,
                reminderMinutesBefore = 30L,
                reminderEnabled = true,
                colorKey = ClassColor.SAGE.name,
            ),
        )
        val assignments = listOf(
            Assignment(
                title = "ER Diagram & Normalization Report",
                courseCode = "CSC 305",
                description = "Submit 3NF schema diagram and SQL scripts as PDF.",
                dueDateMillis = DateTimeUtils.defaultDateMillis(daysFromNow = 1, hourOfDay = 23, minute = 59),
                priority = AssignmentPriority.HIGH.name,
                status = AssignmentStatus.IN_PROGRESS.name,
                reminderMinutesBefore = 1440L,
                reminderEnabled = true,
            ),
            Assignment(
                title = "Binomial Distribution Problem Set",
                courseCode = "MTH 204",
                description = "Complete exercises 4.1 to 4.12.",
                dueDateMillis = DateTimeUtils.defaultDateMillis(daysFromNow = 4, hourOfDay = 17, minute = 0),
                priority = AssignmentPriority.MEDIUM.name,
                status = AssignmentStatus.PENDING.name,
                reminderMinutesBefore = 1440L,
                reminderEnabled = true,
            ),
        )
        val exams = listOf(
            Exam(
                subject = "Operating Systems Midterm",
                courseCode = "CSC 312",
                examDateMillis = DateTimeUtils.defaultDateMillis(daysFromNow = 5, hourOfDay = 9, minute = 0),
                durationMinutes = 120L,
                venue = "Main Examination Hall",
                seatInfo = "Row C · Seat 14",
                examType = ExamType.MIDTERM.name,
                notes = "CPU scheduling, deadlocks, and virtual memory.",
                reminderMinutesBefore = 1440L,
                reminderEnabled = true,
            ),
            Exam(
                subject = "Database Systems Final",
                courseCode = "CSC 305",
                examDateMillis = DateTimeUtils.defaultDateMillis(daysFromNow = 18, hourOfDay = 14, minute = 0),
                durationMinutes = 180L,
                venue = "Science Auditorium",
                seatInfo = "Row A · Seat 08",
                examType = ExamType.FINAL.name,
                notes = "Open SQL syntax sheet allowed.",
                reminderMinutesBefore = 2880L,
                reminderEnabled = true,
            ),
        )

        val user = _currentUser.value
        if (user == null) {
            classes.forEach { localStore.saveClass(it) }
            assignments.forEach { localStore.saveAssignment(it) }
            exams.forEach { localStore.saveExam(it) }
            _events.tryEmit(currentStrings().sampleAddedMsg)
        } else {
            viewModelScope.launch {
                classes.forEach { repository.saveClassSession(user.uid, it) }
                assignments.forEach { repository.saveAssignment(user.uid, it) }
                exams.forEach { repository.saveExam(user.uid, it) }
                _events.tryEmit(currentStrings().sampleAddedMsg)
            }
        }
    }

    fun buildScheduleShareText(strings: AppStrings): String {
        val classes = (classesState.value as? UiState.Success)?.data.orEmpty()
        val tasks = (assignmentsState.value as? UiState.Success)?.data.orEmpty().filterNot { it.completed }
        val exams = (examsState.value as? UiState.Success)?.data.orEmpty().filterNot { it.pastAt(System.currentTimeMillis()) }

        return buildString {
            appendLine("📚 ${strings.appName}")
            appendLine("────────────────────────")
            appendLine()
            appendLine("📅 ${strings.timetableTitle} (${classes.size})")
            if (classes.isEmpty()) {
                appendLine("  • —")
            } else {
                classes.forEach { s ->
                    val day = strings.dayFullNames[s.dayOfWeek.toInt()].orEmpty()
                    val room = if (s.location.isNotBlank()) " · ${s.location}" else ""
                    appendLine("  • $day ${DateTimeUtils.formatMinutesCompact(s.startMinutes.toInt())}–${DateTimeUtils.formatMinutesCompact(s.endMinutes.toInt())}: ${s.courseCode} ${s.courseTitle}$room")
                }
            }
            appendLine()
            appendLine("📝 ${strings.pendingTasks} (${tasks.size})")
            if (tasks.isEmpty()) {
                appendLine("  • —")
            } else {
                tasks.forEach { t ->
                    appendLine("  • [${strings.priorityLabelOf(t.parsedPriority)}] ${t.title} — ${DateTimeUtils.formatDateTime(t.dueDateMillis)}")
                }
            }
            appendLine()
            appendLine("🎓 ${strings.upcomingExams} (${exams.size})")
            if (exams.isEmpty()) {
                appendLine("  • —")
            } else {
                exams.forEach { e ->
                    val venue = if (e.venue.isNotBlank()) " @ ${e.venue}" else ""
                    appendLine("  • ${e.subject} (${strings.examTypeLabelOf(e.parsedType)}) — ${DateTimeUtils.formatDateTime(e.examDateMillis)}$venue")
                }
            }
        }
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    fun sendTestNotification() {
        val strings = currentStrings()
        val sent = reminderScheduler.sendTestNotification(strings)
        _events.tryEmit(
            if (sent) strings.testSentMsg else strings.grantNotifErr
        )
    }

    private data class SyncPayload(
        val classes: List<ClassSession>,
        val assignments: List<Assignment>,
        val exams: List<Exam>,
        val globalEnabled: Boolean,
        val strings: AppStrings,
    )

    private companion object {
        const val TAG = "StudentReminderVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
