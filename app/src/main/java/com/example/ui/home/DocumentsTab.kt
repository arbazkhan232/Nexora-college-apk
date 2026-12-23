package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.CertificateRecord
import com.example.core.model.CertificateType
import com.example.core.model.CollegeSettings
import com.example.core.model.DocumentStatus
import com.example.core.model.DocumentType
import com.example.core.model.ExamEligibilityStatus
import com.example.core.model.ExamMarkRecord
import com.example.core.model.ExamRegistration
import com.example.core.model.ExamResultSummary
import com.example.core.model.ExamTimetableEntry
import com.example.core.model.ExaminationRecord
import com.example.core.model.GeneratedDocumentRecord
import com.example.core.model.StudentRecord
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.print.MarksheetFormat
import com.example.core.print.printAdmitCard
import com.example.core.print.printBonafideCertificate
import com.example.core.print.printMarksheet
import com.example.core.print.printStudentIdCard
import com.example.core.ui.components.NexoraEmptyState
import com.example.core.ui.components.NexoraErrorBanner
import com.example.core.ui.components.NexoraLoadingState
import com.example.core.ui.components.NexoraOutlinedButton
import com.example.core.ui.components.NexoraPrimaryButton
import com.example.core.ui.components.NexoraSectionHeader
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.NexoraMonoBody
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedFg
import com.example.ui.theme.StitchPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DocsSubTab(val label: String) {
    BONAFIDE("Bonafide"),
    ID_CARD("ID Card"),
    ADMIT_CARD("Admit Card"),
    MARKSHEET("Marksheet"),
    REGISTER("Register")
}

@Composable
fun DocumentsTab(
    currentUser: UserAccount?,
    settingsState: UiState<CollegeSettings?>,
    studentsState: UiState<List<StudentRecord>>,
    examinationsState: UiState<List<ExaminationRecord>>,
    timetablesState: UiState<List<ExamTimetableEntry>>,
    registrationsState: UiState<List<ExamRegistration>>,
    marksState: UiState<List<ExamMarkRecord>>,
    resultsState: UiState<List<ExamResultSummary>>,
    certificatesState: UiState<List<CertificateRecord>>,
    generatedDocumentsState: UiState<List<GeneratedDocumentRecord>>,
    isBusy: Boolean,
    onIssueCertificate: (StudentRecord, CertificateType, String, (CertificateRecord) -> Unit) -> Unit,
    onIssueDocument: (DocumentType, StudentRecord, String, String, String, String, (GeneratedDocumentRecord) -> Unit) -> Unit,
    onRevokeDocument: (GeneratedDocumentRecord, String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val settings = (settingsState as? UiState.Success)?.data
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val exams = (examinationsState as? UiState.Success)?.data.orEmpty()
    val timetables = (timetablesState as? UiState.Success)?.data.orEmpty()
    val registrations = (registrationsState as? UiState.Success)?.data.orEmpty()
    val marks = (marksState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val docsRegister = (generatedDocumentsState as? UiState.Success)?.data.orEmpty()

    var subTab by rememberSaveable { mutableStateOf(DocsSubTab.BONAFIDE) }
    var selectedStudentId by rememberSaveable { mutableStateOf("") }
    var selectedExamId by rememberSaveable { mutableStateOf("") }
    var certType by rememberSaveable { mutableStateOf(CertificateType.BONAFIDE) }
    var certPurpose by rememberSaveable { mutableStateOf("") }
    var idValidUpto by rememberSaveable { mutableStateOf("") }
    var marksheetFormat by rememberSaveable { mutableStateOf(MarksheetFormat.INTERNAL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var revokingDoc by remember { mutableStateOf<GeneratedDocumentRecord?>(null) }

    val selectedStudent = students.firstOrNull { it.studentId == selectedStudentId } ?: students.firstOrNull()
    val selectedExam = exams.firstOrNull { it.id == selectedExamId } ?: exams.firstOrNull()
    val todayLabel = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("documents_hub_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraSectionHeader(
                title = "Documents, ID Cards & Marksheets",
                subtitle = "A4 PDFs & CR80 PVC ID cards with scannable QR verification codes"
            )
        }

        // Sub-tab selector chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DocsSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = subTab == tab,
                        onClick = { subTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("docs_tab_${tab.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        // Live student picker for all generator tabs
        if (subTab != DocsSubTab.REGISTER) {
            if (studentsState is UiState.Loading) {
                item { NexoraLoadingState(label = "Loading enrolled students…") }
            } else if (students.isEmpty()) {
                item {
                    NexoraEmptyState(
                        title = "No Enrolled Students Yet",
                        description = "Approve an admission in the Admissions module before generating certificates, ID cards, or marksheets.",
                        icon = Icons.Rounded.Description
                    )
                }
            } else {
                item {
                    StudentSelectorCard(
                        students = students,
                        selected = selectedStudent,
                        onSelect = { selectedStudentId = it.studentId }
                    )
                }
            }
        }

        when (subTab) {
            DocsSubTab.BONAFIDE -> {
                if (selectedStudent != null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CertificateType.entries.forEach { type ->
                                FilterChip(
                                    selected = certType == type,
                                    onClick = { certType = type },
                                    label = { Text(type.displayName.removeSuffix(" Certificate")) }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = certPurpose,
                            onValueChange = { certPurpose = it },
                            label = { Text("Certificate Purpose (e.g., Scholarship / Bank Loan)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bonafide_purpose_input")
                        )
                    }
                    item {
                        BonafidePreviewCard(
                            student = selectedStudent,
                            settings = settings,
                            certType = certType,
                            purpose = certPurpose,
                            serialLabel = "DRAFT",
                            verifyCode = "PREVIEW",
                            issueDate = todayLabel
                        )
                    }
                    if (isSuperAdmin) {
                        item {
                            NexoraPrimaryButton(
                                text = "Issue, Save & Print A4 PDF",
                                loading = isBusy,
                                enabled = certPurpose.trim().length >= 2,
                                leadingIcon = Icons.Rounded.Print,
                                onClick = {
                                    onIssueCertificate(selectedStudent, certType, certPurpose) { issued ->
                                        printBonafideCertificate(
                                            context = context,
                                            student = selectedStudent,
                                            settings = settings,
                                            certificateType = certType,
                                            certificateNumber = issued.certificateNumber,
                                            issueDate = issued.issueDate,
                                            purpose = issued.purpose,
                                            verificationCode = issued.verificationCode
                                        )
                                        certPurpose = ""
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("issue_bonafide_button")
                            )
                        }
                    }
                }
            }

            DocsSubTab.ID_CARD -> {
                if (selectedStudent != null) {
                    item {
                        OutlinedTextField(
                            value = idValidUpto,
                            onValueChange = { idValidUpto = it },
                            label = { Text("Valid Upto (e.g., Jun 2029)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("id_valid_upto_input")
                        )
                    }
                    item {
                        StudentIdCardPreview(
                            student = selectedStudent,
                            settings = settings,
                            documentNumber = "DRAFT",
                            validUpto = idValidUpto,
                            verifyCode = "PREVIEW",
                            issueDate = todayLabel
                        )
                    }
                    if (isSuperAdmin) {
                        item {
                            NexoraPrimaryButton(
                                text = "Issue & Print CR80 Front + Back",
                                loading = isBusy,
                                leadingIcon = Icons.Rounded.Badge,
                                onClick = {
                                    onIssueDocument(
                                        DocumentType.STUDENT_ID_CARD,
                                        selectedStudent,
                                        "Student ID Card — ${selectedStudent.fullName}",
                                        "",
                                        "",
                                        idValidUpto.trim()
                                    ) { issued ->
                                        printStudentIdCard(
                                            context = context,
                                            student = selectedStudent,
                                            settings = settings,
                                            documentNumber = issued.documentNumber,
                                            issueDate = issued.issueDate,
                                            validUpto = issued.validUpto,
                                            verificationCode = issued.verificationCode
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("issue_id_card_button")
                            )
                        }
                    }
                }
            }

            DocsSubTab.ADMIT_CARD -> {
                if (selectedStudent != null) {
                    if (exams.isEmpty()) {
                        item {
                            NexoraEmptyState(
                                title = "No Examinations Created",
                                description = "Create an examination and register students in the Exams tab first.",
                                icon = Icons.Rounded.Assignment
                            )
                        }
                    } else {
                        item {
                            ExamSelectorCard(
                                exams = exams,
                                selected = selectedExam,
                                onSelect = { selectedExamId = it.id }
                            )
                        }
                        if (selectedExam != null) {
                            val reg = registrations.firstOrNull {
                                it.examId == selectedExam.id && it.studentId == selectedStudent.studentId
                            }
                            val examSlots = timetables.filter { it.examId == selectedExam.id }
                            if (reg == null) {
                                item {
                                    NexoraEmptyState(
                                        title = "Student Not Registered",
                                        description = "${selectedStudent.fullName} has no exam form registered for ${selectedExam.examCode}.",
                                        icon = Icons.Rounded.Assignment
                                    )
                                }
                            } else {
                                if (reg.resolvedEligibility() != ExamEligibilityStatus.ADMIT_READY) {
                                    item {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = StatusPendingBg,
                                            shape = MaterialTheme.shapes.small,
                                            border = BorderStroke(1.dp, StatusPendingFg.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Eligibility status: ${reg.resolvedEligibility().displayName}. Verify fee clearance, centre fee, and roll number in Exams before final release.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StatusPendingFg,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                                item {
                                    AdmitCardPreview(
                                        student = selectedStudent,
                                        exam = selectedExam,
                                        registration = reg,
                                        timetable = examSlots,
                                        settings = settings,
                                        documentNumber = "DRAFT",
                                        verifyCode = "PREVIEW",
                                        issueDate = todayLabel
                                    )
                                }
                                if (isSuperAdmin) {
                                    item {
                                        NexoraPrimaryButton(
                                            text = "Issue & Print Admit Card PDF",
                                            loading = isBusy,
                                            leadingIcon = Icons.Rounded.Print,
                                            onClick = {
                                                onIssueDocument(
                                                    DocumentType.ADMIT_CARD,
                                                    selectedStudent,
                                                    "Admit Card — ${selectedExam.examCode} — ${selectedStudent.fullName}",
                                                    selectedExam.id,
                                                    selectedExam.examCode,
                                                    ""
                                                ) { issued ->
                                                    printAdmitCard(
                                                        context = context,
                                                        student = selectedStudent,
                                                        exam = selectedExam,
                                                        registration = reg,
                                                        timetable = examSlots,
                                                        settings = settings,
                                                        documentNumber = issued.documentNumber,
                                                        issueDate = issued.issueDate,
                                                        verificationCode = issued.verificationCode
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("issue_admit_card_button")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DocsSubTab.MARKSHEET -> {
                if (selectedStudent != null) {
                    if (exams.isEmpty()) {
                        item {
                            NexoraEmptyState(
                                title = "No Examinations Available",
                                description = "Create an examination and record marks in the Exams tab first.",
                                icon = Icons.Rounded.Assignment
                            )
                        }
                    } else {
                        item {
                            ExamSelectorCard(
                                exams = exams,
                                selected = selectedExam,
                                onSelect = { selectedExamId = it.id }
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MarksheetFormat.entries.forEach { fmt ->
                                    FilterChip(
                                        selected = marksheetFormat == fmt,
                                        onClick = { marksheetFormat = fmt },
                                        label = { Text(fmt.chipLabel) }
                                    )
                                }
                            }
                        }
                        if (selectedExam != null) {
                            val studentMarks = marks.filter {
                                it.examId == selectedExam.id && it.studentId == selectedStudent.studentId
                            }
                            val resultSummary = results.firstOrNull {
                                it.examId == selectedExam.id && it.studentId == selectedStudent.studentId
                            }
                            item {
                                MarksheetPreview(
                                    student = selectedStudent,
                                    exam = selectedExam,
                                    marks = studentMarks,
                                    result = resultSummary,
                                    format = marksheetFormat,
                                    settings = settings,
                                    documentNumber = "DRAFT",
                                    verifyCode = "PREVIEW",
                                    issueDate = todayLabel
                                )
                            }
                            if (isSuperAdmin && studentMarks.isNotEmpty()) {
                                item {
                                    NexoraPrimaryButton(
                                        text = "Issue & Print Marksheet PDF",
                                        loading = isBusy,
                                        leadingIcon = Icons.Rounded.Print,
                                        onClick = {
                                            val docType = if (marksheetFormat == MarksheetFormat.INTERNAL) {
                                                DocumentType.MARKSHEET_INTERNAL
                                            } else {
                                                DocumentType.MARKSHEET_EXTERNAL
                                            }
                                            onIssueDocument(
                                                docType,
                                                selectedStudent,
                                                "${marksheetFormat.chipLabel} Marksheet — ${selectedExam.examCode}",
                                                selectedExam.id,
                                                selectedExam.examCode,
                                                ""
                                            ) { issued ->
                                                printMarksheet(
                                                    context = context,
                                                    student = selectedStudent,
                                                    exam = selectedExam,
                                                    marks = studentMarks,
                                                    result = resultSummary,
                                                    format = marksheetFormat,
                                                    settings = settings,
                                                    documentNumber = issued.documentNumber,
                                                    issueDate = issued.issueDate,
                                                    verificationCode = issued.verificationCode
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("issue_marksheet_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DocsSubTab.REGISTER -> {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search by serial, student ID, or QR code") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("documents_register_search")
                    )
                }
                when (generatedDocumentsState) {
                    is UiState.Loading -> item { NexoraLoadingState(label = "Loading issuance register…") }
                    is UiState.Error -> item { NexoraErrorBanner(message = generatedDocumentsState.message) }
                    is UiState.Success -> {
                        val q = searchQuery.trim().lowercase(Locale.ROOT)
                        val filtered = docsRegister.filter { doc ->
                            q.isBlank() ||
                                doc.documentNumber.lowercase(Locale.ROOT).contains(q) ||
                                doc.verificationCode.lowercase(Locale.ROOT).contains(q) ||
                                doc.studentId.lowercase(Locale.ROOT).contains(q) ||
                                doc.studentName.lowercase(Locale.ROOT).contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item {
                                NexoraEmptyState(
                                    title = "No Issued Documents Yet",
                                    description = "Documents issued from Bonafide, ID Card, Admit Card, or Marksheet appear here with QR verification codes.",
                                    icon = Icons.Rounded.QrCode2
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { doc ->
                                val isIssued = doc.resolvedStatus() == DocumentStatus.ISSUED
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = doc.documentNumber,
                                                style = NexoraMonoBody,
                                                color = StitchPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            NexoraStatusBadge(
                                                label = doc.resolvedStatus().displayName,
                                                backgroundColor = if (isIssued) StatusVerifiedBg else StatusErrorBg,
                                                contentColor = if (isIssued) StatusVerifiedFg else StatusErrorFg
                                            )
                                        }
                                        Text(doc.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            text = "${doc.resolvedType().shortLabel} • ${doc.studentId} • Issued ${doc.issueDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = StitchPrimary)
                                                Text(doc.verificationCode, style = NexoraMonoBody, color = StitchPrimary)
                                            }
                                            if (isSuperAdmin && isIssued) {
                                                TextButton(
                                                    onClick = { revokingDoc = doc },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = StatusErrorFg)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Revoke", color = StatusErrorFg)
                                                }
                                            }
                                        }
                                        if (!isIssued && doc.revokeReason.isNotBlank()) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Text(
                                                text = "Revoked: ${doc.revokeReason}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusErrorFg
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    revokingDoc?.let { target ->
        var reason by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { revokingDoc = null },
            title = { Text("Revoke ${target.documentNumber}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "The record stays permanently in the audit register marked REVOKED.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason for revocation") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                NexoraPrimaryButton(
                    text = "Confirm Revoke",
                    loading = isBusy,
                    onClick = {
                        onRevokeDocument(target, reason) { revokingDoc = null }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { revokingDoc = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StudentSelectorCard(
    students: List<StudentRecord>,
    selected: StudentRecord?,
    onSelect: (StudentRecord) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Selected Student", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = selected?.let { "${it.fullName} (${it.studentId})" } ?: "Select student",
                        style = MaterialTheme.typography.titleSmall,
                        color = StitchPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (selected != null) {
                        Text(
                            text = "${selected.courseName} • ${selected.currentPeriodLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                NexoraOutlinedButton(
                    text = "Change",
                    onClick = { expanded = true },
                    modifier = Modifier.testTag("select_doc_student_button")
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                students.forEach { st ->
                    DropdownMenuItem(
                        text = { Text("${st.fullName} (${st.studentId}) — ${st.courseCode}") },
                        onClick = {
                            onSelect(st)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamSelectorCard(
    exams: List<ExaminationRecord>,
    selected: ExaminationRecord?,
    onSelect: (ExaminationRecord) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = StatusInfoBg),
        border = BorderStroke(1.dp, StitchPrimary.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Examination", style = MaterialTheme.typography.labelSmall, color = StatusInfoFg)
                    Text(
                        text = selected?.let { "${it.examCode} — ${it.periodLabel}" } ?: "Select examination",
                        style = MaterialTheme.typography.titleSmall,
                        color = StitchPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                NexoraOutlinedButton(
                    text = "Switch",
                    onClick = { expanded = true },
                    modifier = Modifier.testTag("select_doc_exam_button")
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                exams.forEach { ex ->
                    DropdownMenuItem(
                        text = { Text("${ex.examCode} — ${ex.title} (${ex.periodLabel})") },
                        onClick = {
                            onSelect(ex)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
