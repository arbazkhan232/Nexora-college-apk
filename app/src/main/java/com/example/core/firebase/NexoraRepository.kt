package com.example.core.firebase

import android.content.Context
import com.example.R
import com.example.core.model.AcademicSession
import com.example.core.model.AccountStatus
import com.example.core.model.AdmissionApplication
import com.example.core.model.AdmissionStatus
import com.example.core.model.AuditLogEntry
import com.example.core.model.CollegeSettings
import com.example.core.model.CourseConfig
import com.example.core.model.ExamSystem
import com.example.core.model.FeeLedgerStatus
import com.example.core.model.FeeStructureConfig
import com.example.core.model.FeeTransactionRecord
import com.example.core.model.FeeTransactionType
import com.example.core.model.ModulePermission
import com.example.core.model.PermissionDefinition
import com.example.core.model.RoleDefinition
import com.example.core.model.StudentFeeLedger
import com.example.core.model.StudentRecord
import com.example.core.model.StudentStatus
import com.example.core.model.UserAccount
import com.example.core.model.UserRole
import java.text.SimpleDateFormat
import java.util.Date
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

class NexoraRepository(private val db: FirebaseFirestore) {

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

    fun observeCurrentUserProfile(): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserAccount::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserAccount>> = flow {
        val uid = requireUserId()
        val path = "users"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<UserAccount>(
                            { statusSortRank(it.resolvedStatus()) },
                            { it.displayName.lowercase(Locale.ROOT) }
                        )
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoles(): Flow<List<RoleDefinition>> = flow {
        val uid = requireUserId()
        val path = "roles"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoleDefinition::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePermissions(): Flow<List<PermissionDefinition>> = flow {
        val uid = requireUserId()
        val path = "permissions"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PermissionDefinition::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.phaseNumber }, { it.displayName }))
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCourses(): Flow<List<CourseConfig>> = flow {
        val uid = requireUserId()
        val path = "courses"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CourseConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAcademicSessions(): Flow<List<AcademicSession>> = flow {
        val uid = requireUserId()
        val path = "academicSessions"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AcademicSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.startYear }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCollegeSettings(): Flow<CollegeSettings?> = flow {
        val uid = requireUserId()
        val path = "collegeSettings"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "INSTITUTIONAL")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CollegeSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).firstOrNull()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        val uid = requireUserId()
        val path = "auditLogs"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("actorUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuditLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(50)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun bootstrapCurrentUserProfile(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated."))
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val email = user.email?.trim().orEmpty().ifBlank { "unknown@nexora.local" }
            val displayName = user.displayName?.trim().orEmpty().ifBlank {
                email.substringBefore("@").replaceFirstChar { it.uppercase() }
            }.take(120)
            val photoUrl = user.photoUrl?.toString()?.take(500)

            if (!snapshot.exists()) {
                val isBootstrapAdmin = user.isEmailVerified && email == BOOTSTRAPPED_SUPER_ADMIN_EMAIL
                val role = if (isBootstrapAdmin) UserRole.SUPER_ADMIN else UserRole.PENDING
                val status = if (isBootstrapAdmin) AccountStatus.ACTIVE else AccountStatus.PENDING_APPROVAL
                val permissions = if (isBootstrapAdmin) {
                    ModulePermission.defaultForRole(UserRole.SUPER_ADMIN).map { it.name }
                } else {
                    emptyList()
                }
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "email" to email.take(200),
                    "displayName" to displayName,
                    "role" to role.name,
                    "status" to status.name,
                    "permissions" to permissions,
                    "preProvisioned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp()
                ).apply {
                    if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl)
                    if (isBootstrapAdmin) {
                        put("loginId", SUPER_ADMIN_LOGIN_ID)
                        put("roleAssignedByUid", uid)
                    }
                }.filterValues { it != null }

                docRef.set(payload).await()
                appendAuditLogInternal(
                    actorUid = uid,
                    actorEmail = email,
                    action = if (isBootstrapAdmin) "ADMIN_BOOTSTRAPPED" else "ACCOUNT_REGISTERED",
                    targetCollection = "users",
                    targetId = uid,
                    summary = if (isBootstrapAdmin) {
                        "Verified Super Admin account initialized for Nexora College of Nursing."
                    } else {
                        "New Google account registered with PENDING status awaiting Super Admin approval."
                    }
                )
            } else {
                val isBootstrapAdmin = user.isEmailVerified && email == BOOTSTRAPPED_SUPER_ADMIN_EMAIL
                val updates = mutableMapOf<String, Any>(
                    "displayName" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) {
                    updates["photoUrl"] = photoUrl
                }
                if (isBootstrapAdmin && snapshot.getString("loginId").isNullOrBlank()) {
                    updates["loginId"] = SUPER_ADMIN_LOGIN_ID
                }
                docRef.update(updates).await()
                appendAuditLogInternal(
                    actorUid = uid,
                    actorEmail = email,
                    action = "SESSION_SIGN_IN",
                    targetCollection = "users",
                    targetId = uid,
                    summary = "Authenticated session recorded via Google Sign-In."
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun initializeInstitutionalDefaults(): Result<Unit> {
        val docPath = "courses"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can initialize institutional defaults."
            }
            val email = auth.currentUser?.email.orEmpty()
            val batch = db.batch()
            var createdAny = false

            val defaultCourses = listOf(
                "anm" to mapOf(
                    "code" to "ANM",
                    "name" to "Auxiliary Nurse Midwifery (ANM)",
                    "shortDescription" to "2-year nursing diploma program structured with year-wise examinations and community health training.",
                    "durationYears" to 2L,
                    "examSystem" to ExamSystem.YEAR_WISE.name,
                    "totalPeriods" to 2L,
                    "active" to true,
                    "displayOrder" to 1L,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "gnm" to mapOf(
                    "code" to "GNM",
                    "name" to "General Nursing & Midwifery (GNM)",
                    "shortDescription" to "3-year diploma program with year-wise examinations covering medical-surgical, pediatric, and midwifery care.",
                    "durationYears" to 3L,
                    "examSystem" to ExamSystem.YEAR_WISE.name,
                    "totalPeriods" to 3L,
                    "active" to true,
                    "displayOrder" to 2L,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "bsc_nursing" to mapOf(
                    "code" to "BSC_NURSING",
                    "name" to "B.Sc Nursing",
                    "shortDescription" to "4-year undergraduate nursing degree structured across 8 semesters with clinical postings and internships.",
                    "durationYears" to 4L,
                    "examSystem" to ExamSystem.SEMESTER_WISE.name,
                    "totalPeriods" to 8L,
                    "active" to true,
                    "displayOrder" to 3L,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            defaultCourses.forEach { (id, payload) ->
                val ref = db.collection("courses").document(id)
                if (!ref.get().await().exists()) {
                    batch.set(ref, payload)
                    createdAny = true
                }
            }

            val sessionRef = db.collection("academicSessions").document("session_2026_2027")
            if (!sessionRef.get().await().exists()) {
                batch.set(
                    sessionRef,
                    mapOf(
                        "label" to "2026-2027",
                        "startYear" to 2026L,
                        "endYear" to 2027L,
                        "active" to true,
                        "current" to true,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                createdAny = true
            }

            val settingsRef = db.collection("collegeSettings").document("institution")
            if (!settingsRef.get().await().exists()) {
                batch.set(
                    settingsRef,
                    mapOf(
                        "collegeName" to "NEXORA COLLEGE OF NURSING",
                        "shortName" to "NEXORA",
                        "tagline" to "Academic Excellence in Nursing Education",
                        "affiliationDisclosure" to "Not yet configured — enter verified official authorization details only.",
                        "visibility" to "INSTITUTIONAL",
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                createdAny = true
            }

            createdAny = queueMissingRbacDefaults(batch, uid) || createdAny

            if (createdAny) {
                val auditRef = db.collection("auditLogs").document()
                batch.set(
                    auditRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorEmail" to email.take(200),
                        "action" to "INITIALIZE_DEFAULTS",
                        "targetCollection" to "collegeSettings",
                        "targetId" to "institution",
                        "summary" to "Initialized default courses, academic session, settings, 8 role definitions, and 12 permissions.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedRbacDefaultsIfMissing(): Result<Unit> {
        val docPath = "roles"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can seed role and permission definitions."
            }
            val email = auth.currentUser?.email.orEmpty()
            val batch = db.batch()
            val createdAny = queueMissingRbacDefaults(batch, uid)
            if (createdAny) {
                val auditRef = db.collection("auditLogs").document()
                batch.set(
                    auditRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorEmail" to email.take(200),
                        "action" to "RBAC_DEFAULTS_SEEDED",
                        "targetCollection" to "roles",
                        "targetId" to "rbac_defaults",
                        "summary" to "Seeded missing institutional role definitions and module permission catalog.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun queueMissingRbacDefaults(
        batch: com.google.firebase.firestore.WriteBatch,
        uid: String
    ): Boolean {
        var createdAny = false
        UserRole.institutionalRoles.forEachIndexed { index, role ->
            val docId = role.name.lowercase(Locale.ROOT)
            val ref = db.collection("roles").document(docId)
            if (!ref.get().await().exists()) {
                batch.set(
                    ref,
                    mapOf(
                        "roleCode" to role.name,
                        "displayName" to role.displayName,
                        "description" to role.description,
                        "defaultPermissions" to ModulePermission.defaultForRole(role).map { it.name },
                        "active" to true,
                        "displayOrder" to (index + 1).toLong(),
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                createdAny = true
            }
        }

        ModulePermission.entries.forEach { perm ->
            val docId = perm.name.lowercase(Locale.ROOT)
            val ref = db.collection("permissions").document(docId)
            if (!ref.get().await().exists()) {
                batch.set(
                    ref,
                    mapOf(
                        "code" to perm.name,
                        "displayName" to perm.displayName,
                        "description" to perm.description,
                        "category" to perm.category,
                        "phaseNumber" to perm.phaseNumber.toLong(),
                        "active" to true,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                createdAny = true
            }
        }
        return createdAny
    }

    suspend fun preProvisionUserAccount(
        loginId: String,
        displayName: String,
        email: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String
    ): Result<Unit> {
        val cleanLoginId = loginId.trim().uppercase(Locale.ROOT)
        val cleanName = displayName.trim()
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        val sanitizedKey = cleanLoginId
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .take(40)
        val docId = "prov_$sanitizedKey"
        val docPath = "users/$docId"

        return try {
            val actorUid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can create institutional user accounts."
            }
            require(sanitizedKey.length >= 2) {
                "Login ID must contain at least 2 letters or numbers."
            }
            require(cleanName.length in 2..120) {
                "Full name must be 2–120 characters."
            }
            require(cleanEmail.contains("@") && cleanEmail.contains(".") && cleanEmail.length in 5..200) {
                "Enter a valid Google email address."
            }
            require(role != UserRole.PENDING) {
                "Select an institutional role before creating the account."
            }

            // Prevent duplicate Login ID or email records
            val existingById = db.collection("users").document(docId).get().await()
            if (existingById.exists()) {
                throw IllegalArgumentException("An account with Login ID $cleanLoginId already exists.")
            }
            val existingUsers = db.collection("users").get().await()
            val duplicateLogin = existingUsers.documents.any { doc ->
                doc.getString("loginId")?.equals(cleanLoginId, ignoreCase = true) == true
            }
            if (duplicateLogin) {
                throw IllegalArgumentException("Login ID $cleanLoginId is already assigned to another user.")
            }
            val duplicateEmail = existingUsers.documents.any { doc ->
                doc.getString("email")?.equals(cleanEmail, ignoreCase = true) == true
            }
            if (duplicateEmail) {
                throw IllegalArgumentException("Email $cleanEmail is already registered in Nexora.")
            }

            val validPerms = permissions
                .map { it.trim() }
                .filter { code -> ModulePermission.entries.any { it.name == code } }
                .distinct()
                .take(20)

            val payload = mutableMapOf<String, Any?>(
                "userId" to docId,
                "loginId" to cleanLoginId.take(40),
                "email" to cleanEmail,
                "displayName" to cleanName,
                "role" to role.name,
                "status" to status.name,
                "permissions" to validPerms,
                "preProvisioned" to true,
                "roleAssignedByUid" to actorUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastLoginAt" to FieldValue.serverTimestamp()
            ).apply {
                if (department.isNotBlank()) put("department", department.trim().take(100))
                if (phone.isNotBlank()) put("phone", phone.trim().take(30))
                if (notes.isNotBlank()) put("notes", notes.trim().take(300))
            }.filterValues { it != null }

            db.collection("users").document(docId).set(payload).await()
            appendAuditLogInternal(
                actorUid = actorUid,
                actorEmail = auth.currentUser?.email.orEmpty(),
                action = "USER_PRE_PROVISIONED",
                targetCollection = "users",
                targetId = docId,
                summary = "Created account $cleanLoginId ($cleanEmail) as ${role.displayName} [${status.displayName}]."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserRbac(
        userDocId: String,
        loginId: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String,
        previousStatus: AccountStatus? = null
    ): Result<Unit> {
        val docPath = "users/$userDocId"
        return try {
            val actorUid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can update user roles, status, or permissions."
            }
            require(userDocId.isNotBlank()) { "User document ID is required." }

            val cleanLoginId = loginId.trim().uppercase(Locale.ROOT).take(40)
            val validPerms = permissions
                .map { it.trim() }
                .filter { code -> ModulePermission.entries.any { it.name == code } }
                .distinct()
                .take(20)

            val updates = mutableMapOf<String, Any>(
                "role" to role.name,
                "status" to status.name,
                "permissions" to validPerms,
                "roleAssignedByUid" to actorUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanLoginId.isNotBlank()) updates["loginId"] = cleanLoginId
            updates["department"] = department.trim().take(100)
            updates["phone"] = phone.trim().take(30)
            updates["notes"] = notes.trim().take(300)

            db.collection("users").document(userDocId).update(updates).await()

            val action = if (previousStatus != null && previousStatus != status) {
                "USER_STATUS_CHANGED"
            } else {
                "USER_ROLE_UPDATED"
            }
            val label = if (cleanLoginId.isNotBlank()) cleanLoginId else userDocId
            appendAuditLogInternal(
                actorUid = actorUid,
                actorEmail = auth.currentUser?.email.orEmpty(),
                action = action,
                targetCollection = "users",
                targetId = userDocId,
                summary = "Updated $label -> ${role.displayName}, status ${status.displayName}, ${validPerms.size} module permissions."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoleDefaultPermissions(
        roleDocId: String,
        displayName: String,
        description: String,
        defaultPermissions: List<String>,
        active: Boolean
    ): Result<Unit> {
        val docPath = "roles/$roleDocId"
        return try {
            val actorUid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can configure role default permissions."
            }
            val cleanName = displayName.trim()
            require(cleanName.length in 2..60) { "Role name must be 2–60 characters." }

            val validPerms = defaultPermissions
                .map { it.trim() }
                .filter { code -> ModulePermission.entries.any { it.name == code } }
                .distinct()
                .take(20)

            db.collection("roles").document(roleDocId).update(
                mapOf(
                    "displayName" to cleanName,
                    "description" to description.trim().take(240),
                    "defaultPermissions" to validPerms,
                    "active" to active,
                    "updatedByUid" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            appendAuditLogInternal(
                actorUid = actorUid,
                actorEmail = auth.currentUser?.email.orEmpty(),
                action = "ROLE_PERMISSIONS_UPDATED",
                targetCollection = "roles",
                targetId = roleDocId,
                summary = "Updated $cleanName defaults (${validPerms.size} modules, active=$active)."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCourse(
        courseId: String,
        name: String,
        shortDescription: String,
        durationYears: Long,
        examSystem: ExamSystem,
        totalPeriods: Long,
        active: Boolean
    ): Result<Unit> {
        val docPath = "courses/$courseId"
        return try {
            val uid = requireUserId()
            require(courseId.isNotBlank()) { "Course ID is required." }
            val trimmedName = name.trim()
            require(trimmedName.length in 3..120) { "Course name must be 3–120 characters." }
            val trimmedDesc = shortDescription.trim()
            require(trimmedDesc.length <= 300) { "Description must be 300 characters or less." }
            require(durationYears in 1..6) { "Duration must be between 1 and 6 years." }
            require(totalPeriods in 1..12) { "Periods must be between 1 and 12." }

            val updates = mapOf(
                "name" to trimmedName,
                "shortDescription" to trimmedDesc,
                "durationYears" to durationYears,
                "examSystem" to examSystem.name,
                "totalPeriods" to totalPeriods,
                "active" to active,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("courses").document(courseId).update(updates).await()
            appendAuditLogInternal(
                actorUid = uid,
                actorEmail = auth.currentUser?.email.orEmpty(),
                action = "COURSE_UPDATED",
                targetCollection = "courses",
                targetId = courseId,
                summary = "Updated course $trimmedName ($durationYears yrs, ${examSystem.displayName})."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCollegeSettings(
        collegeName: String,
        tagline: String,
        contactEmail: String,
        contactPhone: String,
        campusAddress: String,
        affiliationDisclosure: String
    ): Result<Unit> {
        val docPath = "collegeSettings/institution"
        return try {
            val uid = requireUserId()
            val trimmedName = collegeName.trim()
            require(trimmedName.length in 3..160) { "College name must be 3–160 characters." }

            val updates = mutableMapOf<String, Any>(
                "collegeName" to trimmedName,
                "tagline" to tagline.trim().take(160),
                "affiliationDisclosure" to affiliationDisclosure.trim().take(300),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["contactEmail"] = contactEmail.trim().take(160)
            updates["contactPhone"] = contactPhone.trim().take(40)
            updates["campusAddress"] = campusAddress.trim().take(300)

            db.collection("collegeSettings").document("institution").update(updates).await()
            appendAuditLogInternal(
                actorUid = uid,
                actorEmail = auth.currentUser?.email.orEmpty(),
                action = "SETTINGS_UPDATED",
                targetCollection = "collegeSettings",
                targetId = "institution",
                summary = "Updated institutional settings for $trimmedName."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLogInternal(
        actorUid: String,
        actorEmail: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        try {
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorEmail" to actorEmail.take(200),
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(60),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "auditLogs")
        }
    }

    fun observeAdmissions(): Flow<List<AdmissionApplication>> = flow {
        val uid = requireUserId()
        val path = "admissions"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("createdByUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdmissionApplication::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudents(): Flow<List<StudentRecord>> = flow {
        val uid = requireUserId()
        val path = "students"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("createdByUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudentRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName.lowercase(Locale.ROOT) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitAdmissionApplication(
        admissionNumber: String,
        registrationNumber: String,
        studentId: String,
        fullName: String,
        fatherName: String,
        motherName: String,
        dateOfBirth: String,
        gender: String,
        bloodGroup: String,
        mobile: String,
        aadhaarLast4: String,
        permanentAddress: String,
        previousQualification: String,
        tenthBoard: String,
        tenthYear: String,
        tenthMarks: String,
        twelfthBoard: String,
        twelfthYear: String,
        twelfthMarks: String,
        previousInstitution: String,
        course: CourseConfig,
        academicSession: String,
        entryPeriod: Long,
        verifiedDocCodes: List<String>,
        attachedDocNames: List<String>,
        admissionFee: Long,
        tuitionFee: Long,
        practicalFee: Long,
        examCentreFee: Long,
        concessionAmount: Long,
        installmentCount: Long,
        approveImmediately: Boolean
    ): Result<String> {
        val cleanAdmNo = admissionNumber.trim().uppercase(Locale.ROOT)
        val cleanRegNo = registrationNumber.trim().uppercase(Locale.ROOT)
        val cleanStuId = studentId.trim().uppercase(Locale.ROOT)
        val sanitizedKey = cleanAdmNo
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .take(40)
        val admDocId = "adm_$sanitizedKey"
        val stuDocId = "stu_${cleanStuId.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_\\-]"), "_").trim('_').take(40)}"
        val docPath = "admissions/$admDocId"

        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can submit and approve admissions right now."
            }
            require(sanitizedKey.length >= 2) { "Admission number must be at least 2 characters." }
            require(cleanStuId.length >= 3) { "Student ID is required." }
            require(fullName.trim().length in 2..120) { "Student full name is required (2–120 chars)." }
            require(fatherName.trim().isNotEmpty() && motherName.trim().isNotEmpty()) {
                "Father's and Mother's names are required."
            }
            require(dateOfBirth.trim().length >= 4) { "Date of birth is required." }
            require(mobile.trim().length in 6..24) { "Valid mobile number is required." }
            require(permanentAddress.trim().length >= 3) { "Permanent address is required." }
            require(previousInstitution.trim().length >= 2) { "Previous school/college is required." }

            // Strict duplicate prevention across admissions & students
            val existingAdm = db.collection("admissions").get().await()
            if (existingAdm.documents.any { it.getString("admissionNumber")?.equals(cleanAdmNo, true) == true }) {
                throw IllegalArgumentException("Admission number $cleanAdmNo already exists.")
            }
            if (existingAdm.documents.any { it.getString("studentId")?.equals(cleanStuId, true) == true }) {
                throw IllegalArgumentException("Student ID $cleanStuId already exists.")
            }
            if (cleanRegNo.isNotBlank() && existingAdm.documents.any { it.getString("registrationNumber")?.equals(cleanRegNo, true) == true }) {
                throw IllegalArgumentException("Registration number $cleanRegNo is already registered.")
            }

            val periodLabel = "${course.resolvedExamSystem().unitLabel} $entryPeriod"
            val grossFee = admissionFee.coerceAtLeast(0L) +
                tuitionFee.coerceAtLeast(0L) +
                practicalFee.coerceAtLeast(0L) +
                examCentreFee.coerceAtLeast(0L)
            val netPayable = (grossFee - concessionAmount.coerceAtLeast(0L)).coerceAtLeast(0L)
            val safeInstallments = installmentCount.coerceIn(1L, 12L)
            val cleanAadhaarLast4 = aadhaarLast4.filter(Char::isDigit).takeLast(4)
            val status = if (approveImmediately) AdmissionStatus.APPROVED else AdmissionStatus.PENDING
            val todayLabel = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

            val admPayload = mutableMapOf<String, Any?>(
                "studentId" to cleanStuId.take(40),
                "admissionNumber" to cleanAdmNo.take(40),
                "fullName" to fullName.trim().take(120),
                "fatherName" to fatherName.trim().take(120),
                "motherName" to motherName.trim().take(120),
                "dateOfBirth" to dateOfBirth.trim().take(20),
                "gender" to gender.takeIf { it in listOf("Female", "Male", "Other") }.orEmpty().ifBlank { "Female" },
                "mobile" to mobile.trim().take(24),
                "permanentAddress" to permanentAddress.trim().take(300),
                "previousQualification" to previousQualification.trim().ifBlank { "10+2" }.take(80),
                "previousInstitution" to previousInstitution.trim().take(160),
                "courseId" to course.id.take(40),
                "courseCode" to course.code.take(20),
                "courseName" to course.name.take(120),
                "academicSession" to academicSession.trim().ifBlank { "2026-2027" }.take(40),
                "entryPeriod" to entryPeriod.coerceIn(1L, course.totalPeriods),
                "entryPeriodLabel" to periodLabel.take(30),
                "verifiedDocCodes" to verifiedDocCodes.distinct().take(12),
                "attachedDocNames" to attachedDocNames.distinct().take(24),
                "admissionFee" to admissionFee.coerceAtLeast(0L),
                "tuitionFee" to tuitionFee.coerceAtLeast(0L),
                "practicalFee" to practicalFee.coerceAtLeast(0L),
                "examCentreFee" to examCentreFee.coerceAtLeast(0L),
                "concessionAmount" to concessionAmount.coerceAtLeast(0L),
                "netPayableFee" to netPayable,
                "installmentCount" to safeInstallments,
                "status" to status.name,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).apply {
                if (cleanRegNo.isNotBlank()) put("registrationNumber", cleanRegNo.take(40))
                if (bloodGroup.isNotBlank()) put("bloodGroup", bloodGroup.trim().take(10))
                if (cleanAadhaarLast4.isNotBlank()) put("aadhaarLast4", cleanAadhaarLast4)
                if (tenthBoard.isNotBlank()) put("tenthBoard", tenthBoard.trim().take(60))
                if (tenthYear.isNotBlank()) put("tenthYear", tenthYear.trim().take(10))
                if (tenthMarks.isNotBlank()) put("tenthMarks", tenthMarks.trim().take(20))
                if (twelfthBoard.isNotBlank()) put("twelfthBoard", twelfthBoard.trim().take(60))
                if (twelfthYear.isNotBlank()) put("twelfthYear", twelfthYear.trim().take(10))
                if (twelfthMarks.isNotBlank()) put("twelfthMarks", twelfthMarks.trim().take(20))
                if (approveImmediately) {
                    put("reviewedByUid", uid)
                    put("reviewNotes", "Approved on submission.")
                }
            }.filterValues { it != null }

            val batch = db.batch()
            batch.set(db.collection("admissions").document(admDocId), admPayload)

            if (approveImmediately) {
                val stuPayload = mutableMapOf<String, Any?>(
                    "studentId" to cleanStuId.take(40),
                    "admissionId" to admDocId,
                    "admissionNumber" to cleanAdmNo.take(40),
                    "fullName" to fullName.trim().take(120),
                    "fatherName" to fatherName.trim().take(120),
                    "motherName" to motherName.trim().take(120),
                    "dateOfBirth" to dateOfBirth.trim().take(20),
                    "gender" to gender.takeIf { it in listOf("Female", "Male", "Other") }.orEmpty().ifBlank { "Female" },
                    "mobile" to mobile.trim().take(24),
                    "permanentAddress" to permanentAddress.trim().take(300),
                    "previousQualification" to previousQualification.trim().ifBlank { "10+2" }.take(80),
                    "previousInstitution" to previousInstitution.trim().take(160),
                    "courseId" to course.id.take(40),
                    "courseCode" to course.code.take(20),
                    "courseName" to course.name.take(120),
                    "examSystem" to course.examSystem,
                    "academicSession" to academicSession.trim().ifBlank { "2026-2027" }.take(40),
                    "currentPeriod" to entryPeriod.coerceIn(1L, course.totalPeriods),
                    "currentPeriodLabel" to periodLabel.take(30),
                    "totalPeriods" to course.totalPeriods,
                    "status" to StudentStatus.ACTIVE.name,
                    "verifiedDocCodes" to verifiedDocCodes.distinct().take(12),
                    "attachedDocNames" to attachedDocNames.distinct().take(24),
                    "initialNetFee" to netPayable,
                    "installmentCount" to safeInstallments,
                    "historyLog" to listOf("$todayLabel: Admitted to ${course.code.replace('_', ' ')} ($periodLabel) [ID: $cleanStuId]"),
                    "createdByUid" to uid,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).apply {
                    if (cleanRegNo.isNotBlank()) put("registrationNumber", cleanRegNo.take(40))
                    if (bloodGroup.isNotBlank()) put("bloodGroup", bloodGroup.trim().take(10))
                    if (cleanAadhaarLast4.isNotBlank()) put("aadhaarLast4", cleanAadhaarLast4)
                }.filterValues { it != null }

                batch.set(db.collection("students").document(stuDocId), stuPayload)
            }

            val auditRef = db.collection("auditLogs").document()
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to auth.currentUser?.email.orEmpty().take(200),
                    "action" to if (approveImmediately) "ADMISSION_APPROVED" else "ADMISSION_SUBMITTED",
                    "targetCollection" to "admissions",
                    "targetId" to admDocId,
                    "summary" to "${fullName.trim()} ($cleanAdmNo / $cleanStuId) → ${course.code.replace('_', ' ')} $periodLabel [${status.displayName}].",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(cleanStuId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewAdmissionApplication(
        admission: AdmissionApplication,
        approve: Boolean,
        notes: String
    ): Result<Unit> {
        val docPath = "admissions/${admission.id}"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can approve or reject admissions."
            }
            val nextStatus = if (approve) AdmissionStatus.APPROVED else AdmissionStatus.REJECTED
            val todayLabel = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            val batch = db.batch()

            batch.update(
                db.collection("admissions").document(admission.id),
                mapOf(
                    "status" to nextStatus.name,
                    "reviewNotes" to notes.trim().take(300),
                    "reviewedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (approve) {
                val stuDocId = "stu_${admission.studentId.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_\\-]"), "_").trim('_').take(40)}"
                val stuRef = db.collection("students").document(stuDocId)
                if (!stuRef.get().await().exists()) {
                    val isSem = admission.entryPeriodLabel.startsWith("Sem", ignoreCase = true)
                    val totalPeriods = when {
                        admission.courseCode.contains("BSC", true) -> 8L
                        admission.courseCode.contains("GNM", true) -> 3L
                        else -> 2L
                    }
                    val stuPayload = mutableMapOf<String, Any?>(
                        "studentId" to admission.studentId,
                        "admissionId" to admission.id,
                        "admissionNumber" to admission.admissionNumber,
                        "fullName" to admission.fullName,
                        "fatherName" to admission.fatherName,
                        "motherName" to admission.motherName,
                        "dateOfBirth" to admission.dateOfBirth,
                        "gender" to admission.gender,
                        "mobile" to admission.mobile,
                        "permanentAddress" to admission.permanentAddress,
                        "previousQualification" to admission.previousQualification,
                        "previousInstitution" to admission.previousInstitution,
                        "courseId" to admission.courseId,
                        "courseCode" to admission.courseCode,
                        "courseName" to admission.courseName,
                        "examSystem" to if (isSem) ExamSystem.SEMESTER_WISE.name else ExamSystem.YEAR_WISE.name,
                        "academicSession" to admission.academicSession,
                        "currentPeriod" to admission.entryPeriod,
                        "currentPeriodLabel" to admission.entryPeriodLabel,
                        "totalPeriods" to totalPeriods,
                        "status" to StudentStatus.ACTIVE.name,
                        "verifiedDocCodes" to admission.verifiedDocCodes,
                        "attachedDocNames" to admission.attachedDocNames,
                        "initialNetFee" to admission.netPayableFee,
                        "installmentCount" to admission.installmentCount,
                        "historyLog" to listOf("$todayLabel: Admission approved → enrolled in ${admission.entryPeriodLabel}"),
                        "createdByUid" to uid,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).apply {
                        if (admission.registrationNumber.isNotBlank()) put("registrationNumber", admission.registrationNumber)
                        if (admission.bloodGroup.isNotBlank()) put("bloodGroup", admission.bloodGroup)
                        if (admission.aadhaarLast4.isNotBlank()) put("aadhaarLast4", admission.aadhaarLast4)
                    }.filterValues { it != null }
                    batch.set(stuRef, stuPayload)
                }
            }

            val auditRef = db.collection("auditLogs").document()
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to auth.currentUser?.email.orEmpty().take(200),
                    "action" to if (approve) "ADMISSION_APPROVED" else "ADMISSION_REJECTED",
                    "targetCollection" to "admissions",
                    "targetId" to admission.id,
                    "summary" to "${admission.fullName} (${admission.admissionNumber}) marked ${nextStatus.displayName}.",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleAdmissionDocVerified(
        admission: AdmissionApplication,
        docCode: String,
        verified: Boolean
    ): Result<Unit> {
        val docPath = "admissions/${admission.id}"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can verify documents right now."
            }
            val nextVerified = admission.verifiedDocCodes.toMutableSet().apply {
                if (verified) add(docCode) else remove(docCode)
            }.toList()

            val batch = db.batch()
            batch.update(
                db.collection("admissions").document(admission.id),
                mapOf(
                    "verifiedDocCodes" to nextVerified,
                    "reviewedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val stuDocId = "stu_${admission.studentId.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_\\-]"), "_").trim('_').take(40)}"
            val stuRef = db.collection("students").document(stuDocId)
            if (stuRef.get().await().exists()) {
                batch.update(
                    stuRef,
                    mapOf(
                        "verifiedDocCodes" to nextVerified,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStudentLifecycle(
        student: StudentRecord,
        nextStatus: StudentStatus,
        nextPeriod: Long,
        notes: String
    ): Result<Unit> {
        val docPath = "students/${student.id}"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) {
                "Only Super Admin can promote, complete, or transfer students."
            }
            val boundedPeriod = nextPeriod.coerceIn(1L, student.totalPeriods)
            val periodLabel = "${student.resolvedExamSystem().unitLabel} $boundedPeriod"
            val todayLabel = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            val noteSuffix = notes.trim().take(120).let { if (it.isNotBlank()) " — $it" else "" }
            val entry = "$todayLabel: Status ${nextStatus.displayName} ($periodLabel)$noteSuffix"
            val updatedHistory = (student.historyLog + entry).takeLast(60)

            val updates = mutableMapOf<String, Any>(
                "currentPeriod" to boundedPeriod,
                "currentPeriodLabel" to periodLabel,
                "status" to nextStatus.name,
                "historyLog" to updatedHistory,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.isNotBlank()) {
                updates["transferNotes"] = notes.trim().take(300)
            }

            db.collection("students").document(student.id).update(updates).await()
            appendAuditLogInternal(
                actorUid = uid,
                actorEmail = auth.currentUser?.email.orEmpty(),
                action = "STUDENT_${nextStatus.name}",
                targetCollection = "students",
                targetId = student.id,
                summary = "${student.fullName} (${student.studentId}) → ${nextStatus.displayName}, $periodLabel."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeFeeStructures(): Flow<List<FeeStructureConfig>> = flow {
        val uid = requireUserId()
        val path = "feeStructures"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FeeStructureConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.courseCode }, { it.periodNumber }))
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFeeLedgers(): Flow<List<StudentFeeLedger>> = flow {
        val uid = requireUserId()
        val path = "feeLedgers"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("updatedByUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudentFeeLedger::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.studentName.lowercase(Locale.ROOT) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFeeTransactions(): Flow<List<FeeTransactionRecord>> = flow {
        val uid = requireUserId()
        val path = "feeTransactions"
        val query = if (isCurrentBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("recordedByUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FeeTransactionRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveFeeStructure(
        course: CourseConfig,
        academicSession: String,
        periodNumber: Long,
        admissionFee: Long,
        tuitionFee: Long,
        developmentFee: Long,
        practicalFee: Long,
        libraryFee: Long,
        examFee: Long,
        examCentreFee: Long,
        otherCharges: Long,
        installmentCount: Long
    ): Result<Unit> {
        val safePeriod = periodNumber.coerceIn(1L, course.totalPeriods)
        val periodLabel = "${course.resolvedExamSystem().unitLabel} $safePeriod"
        val sessionKey = academicSession.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "_")
        val docId = "fs_${course.id}_${sessionKey}_p$safePeriod".take(80)
        val docPath = "feeStructures/$docId"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can configure fee structures." }
            val total = admissionFee.coerceAtLeast(0L) + tuitionFee.coerceAtLeast(0L) +
                developmentFee.coerceAtLeast(0L) + practicalFee.coerceAtLeast(0L) +
                libraryFee.coerceAtLeast(0L) + examFee.coerceAtLeast(0L) +
                examCentreFee.coerceAtLeast(0L) + otherCharges.coerceAtLeast(0L)

            val ref = db.collection("feeStructures").document(docId)
            val existing = ref.get().await()
            val batch = db.batch()
            if (existing.exists()) {
                batch.update(
                    ref,
                    mapOf(
                        "admissionFee" to admissionFee.coerceAtLeast(0L),
                        "tuitionFee" to tuitionFee.coerceAtLeast(0L),
                        "developmentFee" to developmentFee.coerceAtLeast(0L),
                        "practicalFee" to practicalFee.coerceAtLeast(0L),
                        "libraryFee" to libraryFee.coerceAtLeast(0L),
                        "examFee" to examFee.coerceAtLeast(0L),
                        "examCentreFee" to examCentreFee.coerceAtLeast(0L),
                        "otherCharges" to otherCharges.coerceAtLeast(0L),
                        "totalAmount" to total,
                        "installmentCount" to installmentCount.coerceIn(1L, 12L),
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
                        "academicSession" to academicSession.trim().ifBlank { "2026-2027" },
                        "periodNumber" to safePeriod,
                        "periodLabel" to periodLabel,
                        "admissionFee" to admissionFee.coerceAtLeast(0L),
                        "tuitionFee" to tuitionFee.coerceAtLeast(0L),
                        "developmentFee" to developmentFee.coerceAtLeast(0L),
                        "practicalFee" to practicalFee.coerceAtLeast(0L),
                        "libraryFee" to libraryFee.coerceAtLeast(0L),
                        "examFee" to examFee.coerceAtLeast(0L),
                        "examCentreFee" to examCentreFee.coerceAtLeast(0L),
                        "otherCharges" to otherCharges.coerceAtLeast(0L),
                        "totalAmount" to total,
                        "installmentCount" to installmentCount.coerceIn(1L, 12L),
                        "active" to true,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to auth.currentUser?.email.orEmpty().take(200),
                    "action" to "FEE_STRUCTURE_SAVED",
                    "targetCollection" to "feeStructures",
                    "targetId" to docId,
                    "summary" to "Configured ${course.code.replace('_', ' ')} $periodLabel ($academicSession) = ₹$total.",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun createStudentLedger(
        student: StudentRecord,
        totalAssessed: Long,
        concessionAmount: Long,
        scholarshipAmount: Long,
        installmentCount: Long
    ): Result<Unit> {
        val periodKey = student.currentPeriodLabel.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "_")
        val stuKey = student.studentId.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_\\-]"), "_")
        val ledgerId = "ldg_${stuKey}_$periodKey".take(90)
        val docPath = "feeLedgers/$ledgerId"
        return try {
            val uid = requireUserId()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can create student fee ledgers." }
            val ref = db.collection("feeLedgers").document(ledgerId)
            if (ref.get().await().exists()) {
                throw IllegalArgumentException("Fee ledger already exists for ${student.fullName} (${student.currentPeriodLabel}).")
            }
            val safeAssessed = totalAssessed.coerceAtLeast(0L)
            val safeConc = concessionAmount.coerceAtLeast(0L)
            val safeSchol = scholarshipAmount.coerceAtLeast(0L)
            val netPayable = (safeAssessed - safeConc - safeSchol).coerceAtLeast(0L)
            val status = if (netPayable == 0L) FeeLedgerStatus.PAID else FeeLedgerStatus.UNPAID

            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "studentDocId" to student.id,
                    "studentId" to student.studentId,
                    "studentName" to student.fullName,
                    "courseCode" to student.courseCode,
                    "courseName" to student.courseName,
                    "academicSession" to student.academicSession,
                    "periodLabel" to student.currentPeriodLabel,
                    "totalAssessed" to safeAssessed,
                    "concessionAmount" to safeConc,
                    "scholarshipAmount" to safeSchol,
                    "lateFineAmount" to 0L,
                    "netPayable" to netPayable,
                    "totalPaid" to 0L,
                    "balanceDue" to netPayable,
                    "installmentCount" to installmentCount.coerceIn(1L, 12L),
                    "status" to status.name,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to auth.currentUser?.email.orEmpty().take(200),
                    "action" to "FEE_LEDGER_CREATED",
                    "targetCollection" to "feeLedgers",
                    "targetId" to ledgerId,
                    "summary" to "Created ledger for ${student.fullName} (${student.currentPeriodLabel}): net ₹$netPayable.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordImmutableFeeTransaction(
        ledger: StudentFeeLedger,
        transactionType: FeeTransactionType,
        feeHead: String,
        amount: Long,
        paymentMode: String,
        referenceNumber: String,
        notes: String
    ): Result<FeeTransactionRecord> {
        val docPath = "feeTransactions"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            require(isCurrentBootstrappedAdmin()) { "Only Super Admin can record fee payments and adjustments." }
            require(amount > 0L) { "Amount must be greater than ₹0." }
            if (transactionType == FeeTransactionType.PAYMENT && amount > ledger.balanceDue && ledger.balanceDue > 0L) {
                throw IllegalArgumentException("Payment ₹$amount exceeds outstanding balance ₹${ledger.balanceDue}.")
            }

            // Generate collision-resistant sequential receipt number
            val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(Date())
            val existingCount = db.collection("feeTransactions").get().await().size()
            val seq = (existingCount + 1).toString().padStart(4, '0')
            val receiptNumber = when (transactionType) {
                FeeTransactionType.PAYMENT -> "NX-FEE-$year-$seq"
                FeeTransactionType.ADJUSTMENT_CREDIT -> "NX-ADJ-CR-$year-$seq"
                FeeTransactionType.ADJUSTMENT_DEBIT -> "NX-ADJ-DR-$year-$seq"
            }
            val txDocId = "tx_${receiptNumber.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_\\-]"), "_")}"

            var nextConcession = ledger.concessionAmount
            var nextFine = ledger.lateFineAmount
            var nextPaid = ledger.totalPaid
            when (transactionType) {
                FeeTransactionType.PAYMENT -> nextPaid += amount
                FeeTransactionType.ADJUSTMENT_CREDIT -> nextConcession += amount
                FeeTransactionType.ADJUSTMENT_DEBIT -> nextFine += amount
            }
            val nextNet = (ledger.totalAssessed + nextFine - nextConcession - ledger.scholarshipAmount).coerceAtLeast(0L)
            val nextBalance = (nextNet - nextPaid).coerceAtLeast(0L)
            val nextStatus = when {
                nextBalance == 0L -> FeeLedgerStatus.PAID
                nextPaid > 0L -> FeeLedgerStatus.PARTIAL
                else -> FeeLedgerStatus.UNPAID
            }

            val txPayload = mutableMapOf<String, Any?>(
                "receiptNumber" to receiptNumber,
                "ledgerId" to ledger.id,
                "studentDocId" to ledger.studentDocId,
                "studentId" to ledger.studentId,
                "studentName" to ledger.studentName,
                "courseName" to ledger.courseName,
                "periodLabel" to ledger.periodLabel,
                "transactionType" to transactionType.name,
                "feeHead" to feeHead.trim().ifBlank { "Tuition Fee" }.take(80),
                "amount" to amount,
                "paymentMode" to paymentMode.trim().ifBlank { "UPI / QR" }.take(40),
                "balanceAfter" to nextBalance,
                "recordedByUid" to uid,
                "recordedByEmail" to email.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            ).apply {
                if (referenceNumber.isNotBlank()) put("referenceNumber", referenceNumber.trim().take(60))
                if (notes.isNotBlank()) put("notes", notes.trim().take(300))
            }.filterValues { it != null }

            val batch = db.batch()
            batch.set(db.collection("feeTransactions").document(txDocId), txPayload)
            batch.update(
                db.collection("feeLedgers").document(ledger.id),
                mapOf(
                    "concessionAmount" to nextConcession,
                    "lateFineAmount" to nextFine,
                    "netPayable" to nextNet,
                    "totalPaid" to nextPaid,
                    "balanceDue" to nextBalance,
                    "status" to nextStatus.name,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email.take(200),
                    "action" to "FEE_${transactionType.name}",
                    "targetCollection" to "feeTransactions",
                    "targetId" to txDocId,
                    "summary" to "$receiptNumber: ${ledger.studentName} ₹$amount (${feeHead.trim()}, $paymentMode). Balance ₹$nextBalance.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                FeeTransactionRecord(
                    id = txDocId,
                    receiptNumber = receiptNumber,
                    ledgerId = ledger.id,
                    studentDocId = ledger.studentDocId,
                    studentId = ledger.studentId,
                    studentName = ledger.studentName,
                    courseName = ledger.courseName,
                    periodLabel = ledger.periodLabel,
                    transactionType = transactionType.name,
                    feeHead = feeHead.trim().ifBlank { "Tuition Fee" },
                    amount = amount,
                    paymentMode = paymentMode.trim().ifBlank { "UPI / QR" },
                    referenceNumber = referenceNumber.trim(),
                    notes = notes.trim(),
                    balanceAfter = nextBalance,
                    recordedByUid = uid,
                    recordedByEmail = email
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun statusSortRank(status: AccountStatus): Int = when (status) {
        AccountStatus.PENDING_APPROVAL -> 0
        AccountStatus.ACTIVE -> 1
        AccountStatus.DEACTIVATED -> 2
    }
}
