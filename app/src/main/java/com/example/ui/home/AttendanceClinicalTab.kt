package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.firebase.AttendanceClinicalRepository
import com.example.core.model.AttendanceRecord
import com.example.core.model.AttendanceSessionType
import com.example.core.model.AttendanceStatus
import com.example.core.model.ClinicalPostingRecord
import com.example.core.model.ClinicalPostingStatus
import com.example.core.model.ClinicalPostingType
import com.example.core.model.ExamSubjectConfig
import com.example.core.model.PracticalAssessmentRecord
import com.example.core.model.PracticalOutcome
import com.example.core.model.StudentRecord
import com.example.core.model.UiState
import com.example.core.model.UserAccount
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
import com.example.ui.theme.StitchSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AttendanceSubTab(val label: String) {
    MARK("Mark Daily"),
    HISTORY("History & %"),
    POSTINGS("Postings"),
    LOGBOOK("Logbook")
}

@Composable
fun AttendanceClinicalTab(
    currentUser: UserAccount?,
    studentsState: UiState<List<StudentRecord>>,
    subjectsState: UiState<List<ExamSubjectConfig>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    postingsState: UiState<List<ClinicalPostingRecord>>,
    assessmentsState: UiState<List<PracticalAssessmentRecord>>,
    isBusy: Boolean,
    onSaveAttendanceSession: (
        String,
        AttendanceSessionType,
        String,
        String,
        String,
        List<AttendanceClinicalRepository.AttendanceEntryInput>
    ) -> Unit,
    onCreatePosting: (
        StudentRecord,
        String,
        String,
        ClinicalPostingType,
        String,
        String,
        Long,
        String,
        String,
        () -> Unit
    ) -> Unit,
    onUpdatePosting: (
        ClinicalPostingRecord,
        Long,
        String,
        Boolean,
        ClinicalPostingStatus,
        String,
        () -> Unit
    ) -> Unit,
    onRecordAssessment: (
        StudentRecord,
        String,
        String,
        String,
        String,
        String,
        Long,
        Long,
        PracticalOutcome,
        String,
        () -> Unit
    ) -> Unit
) {
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val postings = (postingsState as? UiState.Success)?.data.orEmpty()
    val assessments = (assessmentsState as? UiState.Success)?.data.orEmpty()

    var subTab by rememberSaveable { mutableStateOf(AttendanceSubTab.MARK) }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) }
    var dateInput by rememberSaveable { mutableStateOf(today) }
    var sessionType by rememberSaveable { mutableStateOf(AttendanceSessionType.THEORY) }
    var courseFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedSubjectCode by rememberSaveable { mutableStateOf("") }
    var wardInput by rememberSaveable { mutableStateOf("") }
    var subjectMenuExpanded by remember { mutableStateOf(false) }

    val draftStatuses = remember { mutableStateMapOf<String, AttendanceStatus>() }

    var showCreatePosting by remember { mutableStateOf(false) }
    var editingPosting by remember { mutableStateOf<ClinicalPostingRecord?>(null) }
    var showCreateAssessment by remember { mutableStateOf(false) }

    val courseCodes = remember(students) { listOf("ALL") + students.map { it.courseCode }.distinct().sorted() }
    val filteredStudents = remember(students, courseFilter) {
        if (courseFilter == "ALL") students else students.filter { it.courseCode == courseFilter }
    }
    val selectedSubject = subjects.firstOrNull { it.subjectCode == selectedSubjectCode }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("attendance_clinical_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraSectionHeader(
                title = "Attendance & Clinical",
                subtitle = "Daily theory, practical & hospital postings with logbook tracking"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = subTab == tab,
                        onClick = { subTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("att_tab_${tab.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        when (subTab) {
            AttendanceSubTab.MARK -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = dateInput,
                                onValueChange = { dateInput = it },
                                label = { Text("Attendance Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_date_input")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AttendanceSessionType.entries.forEach { type ->
                                    FilterChip(
                                        selected = sessionType == type,
                                        onClick = { sessionType = type },
                                        label = { Text(type.displayName) }
                                    )
                                }
                            }
                            if (courseCodes.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    courseCodes.forEach { code ->
                                        FilterChip(
                                            selected = courseFilter == code,
                                            onClick = { courseFilter = code },
                                            label = { Text(if (code == "ALL") "All Courses" else code.replace('_', ' ')) }
                                        )
                                    }
                                }
                            }
                            if (subjects.isNotEmpty()) {
                                Box {
                                    NexoraOutlinedButton(
                                        text = selectedSubject?.let { "${it.subjectCode} — ${it.subjectName}" } ?: "Subject: General / All",
                                        onClick = { subjectMenuExpanded = true },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    DropdownMenu(expanded = subjectMenuExpanded, onDismissRequest = { subjectMenuExpanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text("General / Full Day") },
                                            onClick = {
                                                selectedSubjectCode = ""
                                                subjectMenuExpanded = false
                                            }
                                        )
                                        subjects.forEach { sub ->
                                            DropdownMenuItem(
                                                text = { Text("${sub.subjectCode} — ${sub.subjectName}") },
                                                onClick = {
                                                    selectedSubjectCode = sub.subjectCode
                                                    subjectMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (sessionType == AttendanceSessionType.CLINICAL) {
                                OutlinedTextField(
                                    value = wardInput,
                                    onValueChange = { wardInput = it },
                                    label = { Text("Ward / Hospital Department") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (studentsState is UiState.Loading) {
                    item { NexoraLoadingState(label = "Loading enrolled students…") }
                } else if (filteredStudents.isEmpty()) {
                    item {
                        NexoraEmptyState(
                            title = "No Enrolled Students",
                            description = "Approve student admissions first to begin marking attendance.",
                            icon = Icons.Rounded.EventAvailable
                        )
                    }
                } else {
                    items(filteredStudents, key = { it.id }) { st ->
                        val currentStatus = draftStatuses[st.studentId] ?: AttendanceStatus.PRESENT
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.fullName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${st.studentId} • ${st.currentPeriodLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AttendanceStatus.entries.forEach { opt ->
                                        val selected = currentStatus == opt
                                        val (bg, fg) = if (selected) {
                                            when (opt) {
                                                AttendanceStatus.PRESENT -> StatusVerifiedBg to StatusVerifiedFg
                                                AttendanceStatus.ABSENT -> StatusErrorBg to StatusErrorFg
                                                AttendanceStatus.LATE -> StatusPendingBg to StatusPendingFg
                                                AttendanceStatus.EXCUSED -> StatusInfoBg to StatusInfoFg
                                            }
                                        } else {
                                            Color.Transparent to MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { draftStatuses[st.studentId] = opt },
                                            color = bg,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (selected) fg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = opt.code,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = fg,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isSuperAdmin) {
                        item {
                            NexoraPrimaryButton(
                                text = "Save Attendance (${filteredStudents.size} Students)",
                                loading = isBusy,
                                leadingIcon = Icons.Rounded.Save,
                                onClick = {
                                    val entries = filteredStudents.map { st ->
                                        AttendanceClinicalRepository.AttendanceEntryInput(
                                            student = st,
                                            status = draftStatuses[st.studentId] ?: AttendanceStatus.PRESENT
                                        )
                                    }
                                    onSaveAttendanceSession(
                                        dateInput,
                                        sessionType,
                                        selectedSubject?.subjectCode.orEmpty(),
                                        selectedSubject?.subjectName.orEmpty(),
                                        wardInput,
                                        entries
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_attendance_button")
                            )
                        }
                    }
                }
            }

            AttendanceSubTab.HISTORY -> {
                when (attendanceState) {
                    is UiState.Loading -> item { NexoraLoadingState(label = "Loading attendance records…") }
                    is UiState.Error -> item { NexoraErrorBanner(message = attendanceState.message) }
                    is UiState.Success -> {
                        if (attendance.isEmpty()) {
                            item {
                                NexoraEmptyState(
                                    title = "No Attendance Recorded Yet",
                                    description = "Mark daily theory, practical, or clinical sessions to calculate real-time percentages.",
                                    icon = Icons.Rounded.EventAvailable
                                )
                            }
                        } else {
                            val groupedByStudent = attendance.groupBy { it.studentId }
                            item {
                                Text(
                                    text = "Student Attendance Summary (${groupedByStudent.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StitchPrimary
                                )
                            }
                            items(groupedByStudent.entries.toList(), key = { it.key }) { (sid, recs) ->
                                val total = recs.size
                                val attended = recs.count {
                                    val s = it.resolvedStatus()
                                    s == AttendanceStatus.PRESENT || s == AttendanceStatus.LATE || s == AttendanceStatus.EXCUSED
                                }
                                val pct = if (total > 0) (attended * 100) / total else 0
                                val ok = pct >= 75
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(recs.first().studentName, style = MaterialTheme.typography.titleSmall)
                                                Text("$sid • $attended/$total sessions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            NexoraStatusBadge(
                                                label = "$pct%",
                                                backgroundColor = if (ok) StatusVerifiedBg else StatusErrorBg,
                                                contentColor = if (ok) StatusVerifiedFg else StatusErrorFg
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                                            color = if (ok) StitchSecondary else StatusErrorFg,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Recent Logs",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StitchPrimary
                                )
                            }
                            items(attendance.take(25), key = { it.id }) { rec ->
                                val st = rec.resolvedStatus()
                                val (bg, fg) = when (st) {
                                    AttendanceStatus.PRESENT -> StatusVerifiedBg to StatusVerifiedFg
                                    AttendanceStatus.ABSENT -> StatusErrorBg to StatusErrorFg
                                    AttendanceStatus.LATE -> StatusPendingBg to StatusPendingFg
                                    AttendanceStatus.EXCUSED -> StatusInfoBg to StatusInfoFg
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rec.studentName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${rec.attendanceDate} • ${rec.resolvedSessionType().displayName}" +
                                                    if (rec.subjectCode.isNotBlank()) " • ${rec.subjectCode}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        NexoraStatusBadge(label = st.displayName, backgroundColor = bg, contentColor = fg)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AttendanceSubTab.POSTINGS -> {
                if (isSuperAdmin && students.isNotEmpty()) {
                    item {
                        NexoraPrimaryButton(
                            text = "Assign Hospital Posting",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { showCreatePosting = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_clinical_posting_button")
                        )
                    }
                }
                when (postingsState) {
                    is UiState.Loading -> item { NexoraLoadingState(label = "Loading clinical postings…") }
                    is UiState.Error -> item { NexoraErrorBanner(message = postingsState.message) }
                    is UiState.Success -> {
                        if (postings.isEmpty()) {
                            item {
                                NexoraEmptyState(
                                    title = "No Clinical Postings Yet",
                                    description = "Assign hospital wards, internships, or community health rotations to track duty hours and logbooks.",
                                    icon = Icons.Rounded.LocalHospital
                                )
                            }
                        } else {
                            items(postings, key = { it.id }) { posting ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(posting.postingCode, style = NexoraMonoBody, color = StitchPrimary, fontWeight = FontWeight.Bold)
                                            NexoraStatusBadge(
                                                label = posting.resolvedStatus().displayName,
                                                backgroundColor = if (posting.resolvedStatus() == ClinicalPostingStatus.COMPLETED) StatusVerifiedBg else StatusInfoBg,
                                                contentColor = if (posting.resolvedStatus() == ClinicalPostingStatus.COMPLETED) StatusVerifiedFg else StatusInfoFg
                                            )
                                        }
                                        Text("${posting.studentName} (${posting.studentId})", style = MaterialTheme.typography.titleSmall)
                                        Text("${posting.hospitalName} • ${posting.wardDepartment}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${posting.resolvedType().displayName} • ${posting.startDate} to ${posting.endDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        LinearProgressIndicator(
                                            progress = { posting.progressFraction() },
                                            color = StitchSecondary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${posting.completedHours} / ${posting.requiredHours} hrs" +
                                                    if (posting.logbookVerified) " • Logbook Verified" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (posting.logbookVerified) StatusVerifiedFg else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isSuperAdmin) {
                                                TextButton(
                                                    onClick = { editingPosting = posting },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = StitchPrimary)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Update", color = StitchPrimary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AttendanceSubTab.LOGBOOK -> {
                if (isSuperAdmin && students.isNotEmpty()) {
                    item {
                        NexoraPrimaryButton(
                            text = "Record Practical Evaluation",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { showCreateAssessment = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_practical_eval_button")
                        )
                    }
                }
                when (assessmentsState) {
                    is UiState.Loading -> item { NexoraLoadingState(label = "Loading practical evaluations…") }
                    is UiState.Error -> item { NexoraErrorBanner(message = assessmentsState.message) }
                    is UiState.Success -> {
                        if (assessments.isEmpty()) {
                            item {
                                NexoraEmptyState(
                                    title = "No Logbook Evaluations Yet",
                                    description = "Record bedside nursing skills, procedures, and clinical supervisor assessments here.",
                                    icon = Icons.Rounded.MenuBook
                                )
                            }
                        } else {
                            items(assessments, key = { it.id }) { ev ->
                                val out = ev.resolvedOutcome()
                                val (bg, fg) = when (out) {
                                    PracticalOutcome.COMPETENT -> StatusVerifiedBg to StatusVerifiedFg
                                    PracticalOutcome.NEEDS_PRACTICE -> StatusPendingBg to StatusPendingFg
                                    PracticalOutcome.ABSENT -> StatusErrorBg to StatusErrorFg
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(ev.assessmentTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            NexoraStatusBadge(label = out.displayName, backgroundColor = bg, contentColor = fg)
                                        }
                                        Text("${ev.studentName} (${ev.studentId}) • ${ev.procedureOrSkill}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Evaluator: ${ev.evaluatorName} • ${ev.assessmentDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("${ev.scoreObtained} / ${ev.maxScore}", style = NexoraMonoBody, color = StitchPrimary, fontWeight = FontWeight.Bold)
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

    if (showCreatePosting && students.isNotEmpty()) {
        CreateClinicalPostingDialog(
            students = students,
            isBusy = isBusy,
            onDismiss = { showCreatePosting = false },
            onSave = { st, hosp, ward, type, start, end, hrs, sup, rem ->
                onCreatePosting(st, hosp, ward, type, start, end, hrs, sup, rem) {
                    showCreatePosting = false
                }
            }
        )
    }

    editingPosting?.let { target ->
        UpdateClinicalPostingDialog(
            posting = target,
            isBusy = isBusy,
            onDismiss = { editingPosting = null },
            onSave = { hrs, sup, verified, status, rem ->
                onUpdatePosting(target, hrs, sup, verified, status, rem) {
                    editingPosting = null
                }
            }
        )
    }

    if (showCreateAssessment && students.isNotEmpty()) {
        RecordPracticalAssessmentDialog(
            students = students,
            postings = postings,
            isBusy = isBusy,
            onDismiss = { showCreateAssessment = false },
            onSave = { st, postId, title, proc, date, evalName, score, max, out, rem ->
                onRecordAssessment(st, postId, title, proc, date, evalName, score, max, out, rem) {
                    showCreateAssessment = false
                }
            }
        )
    }
}
