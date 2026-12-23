package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(
    val displayName: String,
    val description: String,
    val badgeLabel: String
) {
    PENDING("Pending Approval", "Awaiting Super Admin role assignment", "PENDING"),
    SUPER_ADMIN("Super Admin", "Full governance, user provisioning, and system configuration", "SUPER ADMIN"),
    PRINCIPAL("Principal", "Academic oversight, approvals, reports, and certificates", "PRINCIPAL"),
    ACCOUNTANT("Accountant", "Fee structures, immutable receipts, ledgers, and finance reports", "ACCOUNTANT"),
    EXAM_CONTROLLER("Exam Controller", "Exams, roll numbers, eligibility, marks, and marksheets", "EXAM CTRL"),
    FACULTY("Faculty", "Attendance, clinical evaluations, practicals, and notices", "FACULTY"),
    OFFICE_STAFF("Office Staff", "Admissions, student records, ID cards, and document drafts", "OFFICE"),
    LIBRARIAN("Librarian", "Book inventory, issues, returns, due dates, and fines", "LIBRARIAN"),
    STUDENT("Student", "Personal profile, fee status, attendance, exams, and notices", "STUDENT");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: PENDING

        val institutionalRoles: List<UserRole>
            get() = entries.filter { it != PENDING }
    }
}

enum class AccountStatus(val displayName: String) {
    PENDING_APPROVAL("Pending Approval"),
    ACTIVE("Active"),
    DEACTIVATED("Deactivated");

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_APPROVAL
    }
}

enum class ExamSystem(val displayName: String, val unitLabel: String) {
    YEAR_WISE("Year-wise", "Year"),
    SEMESTER_WISE("Semester-wise", "Semester");

    companion object {
        fun fromRaw(raw: String?): ExamSystem =
            entries.firstOrNull { it.name == raw } ?: YEAR_WISE
    }
}

enum class ModulePermission(
    val displayName: String,
    val description: String,
    val category: String,
    val phaseNumber: Int
) {
    USERS_RBAC(
        "Users & RBAC",
        "Manage user accounts, role assignments, activation status, and module permissions.",
        "Governance",
        3
    ),
    ADMISSIONS(
        "Admissions",
        "Process student admission applications, document verification, and approvals.",
        "Academics",
        4
    ),
    STUDENTS(
        "Students",
        "Access student directory, profiles, promotions, transfers, and records.",
        "Academics",
        4
    ),
    FEES(
        "Fee Management",
        "Configure fee structures, collect payments, issue receipts, and view ledgers.",
        "Finance",
        5
    ),
    EXAMS(
        "Examinations",
        "Manage exams, timetables, roll numbers, eligibility, marks, and results.",
        "Academics",
        6
    ),
    DOCUMENTS(
        "Documents & IDs",
        "Generate certificates, student ID cards, admit cards, and marksheets.",
        "Records",
        7
    ),
    ATTENDANCE(
        "Attendance",
        "Track daily theory, practical, and session-wise student attendance.",
        "Academics",
        8
    ),
    CLINICAL(
        "Clinical & Practical",
        "Manage hospital postings, clinical logbooks, and practical evaluations.",
        "Academics",
        8
    ),
    FACULTY_STAFF(
        "Faculty & Staff",
        "Maintain faculty and staff profiles, departments, and subject mappings.",
        "Administration",
        9
    ),
    LIBRARY(
        "Library",
        "Manage book catalog, issues, returns, due dates, and late fines.",
        "Administration",
        9
    ),
    NOTICES(
        "Notices",
        "Publish institutional circulars, exam announcements, and fee reminders.",
        "Communications",
        10
    ),
    REPORTS(
        "Reports",
        "View role-gated operational, financial, academic, and compliance reports.",
        "Governance",
        10
    );

    companion object {
        fun defaultForRole(role: UserRole): List<ModulePermission> = when (role) {
            UserRole.PENDING -> emptyList()
            UserRole.SUPER_ADMIN -> entries.toList()
            UserRole.PRINCIPAL -> listOf(
                ADMISSIONS, STUDENTS, FEES, EXAMS, DOCUMENTS,
                ATTENDANCE, CLINICAL, FACULTY_STAFF, LIBRARY, NOTICES, REPORTS
            )
            UserRole.ACCOUNTANT -> listOf(FEES, STUDENTS, REPORTS, NOTICES)
            UserRole.EXAM_CONTROLLER -> listOf(EXAMS, STUDENTS, DOCUMENTS, REPORTS, NOTICES)
            UserRole.FACULTY -> listOf(ATTENDANCE, CLINICAL, STUDENTS, EXAMS, NOTICES)
            UserRole.OFFICE_STAFF -> listOf(ADMISSIONS, STUDENTS, DOCUMENTS, NOTICES)
            UserRole.LIBRARIAN -> listOf(LIBRARY, STUDENTS, NOTICES)
            UserRole.STUDENT -> listOf(NOTICES)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val loginId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val department: String = "",
    val phone: String = "",
    val notes: String = "",
    val role: String = UserRole.PENDING.name,
    val status: String = AccountStatus.PENDING_APPROVAL.name,
    val permissions: List<String> = emptyList(),
    val preProvisioned: Boolean = false,
    val roleAssignedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastLoginAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromRaw(role)
    fun resolvedStatus(): AccountStatus = AccountStatus.fromRaw(status)
    fun canManageInstitution(): Boolean =
        resolvedRole() == UserRole.SUPER_ADMIN && resolvedStatus() == AccountStatus.ACTIVE
}

@Keep
@IgnoreExtraProperties
data class RoleDefinition(
    @DocumentId val id: String = "",
    val roleCode: String = "",
    val displayName: String = "",
    val description: String = "",
    val defaultPermissions: List<String> = emptyList(),
    val active: Boolean = true,
    val displayOrder: Long = 1L,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromRaw(roleCode)
}

@Keep
@IgnoreExtraProperties
data class PermissionDefinition(
    @DocumentId val id: String = "",
    val code: String = "",
    val displayName: String = "",
    val description: String = "",
    val category: String = "",
    val phaseNumber: Long = 3L,
    val active: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseConfig(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val shortDescription: String = "",
    val durationYears: Long = 2L,
    val examSystem: String = ExamSystem.YEAR_WISE.name,
    val totalPeriods: Long = 2L,
    val active: Boolean = true,
    val displayOrder: Long = 1L,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedExamSystem(): ExamSystem = ExamSystem.fromRaw(examSystem)

    fun periodSummary(): String {
        val system = resolvedExamSystem()
        return if (system == ExamSystem.SEMESTER_WISE) {
            "Semesters 1 to $totalPeriods"
        } else {
            (1..totalPeriods).joinToString(", ") { "Year $it" }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AcademicSession(
    @DocumentId val id: String = "",
    val label: String = "",
    val startYear: Long = 2026L,
    val endYear: Long = 2027L,
    val active: Boolean = true,
    val current: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollegeSettings(
    @DocumentId val id: String = "",
    val collegeName: String = "NEXORA COLLEGE OF NURSING",
    val shortName: String = "NEXORA",
    val tagline: String = "Academic Excellence in Nursing Education",
    val contactEmail: String = "",
    val contactPhone: String = "",
    val campusAddress: String = "",
    val affiliationDisclosure: String = "Not yet configured — enter verified official authorization details only.",
    val visibility: String = "INSTITUTIONAL",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class AdmissionStatus(val displayName: String) {
    PENDING("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): AdmissionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class StudentStatus(val displayName: String) {
    ACTIVE("Active"),
    PROMOTED("Promoted"),
    COMPLETED("Completed"),
    TRANSFERRED("Transferred"),
    INACTIVE("Inactive");

    companion object {
        fun fromRaw(raw: String?): StudentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class AdmissionDocType(val code: String, val label: String) {
    PHOTO_SIGNATURE("PHOTO_SIGNATURE", "Passport Photograph & Signature"),
    MARKSHEETS_10_12("MARKSHEETS_10_12", "10th & 12th Marksheets"),
    TRANSFER_CHARACTER("TRANSFER_CHARACTER", "Transfer & Character Certificate"),
    IDENTITY_PROOF("IDENTITY_PROOF", "Identity Proof (Aadhaar)")
}

@Keep
@IgnoreExtraProperties
data class AdmissionApplication(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val admissionNumber: String = "",
    val registrationNumber: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "Female",
    val bloodGroup: String = "",
    val mobile: String = "",
    val aadhaarLast4: String = "",
    val permanentAddress: String = "",
    val previousQualification: String = "",
    val tenthBoard: String = "",
    val tenthYear: String = "",
    val tenthMarks: String = "",
    val twelfthBoard: String = "",
    val twelfthYear: String = "",
    val twelfthMarks: String = "",
    val previousInstitution: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val academicSession: String = "",
    val entryPeriod: Long = 1L,
    val entryPeriodLabel: String = "Year 1",
    val verifiedDocCodes: List<String> = emptyList(),
    val attachedDocNames: List<String> = emptyList(),
    val admissionFee: Long = 0L,
    val tuitionFee: Long = 0L,
    val practicalFee: Long = 0L,
    val examCentreFee: Long = 0L,
    val concessionAmount: Long = 0L,
    val netPayableFee: Long = 0L,
    val installmentCount: Long = 1L,
    val status: String = AdmissionStatus.PENDING.name,
    val reviewNotes: String = "",
    val createdByUid: String = "",
    val reviewedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): AdmissionStatus = AdmissionStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val admissionId: String = "",
    val admissionNumber: String = "",
    val registrationNumber: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "Female",
    val bloodGroup: String = "",
    val mobile: String = "",
    val aadhaarLast4: String = "",
    val permanentAddress: String = "",
    val previousQualification: String = "",
    val previousInstitution: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val examSystem: String = ExamSystem.YEAR_WISE.name,
    val academicSession: String = "",
    val currentPeriod: Long = 1L,
    val currentPeriodLabel: String = "Year 1",
    val totalPeriods: Long = 2L,
    val status: String = StudentStatus.ACTIVE.name,
    val transferNotes: String = "",
    val verifiedDocCodes: List<String> = emptyList(),
    val attachedDocNames: List<String> = emptyList(),
    val initialNetFee: Long = 0L,
    val installmentCount: Long = 1L,
    val historyLog: List<String> = emptyList(),
    val createdByUid: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): StudentStatus = StudentStatus.fromRaw(status)
    fun resolvedExamSystem(): ExamSystem = ExamSystem.fromRaw(examSystem)
    fun canPromote(): Boolean =
        currentPeriod < totalPeriods && resolvedStatus() in listOf(StudentStatus.ACTIVE, StudentStatus.PROMOTED)
}

enum class FeeLedgerStatus(val displayName: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String?): FeeLedgerStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class FeeTransactionType(val displayName: String) {
    PAYMENT("Payment"),
    ADJUSTMENT_CREDIT("Credit / Concession"),
    ADJUSTMENT_DEBIT("Fine / Debit Adj.");

    companion object {
        fun fromRaw(raw: String?): FeeTransactionType =
            entries.firstOrNull { it.name == raw } ?: PAYMENT
    }
}

@Keep
@IgnoreExtraProperties
data class FeeStructureConfig(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val academicSession: String = "",
    val periodNumber: Long = 1L,
    val periodLabel: String = "Year 1",
    val admissionFee: Long = 0L,
    val tuitionFee: Long = 0L,
    val developmentFee: Long = 0L,
    val practicalFee: Long = 0L,
    val libraryFee: Long = 0L,
    val examFee: Long = 0L,
    val examCentreFee: Long = 0L,
    val otherCharges: Long = 0L,
    val totalAmount: Long = 0L,
    val installmentCount: Long = 1L,
    val active: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentFeeLedger(
    @DocumentId val id: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val academicSession: String = "",
    val periodLabel: String = "",
    val totalAssessed: Long = 0L,
    val concessionAmount: Long = 0L,
    val scholarshipAmount: Long = 0L,
    val lateFineAmount: Long = 0L,
    val netPayable: Long = 0L,
    val totalPaid: Long = 0L,
    val balanceDue: Long = 0L,
    val installmentCount: Long = 1L,
    val status: String = FeeLedgerStatus.UNPAID.name,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): FeeLedgerStatus = FeeLedgerStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FeeTransactionRecord(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val ledgerId: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val courseName: String = "",
    val periodLabel: String = "",
    val transactionType: String = FeeTransactionType.PAYMENT.name,
    val feeHead: String = "",
    val amount: Long = 0L,
    val paymentMode: String = "UPI / QR",
    val referenceNumber: String = "",
    val notes: String = "",
    val balanceAfter: Long = 0L,
    val recordedByUid: String = "",
    val recordedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedType(): FeeTransactionType = FeeTransactionType.fromRaw(transactionType)
}

enum class PhaseStatus(val label: String) {
    COMPLETED("Complete"),
    ACTIVE("Active"),
    UPCOMING("Queued")
}

data class RoadmapPhase(
    val number: Int,
    val title: String,
    val scope: String,
    val collections: String,
    val status: PhaseStatus
)

object NexoraRoadmap {
    val phases: List<RoadmapPhase> = listOf(
        RoadmapPhase(1, "Architecture & Stitch Design", "Logo branding, Wix/Instrument/Red Hat Mono fonts, flat Stitch tokens, reusable UI library", "Local design tokens & Compose modules", PhaseStatus.COMPLETED),
        RoadmapPhase(2, "Firebase & Authentication", "Cloud Firestore named DB, Google Sign-In, RBAC rules, audit log foundation", "users, courses, academicSessions, collegeSettings, auditLogs", PhaseStatus.COMPLETED),
        RoadmapPhase(3, "User Management & RBAC", "Super Admin account provisioning, 8 role definitions, 12 module permissions, activation & login history", "users, roles, permissions, auditLogs", PhaseStatus.COMPLETED),
        RoadmapPhase(4, "Admission & Student Records", "6-step admission workflow, document verification, unique IDs, student directory & promotion", "admissions, students", PhaseStatus.COMPLETED),
        RoadmapPhase(5, "Fee Management", "Configurable structures, immutable transactions, printable receipts, ledgers & concessions", "feeStructures, feeLedgers, feeTransactions", PhaseStatus.COMPLETED),
        RoadmapPhase(6, "Examination Management", "ANM/GNM year-wise & B.Sc semester-wise exams, roll nos., eligibility, marks & results", "examSubjects, examinations, examTimetables, examRegistrations, marks, results", PhaseStatus.COMPLETED),
        RoadmapPhase(7, "Documents, ID & Marksheets", "Bonafide certificate, student ID PVC card, admit card & marksheet PDFs with QR codes", "certificates, generatedDocuments", PhaseStatus.COMPLETED),
        RoadmapPhase(8, "Attendance & Clinical", "Daily/subject/clinical attendance, hospital postings, logbooks & internships", "attendance, clinicalPostings, practicalAssessments", PhaseStatus.COMPLETED),
        RoadmapPhase(9, "Faculty, Staff & Library", "Staff profiles, subject mapping, book catalog, issue/return & fines", "faculty, staff, libraryBooks, bookTransactions", PhaseStatus.UPCOMING),
        RoadmapPhase(10, "Notices & Reports", "Announcements, fee reminders, role-gated executive dashboards", "notices + aggregated report views", PhaseStatus.UPCOMING),
        RoadmapPhase(11, "Security Testing & QA", "Adversarial rules suite, unauthorized access tests, edge-case hardening", "firestore.test.js + Robolectric CUJs", PhaseStatus.UPCOMING),
        RoadmapPhase(12, "Android Build & Deployment", "Release validation, APK/AAB readiness, Play compliance checklist", "Signed release artifacts", PhaseStatus.UPCOMING)
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
