package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.AttendanceClinicalRepository
import com.example.core.firebase.extractFirestoreErrorMessage
import com.example.core.model.AttendanceRecord
import com.example.core.model.AttendanceSessionType
import com.example.core.model.ClinicalPostingRecord
import com.example.core.model.ClinicalPostingStatus
import com.example.core.model.ClinicalPostingType
import com.example.core.model.PracticalAssessmentRecord
import com.example.core.model.PracticalOutcome
import com.example.core.model.StudentRecord
import com.example.core.model.UiState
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

class AttendanceClinicalViewModel(
    private val repository: AttendanceClinicalRepository
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance()
            .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load attendance records.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val postingsState: StateFlow<UiState<List<ClinicalPostingRecord>>> =
        repository.observeClinicalPostings()
            .map<List<ClinicalPostingRecord>, UiState<List<ClinicalPostingRecord>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load clinical postings.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val assessmentsState: StateFlow<UiState<List<PracticalAssessmentRecord>>> =
        repository.observePracticalAssessments()
            .map<List<PracticalAssessmentRecord>, UiState<List<PracticalAssessmentRecord>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load practical assessments.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun saveAttendanceSession(
        attendanceDate: String,
        sessionType: AttendanceSessionType,
        subjectCode: String,
        subjectName: String,
        wardOrDepartment: String,
        entries: List<AttendanceClinicalRepository.AttendanceEntryInput>
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveAttendanceSession(
                attendanceDate, sessionType, subjectCode, subjectName, wardOrDepartment, entries
            )
                .onSuccess { count ->
                    _feedbackMessage.value = "Saved ${sessionType.displayName} attendance for $count student(s)."
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to save attendance.")
                }
            _isBusy.value = false
        }
    }

    fun createClinicalPosting(
        student: StudentRecord,
        hospitalName: String,
        wardDepartment: String,
        postingType: ClinicalPostingType,
        startDate: String,
        endDate: String,
        requiredHours: Long,
        supervisorName: String,
        remarks: String,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createClinicalPosting(
                student, hospitalName, wardDepartment, postingType,
                startDate, endDate, requiredHours, supervisorName, remarks
            )
                .onSuccess {
                    _feedbackMessage.value = "Clinical posting created for ${student.fullName}."
                    onComplete()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to create posting.")
                }
            _isBusy.value = false
        }
    }

    fun updateClinicalPosting(
        posting: ClinicalPostingRecord,
        completedHours: Long,
        supervisorName: String,
        logbookVerified: Boolean,
        status: ClinicalPostingStatus,
        remarks: String,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateClinicalPosting(
                posting, completedHours, supervisorName, logbookVerified, status, remarks
            )
                .onSuccess {
                    _feedbackMessage.value = "Posting ${posting.postingCode} updated."
                    onComplete()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to update posting.")
                }
            _isBusy.value = false
        }
    }

    fun recordPracticalAssessment(
        student: StudentRecord,
        postingId: String,
        assessmentTitle: String,
        procedureOrSkill: String,
        assessmentDate: String,
        evaluatorName: String,
        scoreObtained: Long,
        maxScore: Long,
        outcome: PracticalOutcome,
        remarks: String,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordPracticalAssessment(
                student, postingId, assessmentTitle, procedureOrSkill,
                assessmentDate, evaluatorName, scoreObtained, maxScore, outcome, remarks
            )
                .onSuccess {
                    _feedbackMessage.value = "Practical evaluation saved for ${student.fullName}."
                    onComplete()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to save evaluation.")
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
