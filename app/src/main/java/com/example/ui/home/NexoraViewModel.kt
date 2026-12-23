package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.NexoraRepository
import com.example.core.firebase.extractFirestoreErrorMessage
import com.example.core.model.AcademicSession
import com.example.core.model.AccountStatus
import com.example.core.model.AdmissionApplication
import com.example.core.model.AuditLogEntry
import com.example.core.model.CollegeSettings
import com.example.core.model.CourseConfig
import com.example.core.model.ExamSystem
import com.example.core.model.FeeStructureConfig
import com.example.core.model.FeeTransactionRecord
import com.example.core.model.FeeTransactionType
import com.example.core.model.PermissionDefinition
import com.example.core.model.RoleDefinition
import com.example.core.model.StudentFeeLedger
import com.example.core.model.StudentRecord
import com.example.core.model.StudentStatus
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NexoraViewModel(
    private val repository: NexoraRepository
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    val userProfileState: StateFlow<UiState<UserAccount?>> =
        repository.observeCurrentUserProfile()
            .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load your account profile.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val usersState: StateFlow<UiState<List<UserAccount>>> =
        repository.observeAllUsers()
            .map<List<UserAccount>, UiState<List<UserAccount>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load user directory.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val rolesState: StateFlow<UiState<List<RoleDefinition>>> =
        repository.observeRoles()
            .map<List<RoleDefinition>, UiState<List<RoleDefinition>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load role definitions.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val permissionsState: StateFlow<UiState<List<PermissionDefinition>>> =
        repository.observePermissions()
            .map<List<PermissionDefinition>, UiState<List<PermissionDefinition>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load permission catalog.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val coursesState: StateFlow<UiState<List<CourseConfig>>> =
        repository.observeCourses()
            .map<List<CourseConfig>, UiState<List<CourseConfig>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load course catalog.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val sessionsState: StateFlow<UiState<List<AcademicSession>>> =
        repository.observeAcademicSessions()
            .map<List<AcademicSession>, UiState<List<AcademicSession>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load academic sessions.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val settingsState: StateFlow<UiState<CollegeSettings?>> =
        repository.observeCollegeSettings()
            .map<CollegeSettings?, UiState<CollegeSettings?>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load college settings.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val auditLogsState: StateFlow<UiState<List<AuditLogEntry>>> =
        repository.observeRecentAuditLogs()
            .map<List<AuditLogEntry>, UiState<List<AuditLogEntry>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load audit trail.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val admissionsState: StateFlow<UiState<List<AdmissionApplication>>> =
        repository.observeAdmissions()
            .map<List<AdmissionApplication>, UiState<List<AdmissionApplication>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load admission applications.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val studentsState: StateFlow<UiState<List<StudentRecord>>> =
        repository.observeStudents()
            .map<List<StudentRecord>, UiState<List<StudentRecord>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load student directory.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val feeStructuresState: StateFlow<UiState<List<FeeStructureConfig>>> =
        repository.observeFeeStructures()
            .map<List<FeeStructureConfig>, UiState<List<FeeStructureConfig>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load fee structures.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val feeLedgersState: StateFlow<UiState<List<StudentFeeLedger>>> =
        repository.observeFeeLedgers()
            .map<List<StudentFeeLedger>, UiState<List<StudentFeeLedger>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load fee ledgers.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val feeTransactionsState: StateFlow<UiState<List<FeeTransactionRecord>>> =
        repository.observeFeeTransactions()
            .map<List<FeeTransactionRecord>, UiState<List<FeeTransactionRecord>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error, "Unable to load fee receipts.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        bootstrapSession()
    }

    fun bootstrapSession() {
        viewModelScope.launch {
            _bootstrapError.value = null
            repository.bootstrapCurrentUserProfile()
                .onFailure { error ->
                    _bootstrapError.value = extractFirestoreErrorMessage(
                        error,
                        "Unable to register session in Cloud Firestore."
                    )
                }
        }
    }

    fun initializeInstitutionalDefaults() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.initializeInstitutionalDefaults()
                .onSuccess {
                    _feedbackMessage.value = "Courses, 2026-2027 session, settings, 8 roles, and 12 permissions initialized."
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to initialize institutional defaults."
                    )
                }
            _isBusy.value = false
        }
    }

    fun seedRbacDefaults() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedRbacDefaultsIfMissing()
                .onSuccess {
                    _feedbackMessage.value = "8 institutional roles and 12 module permissions synced to Firestore."
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to seed role and permission definitions."
                    )
                }
            _isBusy.value = false
        }
    }

    fun preProvisionUser(
        loginId: String,
        displayName: String,
        email: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.preProvisionUserAccount(
                loginId = loginId,
                displayName = displayName,
                email = email,
                role = role,
                status = status,
                permissions = permissions,
                department = department,
                phone = phone,
                notes = notes
            )
                .onSuccess {
                    _feedbackMessage.value = "Account ${loginId.trim().uppercase()} created in Firestore."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to create user account."
                    )
                }
            _isBusy.value = false
        }
    }

    fun updateUserRbac(
        userDocId: String,
        loginId: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String,
        previousStatus: AccountStatus? = null,
        onComplete: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserRbac(
                userDocId = userDocId,
                loginId = loginId,
                role = role,
                status = status,
                permissions = permissions,
                department = department,
                phone = phone,
                notes = notes,
                previousStatus = previousStatus
            )
                .onSuccess {
                    _feedbackMessage.value = "User access updated (${role.displayName} · ${status.displayName})."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to update user access."
                    )
                }
            _isBusy.value = false
        }
    }

    fun updateRoleDefaults(
        roleDocId: String,
        displayName: String,
        description: String,
        defaultPermissions: List<String>,
        active: Boolean,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateRoleDefaultPermissions(
                roleDocId = roleDocId,
                displayName = displayName,
                description = description,
                defaultPermissions = defaultPermissions,
                active = active
            )
                .onSuccess {
                    _feedbackMessage.value = "$displayName default permissions saved."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to save role permissions."
                    )
                }
            _isBusy.value = false
        }
    }

    fun saveCourse(
        courseId: String,
        name: String,
        shortDescription: String,
        durationYears: Long,
        examSystem: ExamSystem,
        totalPeriods: Long,
        active: Boolean,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateCourse(
                courseId = courseId,
                name = name,
                shortDescription = shortDescription,
                durationYears = durationYears,
                examSystem = examSystem,
                totalPeriods = totalPeriods,
                active = active
            )
                .onSuccess {
                    _feedbackMessage.value = "Course configuration saved to Firestore."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to update course configuration."
                    )
                }
            _isBusy.value = false
        }
    }

    fun saveCollegeSettings(
        collegeName: String,
        tagline: String,
        contactEmail: String,
        contactPhone: String,
        campusAddress: String,
        affiliationDisclosure: String,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateCollegeSettings(
                collegeName = collegeName,
                tagline = tagline,
                contactEmail = contactEmail,
                contactPhone = contactPhone,
                campusAddress = campusAddress,
                affiliationDisclosure = affiliationDisclosure
            )
                .onSuccess {
                    _feedbackMessage.value = "Institutional settings updated."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to update institutional settings."
                    )
                }
            _isBusy.value = false
        }
    }

    fun submitAdmission(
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
        approveImmediately: Boolean,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitAdmissionApplication(
                admissionNumber = admissionNumber,
                registrationNumber = registrationNumber,
                studentId = studentId,
                fullName = fullName,
                fatherName = fatherName,
                motherName = motherName,
                dateOfBirth = dateOfBirth,
                gender = gender,
                bloodGroup = bloodGroup,
                mobile = mobile,
                aadhaarLast4 = aadhaarLast4,
                permanentAddress = permanentAddress,
                previousQualification = previousQualification,
                tenthBoard = tenthBoard,
                tenthYear = tenthYear,
                tenthMarks = tenthMarks,
                twelfthBoard = twelfthBoard,
                twelfthYear = twelfthYear,
                twelfthMarks = twelfthMarks,
                previousInstitution = previousInstitution,
                course = course,
                academicSession = academicSession,
                entryPeriod = entryPeriod,
                verifiedDocCodes = verifiedDocCodes,
                attachedDocNames = attachedDocNames,
                admissionFee = admissionFee,
                tuitionFee = tuitionFee,
                practicalFee = practicalFee,
                examCentreFee = examCentreFee,
                concessionAmount = concessionAmount,
                installmentCount = installmentCount,
                approveImmediately = approveImmediately
            )
                .onSuccess { generatedId ->
                    _feedbackMessage.value = if (approveImmediately) {
                        "Admission approved & student ID $generatedId created."
                    } else {
                        "Admission application submitted ($generatedId · Pending Review)."
                    }
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to submit admission application."
                    )
                }
            _isBusy.value = false
        }
    }

    fun reviewAdmission(
        admission: AdmissionApplication,
        approve: Boolean,
        notes: String,
        onComplete: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.reviewAdmissionApplication(admission, approve, notes)
                .onSuccess {
                    _feedbackMessage.value = if (approve) {
                        "${admission.fullName} approved & added to Student Directory."
                    } else {
                        "${admission.fullName} marked as Rejected."
                    }
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to update admission review status."
                    )
                }
            _isBusy.value = false
        }
    }

    fun toggleAdmissionDocVerified(
        admission: AdmissionApplication,
        docCode: String,
        verified: Boolean
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.toggleAdmissionDocVerified(admission, docCode, verified)
                .onSuccess {
                    _feedbackMessage.value = if (verified) "Document marked Verified." else "Document verification cleared."
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to update document status."
                    )
                }
            _isBusy.value = false
        }
    }

    fun updateStudentLifecycle(
        student: StudentRecord,
        nextStatus: StudentStatus,
        nextPeriod: Long,
        notes: String,
        onComplete: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateStudentLifecycle(student, nextStatus, nextPeriod, notes)
                .onSuccess {
                    _feedbackMessage.value = "${student.fullName} updated (${nextStatus.displayName})."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(
                        error,
                        "Failed to update student record."
                    )
                }
            _isBusy.value = false
        }
    }

    fun saveFeeStructure(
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
        installmentCount: Long,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveFeeStructure(
                course, academicSession, periodNumber,
                admissionFee, tuitionFee, developmentFee, practicalFee,
                libraryFee, examFee, examCentreFee, otherCharges, installmentCount
            )
                .onSuccess {
                    _feedbackMessage.value = "Fee structure saved for ${course.code.replace('_', ' ')}."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(error, "Failed to save fee structure.")
                }
            _isBusy.value = false
        }
    }

    fun createStudentLedger(
        student: StudentRecord,
        totalAssessed: Long,
        concessionAmount: Long,
        scholarshipAmount: Long,
        installmentCount: Long,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createStudentLedger(
                student, totalAssessed, concessionAmount, scholarshipAmount, installmentCount
            )
                .onSuccess {
                    _feedbackMessage.value = "Fee ledger created for ${student.fullName}."
                    onComplete()
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(error, "Failed to create student fee ledger.")
                }
            _isBusy.value = false
        }
    }

    fun recordFeeTransaction(
        ledger: StudentFeeLedger,
        transactionType: FeeTransactionType,
        feeHead: String,
        amount: Long,
        paymentMode: String,
        referenceNumber: String,
        notes: String,
        onSuccessReceipt: (FeeTransactionRecord) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordImmutableFeeTransaction(
                ledger, transactionType, feeHead, amount, paymentMode, referenceNumber, notes
            )
                .onSuccess { receipt ->
                    _feedbackMessage.value = "Recorded ${receipt.receiptNumber} (₹${receipt.amount})."
                    onSuccessReceipt(receipt)
                }
                .onFailure { error ->
                    _feedbackMessage.value = extractFirestoreErrorMessage(error, "Failed to record transaction.")
                }
            _isBusy.value = false
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private suspend fun FlowCollector<UiState<Nothing>>.handleStreamError(
        error: Throwable,
        fallback: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(UiState.Error(extractFirestoreErrorMessage(firestoreError ?: error, fallback)))
    }
}
