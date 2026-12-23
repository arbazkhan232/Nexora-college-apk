package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.firebase.ExamRepository
import com.example.core.model.AcademicSession
import com.example.core.model.CourseConfig
import com.example.core.model.ExamCalculator
import com.example.core.model.ExamComponentType
import com.example.core.model.ExamEligibilityStatus
import com.example.core.model.ExamMarkRecord
import com.example.core.model.ExamRegistration
import com.example.core.model.ExamResultStatus
import com.example.core.model.ExamResultSummary
import com.example.core.model.ExamStatus
import com.example.core.model.ExamSubjectConfig
import com.example.core.model.ExamTimetableEntry
import com.example.core.model.ExamType
import com.example.core.model.ExaminationRecord
import com.example.core.model.MarkComponentStatus
import com.example.core.model.StudentFeeLedger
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
import com.example.ui.theme.StitchError
import com.example.ui.theme.StitchOutlineVariant
import com.example.ui.theme.StitchPrimary
import com.example.ui.theme.StitchPrimary95
import com.example.ui.theme.StitchSurfaceContainerLow
import java.util.Locale

private enum class ExamMode(val label: String) {
    MARKS("Marks"),
    EXAMS("Exams"),
    FORMS("Forms"),
    RESULTS("Results")
}

private enum class ResultFilter(val label: String) {
    ALL("All"),
    PASS("Passed"),
    BACKLOG("Backlog")
}

private data class MarkDraftRow(
    val theory: String = "",
    val practical: String = "",
    val internal: String = "",
    val clinical: String = "",
    val absent: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamsTab(
    currentUser: UserAccount?,
    coursesState: UiState<List<CourseConfig>>,
    sessionsState: UiState<List<AcademicSession>>,
    studentsState: UiState<List<StudentRecord>>,
    feeLedgersState: UiState<List<StudentFeeLedger>>,
    subjectsState: UiState<List<ExamSubjectConfig>>,
    examinationsState: UiState<List<ExaminationRecord>>,
    timetablesState: UiState<List<ExamTimetableEntry>>,
    registrationsState: UiState<List<ExamRegistration>>,
    marksState: UiState<List<ExamMarkRecord>>,
    resultsState: UiState<List<ExamResultSummary>>,
    isBusy: Boolean,
    onSaveSubject: (
        course: CourseConfig, periodNumber: Long, subjectCode: String, subjectName: String,
        theoryMax: Long, theoryPass: Long, practicalMax: Long, practicalPass: Long,
        internalMax: Long, internalPass: Long, clinicalMax: Long, clinicalPass: Long,
        onComplete: () -> Unit
    ) -> Unit,
    onCreateExam: (
        examCode: String, title: String, course: CourseConfig, academicSession: String,
        periodNumber: Long, examType: ExamType, centreName: String,
        startDate: String, endDate: String, minFeeClearanceRequired: Boolean,
        onComplete: () -> Unit
    ) -> Unit,
    onUpdateExamStatus: (ExaminationRecord, ExamStatus) -> Unit,
    onAddTimetableEntry: (
        exam: ExaminationRecord, subject: ExamSubjectConfig, component: ExamComponentType,
        examDate: String, timeSlot: String, roomOrHall: String, onComplete: () -> Unit
    ) -> Unit,
    onRegisterExamForm: (
        exam: ExaminationRecord, student: StudentRecord, rollNumber: String,
        feeBalance: Long, centreFeeVerified: Boolean, backlogCodes: List<String>,
        notes: String, onComplete: () -> Unit
    ) -> Unit,
    onSaveMarksAndProcessResults: (
        exam: ExaminationRecord, subject: ExamSubjectConfig, entries: List<ExamRepository.MarkDraftInput>
    ) -> Unit,
    onToggleResultPublished: (ExamResultSummary, Boolean) -> Unit
) {
    val isAdmin = currentUser?.canManageInstitution() == true
    val courses = (coursesState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val feeLedgers = (feeLedgersState as? UiState.Success)?.data.orEmpty()
    val allSubjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val allExams = (examinationsState as? UiState.Success)?.data.orEmpty()
    val allTimetables = (timetablesState as? UiState.Success)?.data.orEmpty()
    val allRegistrations = (registrationsState as? UiState.Success)?.data.orEmpty()
    val allMarks = (marksState as? UiState.Success)?.data.orEmpty()
    val allResults = (resultsState as? UiState.Success)?.data.orEmpty()

    var selectedMode by remember { mutableStateOf(ExamMode.MARKS) }
    var selectedCourseCode by remember { mutableStateOf("BSC_NURSING") }
    var selectedPeriodNumber by remember { mutableLongStateOf(1L) }
    var selectedExamId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var resultFilter by remember { mutableStateOf(ResultFilter.ALL) }

    var showCreateExamDialog by remember { mutableStateOf(false) }
    var createExamPresetType by remember { mutableStateOf(ExamType.REGULAR) }
    var createExamPresetTitle by remember { mutableStateOf("") }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showAddTimetableDialog by remember { mutableStateOf(false) }
    var showRegisterFormDialog by remember { mutableStateOf(false) }
    var editingRegistration by remember { mutableStateOf<ExamRegistration?>(null) }

    val selectedCourse = courses.firstOrNull { it.code == selectedCourseCode } ?: courses.firstOrNull()
    val maxPeriods = selectedCourse?.totalPeriods ?: 8L
    val clampedPeriod = selectedPeriodNumber.coerceIn(1L, maxPeriods)
    val unitLabel = selectedCourse?.resolvedExamSystem()?.unitLabel ?: "Semester"
    val periodLabel = "$unitLabel $clampedPeriod"

    val periodSubjects = remember(allSubjects, selectedCourse?.code, clampedPeriod) {
        allSubjects.filter { it.courseCode == selectedCourse?.code && it.periodNumber == clampedPeriod }
    }
    val periodExams = remember(allExams, selectedCourse?.code, clampedPeriod) {
        allExams.filter { it.courseCode == selectedCourse?.code && it.periodNumber == clampedPeriod }
    }

    val activeExam = periodExams.firstOrNull { it.id == selectedExamId } ?: periodExams.firstOrNull()
    val activeSubject = periodSubjects.firstOrNull { it.id == selectedSubjectId } ?: periodSubjects.firstOrNull()

    val examRegistrations = remember(allRegistrations, activeExam?.id) {
        allRegistrations.filter { it.examId == activeExam?.id }
    }
    val examTimetables = remember(allTimetables, activeExam?.id) {
        allTimetables.filter { it.examId == activeExam?.id }
    }
    val examResults = remember(allResults, activeExam?.id) {
        allResults.filter { it.examId == activeExam?.id }
    }
    val courseStudents = remember(students, selectedCourse?.code) {
        students.filter { it.courseCode == selectedCourse?.code }
    }

    val markDrafts = remember { mutableStateMapOf<String, MarkDraftRow>() }
    LaunchedEffect(activeExam?.id, activeSubject?.id, examRegistrations, allMarks) {
        markDrafts.clear()
        val subj = activeSubject ?: return@LaunchedEffect
        val exm = activeExam ?: return@LaunchedEffect
        examRegistrations.forEach { reg ->
            val existing = allMarks.firstOrNull {
                it.examId == exm.id && it.subjectId == subj.id && it.studentId == reg.studentId
            }
            markDrafts[reg.studentId] = if (existing != null) {
                MarkDraftRow(
                    theory = existing.theoryObtained.toString(),
                    practical = existing.practicalObtained.toString(),
                    internal = existing.internalObtained.toString(),
                    clinical = existing.clinicalObtained.toString(),
                    absent = existing.absent
                )
            } else {
                MarkDraftRow()
            }
        }
    }

    var periodMenuExpanded by remember { mutableStateOf(false) }
    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var examMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("exams_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Exact Stitch "Select Course & Exam Term" Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, StitchOutlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Select Course & Exam Term",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // 3-segment Stitch Course Tablist (ANM, GNM, B.Sc Nursing)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StitchSurfaceContainerLow, RoundedCornerShape(8.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "ANM" to "ANM (2 Yrs)",
                            "GNM" to "GNM (3 Yrs)",
                            "BSC_NURSING" to "B.Sc Nursing"
                        ).forEach { (code, label) ->
                            val selected = selectedCourse?.code == code
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        selectedCourseCode = code
                                        selectedPeriodNumber = 1L
                                        selectedExamId = null
                                        selectedSubjectId = null
                                    }
                                    .testTag("exam_course_tab_$code"),
                                color = if (selected) StitchPrimary else Color.Transparent,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Year / Semester & Subject dropdown pair (exact Stitch 2-column grid)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = periodMenuExpanded,
                            onExpandedChange = { periodMenuExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = periodLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Year / Semester") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = periodMenuExpanded) },
                                singleLine = true,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = periodMenuExpanded,
                                onDismissRequest = { periodMenuExpanded = false }
                            ) {
                                (1L..maxPeriods).forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("$unitLabel $p") },
                                        onClick = {
                                            selectedPeriodNumber = p
                                            selectedExamId = null
                                            selectedSubjectId = null
                                            periodMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = subjectMenuExpanded,
                            onExpandedChange = { subjectMenuExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = activeSubject?.subjectName ?: "No subject",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Subject") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenuExpanded) },
                                singleLine = true,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = subjectMenuExpanded,
                                onDismissRequest = { subjectMenuExpanded = false }
                            ) {
                                if (periodSubjects.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Add subject in Exams tab") },
                                        onClick = { subjectMenuExpanded = false }
                                    )
                                } else {
                                    periodSubjects.forEach { subj ->
                                        DropdownMenuItem(
                                            text = { Text("${subj.subjectCode} · ${subj.subjectName}") },
                                            onClick = {
                                                selectedSubjectId = subj.id
                                                subjectMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Exam Selector when multiple exams exist for this term
                    if (periodExams.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = examMenuExpanded,
                            onExpandedChange = { examMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = activeExam?.let { "${it.examCode} — ${it.title}" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Active Examination") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = examMenuExpanded) },
                                singleLine = true,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = examMenuExpanded,
                                onDismissRequest = { examMenuExpanded = false }
                            ) {
                                periodExams.forEach { exm ->
                                    DropdownMenuItem(
                                        text = { Text("${exm.examCode} · ${exm.resolvedType().displayName}") },
                                        onClick = {
                                            selectedExamId = exm.id
                                            examMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Mode Chips (Marks | Exams | Forms | Results)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExamMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("exam_mode_${mode.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        if (examinationsState is UiState.Loading || coursesState is UiState.Loading) {
            item { NexoraLoadingState(label = "Loading examination records…") }
        } else if (examinationsState is UiState.Error) {
            item { NexoraErrorBanner(message = examinationsState.message) }
        } else if (selectedCourse == null) {
            item {
                NexoraEmptyState(
                    title = "Courses Not Initialized",
                    description = "Initialize ANM, GNM, and B.Sc Nursing from Home or Course Setup first.",
                    icon = Icons.Rounded.MenuBook
                )
            }
        } else {
            when (selectedMode) {
                ExamMode.MARKS -> {
                    if (activeExam == null || activeSubject == null) {
                        item {
                            NexoraEmptyState(
                                title = if (activeExam == null) "No Exam Scheduled for $periodLabel" else "No Subject Configured for $periodLabel",
                                description = "Create an examination and add subjects (with Theory/Practical/Internal/Clinical thresholds) to open the Stitch Marks Entry Sheet.",
                                icon = Icons.Rounded.Assignment,
                                action = if (isAdmin) {
                                    {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (activeExam == null) {
                                                NexoraPrimaryButton(
                                                    text = "Create Exam",
                                                    leadingIcon = Icons.Rounded.Add,
                                                    onClick = {
                                                        createExamPresetType = ExamType.REGULAR
                                                        createExamPresetTitle = ""
                                                        showCreateExamDialog = true
                                                    }
                                                )
                                            }
                                            NexoraOutlinedButton(
                                                text = "Add Subject",
                                                leadingIcon = Icons.Rounded.Add,
                                                onClick = { showAddSubjectDialog = true }
                                            )
                                        }
                                    }
                                } else null
                            )
                        }
                    } else if (examRegistrations.isEmpty()) {
                        item {
                            NexoraEmptyState(
                                title = "No Registered Students Yet",
                                description = "Submit exam forms with fee eligibility check and roll numbers in the Forms tab before entering marks.",
                                icon = Icons.Rounded.FactCheck,
                                action = if (isAdmin) {
                                    {
                                        NexoraPrimaryButton(
                                            text = "Register Exam Form",
                                            leadingIcon = Icons.Rounded.Add,
                                            onClick = {
                                                editingRegistration = null
                                                showRegisterFormDialog = true
                                            }
                                        )
                                    }
                                } else null
                            )
                        }
                    } else {
                        // Exact Stitch Marks Entry Sheet Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, StitchOutlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Marks Entry Sheet",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Max: ${activeSubject.maxSummary()}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        NexoraStatusBadge(
                                            label = activeExam.resolvedType().displayName,
                                            backgroundColor = StatusInfoBg,
                                            contentColor = StatusInfoFg
                                        )
                                    }
                                    HorizontalDivider(color = StitchOutlineVariant)

                                    examRegistrations.forEachIndexed { idx, reg ->
                                        val draft = markDrafts[reg.studentId] ?: MarkDraftRow()
                                        val tVal = draft.theory.toLongOrNull() ?: 0L
                                        val pVal = draft.practical.toLongOrNull() ?: 0L
                                        val iVal = draft.internal.toLongOrNull() ?: 0L
                                        val cVal = draft.clinical.toLongOrNull() ?: 0L
                                        val liveStatus = ExamCalculator.evaluateComponentStatus(
                                            activeSubject, tVal, pVal, iVal, cVal, draft.absent
                                        )
                                        val (badgeBg, badgeFg) = when (liveStatus) {
                                            MarkComponentStatus.PASS -> StatusVerifiedBg to StatusVerifiedFg
                                            MarkComponentStatus.BACKLOG -> StatusPendingBg to StatusPendingFg
                                            MarkComponentStatus.ABSENT -> StatusErrorBg to StatusErrorFg
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = reg.studentName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Roll: ${reg.rollNumber.ifBlank { "Unassigned" }}",
                                                        style = NexoraMonoBody,
                                                        color = StitchPrimary
                                                    )
                                                }
                                                NexoraStatusBadge(
                                                    label = liveStatus.displayName,
                                                    backgroundColor = badgeBg,
                                                    contentColor = badgeFg
                                                )
                                            }

                                            // Adaptive mark inputs (only non-zero configured components)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (activeSubject.theoryMax > 0L) {
                                                    MarkComponentField(
                                                        label = "Theory (${activeSubject.theoryMax})",
                                                        value = draft.theory,
                                                        enabled = isAdmin && !draft.absent,
                                                        isError = !draft.absent && draft.theory.isNotBlank() && tVal < activeSubject.theoryPass,
                                                        onValueChange = { txt ->
                                                            markDrafts[reg.studentId] = draft.copy(theory = txt.filter(Char::isDigit).take(3))
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (activeSubject.practicalMax > 0L) {
                                                    MarkComponentField(
                                                        label = "Pract (${activeSubject.practicalMax})",
                                                        value = draft.practical,
                                                        enabled = isAdmin && !draft.absent,
                                                        isError = !draft.absent && draft.practical.isNotBlank() && pVal < activeSubject.practicalPass,
                                                        onValueChange = { txt ->
                                                            markDrafts[reg.studentId] = draft.copy(practical = txt.filter(Char::isDigit).take(3))
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (activeSubject.internalMax > 0L) {
                                                    MarkComponentField(
                                                        label = "Internal (${activeSubject.internalMax})",
                                                        value = draft.internal,
                                                        enabled = isAdmin && !draft.absent,
                                                        isError = !draft.absent && draft.internal.isNotBlank() && iVal < activeSubject.internalPass,
                                                        onValueChange = { txt ->
                                                            markDrafts[reg.studentId] = draft.copy(internal = txt.filter(Char::isDigit).take(3))
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (activeSubject.clinicalMax > 0L) {
                                                    MarkComponentField(
                                                        label = "Clinical (${activeSubject.clinicalMax})",
                                                        value = draft.clinical,
                                                        enabled = isAdmin && !draft.absent,
                                                        isError = !draft.absent && draft.clinical.isNotBlank() && cVal < activeSubject.clinicalPass,
                                                        onValueChange = { txt ->
                                                            markDrafts[reg.studentId] = draft.copy(clinical = txt.filter(Char::isDigit).take(3))
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }

                                            if (isAdmin) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Checkbox(
                                                        checked = draft.absent,
                                                        onCheckedChange = { checked ->
                                                            markDrafts[reg.studentId] = draft.copy(absent = checked)
                                                        }
                                                    )
                                                    Text(
                                                        text = "Mark Absent",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        if (idx < examRegistrations.lastIndex) {
                                            HorizontalDivider(color = StitchOutlineVariant)
                                        }
                                    }

                                    if (isAdmin) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(StitchSurfaceContainerLow)
                                                .padding(14.dp)
                                        ) {
                                            NexoraPrimaryButton(
                                                text = "Save & Process Result",
                                                loading = isBusy,
                                                onClick = {
                                                    val entries = examRegistrations.map { reg ->
                                                        val d = markDrafts[reg.studentId] ?: MarkDraftRow()
                                                        ExamRepository.MarkDraftInput(
                                                            registration = reg,
                                                            theoryObtained = d.theory.toLongOrNull() ?: 0L,
                                                            practicalObtained = d.practical.toLongOrNull() ?: 0L,
                                                            internalObtained = d.internal.toLongOrNull() ?: 0L,
                                                            clinicalObtained = d.clinical.toLongOrNull() ?: 0L,
                                                            absent = d.absent
                                                        )
                                                    }
                                                    onSaveMarksAndProcessResults(activeExam, activeSubject, entries)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("save_process_marks_button")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ExamMode.EXAMS -> {
                    item {
                        NexoraSectionHeader(
                            title = "Examinations ($periodLabel)",
                            subtitle = "${periodExams.size} exam(s) · ${periodSubjects.size} subject(s)"
                        )
                    }
                    if (isAdmin) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NexoraPrimaryButton(
                                    text = "Create Exam",
                                    leadingIcon = Icons.Rounded.Add,
                                    onClick = {
                                        createExamPresetType = ExamType.REGULAR
                                        createExamPresetTitle = ""
                                        showCreateExamDialog = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_create_exam_button")
                                )
                                NexoraOutlinedButton(
                                    text = "Add Subject",
                                    leadingIcon = Icons.Rounded.Add,
                                    onClick = { showAddSubjectDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_add_subject_button")
                                )
                            }
                        }
                    }
                    if (periodExams.isEmpty()) {
                        item {
                            NexoraEmptyState(
                                title = "No Examinations Created",
                                description = "Create a Regular or Supplementary examination for $periodLabel.",
                                icon = Icons.Rounded.Assignment
                            )
                        }
                    } else {
                        items(periodExams, key = { it.id }) { exm ->
                            ExamSummaryCard(
                                exam = exm,
                                selected = exm.id == activeExam?.id,
                                isAdmin = isAdmin,
                                onSelect = { selectedExamId = exm.id },
                                onAdvanceStatus = { next -> onUpdateExamStatus(exm, next) }
                            )
                        }
                    }

                    // Subject Configuration List
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        NexoraSectionHeader(
                            title = "Configured Subjects",
                            subtitle = "Max & pass thresholds for $periodLabel"
                        )
                    }
                    if (periodSubjects.isEmpty()) {
                        item {
                            NexoraEmptyState(
                                title = "No Subjects Configured",
                                description = "Add subjects with Theory, Practical, Internal, and Clinical thresholds.",
                                icon = Icons.Rounded.MenuBook
                            )
                        }
                    } else {
                        items(periodSubjects, key = { it.id }) { subj ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, StitchOutlineVariant),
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
                                        Text(subj.subjectName, style = MaterialTheme.typography.titleSmall)
                                        Text(subj.subjectCode, style = NexoraMonoBody, color = StitchPrimary)
                                        Text(subj.maxSummary(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    NexoraStatusBadge(
                                        label = "${subj.totalMax()} max",
                                        backgroundColor = StatusInfoBg,
                                        contentColor = StatusInfoFg
                                    )
                                }
                            }
                        }
                    }

                    // Timetable Section
                    if (activeExam != null) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NexoraSectionHeader(
                                    title = "Timetable · ${activeExam.examCode}",
                                    subtitle = "${examTimetables.size} slot(s) scheduled",
                                    modifier = Modifier.weight(1f)
                                )
                                if (isAdmin && periodSubjects.isNotEmpty()) {
                                    TextButton(
                                        onClick = { showAddTimetableDialog = true },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add Slot")
                                    }
                                }
                            }
                        }
                        if (examTimetables.isEmpty()) {
                            item {
                                NexoraEmptyState(
                                    title = "No Timetable Entries",
                                    description = "Schedule dates, time slots, and halls for ${activeExam.examCode}.",
                                    icon = Icons.Rounded.CalendarMonth
                                )
                            }
                        } else {
                            items(examTimetables, key = { it.id }) { entry ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, StitchOutlineVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${entry.subjectCode} · ${entry.subjectName}", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${entry.examDate}  •  ${entry.timeSlot}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StitchPrimary
                                            )
                                            if (entry.roomOrHall.isNotBlank()) {
                                                Text("Hall: ${entry.roomOrHall}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        NexoraStatusBadge(
                                            label = entry.resolvedComponent().displayName,
                                            backgroundColor = StitchPrimary95,
                                            contentColor = StitchPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ExamMode.FORMS -> {
                    item {
                        NexoraSectionHeader(
                            title = "Exam Forms & Eligibility",
                            subtitle = activeExam?.let { "${it.examCode} · ${examRegistrations.size} registered" } ?: "Select or create an examination first"
                        )
                    }
                    if (isAdmin && activeExam != null && courseStudents.isNotEmpty()) {
                        item {
                            NexoraPrimaryButton(
                                text = "Register Student Exam Form",
                                leadingIcon = Icons.Rounded.Add,
                                onClick = {
                                    editingRegistration = null
                                    showRegisterFormDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_register_exam_form_button")
                            )
                        }
                    }
                    if (activeExam == null) {
                        item {
                            NexoraEmptyState(
                                title = "No Examination Selected",
                                description = "Create an examination in the Exams tab to manage student forms and roll numbers.",
                                icon = Icons.Rounded.FactCheck
                            )
                        }
                    } else if (examRegistrations.isEmpty()) {
                        item {
                            NexoraEmptyState(
                                title = "No Exam Forms Registered",
                                description = if (courseStudents.isEmpty()) {
                                    "Approve students in this course first via Admissions."
                                } else {
                                    "Register students to verify fee clearance, centre fee, and assign roll numbers."
                                },
                                icon = Icons.Rounded.FactCheck
                            )
                        }
                    } else {
                        items(examRegistrations, key = { it.id }) { reg ->
                            val (bg, fg) = when (reg.resolvedEligibility()) {
                                ExamEligibilityStatus.ADMIT_READY -> StatusVerifiedBg to StatusVerifiedFg
                                ExamEligibilityStatus.ELIGIBLE -> StatusInfoBg to StatusInfoFg
                                ExamEligibilityStatus.BLOCKED -> StatusErrorBg to StatusErrorFg
                                ExamEligibilityStatus.PENDING -> StatusPendingBg to StatusPendingFg
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, StitchOutlineVariant),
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
                                            Text(reg.studentName, style = MaterialTheme.typography.titleSmall)
                                            Text("Roll: ${reg.rollNumber.ifBlank { "Unassigned" }} · ${reg.studentId}", style = NexoraMonoBody, color = StitchPrimary)
                                        }
                                        NexoraStatusBadge(label = reg.resolvedEligibility().displayName, backgroundColor = bg, contentColor = fg)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Fee Bal: ₹${String.format(Locale.getDefault(), "%,d", reg.feeBalanceAtCheck)} · Centre Fee: ${if (reg.centreFeeVerified) "Verified" else "Pending"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isAdmin) {
                                            TextButton(
                                                onClick = {
                                                    editingRegistration = reg
                                                    showRegisterFormDialog = true
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit")
                                            }
                                        }
                                    }
                                    if (reg.backlogSubjectCodes.isNotEmpty()) {
                                        Text(
                                            text = "Backlogs: ${reg.backlogSubjectCodes.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusPendingFg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ExamMode.RESULTS -> {
                    item {
                        NexoraSectionHeader(
                            title = "Results & Backlogs",
                            subtitle = activeExam?.let { "${it.examCode} · ${examResults.size} processed" } ?: "Select an examination to inspect results"
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResultFilter.entries.forEach { rf ->
                                FilterChip(
                                    selected = resultFilter == rf,
                                    onClick = { resultFilter = rf },
                                    label = { Text(rf.label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    val filteredResults = examResults.filter {
                        when (resultFilter) {
                            ResultFilter.ALL -> true
                            ResultFilter.PASS -> it.resolvedStatus() == ExamResultStatus.PASS
                            ResultFilter.BACKLOG -> it.resolvedStatus() == ExamResultStatus.BACKLOG
                        }
                    }
                    if (filteredResults.isEmpty()) {
                        item {
                            NexoraEmptyState(
                                title = "No Processed Results",
                                description = "Save marks in the Marks tab to automatically compute totals, grades, pass status, and backlog subjects.",
                                icon = Icons.Rounded.WorkspacePremium
                            )
                        }
                    } else {
                        items(filteredResults, key = { it.id }) { res ->
                            val isPass = res.resolvedStatus() == ExamResultStatus.PASS
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, StitchOutlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(res.studentName, style = MaterialTheme.typography.titleSmall)
                                            Text("Roll: ${res.rollNumber.ifBlank { res.studentId }}", style = NexoraMonoBody, color = StitchPrimary)
                                        }
                                        NexoraStatusBadge(
                                            label = res.gradeLabel,
                                            backgroundColor = if (isPass) StatusVerifiedBg else StatusPendingBg,
                                            contentColor = if (isPass) StatusVerifiedFg else StatusPendingFg
                                        )
                                    }
                                    Text(
                                        text = "${res.totalObtained}/${res.totalMax} (${String.format(Locale.getDefault(), "%.1f", res.percentage)}%) · ${res.passedCount}/${res.subjectCount} subjects passed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (res.backlogSubjectCodes.isNotEmpty()) {
                                        Text(
                                            text = "Backlog subjects: ${res.backlogSubjectCodes.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StitchError
                                        )
                                    }
                                    if (isAdmin) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            NexoraOutlinedButton(
                                                text = if (res.published) "Unpublish" else "Publish",
                                                leadingIcon = Icons.Rounded.CheckCircle,
                                                onClick = { onToggleResultPublished(res, !res.published) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!isPass) {
                                                NexoraOutlinedButton(
                                                    text = "Suppl. Exam",
                                                    leadingIcon = Icons.Rounded.Replay,
                                                    onClick = {
                                                        createExamPresetType = ExamType.SUPPLEMENTARY
                                                        createExamPresetTitle = "${res.courseCode.replace('_', ' ')} ${res.periodLabel} Supplementary"
                                                        showCreateExamDialog = true
                                                    },
                                                    modifier = Modifier.weight(1f)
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
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCreateExamDialog && selectedCourse != null) {
        CreateExamDialog(
            course = selectedCourse,
            periodNumber = clampedPeriod,
            sessions = sessions,
            initialType = createExamPresetType,
            initialTitle = createExamPresetTitle,
            isBusy = isBusy,
            onDismiss = { showCreateExamDialog = false },
            onSubmit = { code, title, session, type, centre, start, end, reqFee ->
                onCreateExam(code, title, selectedCourse, session, clampedPeriod, type, centre, start, end, reqFee) {
                    showCreateExamDialog = false
                }
            }
        )
    }

    if (showAddSubjectDialog && selectedCourse != null) {
        AddSubjectDialog(
            course = selectedCourse,
            periodNumber = clampedPeriod,
            isBusy = isBusy,
            onDismiss = { showAddSubjectDialog = false },
            onSubmit = { code, name, tMax, tPass, pMax, pPass, iMax, iPass, cMax, cPass ->
                onSaveSubject(
                    selectedCourse, clampedPeriod, code, name,
                    tMax, tPass, pMax, pPass, iMax, iPass, cMax, cPass
                ) {
                    showAddSubjectDialog = false
                }
            }
        )
    }

    if (showAddTimetableDialog && activeExam != null && periodSubjects.isNotEmpty()) {
        AddTimetableDialog(
            exam = activeExam,
            subjects = periodSubjects,
            isBusy = isBusy,
            onDismiss = { showAddTimetableDialog = false },
            onSubmit = { subj, comp, date, slot, hall ->
                onAddTimetableEntry(activeExam, subj, comp, date, slot, hall) {
                    showAddTimetableDialog = false
                }
            }
        )
    }

    if (showRegisterFormDialog && activeExam != null) {
        RegisterExamFormDialog(
            exam = activeExam,
            students = courseStudents,
            ledgers = feeLedgers,
            existingRegistration = editingRegistration,
            isBusy = isBusy,
            onDismiss = {
                showRegisterFormDialog = false
                editingRegistration = null
            },
            onSubmit = { student, rollNo, feeBalance, centreVerified, backlogCodes, notes ->
                onRegisterExamForm(activeExam, student, rollNo, feeBalance, centreVerified, backlogCodes, notes) {
                    showRegisterFormDialog = false
                    editingRegistration = null
                }
            }
        )
    }
}

@Composable
private fun MarkComponentField(
    label: String,
    value: String,
    enabled: Boolean,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        enabled = enabled,
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
            errorBorderColor = StitchError,
            focusedBorderColor = StitchPrimary,
            unfocusedBorderColor = StitchOutlineVariant
        ),
        modifier = modifier
    )
}

@Composable
private fun ExamSummaryCard(
    exam: ExaminationRecord,
    selected: Boolean,
    isAdmin: Boolean,
    onSelect: () -> Unit,
    onAdvanceStatus: (ExamStatus) -> Unit
) {
    val (bg, fg) = when (exam.resolvedStatus()) {
        ExamStatus.PUBLISHED -> StatusVerifiedBg to StatusVerifiedFg
        ExamStatus.MARKS_ENTRY -> StatusInfoBg to StatusInfoFg
        ExamStatus.SCHEDULED -> StatusPendingBg to StatusPendingFg
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        colors = CardDefaults.cardColors(containerColor = if (selected) StitchPrimary95 else MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) StitchPrimary else StitchOutlineVariant),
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
                    Text(exam.title, style = MaterialTheme.typography.titleSmall)
                    Text("${exam.examCode} · ${exam.resolvedType().displayName}", style = NexoraMonoBody, color = StitchPrimary)
                }
                NexoraStatusBadge(label = exam.resolvedStatus().displayName, backgroundColor = bg, contentColor = fg)
            }
            Text(
                text = listOfNotNull(
                    exam.academicSession.takeIf { it.isNotBlank() },
                    exam.centreName.takeIf { it.isNotBlank() }?.let { "Centre: $it" },
                    exam.startDate.takeIf { it.isNotBlank() }?.let { "From $it" }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isAdmin) {
                val nextStatus = when (exam.resolvedStatus()) {
                    ExamStatus.SCHEDULED -> ExamStatus.MARKS_ENTRY
                    ExamStatus.MARKS_ENTRY -> ExamStatus.PUBLISHED
                    ExamStatus.PUBLISHED -> null
                }
                if (nextStatus != null) {
                    TextButton(
                        onClick = { onAdvanceStatus(nextStatus) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Move to ${nextStatus.displayName}")
                    }
                }
            }
        }
    }
}
