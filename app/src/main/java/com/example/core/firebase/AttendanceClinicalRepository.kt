package com.example.core.firebase

import android.content.Context
import com.example.R
import com.example.core.model.AttendanceRecord
import com.example.core.model.AttendanceSessionType
import com.example.core.model.AttendanceStatus
import com.example.core.model.ClinicalPostingRecord
import com.example.core.model.ClinicalPostingStatus
import com.example.core.model.ClinicalPostingType
import com.example.core.model.PracticalAssessmentRecord
import com.example.core.model.PracticalOutcome
import com.example.core.model.StudentRecord
import com.google.firebase.Firebase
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
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AttendanceClinicalRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isCurrentBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == BOOTSTRAPPED_SUPER_ADMIN_EMAIL
    }

    private fun sanitizeKey(raw: String, maxLen: Int = 32): String =
        raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .take(maxLen)

    private inline fun <reified T> observeCollection(
        collectionPath: String,
        nonAdminUidField: String,
        crossinline sorter: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(collectionPath)
        } else {
            db.collection(collectionPath).whereEqualTo(nonAdminUidField, uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    sorter(
                        snapshot.toObjects(
                            T::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, collectionPath)
                    }
                    throw error
                }
        )
    }

    fun observeAttendance(): Flow<List<AttendanceRecord>> =
        observeCollection("attendance", "markedByUid") { list ->
            list.sortedWith(compareByDescending<AttendanceRecord> { it.attendanceDate }.thenBy { it.studentName.lowercase(Locale.ROOT) })
        }

    fun observeClinicalPostings(): Flow<List<ClinicalPostingRecord>> =
        observeCollection("clinicalPostings", "updatedByUid") { list ->
            list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun observePracticalAssessments(): Flow<List<PracticalAssessmentRecord>> =
        observeCollection("practicalAssessments", "recordedByUid") { list ->
            list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    data class AttendanceEntryInput(
        val student: StudentRecord,
        val status: AttendanceStatus,
        val remarks: String = ""
    )

    suspend fun saveAttendanceSession(
        attendanceDate: String,
        sessionType: AttendanceSessionType,
        subjectCode: String,
        subjectName: String,
        wardOrDepartment: String,
        entries: List<AttendanceEntryInput>
    ): Result<Int> {
        val cleanDate = attendanceDate.trim()
        val cleanSubCode = subjectCode.trim().uppercase(Locale.ROOT)
        val cleanSubName = subjectName.trim()
        val cleanWard = wardOrDepartment.trim()
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can record attendance." }
            require(cleanDate.length in 6..20) { "Enter a valid date (YYYY-MM-DD)." }
            require(entries.isNotEmpty()) { "Select at least one student to mark attendance." }

            val actorEmail = auth.currentUser?.email.orEmpty().take(200)
            val subKey = if (cleanSubCode.isNotBlank()) sanitizeKey(cleanSubCode, 16) else "general"
            val now = FieldValue.serverTimestamp()

            val existingForDate = db.collection("attendance")
                .whereEqualTo("attendanceDate", cleanDate)
                .get()
                .await()
                .documents
                .map { it.id }
                .toSet()

            val batch = db.batch()
            entries.forEach { entry ->
                val st = entry.student
                val docId = "att_${sanitizeKey(cleanDate, 12)}_${sessionType.name.lowercase(Locale.ROOT)}_${subKey}_${sanitizeKey(st.studentId, 24)}"
                val ref = db.collection("attendance").document(docId)
                if (existingForDate.contains(docId)) {
                    batch.update(
                        ref,
                        mapOf(
                            "status" to entry.status.name,
                            "remarks" to entry.remarks.trim().take(240),
                            "wardOrDepartment" to cleanWard.take(120),
                            "markedByUid" to uid,
                            "markedByEmail" to actorEmail,
                            "updatedAt" to now
                        )
                    )
                } else {
                    val payload = mutableMapOf<String, Any?>(
                        "attendanceDate" to cleanDate,
                        "sessionType" to sessionType.name,
                        "courseId" to st.courseId,
                        "courseCode" to st.courseCode,
                        "courseName" to st.courseName,
                        "periodLabel" to st.currentPeriodLabel,
                        "studentDocId" to st.id,
                        "studentId" to st.studentId,
                        "studentName" to st.fullName,
                        "status" to entry.status.name,
                        "markedByUid" to uid,
                        "markedByEmail" to actorEmail,
                        "createdAt" to now,
                        "updatedAt" to now
                    ).apply {
                        if (cleanSubCode.isNotBlank()) put("subjectCode", cleanSubCode.take(24))
                        if (cleanSubName.isNotBlank()) put("subjectName", cleanSubName.take(120))
                        if (cleanWard.isNotBlank()) put("wardOrDepartment", cleanWard.take(120))
                        if (entry.remarks.isNotBlank()) put("remarks", entry.remarks.trim().take(240))
                    }.filterValues { it != null }
                    batch.set(ref, payload)
                }
            }
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "ATTENDANCE_SAVED",
                    collection = "attendance",
                    targetId = "${sanitizeKey(cleanDate, 12)}_$subKey",
                    summary = "Marked ${sessionType.displayName} attendance for ${entries.size} student(s) on $cleanDate."
                )
            )
            batch.commit().await()
            Result.success(entries.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "attendance")
            Result.failure(e)
        }
    }

    suspend fun createClinicalPosting(
        student: StudentRecord,
        hospitalName: String,
        wardDepartment: String,
        postingType: ClinicalPostingType,
        startDate: String,
        endDate: String,
        requiredHours: Long,
        supervisorName: String,
        remarks: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can schedule clinical postings." }
            require(hospitalName.trim().length >= 2) { "Enter hospital or health centre name." }
            require(wardDepartment.trim().length >= 2) { "Enter ward or department." }
            require(requiredHours in 1L..5000L) { "Required hours must be between 1 and 5000." }

            val year = SimpleDateFormat("yyyy", Locale.ROOT).format(Date())
            val code = "NX-CLN-$year-${1000 + random.nextInt(9000)}"
            val docId = "clp_${sanitizeKey(code, 32)}"
            val now = FieldValue.serverTimestamp()

            val payload = mutableMapOf<String, Any?>(
                "postingCode" to code,
                "studentDocId" to student.id,
                "studentId" to student.studentId,
                "studentName" to student.fullName,
                "courseCode" to student.courseCode,
                "courseName" to student.courseName,
                "periodLabel" to student.currentPeriodLabel,
                "hospitalName" to hospitalName.trim().take(160),
                "wardDepartment" to wardDepartment.trim().take(120),
                "postingType" to postingType.name,
                "startDate" to startDate.trim().take(24),
                "endDate" to endDate.trim().take(24),
                "requiredHours" to requiredHours,
                "completedHours" to 0L,
                "logbookVerified" to false,
                "status" to ClinicalPostingStatus.ACTIVE.name,
                "updatedByUid" to uid,
                "createdAt" to now,
                "updatedAt" to now
            ).apply {
                if (supervisorName.isNotBlank()) put("supervisorName", supervisorName.trim().take(120))
                if (remarks.isNotBlank()) put("remarks", remarks.trim().take(240))
            }.filterValues { it != null }

            val batch = db.batch()
            batch.set(db.collection("clinicalPostings").document(docId), payload)
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "CLINICAL_POSTING_CREATED",
                    collection = "clinicalPostings",
                    targetId = docId,
                    summary = "Assigned ${student.fullName} to ${hospitalName.trim()} (${wardDepartment.trim()}) — ${requiredHours}h."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "clinicalPostings")
            Result.failure(e)
        }
    }

    suspend fun updateClinicalPosting(
        posting: ClinicalPostingRecord,
        completedHours: Long,
        supervisorName: String,
        logbookVerified: Boolean,
        status: ClinicalPostingStatus,
        remarks: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can update clinical postings." }
            val cleanHours = completedHours.coerceIn(0L, 6000L)
            val batch = db.batch()
            batch.update(
                db.collection("clinicalPostings").document(posting.id),
                mapOf(
                    "completedHours" to cleanHours,
                    "supervisorName" to supervisorName.trim().take(120),
                    "logbookVerified" to logbookVerified,
                    "status" to status.name,
                    "remarks" to remarks.trim().take(240),
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "CLINICAL_POSTING_UPDATED",
                    collection = "clinicalPostings",
                    targetId = posting.id,
                    summary = "Updated ${posting.postingCode}: ${cleanHours}/${posting.requiredHours}h, status ${status.displayName}."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "clinicalPostings/${posting.id}")
            Result.failure(e)
        }
    }

    suspend fun recordPracticalAssessment(
        student: StudentRecord,
        postingId: String,
        assessmentTitle: String,
        procedureOrSkill: String,
        assessmentDate: String,
        evaluatorName: String,
        scoreObtained: Long,
        maxScore: Long,
        outcome: PracticalOutcome,
        remarks: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can record practical evaluations." }
            require(assessmentTitle.trim().length >= 2) { "Enter assessment title." }
            require(procedureOrSkill.trim().length >= 2) { "Enter procedure or clinical skill." }
            require(evaluatorName.trim().length >= 2) { "Enter evaluator or supervisor name." }
            val cleanMax = maxScore.coerceIn(1L, 500L)
            val cleanScore = scoreObtained.coerceIn(0L, cleanMax)

            val docRef = db.collection("practicalAssessments").document()
            val now = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any?>(
                "studentDocId" to student.id,
                "studentId" to student.studentId,
                "studentName" to student.fullName,
                "courseCode" to student.courseCode,
                "periodLabel" to student.currentPeriodLabel,
                "assessmentTitle" to assessmentTitle.trim().take(140),
                "procedureOrSkill" to procedureOrSkill.trim().take(160),
                "assessmentDate" to assessmentDate.trim().take(24),
                "evaluatorName" to evaluatorName.trim().take(120),
                "scoreObtained" to cleanScore,
                "maxScore" to cleanMax,
                "outcome" to outcome.name,
                "recordedByUid" to uid,
                "createdAt" to now,
                "updatedAt" to now
            ).apply {
                if (postingId.isNotBlank()) put("postingId", postingId.take(128))
                if (remarks.isNotBlank()) put("remarks", remarks.trim().take(240))
            }.filterValues { it != null }

            val batch = db.batch()
            batch.set(docRef, payload)
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "PRACTICAL_EVAL_RECORDED",
                    collection = "practicalAssessments",
                    targetId = docRef.id,
                    summary = "Logged ${procedureOrSkill.trim()} for ${student.fullName}: $cleanScore/$cleanMax (${outcome.displayName})."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "practicalAssessments")
            Result.failure(e)
        }
    }

    private fun auditPayload(
        uid: String,
        action: String,
        collection: String,
        targetId: String,
        summary: String
    ): Map<String, Any> = mapOf(
        "actorUid" to uid,
        "actorEmail" to auth.currentUser?.email.orEmpty().take(200),
        "action" to action.take(80),
        "targetCollection" to collection.take(60),
        "targetId" to targetId.take(128),
        "summary" to summary.take(300),
        "createdAt" to FieldValue.serverTimestamp()
    )
}
