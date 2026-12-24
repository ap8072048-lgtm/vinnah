package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudentReminderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your academic planner.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(userId: String) = db.collection("users").document(userId)

    private fun classesCol(userId: String) = userDoc(userId).collection("classes")

    private fun assignmentsCol(userId: String) = userDoc(userId).collection("assignments")

    private fun examsCol(userId: String) = userDoc(userId).collection("exams")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeClasses(userId: String): Flow<List<ClassSession>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/classes"
        emitAll(
            classesCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClassSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareBy<ClassSession> { it.dayOfWeek }.thenBy { it.startMinutes })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAssignments(userId: String): Flow<List<Assignment>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/assignments"
        emitAll(
            assignmentsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Assignment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedBy { it.dueDateMillis }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeExams(userId: String): Flow<List<Exam>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/exams"
        emitAll(
            examsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Exam::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedBy { it.examDateMillis }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Student" }.take(80)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (!email.isNullOrBlank()) put("email", email.trim().take(160))
                    put("institution", "")
                    put("defaultReminderMinutes", 15L)
                    put("notificationsEnabled", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        displayName: String,
        institution: String,
        defaultReminderMinutes: Long,
        notificationsEnabled: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().also {
                require(it.isNotEmpty() && it.length <= 80) { "Display name must be 1–80 characters." }
            }
            val safeInstitution = institution.trim().also {
                require(it.length <= 100) { "Institution must be 100 characters or fewer." }
            }
            require(defaultReminderMinutes in 0L..10080L) { "Default reminder must be 0–10080 minutes." }
            val docRef = userDoc(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val email = auth.currentUser?.email
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (!email.isNullOrBlank()) put("email", email.trim().take(160))
                    put("institution", safeInstitution)
                    put("defaultReminderMinutes", defaultReminderMinutes)
                    put("notificationsEnabled", notificationsEnabled)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "institution" to safeInstitution,
                        "defaultReminderMinutes" to defaultReminderMinutes,
                        "notificationsEnabled" to notificationsEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveClassSession(
        userId: String,
        session: ClassSession,
    ): Result<String> {
        val isCreate = session.id.isBlank()
        var docPath = "users/$userId/classes/${session.id}"
        return try {
            val uid = requireUserId(userId)
            val code = session.courseCode.trim().also {
                require(it.isNotEmpty() && it.length <= 24) { "Course code must be 1–24 characters." }
            }
            val title = session.courseTitle.trim().also {
                require(it.isNotEmpty() && it.length <= 80) { "Course title must be 1–80 characters." }
            }
            val instructor = session.instructor.trim().also {
                require(it.length <= 60) { "Instructor name must be 60 characters or fewer." }
            }
            val location = session.location.trim().also {
                require(it.length <= 60) { "Location must be 60 characters or fewer." }
            }
            val notes = session.notes.trim().also {
                require(it.length <= 300) { "Notes must be 300 characters or fewer." }
            }
            require(session.dayOfWeek in 1L..7L) { "Please select a valid day of week." }
            require(session.startMinutes in 0L..1439L) { "Invalid class start time." }
            require(session.endMinutes in 1L..1440L && session.endMinutes > session.startMinutes) {
                "End time must be after start time."
            }
            require(session.reminderMinutesBefore in 0L..120L) { "Invalid reminder lead time." }
            val safeColor = ClassColor.fromRaw(session.colorKey).name

            val docRef = if (isCreate) classesCol(uid).document() else classesCol(uid).document(session.id)
            docPath = docRef.path

            if (isCreate) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseCode" to code,
                        "courseTitle" to title,
                        "instructor" to instructor,
                        "location" to location,
                        "dayOfWeek" to session.dayOfWeek,
                        "startMinutes" to session.startMinutes,
                        "endMinutes" to session.endMinutes,
                        "reminderMinutesBefore" to session.reminderMinutesBefore,
                        "reminderEnabled" to session.reminderEnabled,
                        "colorKey" to safeColor,
                        "notes" to notes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "courseCode" to code,
                        "courseTitle" to title,
                        "instructor" to instructor,
                        "location" to location,
                        "dayOfWeek" to session.dayOfWeek,
                        "startMinutes" to session.startMinutes,
                        "endMinutes" to session.endMinutes,
                        "reminderMinutesBefore" to session.reminderMinutesBefore,
                        "reminderEnabled" to session.reminderEnabled,
                        "colorKey" to safeColor,
                        "notes" to notes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleClassReminder(userId: String, classId: String, enabled: Boolean): Result<Unit> {
        val docPath = "users/$userId/classes/$classId"
        return try {
            val uid = requireUserId(userId)
            require(classId.isNotBlank()) { "Class ID must not be blank." }
            classesCol(uid).document(classId).update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClassSession(userId: String, classId: String): Result<Unit> {
        val docPath = "users/$userId/classes/$classId"
        return try {
            val uid = requireUserId(userId)
            require(classId.isNotBlank()) { "Class ID must not be blank." }
            classesCol(uid).document(classId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAssignment(
        userId: String,
        assignment: Assignment,
    ): Result<String> {
        val isCreate = assignment.id.isBlank()
        var docPath = "users/$userId/assignments/${assignment.id}"
        return try {
            val uid = requireUserId(userId)
            val title = assignment.title.trim().also {
                require(it.isNotEmpty() && it.length <= 100) { "Title must be 1–100 characters." }
            }
            val code = assignment.courseCode.trim().also {
                require(it.length <= 24) { "Course code must be 24 characters or fewer." }
            }
            val desc = assignment.description.trim().also {
                require(it.length <= 400) { "Description must be 400 characters or fewer." }
            }
            require(assignment.dueDateMillis > 0L) { "Please select a valid due date." }
            require(assignment.reminderMinutesBefore in 0L..10080L) { "Invalid reminder lead time." }
            val safePriority = AssignmentPriority.fromRaw(assignment.priority).name
            val safeStatus = AssignmentStatus.fromRaw(assignment.status).name

            val docRef = if (isCreate) assignmentsCol(uid).document() else assignmentsCol(uid).document(assignment.id)
            docPath = docRef.path

            if (isCreate) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title,
                        "courseCode" to code,
                        "description" to desc,
                        "dueDateMillis" to assignment.dueDateMillis,
                        "priority" to safePriority,
                        "status" to safeStatus,
                        "reminderMinutesBefore" to assignment.reminderMinutesBefore,
                        "reminderEnabled" to assignment.reminderEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to title,
                        "courseCode" to code,
                        "description" to desc,
                        "dueDateMillis" to assignment.dueDateMillis,
                        "priority" to safePriority,
                        "status" to safeStatus,
                        "reminderMinutesBefore" to assignment.reminderMinutesBefore,
                        "reminderEnabled" to assignment.reminderEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAssignmentStatus(
        userId: String,
        assignmentId: String,
        status: AssignmentStatus,
    ): Result<Unit> {
        val docPath = "users/$userId/assignments/$assignmentId"
        return try {
            val uid = requireUserId(userId)
            require(assignmentId.isNotBlank()) { "Assignment ID must not be blank." }
            assignmentsCol(uid).document(assignmentId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAssignmentReminder(userId: String, assignmentId: String, enabled: Boolean): Result<Unit> {
        val docPath = "users/$userId/assignments/$assignmentId"
        return try {
            val uid = requireUserId(userId)
            require(assignmentId.isNotBlank()) { "Assignment ID must not be blank." }
            assignmentsCol(uid).document(assignmentId).update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAssignment(userId: String, assignmentId: String): Result<Unit> {
        val docPath = "users/$userId/assignments/$assignmentId"
        return try {
            val uid = requireUserId(userId)
            require(assignmentId.isNotBlank()) { "Assignment ID must not be blank." }
            assignmentsCol(uid).document(assignmentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveExam(
        userId: String,
        exam: Exam,
    ): Result<String> {
        val isCreate = exam.id.isBlank()
        var docPath = "users/$userId/exams/${exam.id}"
        return try {
            val uid = requireUserId(userId)
            val subject = exam.subject.trim().also {
                require(it.isNotEmpty() && it.length <= 100) { "Subject must be 1–100 characters." }
            }
            val code = exam.courseCode.trim().also {
                require(it.length <= 24) { "Course code must be 24 characters or fewer." }
            }
            val venue = exam.venue.trim().also {
                require(it.length <= 80) { "Venue must be 80 characters or fewer." }
            }
            val seat = exam.seatInfo.trim().also {
                require(it.length <= 40) { "Seat info must be 40 characters or fewer." }
            }
            val notes = exam.notes.trim().also {
                require(it.length <= 400) { "Notes must be 400 characters or fewer." }
            }
            require(exam.examDateMillis > 0L) { "Please select a valid exam date." }
            require(exam.durationMinutes in 15L..600L) { "Duration must be between 15 and 600 minutes." }
            require(exam.reminderMinutesBefore in 0L..20160L) { "Invalid reminder lead time." }
            val safeType = ExamType.fromRaw(exam.examType).name

            val docRef = if (isCreate) examsCol(uid).document() else examsCol(uid).document(exam.id)
            docPath = docRef.path

            if (isCreate) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to subject,
                        "courseCode" to code,
                        "examDateMillis" to exam.examDateMillis,
                        "durationMinutes" to exam.durationMinutes,
                        "venue" to venue,
                        "seatInfo" to seat,
                        "examType" to safeType,
                        "notes" to notes,
                        "reminderMinutesBefore" to exam.reminderMinutesBefore,
                        "reminderEnabled" to exam.reminderEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "subject" to subject,
                        "courseCode" to code,
                        "examDateMillis" to exam.examDateMillis,
                        "durationMinutes" to exam.durationMinutes,
                        "venue" to venue,
                        "seatInfo" to seat,
                        "examType" to safeType,
                        "notes" to notes,
                        "reminderMinutesBefore" to exam.reminderMinutesBefore,
                        "reminderEnabled" to exam.reminderEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleExamReminder(userId: String, examId: String, enabled: Boolean): Result<Unit> {
        val docPath = "users/$userId/exams/$examId"
        return try {
            val uid = requireUserId(userId)
            require(examId.isNotBlank()) { "Exam ID must not be blank." }
            examsCol(uid).document(examId).update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExam(userId: String, examId: String): Result<Unit> {
        val docPath = "users/$userId/exams/$examId"
        return try {
            val uid = requireUserId(userId)
            require(examId.isNotBlank()) { "Exam ID must not be blank." }
            examsCol(uid).document(examId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
