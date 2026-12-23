package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AttendanceSessionType(val displayName: String) {
    THEORY("Theory"),
    PRACTICAL("Practical"),
    CLINICAL("Clinical");

    companion object {
        fun fromRaw(raw: String?): AttendanceSessionType =
            entries.firstOrNull { it.name == raw } ?: THEORY
    }
}

enum class AttendanceStatus(val displayName: String, val code: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    LATE("Late", "L"),
    EXCUSED("Excused", "E");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class ClinicalPostingType(val displayName: String) {
    CLINICAL_POSTING("Clinical Posting"),
    INTERNSHIP("Internship"),
    COMMUNITY_HEALTH("Community Health");

    companion object {
        fun fromRaw(raw: String?): ClinicalPostingType =
            entries.firstOrNull { it.name == raw } ?: CLINICAL_POSTING
    }
}

enum class ClinicalPostingStatus(val displayName: String) {
    PLANNED("Planned"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): ClinicalPostingStatus =
            entries.firstOrNull { it.name == raw } ?: PLANNED
    }
}

enum class PracticalOutcome(val displayName: String) {
    COMPETENT("Competent"),
    NEEDS_PRACTICE("Needs Practice"),
    ABSENT("Absent");

    companion object {
        fun fromRaw(raw: String?): PracticalOutcome =
            entries.firstOrNull { it.name == raw } ?: COMPETENT
    }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val attendanceDate: String = "",
    val sessionType: String = AttendanceSessionType.THEORY.name,
    val courseId: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val periodLabel: String = "",
    val subjectCode: String = "",
    val subjectName: String = "",
    val wardOrDepartment: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val remarks: String = "",
    val markedByUid: String = "",
    val markedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedSessionType(): AttendanceSessionType = AttendanceSessionType.fromRaw(sessionType)
    fun resolvedStatus(): AttendanceStatus = AttendanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ClinicalPostingRecord(
    @DocumentId val id: String = "",
    val postingCode: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val periodLabel: String = "",
    val hospitalName: String = "",
    val wardDepartment: String = "",
    val postingType: String = ClinicalPostingType.CLINICAL_POSTING.name,
    val startDate: String = "",
    val endDate: String = "",
    val requiredHours: Long = 120L,
    val completedHours: Long = 0L,
    val supervisorName: String = "",
    val logbookVerified: Boolean = false,
    val status: String = ClinicalPostingStatus.PLANNED.name,
    val remarks: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): ClinicalPostingType = ClinicalPostingType.fromRaw(postingType)
    fun resolvedStatus(): ClinicalPostingStatus = ClinicalPostingStatus.fromRaw(status)
    fun progressFraction(): Float =
        if (requiredHours <= 0L) 0f else (completedHours.toFloat() / requiredHours.toFloat()).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class PracticalAssessmentRecord(
    @DocumentId val id: String = "",
    val postingId: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val courseCode: String = "",
    val periodLabel: String = "",
    val assessmentTitle: String = "",
    val procedureOrSkill: String = "",
    val assessmentDate: String = "",
    val evaluatorName: String = "",
    val scoreObtained: Long = 0L,
    val maxScore: Long = 100L,
    val outcome: String = PracticalOutcome.COMPETENT.name,
    val remarks: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedOutcome(): PracticalOutcome = PracticalOutcome.fromRaw(outcome)
}
