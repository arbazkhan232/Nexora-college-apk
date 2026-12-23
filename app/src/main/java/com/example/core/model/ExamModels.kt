package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ExamType(val displayName: String) {
    REGULAR("Regular"),
    SUPPLEMENTARY("Supplementary");

    companion object {
        fun fromRaw(raw: String?): ExamType =
            entries.firstOrNull { it.name == raw } ?: REGULAR
    }
}

enum class ExamStatus(val displayName: String) {
    SCHEDULED("Scheduled"),
    MARKS_ENTRY("Marks Entry"),
    PUBLISHED("Published");

    companion object {
        fun fromRaw(raw: String?): ExamStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class ExamComponentType(val displayName: String) {
    THEORY("Theory"),
    PRACTICAL("Practical"),
    CLINICAL("Clinical");

    companion object {
        fun fromRaw(raw: String?): ExamComponentType =
            entries.firstOrNull { it.name == raw } ?: THEORY
    }
}

enum class ExamEligibilityStatus(val displayName: String) {
    PENDING("Pending"),
    ELIGIBLE("Eligible"),
    BLOCKED("Fee Blocked"),
    ADMIT_READY("Admit Ready");

    companion object {
        fun fromRaw(raw: String?): ExamEligibilityStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class MarkComponentStatus(val displayName: String) {
    PASS("Pass"),
    BACKLOG("Backlog"),
    ABSENT("Absent");

    companion object {
        fun fromRaw(raw: String?): MarkComponentStatus =
            entries.firstOrNull { it.name == raw } ?: PASS
    }
}

enum class ExamResultStatus(val displayName: String) {
    PASS("Pass"),
    BACKLOG("Backlog"),
    PENDING("Pending");

    companion object {
        fun fromRaw(raw: String?): ExamResultStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class ExamSubjectConfig(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val periodNumber: Long = 1L,
    val periodLabel: String = "Year 1",
    val subjectCode: String = "",
    val subjectName: String = "",
    val theoryMax: Long = 75L,
    val theoryPass: Long = 30L,
    val practicalMax: Long = 0L,
    val practicalPass: Long = 0L,
    val internalMax: Long = 25L,
    val internalPass: Long = 10L,
    val clinicalMax: Long = 50L,
    val clinicalPass: Long = 25L,
    val active: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun totalMax(): Long = theoryMax + practicalMax + internalMax + clinicalMax

    fun maxSummary(): String = buildList {
        if (theoryMax > 0L) add("Theory $theoryMax")
        if (practicalMax > 0L) add("Practical $practicalMax")
        if (internalMax > 0L) add("Internal $internalMax")
        if (clinicalMax > 0L) add("Clinical $clinicalMax")
    }.joinToString(" • ").ifBlank { "No components" }
}

@Keep
@IgnoreExtraProperties
data class ExaminationRecord(
    @DocumentId val id: String = "",
    val examCode: String = "",
    val title: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val academicSession: String = "",
    val periodNumber: Long = 1L,
    val periodLabel: String = "Year 1",
    val examType: String = ExamType.REGULAR.name,
    val status: String = ExamStatus.SCHEDULED.name,
    val centreName: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val minFeeClearanceRequired: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): ExamType = ExamType.fromRaw(examType)
    fun resolvedStatus(): ExamStatus = ExamStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ExamTimetableEntry(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examCode: String = "",
    val subjectId: String = "",
    val subjectCode: String = "",
    val subjectName: String = "",
    val component: String = ExamComponentType.THEORY.name,
    val examDate: String = "",
    val timeSlot: String = "",
    val roomOrHall: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedComponent(): ExamComponentType = ExamComponentType.fromRaw(component)
}

@Keep
@IgnoreExtraProperties
data class ExamRegistration(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examCode: String = "",
    val examTitle: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val periodLabel: String = "",
    val examType: String = ExamType.REGULAR.name,
    val rollNumber: String = "",
    val feeEligible: Boolean = false,
    val centreFeeVerified: Boolean = false,
    val feeBalanceAtCheck: Long = 0L,
    val eligibilityStatus: String = ExamEligibilityStatus.PENDING.name,
    val backlogSubjectCodes: List<String> = emptyList(),
    val notes: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): ExamType = ExamType.fromRaw(examType)
    fun resolvedEligibility(): ExamEligibilityStatus = ExamEligibilityStatus.fromRaw(eligibilityStatus)
}

@Keep
@IgnoreExtraProperties
data class ExamMarkRecord(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examCode: String = "",
    val subjectId: String = "",
    val subjectCode: String = "",
    val subjectName: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val courseCode: String = "",
    val periodLabel: String = "",
    val examType: String = ExamType.REGULAR.name,
    val theoryObtained: Long = 0L,
    val theoryMax: Long = 75L,
    val practicalObtained: Long = 0L,
    val practicalMax: Long = 0L,
    val internalObtained: Long = 0L,
    val internalMax: Long = 25L,
    val clinicalObtained: Long = 0L,
    val clinicalMax: Long = 50L,
    val totalObtained: Long = 0L,
    val totalMax: Long = 150L,
    val percentage: Double = 0.0,
    val componentStatus: String = MarkComponentStatus.PASS.name,
    val absent: Boolean = false,
    val enteredByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): MarkComponentStatus = MarkComponentStatus.fromRaw(componentStatus)
}

@Keep
@IgnoreExtraProperties
data class ExamResultSummary(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examCode: String = "",
    val examTitle: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val academicSession: String = "",
    val periodLabel: String = "",
    val examType: String = ExamType.REGULAR.name,
    val totalObtained: Long = 0L,
    val totalMax: Long = 0L,
    val percentage: Double = 0.0,
    val resultStatus: String = ExamResultStatus.PENDING.name,
    val gradeLabel: String = "—",
    val subjectCount: Long = 0L,
    val passedCount: Long = 0L,
    val backlogSubjectCodes: List<String> = emptyList(),
    val published: Boolean = false,
    val processedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): ExamType = ExamType.fromRaw(examType)
    fun resolvedStatus(): ExamResultStatus = ExamResultStatus.fromRaw(resultStatus)
}

object ExamCalculator {
    fun evaluateComponentStatus(
        subject: ExamSubjectConfig,
        theory: Long,
        practical: Long,
        internal: Long,
        clinical: Long,
        absent: Boolean
    ): MarkComponentStatus {
        if (absent) return MarkComponentStatus.ABSENT
        val theoryOk = subject.theoryMax == 0L || theory >= subject.theoryPass
        val practicalOk = subject.practicalMax == 0L || practical >= subject.practicalPass
        val internalOk = subject.internalMax == 0L || internal >= subject.internalPass
        val clinicalOk = subject.clinicalMax == 0L || clinical >= subject.clinicalPass
        return if (theoryOk && practicalOk && internalOk && clinicalOk) {
            MarkComponentStatus.PASS
        } else {
            MarkComponentStatus.BACKLOG
        }
    }

    fun gradeForPercentage(percentage: Double, hasBacklog: Boolean): String {
        if (hasBacklog) return "Backlog"
        return when {
            percentage >= 75.0 -> "Distinction"
            percentage >= 60.0 -> "First Division"
            percentage >= 50.0 -> "Second Division"
            percentage >= 40.0 -> "Pass"
            else -> "Backlog"
        }
    }
}
