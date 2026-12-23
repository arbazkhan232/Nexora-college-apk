package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.ExamRepository
import com.example.core.firebase.extractFirestoreErrorMessage
import com.example.core.model.CourseConfig
import com.example.core.model.ExamComponentType
import com.example.core.model.ExamMarkRecord
import com.example.core.model.ExamRegistration
import com.example.core.model.ExamResultSummary
import com.example.core.model.ExamStatus
import com.example.core.model.ExamSubjectConfig
import com.example.core.model.ExamTimetableEntry
import com.example.core.model.ExamType
import com.example.core.model.ExaminationRecord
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

class ExamViewModel(
    private val repository: ExamRepository
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val subjectsState: StateFlow<UiState<List<ExamSubjectConfig>>> =
        repository.observeSubjects()
            .map<List<ExamSubjectConfig>, UiState<List<ExamSubjectConfig>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load exam subjects.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val examinationsState: StateFlow<UiState<List<ExaminationRecord>>> =
        repository.observeExaminations()
            .map<List<ExaminationRecord>, UiState<List<ExaminationRecord>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load examinations.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val timetablesState: StateFlow<UiState<List<ExamTimetableEntry>>> =
        repository.observeTimetables()
            .map<List<ExamTimetableEntry>, UiState<List<ExamTimetableEntry>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load exam timetables.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val registrationsState: StateFlow<UiState<List<ExamRegistration>>> =
        repository.observeRegistrations()
            .map<List<ExamRegistration>, UiState<List<ExamRegistration>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load exam form registrations.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val marksState: StateFlow<UiState<List<ExamMarkRecord>>> =
        repository.observeMarks()
            .map<List<ExamMarkRecord>, UiState<List<ExamMarkRecord>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load marks records.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val resultsState: StateFlow<UiState<List<ExamResultSummary>>> =
        repository.observeResults()
            .map<List<ExamResultSummary>, UiState<List<ExamResultSummary>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load examination results.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun saveSubject(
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
        clinicalPass: Long,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveSubject(
                course, periodNumber, subjectCode, subjectName,
                theoryMax, theoryPass, practicalMax, practicalPass,
                internalMax, internalPass, clinicalMax, clinicalPass
            )
                .onSuccess {
                    _feedbackMessage.value = "Subject ${subjectCode.trim().uppercase()} saved."
                    onComplete()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to save subject.")
                }
            _isBusy.value = false
        }
    }

    fun createExamination(
        examCode: String,
        title: String,
        course: CourseConfig,
        academicSession: String,
        periodNumber: Long,
        examType: ExamType,
        centreName: String,
        startDate: String,
        endDate: String,
        minFeeClearanceRequired: Boolean,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createExamination(
                examCode, title, course, academicSession, periodNumber,
                examType, centreName, startDate, endDate, minFeeClearanceRequired
            )
                .onSuccess {
                    _feedbackMessage.value = "Examination ${examCode.trim().uppercase()} created."
                    onComplete()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to create examination.")
                }
            _isBusy.value = false
        }
    }

    fun updateExamStatus(exam: ExaminationRecord, nextStatus: ExamStatus) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateExaminationStatus(exam, nextStatus)
                .onSuccess { _feedbackMessage.value = "${exam.examCode} moved to ${nextStatus.displayName}." }
                .onFailure { _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to update exam status.") }
            _isBusy.value = false
        }
    }

    fun addTimetableEntry(
        exam: ExaminationRecord,
        subject: ExamSubjectConfig,
        component: ExamComponentType,
        examDate: String,
        timeSlot: String,
        roomOrHall: String,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.addTimetableEntry(exam, subject, component, examDate, timeSlot, roomOrHall)
                .onSuccess {
                    _feedbackMessage.value = "Timetable saved for ${subject.subjectCode}."
                    onComplete()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to save timetable slot.")
                }
            _isBusy.value = false
        }
    }

    fun registerExamForm(
        exam: ExaminationRecord,
        student: StudentRecord,
        rollNumber: String,
        feeBalance: Long,
        centreFeeVerified: Boolean,
        backlogSubjectCodes: List<String>,
        notes: String,
        onComplete: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerExamForm(
                exam, student, rollNumber, feeBalance, centreFeeVerified, backlogSubjectCodes, notes
            )
                .onSuccess {
                    _feedbackMessage.value = "Exam form saved for ${student.fullName}."
                    onComplete()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to save exam form.")
                }
            _isBusy.value = false
        }
    }

    fun saveMarksAndProcessResults(
        exam: ExaminationRecord,
        subject: ExamSubjectConfig,
        entries: List<ExamRepository.MarkDraftInput>
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveMarksAndProcessResults(exam, subject, entries)
                .onSuccess { count ->
                    _feedbackMessage.value = "Saved marks for $count student(s) & recomputed results."
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to process marks.")
                }
            _isBusy.value = false
        }
    }

    fun toggleResultPublished(result: ExamResultSummary, published: Boolean) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.toggleResultPublished(result, published)
                .onSuccess {
                    _feedbackMessage.value = if (published) {
                        "Result published for ${result.studentName}."
                    } else {
                        "Result unpublished for ${result.studentName}."
                    }
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to update result visibility.")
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
