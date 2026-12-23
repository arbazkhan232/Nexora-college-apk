package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.DocumentRepository
import com.example.core.firebase.extractFirestoreErrorMessage
import com.example.core.model.CertificateRecord
import com.example.core.model.CertificateType
import com.example.core.model.DocumentType
import com.example.core.model.GeneratedDocumentRecord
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

class DocumentViewModel(
    private val repository: DocumentRepository
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val certificatesState: StateFlow<UiState<List<CertificateRecord>>> =
        repository.observeCertificates()
            .map<List<CertificateRecord>, UiState<List<CertificateRecord>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load issued certificates.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val generatedDocumentsState: StateFlow<UiState<List<GeneratedDocumentRecord>>> =
        repository.observeGeneratedDocuments()
            .map<List<GeneratedDocumentRecord>, UiState<List<GeneratedDocumentRecord>>> { UiState.Success(it) }
            .catch { handleStreamError(it, "Unable to load generated documents register.") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun issueCertificate(
        student: StudentRecord,
        type: CertificateType,
        purpose: String,
        onIssued: (CertificateRecord) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.issueCertificate(student, type, purpose)
                .onSuccess { record ->
                    _feedbackMessage.value = "Issued ${type.displayName} ${record.certificateNumber}."
                    onIssued(record)
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to issue certificate.")
                }
            _isBusy.value = false
        }
    }

    fun issueDocument(
        documentType: DocumentType,
        student: StudentRecord,
        title: String,
        examId: String = "",
        examCode: String = "",
        validUpto: String = "",
        onIssued: (GeneratedDocumentRecord) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.issueGeneratedDocument(documentType, student, title, examId, examCode, validUpto)
                .onSuccess { record ->
                    _feedbackMessage.value = "Issued ${documentType.shortLabel} ${record.documentNumber}."
                    onIssued(record)
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to record issued document.")
                }
            _isBusy.value = false
        }
    }

    fun revokeDocument(doc: GeneratedDocumentRecord, reason: String, onDone: () -> Unit) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.revokeDocument(doc, reason)
                .onSuccess {
                    _feedbackMessage.value = "Document ${doc.documentNumber} marked REVOKED."
                    onDone()
                }
                .onFailure {
                    _feedbackMessage.value = extractFirestoreErrorMessage(it, "Failed to revoke document.")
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
