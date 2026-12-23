package com.example.core.firebase

import android.content.Context
import com.example.R
import com.example.core.model.CourseConfig
import com.example.core.model.ExamCalculator
import com.example.core.model.ExamComponentType
import com.example.core.model.ExamEligibilityStatus
import com.example.core.model.ExamMarkRecord
import com.example.core.model.ExamRegistration
import com.example.core.model.ExamResultStatus
import com.example.core.model.ExamResultSummary
import com.example.core.model.ExamStatus
import com.example.core.model.ExamSubjectConfig
import com.example.core.model.ExamTimetableEntry
import com.example.core.model.ExamType
import com.example.core.model.ExaminationRecord
import com.example.core.model.MarkComponentStatus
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
import java.util.Locale
import kotlin.math.roundToInt

class ExamRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isCurrentBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == BOOTSTRAPPED_SUPER_ADMIN_EMAIL
    }

    private fun sanitizeKey(raw: String, maxLen: Int = 36): String =
        raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .take(maxLen)

    private inline fun <reified T> observeCollection(
        collectionPath: String,
        nonAdminField: String,
        nonAdminValue: Any,
        crossinline sorter: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(collectionPath)
        } else {
            db.collection(collectionPath).whereEqualTo(nonAdminField, nonAdminValue)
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

    fun observeSubjects(): Flow<List<ExamSubjectConfig>> =
        observeCollection("examSubjects", "active", true) { list ->
            list.sortedWith(compareBy({ it.courseCode }, { it.periodNumber }, { it.subjectCode }))
        }

    fun observeExaminations(): Flow<List<ExaminationRecord>> =
        observeCollection("examinations", "status", ExamStatus.PUBLISHED.name) { list ->
            list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun observeTimetables(): Flow<List<ExamTimetableEntry>> =
        observeCollection("examTimetables", "updatedByUid", auth.currentUser?.uid.orEmpty()) { list ->
            list.sortedWith(compareBy({ it.examDate }, { it.timeSlot }))
        }

    fun observeRegistrations(): Flow<List<ExamRegistration>> =
        observeCollection("examRegistrations", "updatedByUid", auth.currentUser?.uid.orEmpty()) { list ->
            list.sortedWith(compareBy({ it.rollNumber.ifBlank { "ZZZ" } }, { it.studentName.lowercase(Locale.ROOT) }))
        }

    fun observeMarks(): Flow<List<ExamMarkRecord>> =
        observeCollection("marks", "enteredByUid", auth.currentUser?.uid.orEmpty()) { list ->
            list.sortedWith(compareBy({ it.rollNumber.ifBlank { "ZZZ" } }, { it.studentName.lowercase(Locale.ROOT) }))
        }

    fun observeResults(): Flow<List<ExamResultSummary>> =
        observeCollection("results", "published", true) { list ->
            list.sortedWith(compareBy({ it.rollNumber.ifBlank { "ZZZ" } }, { it.studentName.lowercase(Locale.ROOT) }))
        }

    suspend fun saveSubject(
        course: CourseConfig,
        periodNumber: Long,
        subjectCode: String,
        subjectName: String,
        theoryMax: Long,
        theoryPass: Long,
        practicalMax: Long,
        practicalPass: Long,
        internalMax: Long,
        internalPass: Long,
        clinicalMax: Long,
        clinicalPass: Long
    ): Result<Unit> {
        val cleanCode = subjectCode.trim().uppercase(Locale.ROOT)
        val cleanName = subjectName.trim()
        val periodLabel = "${course.resolvedExamSystem().unitLabel} $periodNumber"
        val docId = "sub_${sanitizeKey(course.code, 16)}_p${periodNumber}_${sanitizeKey(cleanCode, 20)}"
        val docPath = "examSubjects/$docId"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can configure exam subjects." }
            require(cleanCode.length in 2..24) { "Subject code must be 2–24 characters." }
            require(cleanName.length in 2..120) { "Subject name must be 2–120 characters." }

            val tMax = theoryMax.coerceIn(0L, 500L)
            val tPass = theoryPass.coerceIn(0L, tMax)
            val pMax = practicalMax.coerceIn(0L, 500L)
            val pPass = practicalPass.coerceIn(0L, pMax)
            val iMax = internalMax.coerceIn(0L, 500L)
            val iPass = internalPass.coerceIn(0L, iMax)
            val cMax = clinicalMax.coerceIn(0L, 500L)
            val cPass = clinicalPass.coerceIn(0L, cMax)
            require(tMax + pMax + iMax + cMax > 0L) { "At least one mark component must be above 0." }

            val ref = db.collection("examSubjects").document(docId)
            val exists = ref.get().await().exists()
            val batch = db.batch()
            if (exists) {
                batch.update(
                    ref,
                    mapOf(
                        "subjectName" to cleanName,
                        "theoryMax" to tMax,
                        "theoryPass" to tPass,
                        "practicalMax" to pMax,
                        "practicalPass" to pPass,
                        "internalMax" to iMax,
                        "internalPass" to iPass,
                        "clinicalMax" to cMax,
                        "clinicalPass" to cPass,
                        "active" to true,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    ref,
                    mapOf(
                        "courseId" to course.id,
                        "courseCode" to course.code,
                        "courseName" to course.name,
                        "periodNumber" to periodNumber,
                        "periodLabel" to periodLabel,
                        "subjectCode" to cleanCode,
                        "subjectName" to cleanName,
                        "theoryMax" to tMax,
                        "theoryPass" to tPass,
                        "practicalMax" to pMax,
                        "practicalPass" to pPass,
                        "internalMax" to iMax,
                        "internalPass" to iPass,
                        "clinicalMax" to cMax,
                        "clinicalPass" to cPass,
                        "active" to true,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = if (exists) "EXAM_SUBJECT_UPDATED" else "EXAM_SUBJECT_CREATED",
                    collection = "examSubjects",
                    targetId = docId,
                    summary = "${course.code.replace('_', ' ')} $periodLabel subject $cleanCode — $cleanName (max ${tMax + pMax + iMax + cMax})."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createExamination(
        examCode: String,
        title: String,
        course: CourseConfig,
        academicSession: String,
        periodNumber: Long,
        examType: ExamType,
        centreName: String,
        startDate: String,
        endDate: String,
        minFeeClearanceRequired: Boolean
    ): Result<String> {
        val cleanCode = examCode.trim().uppercase(Locale.ROOT)
        val cleanTitle = title.trim()
        val docId = "exm_${sanitizeKey(cleanCode, 32)}"
        val docPath = "examinations/$docId"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can create examinations." }
            require(cleanCode.length in 3..40) { "Exam code must be 3–40 characters." }
            require(cleanTitle.length in 3..140) { "Exam title must be 3–140 characters." }

            val ref = db.collection("examinations").document(docId)
            if (ref.get().await().exists()) {
                throw IllegalArgumentException("Examination code $cleanCode already exists.")
            }
            val periodLabel = "${course.resolvedExamSystem().unitLabel} $periodNumber"
            val payload = mutableMapOf<String, Any?>(
                "examCode" to cleanCode,
                "title" to cleanTitle,
                "courseId" to course.id,
                "courseCode" to course.code,
                "courseName" to course.name,
                "academicSession" to academicSession.trim().ifBlank { "2026-2027" }.take(40),
                "periodNumber" to periodNumber,
                "periodLabel" to periodLabel,
                "examType" to examType.name,
                "status" to ExamStatus.SCHEDULED.name,
                "minFeeClearanceRequired" to minFeeClearanceRequired,
                "updatedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).apply {
                if (centreName.isNotBlank()) put("centreName", centreName.trim().take(140))
                if (startDate.isNotBlank()) put("startDate", startDate.trim().take(30))
                if (endDate.isNotBlank()) put("endDate", endDate.trim().take(30))
            }.filterValues { it != null }

            val batch = db.batch()
            batch.set(ref, payload)
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "EXAM_CREATED",
                    collection = "examinations",
                    targetId = docId,
                    summary = "Created ${examType.displayName} exam $cleanCode — $cleanTitle ($periodLabel)."
                )
            )
            batch.commit().await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateExaminationStatus(exam: ExaminationRecord, nextStatus: ExamStatus): Result<Unit> {
        val docPath = "examinations/${exam.id}"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can change examination status." }
            val batch = db.batch()
            batch.update(
                db.collection("examinations").document(exam.id),
                mapOf(
                    "status" to nextStatus.name,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "EXAM_STATUS_UPDATED",
                    collection = "examinations",
                    targetId = exam.id,
                    summary = "Updated ${exam.examCode} status to ${nextStatus.displayName}."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTimetableEntry(
        exam: ExaminationRecord,
        subject: ExamSubjectConfig,
        component: ExamComponentType,
        examDate: String,
        timeSlot: String,
        roomOrHall: String
    ): Result<Unit> {
        val docId = "tt_${sanitizeKey(exam.id, 24)}_${sanitizeKey(subject.subjectCode, 16)}_${component.name.lowercase(Locale.ROOT)}"
        val docPath = "examTimetables/$docId"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can manage exam timetables." }
            require(examDate.trim().length >= 4) { "Enter an exam date (e.g., 18 Jan 2027)." }
            require(timeSlot.trim().length >= 2) { "Enter a time slot (e.g., 10:00 AM - 01:00 PM)." }

            val ref = db.collection("examTimetables").document(docId)
            val exists = ref.get().await().exists()
            val batch = db.batch()
            if (exists) {
                batch.update(
                    ref,
                    mapOf(
                        "component" to component.name,
                        "examDate" to examDate.trim().take(30),
                        "timeSlot" to timeSlot.trim().take(50),
                        "roomOrHall" to roomOrHall.trim().take(60),
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "examId" to exam.id,
                    "examCode" to exam.examCode,
                    "subjectId" to subject.id,
                    "subjectCode" to subject.subjectCode,
                    "subjectName" to subject.subjectName,
                    "component" to component.name,
                    "examDate" to examDate.trim().take(30),
                    "timeSlot" to timeSlot.trim().take(50),
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).apply {
                    if (roomOrHall.isNotBlank()) put("roomOrHall", roomOrHall.trim().take(60))
                }.filterValues { it != null }
                batch.set(ref, payload)
            }
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "TIMETABLE_SAVED",
                    collection = "examTimetables",
                    targetId = docId,
                    summary = "Scheduled ${subject.subjectCode} (${component.displayName}) for ${exam.examCode} on ${examDate.trim()}."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun registerExamForm(
        exam: ExaminationRecord,
        student: StudentRecord,
        rollNumber: String,
        feeBalance: Long,
        centreFeeVerified: Boolean,
        backlogSubjectCodes: List<String>,
        notes: String
    ): Result<Unit> {
        val docId = "reg_${sanitizeKey(exam.id, 28)}_${sanitizeKey(student.studentId, 28)}"
        val docPath = "examRegistrations/$docId"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can register exam forms." }

            val cleanBalance = feeBalance.coerceAtLeast(0L)
            val feeEligible = !exam.minFeeClearanceRequired || cleanBalance == 0L
            val status = when {
                !feeEligible -> ExamEligibilityStatus.BLOCKED
                feeEligible && centreFeeVerified && rollNumber.trim().isNotBlank() -> ExamEligibilityStatus.ADMIT_READY
                feeEligible -> ExamEligibilityStatus.ELIGIBLE
                else -> ExamEligibilityStatus.PENDING
            }
            val ref = db.collection("examRegistrations").document(docId)
            val exists = ref.get().await().exists()
            val batch = db.batch()
            val cleanRoll = rollNumber.trim().uppercase(Locale.ROOT).take(40)
            val cleanBacklogs = backlogSubjectCodes.map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct().take(20)
            if (exists) {
                batch.update(
                    ref,
                    mapOf(
                        "rollNumber" to cleanRoll,
                        "feeEligible" to feeEligible,
                        "centreFeeVerified" to centreFeeVerified,
                        "feeBalanceAtCheck" to cleanBalance,
                        "eligibilityStatus" to status.name,
                        "backlogSubjectCodes" to cleanBacklogs,
                        "notes" to notes.trim().take(300),
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "examId" to exam.id,
                    "examCode" to exam.examCode,
                    "examTitle" to exam.title,
                    "studentDocId" to student.id,
                    "studentId" to student.studentId,
                    "studentName" to student.fullName,
                    "courseCode" to student.courseCode,
                    "courseName" to student.courseName,
                    "periodLabel" to exam.periodLabel,
                    "examType" to exam.examType,
                    "feeEligible" to feeEligible,
                    "centreFeeVerified" to centreFeeVerified,
                    "feeBalanceAtCheck" to cleanBalance,
                    "eligibilityStatus" to status.name,
                    "backlogSubjectCodes" to cleanBacklogs,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).apply {
                    if (cleanRoll.isNotBlank()) put("rollNumber", cleanRoll)
                    if (notes.isNotBlank()) put("notes", notes.trim().take(300))
                }.filterValues { it != null }
                batch.set(ref, payload)
            }
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = if (exists) "EXAM_FORM_UPDATED" else "EXAM_FORM_REGISTERED",
                    collection = "examRegistrations",
                    targetId = docId,
                    summary = "${student.fullName} (${cleanRoll.ifBlank { "no roll" }}) for ${exam.examCode} — ${status.displayName}."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    data class MarkDraftInput(
        val registration: ExamRegistration,
        val theoryObtained: Long,
        val practicalObtained: Long,
        val internalObtained: Long,
        val clinicalObtained: Long,
        val absent: Boolean
    )

    suspend fun saveMarksAndProcessResults(
        exam: ExaminationRecord,
        subject: ExamSubjectConfig,
        entries: List<MarkDraftInput>
    ): Result<Int> {
        val docPath = "marks"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can enter marks and process results." }
            require(entries.isNotEmpty()) { "No registered students to save marks for." }

            val existingMarksForExam = db.collection("marks")
                .whereEqualTo("examId", exam.id)
                .get()
                .await()
                .toObjects(ExamMarkRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .groupBy { it.studentId }

            val batch = db.batch()
            val updatedAt = FieldValue.serverTimestamp()

            entries.forEach { input ->
                val reg = input.registration
                val tObt = if (input.absent) 0L else input.theoryObtained.coerceIn(0L, subject.theoryMax)
                val pObt = if (input.absent) 0L else input.practicalObtained.coerceIn(0L, subject.practicalMax)
                val iObt = if (input.absent) 0L else input.internalObtained.coerceIn(0L, subject.internalMax)
                val cObt = if (input.absent) 0L else input.clinicalObtained.coerceIn(0L, subject.clinicalMax)
                val totalObt = tObt + pObt + iObt + cObt
                val totalMax = subject.totalMax()
                val pct = if (totalMax > 0L) ((totalObt.toDouble() / totalMax.toDouble()) * 1000.0).roundToInt() / 10.0 else 0.0
                val compStatus = ExamCalculator.evaluateComponentStatus(subject, tObt, pObt, iObt, cObt, input.absent)

                val markDocId = "mrk_${sanitizeKey(exam.id, 24)}_${sanitizeKey(reg.studentId, 20)}_${sanitizeKey(subject.subjectCode, 16)}"
                val markRef = db.collection("marks").document(markDocId)
                val markExists = existingMarksForExam[reg.studentId].orEmpty().any { it.id == markDocId }
                if (markExists) {
                    batch.update(
                        markRef,
                        mapOf(
                            "rollNumber" to reg.rollNumber,
                            "theoryObtained" to tObt,
                            "practicalObtained" to pObt,
                            "internalObtained" to iObt,
                            "clinicalObtained" to cObt,
                            "totalObtained" to totalObt,
                            "totalMax" to totalMax,
                            "percentage" to pct,
                            "componentStatus" to compStatus.name,
                            "absent" to input.absent,
                            "enteredByUid" to uid,
                            "updatedAt" to updatedAt
                        )
                    )
                } else {
                    val markPayload = mutableMapOf<String, Any?>(
                        "examId" to exam.id,
                        "examCode" to exam.examCode,
                        "subjectId" to subject.id,
                        "subjectCode" to subject.subjectCode,
                        "subjectName" to subject.subjectName,
                        "studentDocId" to reg.studentDocId,
                        "studentId" to reg.studentId,
                        "studentName" to reg.studentName,
                        "courseCode" to exam.courseCode,
                        "periodLabel" to exam.periodLabel,
                        "examType" to exam.examType,
                        "theoryObtained" to tObt,
                        "theoryMax" to subject.theoryMax,
                        "practicalObtained" to pObt,
                        "practicalMax" to subject.practicalMax,
                        "internalObtained" to iObt,
                        "internalMax" to subject.internalMax,
                        "clinicalObtained" to cObt,
                        "clinicalMax" to subject.clinicalMax,
                        "totalObtained" to totalObt,
                        "totalMax" to totalMax,
                        "percentage" to pct,
                        "componentStatus" to compStatus.name,
                        "absent" to input.absent,
                        "enteredByUid" to uid,
                        "createdAt" to updatedAt,
                        "updatedAt" to updatedAt
                    ).apply {
                        if (reg.rollNumber.isNotBlank()) put("rollNumber", reg.rollNumber)
                    }.filterValues { it != null }
                    batch.set(markRef, markPayload)
                }

                // Recompute aggregate student result across all recorded subjects for this exam
                val otherMarks = existingMarksForExam[reg.studentId].orEmpty().filter { it.id != markDocId }
                val aggObt = otherMarks.sumOf { it.totalObtained } + totalObt
                val aggMax = otherMarks.sumOf { it.totalMax } + totalMax
                val aggPct = if (aggMax > 0L) ((aggObt.toDouble() / aggMax.toDouble()) * 1000.0).roundToInt() / 10.0 else 0.0
                val backlogCodes = buildList {
                    otherMarks.filter { it.resolvedStatus() != MarkComponentStatus.PASS }.forEach { add(it.subjectCode) }
                    if (compStatus != MarkComponentStatus.PASS) add(subject.subjectCode)
                }.distinct().take(20)
                val subjectCount = (otherMarks.size + 1).toLong()
                val passedCount = subjectCount - backlogCodes.size.toLong()
                val hasBacklog = backlogCodes.isNotEmpty()
                val resultStatus = if (hasBacklog) ExamResultStatus.BACKLOG else ExamResultStatus.PASS
                val gradeLabel = ExamCalculator.gradeForPercentage(aggPct, hasBacklog)

                val resDocId = "res_${sanitizeKey(exam.id, 28)}_${sanitizeKey(reg.studentId, 28)}"
                val resRef = db.collection("results").document(resDocId)
                val resSnap = resRef.get().await()
                if (resSnap.exists()) {
                    batch.update(
                        resRef,
                        mapOf(
                            "rollNumber" to reg.rollNumber,
                            "totalObtained" to aggObt,
                            "totalMax" to aggMax,
                            "percentage" to aggPct,
                            "resultStatus" to resultStatus.name,
                            "gradeLabel" to gradeLabel,
                            "subjectCount" to subjectCount,
                            "passedCount" to passedCount,
                            "backlogSubjectCodes" to backlogCodes,
                            "published" to (resSnap.getBoolean("published") ?: false),
                            "processedByUid" to uid,
                            "updatedAt" to updatedAt
                        )
                    )
                } else {
                    val resPayload = mutableMapOf<String, Any?>(
                        "examId" to exam.id,
                        "examCode" to exam.examCode,
                        "examTitle" to exam.title,
                        "studentDocId" to reg.studentDocId,
                        "studentId" to reg.studentId,
                        "studentName" to reg.studentName,
                        "courseCode" to exam.courseCode,
                        "courseName" to exam.courseName,
                        "academicSession" to exam.academicSession,
                        "periodLabel" to exam.periodLabel,
                        "examType" to exam.examType,
                        "totalObtained" to aggObt,
                        "totalMax" to aggMax,
                        "percentage" to aggPct,
                        "resultStatus" to resultStatus.name,
                        "gradeLabel" to gradeLabel,
                        "subjectCount" to subjectCount,
                        "passedCount" to passedCount,
                        "backlogSubjectCodes" to backlogCodes,
                        "published" to false,
                        "processedByUid" to uid,
                        "createdAt" to updatedAt,
                        "updatedAt" to updatedAt
                    ).apply {
                        if (reg.rollNumber.isNotBlank()) put("rollNumber", reg.rollNumber)
                    }.filterValues { it != null }
                    batch.set(resRef, resPayload)
                }
            }

            if (exam.resolvedStatus() == ExamStatus.SCHEDULED) {
                batch.update(
                    db.collection("examinations").document(exam.id),
                    mapOf(
                        "status" to ExamStatus.MARKS_ENTRY.name,
                        "updatedByUid" to uid,
                        "updatedAt" to updatedAt
                    )
                )
            }
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "MARKS_PROCESSED",
                    collection = "marks",
                    targetId = exam.id,
                    summary = "Saved ${entries.size} mark sheet row(s) for ${exam.examCode} / ${subject.subjectCode} and recomputed results."
                )
            )
            batch.commit().await()
            Result.success(entries.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleResultPublished(result: ExamResultSummary, published: Boolean): Result<Unit> {
        val docPath = "results/${result.id}"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can publish examination results." }
            val batch = db.batch()
            batch.update(
                db.collection("results").document(result.id),
                mapOf(
                    "published" to published,
                    "processedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = if (published) "RESULT_PUBLISHED" else "RESULT_UNPUBLISHED",
                    collection = "results",
                    targetId = result.id,
                    summary = "${if (published) "Published" else "Unpublished"} ${result.examCode} result for ${result.studentName} (${result.resultStatus})."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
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
