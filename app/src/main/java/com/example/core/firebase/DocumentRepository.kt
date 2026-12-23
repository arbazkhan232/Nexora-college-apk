package com.example.core.firebase

import android.content.Context
import com.example.R
import com.example.core.model.CertificateRecord
import com.example.core.model.CertificateType
import com.example.core.model.DocumentStatus
import com.example.core.model.DocumentType
import com.example.core.model.GeneratedDocumentRecord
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

class DocumentRepository(private val db: FirebaseFirestore) {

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

    private fun generateVerificationCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(12) { idx ->
                if (idx == 4 || idx == 8) append('-')
                append(chars[random.nextInt(chars.length)])
            }
        }
    }

    private fun generateDocumentNumber(prefix: String): String {
        val year = SimpleDateFormat("yyyy", Locale.ROOT).format(Date())
        val suffix = (1000 + random.nextInt(9000)).toString()
        val salt = "ABCDEFGHJKLMNPQRSTUVWXYZ"[random.nextInt(24)]
        return "NX/$prefix/$year/$suffix$salt"
    }

    private fun todayFormatted(): String =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

    private fun sanitizeDocId(raw: String): String =
        raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .take(64)

    fun observeCertificates(): Flow<List<CertificateRecord>> = flow {
        val uid = requireUserId()
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection("certificates")
        } else {
            db.collection("certificates").whereEqualTo("issuedByUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CertificateRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "certificates")
                    }
                    throw error
                }
        )
    }

    fun observeGeneratedDocuments(): Flow<List<GeneratedDocumentRecord>> = flow {
        val uid = requireUserId()
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection("generatedDocuments")
        } else {
            db.collection("generatedDocuments").whereEqualTo("issuedByUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GeneratedDocumentRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "generatedDocuments")
                    }
                    throw error
                }
        )
    }

    suspend fun issueCertificate(
        student: StudentRecord,
        type: CertificateType,
        purpose: String
    ): Result<CertificateRecord> {
        val cleanPurpose = purpose.trim()
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can issue official certificates." }
            require(cleanPurpose.length in 2..200) { "Enter a valid purpose (2–200 characters)." }

            val serial = generateDocumentNumber(type.codePrefix)
            val verifyCode = generateVerificationCode()
            val issueDate = todayFormatted()
            val docId = "crt_${sanitizeDocId(serial)}"
            val regDocId = "doc_${sanitizeDocId(serial)}"
            val actorEmail = auth.currentUser?.email.orEmpty().take(200)
            val now = FieldValue.serverTimestamp()

            val certPayload = mapOf(
                "certificateNumber" to serial,
                "certificateType" to type.name,
                "studentDocId" to student.id,
                "studentId" to student.studentId,
                "admissionNumber" to student.admissionNumber,
                "studentName" to student.fullName,
                "fatherName" to student.fatherName,
                "courseCode" to student.courseCode,
                "courseName" to student.courseName,
                "academicSession" to student.academicSession,
                "periodLabel" to student.currentPeriodLabel,
                "purpose" to cleanPurpose,
                "issueDate" to issueDate,
                "verificationCode" to verifyCode,
                "status" to DocumentStatus.ISSUED.name,
                "issuedByUid" to uid,
                "issuedByEmail" to actorEmail,
                "createdAt" to now,
                "updatedAt" to now
            )

            val docRegisterPayload = mapOf(
                "documentNumber" to serial,
                "documentType" to DocumentType.BONAFIDE_CERTIFICATE.name,
                "title" to "${type.displayName} — ${student.fullName}",
                "studentDocId" to student.id,
                "studentId" to student.studentId,
                "studentName" to student.fullName,
                "courseCode" to student.courseCode,
                "courseName" to student.courseName,
                "periodLabel" to student.currentPeriodLabel,
                "issueDate" to issueDate,
                "verificationCode" to verifyCode,
                "status" to DocumentStatus.ISSUED.name,
                "issuedByUid" to uid,
                "issuedByEmail" to actorEmail,
                "createdAt" to now,
                "updatedAt" to now
            )

            val batch = db.batch()
            batch.set(db.collection("certificates").document(docId), certPayload)
            batch.set(db.collection("generatedDocuments").document(regDocId), docRegisterPayload)
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "CERTIFICATE_ISSUED",
                    collection = "certificates",
                    targetId = docId,
                    summary = "Issued ${type.displayName} $serial for ${student.fullName} (${student.studentId})."
                )
            )
            batch.commit().await()

            Result.success(
                CertificateRecord(
                    id = docId,
                    certificateNumber = serial,
                    certificateType = type.name,
                    studentDocId = student.id,
                    studentId = student.studentId,
                    admissionNumber = student.admissionNumber,
                    studentName = student.fullName,
                    fatherName = student.fatherName,
                    courseCode = student.courseCode,
                    courseName = student.courseName,
                    academicSession = student.academicSession,
                    periodLabel = student.currentPeriodLabel,
                    purpose = cleanPurpose,
                    issueDate = issueDate,
                    verificationCode = verifyCode,
                    status = DocumentStatus.ISSUED.name,
                    issuedByUid = uid,
                    issuedByEmail = actorEmail
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "certificates")
            Result.failure(e)
        }
    }

    suspend fun issueGeneratedDocument(
        documentType: DocumentType,
        student: StudentRecord,
        title: String,
        examId: String = "",
        examCode: String = "",
        validUpto: String = ""
    ): Result<GeneratedDocumentRecord> {
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can issue official documents." }

            val serial = generateDocumentNumber(documentType.codePrefix)
            val verifyCode = generateVerificationCode()
            val issueDate = todayFormatted()
            val docId = "doc_${sanitizeDocId(serial)}"
            val actorEmail = auth.currentUser?.email.orEmpty().take(200)
            val now = FieldValue.serverTimestamp()

            val payload = mutableMapOf<String, Any?>(
                "documentNumber" to serial,
                "documentType" to documentType.name,
                "title" to title.trim().ifBlank { "${documentType.displayName} — ${student.fullName}" }.take(160),
                "studentDocId" to student.id,
                "studentId" to student.studentId,
                "studentName" to student.fullName,
                "courseCode" to student.courseCode,
                "courseName" to student.courseName,
                "periodLabel" to student.currentPeriodLabel,
                "issueDate" to issueDate,
                "verificationCode" to verifyCode,
                "status" to DocumentStatus.ISSUED.name,
                "issuedByUid" to uid,
                "issuedByEmail" to actorEmail,
                "createdAt" to now,
                "updatedAt" to now
            ).apply {
                if (examId.isNotBlank()) put("examId", examId.take(128))
                if (examCode.isNotBlank()) put("examCode", examCode.take(40))
                if (validUpto.isNotBlank()) put("validUpto", validUpto.take(30))
            }.filterValues { it != null }

            val batch = db.batch()
            batch.set(db.collection("generatedDocuments").document(docId), payload)
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "DOCUMENT_ISSUED",
                    collection = "generatedDocuments",
                    targetId = docId,
                    summary = "Issued ${documentType.displayName} $serial for ${student.fullName} (${student.studentId})."
                )
            )
            batch.commit().await()

            Result.success(
                GeneratedDocumentRecord(
                    id = docId,
                    documentNumber = serial,
                    documentType = documentType.name,
                    title = title.trim().ifBlank { "${documentType.displayName} — ${student.fullName}" },
                    studentDocId = student.id,
                    studentId = student.studentId,
                    studentName = student.fullName,
                    courseCode = student.courseCode,
                    courseName = student.courseName,
                    periodLabel = student.currentPeriodLabel,
                    examId = examId,
                    examCode = examCode,
                    validUpto = validUpto,
                    issueDate = issueDate,
                    verificationCode = verifyCode,
                    status = DocumentStatus.ISSUED.name,
                    issuedByUid = uid,
                    issuedByEmail = actorEmail
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "generatedDocuments")
            Result.failure(e)
        }
    }

    suspend fun revokeDocument(doc: GeneratedDocumentRecord, reason: String): Result<Unit> {
        val cleanReason = reason.trim().ifBlank { "Revoked by Super Admin" }.take(240)
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can revoke issued documents." }

            val now = FieldValue.serverTimestamp()
            val batch = db.batch()
            batch.update(
                db.collection("generatedDocuments").document(doc.id),
                mapOf(
                    "status" to DocumentStatus.REVOKED.name,
                    "revokeReason" to cleanReason,
                    "updatedAt" to now
                )
            )
            if (doc.resolvedType() == DocumentType.BONAFIDE_CERTIFICATE) {
                val certId = "crt_${sanitizeDocId(doc.documentNumber)}"
                val certRef = db.collection("certificates").document(certId)
                if (certRef.get().await().exists()) {
                    batch.update(
                        certRef,
                        mapOf(
                            "status" to DocumentStatus.REVOKED.name,
                            "revokeReason" to cleanReason,
                            "updatedAt" to now
                        )
                    )
                }
            }
            batch.set(
                db.collection("auditLogs").document(),
                auditPayload(
                    uid = uid,
                    action = "DOCUMENT_REVOKED",
                    collection = "generatedDocuments",
                    targetId = doc.id,
                    summary = "Revoked ${doc.documentNumber} (${doc.resolvedType().shortLabel}): $cleanReason"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "generatedDocuments/${doc.id}")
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
