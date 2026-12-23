package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CertificateType(val displayName: String, val codePrefix: String) {
    BONAFIDE("Bonafide Certificate", "BON"),
    CHARACTER("Character Certificate", "CHR"),
    STUDY("Study Certificate", "STD");

    companion object {
        fun fromRaw(raw: String?): CertificateType =
            entries.firstOrNull { it.name == raw } ?: BONAFIDE
    }
}

enum class DocumentType(val displayName: String, val shortLabel: String, val codePrefix: String) {
    BONAFIDE_CERTIFICATE("Bonafide Certificate", "Bonafide", "BON"),
    STUDENT_ID_CARD("Student ID Card (PVC)", "ID Card", "IDC"),
    ADMIT_CARD("Examination Admit Card", "Admit Card", "ADM"),
    MARKSHEET_INTERNAL("Marksheet (Internal College)", "Internal Marks", "MKI"),
    MARKSHEET_EXTERNAL("Marksheet (University / Board)", "Board Marks", "MKE");

    companion object {
        fun fromRaw(raw: String?): DocumentType =
            entries.firstOrNull { it.name == raw } ?: BONAFIDE_CERTIFICATE
    }
}

enum class DocumentStatus(val displayName: String) {
    ISSUED("Issued"),
    REVOKED("Revoked");

    companion object {
        fun fromRaw(raw: String?): DocumentStatus =
            entries.firstOrNull { it.name == raw } ?: ISSUED
    }
}

@Keep
@IgnoreExtraProperties
data class CertificateRecord(
    @DocumentId val id: String = "",
    val certificateNumber: String = "",
    val certificateType: String = CertificateType.BONAFIDE.name,
    val studentDocId: String = "",
    val studentId: String = "",
    val admissionNumber: String = "",
    val studentName: String = "",
    val fatherName: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val academicSession: String = "",
    val periodLabel: String = "",
    val purpose: String = "",
    val issueDate: String = "",
    val verificationCode: String = "",
    val status: String = DocumentStatus.ISSUED.name,
    val revokeReason: String = "",
    val issuedByUid: String = "",
    val issuedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): CertificateType = CertificateType.fromRaw(certificateType)
    fun resolvedStatus(): DocumentStatus = DocumentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class GeneratedDocumentRecord(
    @DocumentId val id: String = "",
    val documentNumber: String = "",
    val documentType: String = DocumentType.BONAFIDE_CERTIFICATE.name,
    val title: String = "",
    val studentDocId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val periodLabel: String = "",
    val examId: String = "",
    val examCode: String = "",
    val validUpto: String = "",
    val issueDate: String = "",
    val verificationCode: String = "",
    val status: String = DocumentStatus.ISSUED.name,
    val revokeReason: String = "",
    val issuedByUid: String = "",
    val issuedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): DocumentType = DocumentType.fromRaw(documentType)
    fun resolvedStatus(): DocumentStatus = DocumentStatus.fromRaw(status)
}
