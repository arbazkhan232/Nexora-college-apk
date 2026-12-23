package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AcademicSession
import com.example.core.model.CourseConfig
import com.example.core.model.ExamComponentType
import com.example.core.model.ExamRegistration
import com.example.core.model.ExamSubjectConfig
import com.example.core.model.ExamType
import com.example.core.model.ExaminationRecord
import com.example.core.model.StudentFeeLedger
import com.example.core.model.StudentRecord
import com.example.core.ui.components.NexoraPrimaryButton
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedFg
import com.example.ui.theme.StitchOutlineVariant
import com.example.ui.theme.StitchPrimary
import java.util.Locale

@Composable
fun CreateExamDialog(
    course: CourseConfig,
    periodNumber: Long,
    sessions: List<AcademicSession>,
    initialType: ExamType = ExamType.REGULAR,
    initialTitle: String = "",
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        examCode: String,
        title: String,
        academicSession: String,
        examType: ExamType,
        centreName: String,
        startDate: String,
        endDate: String,
        minFeeClearanceRequired: Boolean
    ) -> Unit
) {
    val defaultSession = sessions.firstOrNull { it.current }?.label ?: "2026-2027"
    var examCode by remember { mutableStateOf("") }
    var title by remember { mutableStateOf(initialTitle) }
    var session by remember { mutableStateOf(defaultSession) }
    var examType by remember { mutableStateOf(initialType) }
    var centreName by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var requireFeeClearance by remember { mutableStateOf(true) }
    val periodLabel = "${course.resolvedExamSystem().unitLabel} $periodNumber"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Examination ($periodLabel)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = StitchPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExamType.entries.forEach { type ->
                        FilterChip(
                            selected = examType == type,
                            onClick = { examType = type },
                            label = { Text(type.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = examCode,
                    onValueChange = { examCode = it.uppercase(Locale.ROOT) },
                    label = { Text("Exam Code *") },
                    placeholder = { Text("e.g., BSC-S4-2026-REG") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_code_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Examination Title *") },
                    placeholder = { Text("e.g., B.Sc Semester 4 Annual Exam") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_title_input")
                )
                OutlinedTextField(
                    value = session,
                    onValueChange = { session = it },
                    label = { Text("Academic Session") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = centreName,
                    onValueChange = { centreName = it },
                    label = { Text("Examination Centre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start Date") },
                        placeholder = { Text("DD MMM YYYY") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End Date") },
                        placeholder = { Text("DD MMM YYYY") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Require zero fee balance for eligibility",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = requireFeeClearance, onCheckedChange = { requireFeeClearance = it })
                }
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Create Exam",
                loading = isBusy,
                onClick = {
                    onSubmit(examCode, title, session, examType, centreName, startDate, endDate, requireFeeClearance)
                },
                modifier = Modifier.testTag("confirm_create_exam_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}

@Composable
fun AddSubjectDialog(
    course: CourseConfig,
    periodNumber: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        subjectCode: String,
        subjectName: String,
        theoryMax: Long,
        theoryPass: Long,
        practicalMax: Long,
        practicalPass: Long,
        internalMax: Long,
        internalPass: Long,
        clinicalMax: Long,
        clinicalPass: Long
    ) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var theoryMax by remember { mutableStateOf("75") }
    var theoryPass by remember { mutableStateOf("30") }
    var practicalMax by remember { mutableStateOf("0") }
    var practicalPass by remember { mutableStateOf("0") }
    var internalMax by remember { mutableStateOf("25") }
    var internalPass by remember { mutableStateOf("10") }
    var clinicalMax by remember { mutableStateOf("50") }
    var clinicalPass by remember { mutableStateOf("25") }
    val periodLabel = "${course.resolvedExamSystem().unitLabel} $periodNumber"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Subject ($periodLabel)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase(Locale.ROOT) },
                    label = { Text("Subject Code *") },
                    placeholder = { Text("e.g., BSN-401") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name *") },
                    placeholder = { Text("e.g., Medical-Surgical Nursing I") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Max / Pass Thresholds (0 = not applicable)", style = MaterialTheme.typography.labelSmall)
                ThresholdRow("Theory Max", theoryMax, { theoryMax = it }, "Pass", theoryPass, { theoryPass = it })
                ThresholdRow("Practical Max", practicalMax, { practicalMax = it }, "Pass", practicalPass, { practicalPass = it })
                ThresholdRow("Internal Max", internalMax, { internalMax = it }, "Pass", internalPass, { internalPass = it })
                ThresholdRow("Clinical Max", clinicalMax, { clinicalMax = it }, "Pass", clinicalPass, { clinicalPass = it })
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Save Subject",
                loading = isBusy,
                onClick = {
                    onSubmit(
                        code, name,
                        theoryMax.toLongOrNull() ?: 0L, theoryPass.toLongOrNull() ?: 0L,
                        practicalMax.toLongOrNull() ?: 0L, practicalPass.toLongOrNull() ?: 0L,
                        internalMax.toLongOrNull() ?: 0L, internalPass.toLongOrNull() ?: 0L,
                        clinicalMax.toLongOrNull() ?: 0L, clinicalPass.toLongOrNull() ?: 0L
                    )
                },
                modifier = Modifier.testTag("confirm_save_subject_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ThresholdRow(
    maxLabel: String,
    maxValue: String,
    onMaxChange: (String) -> Unit,
    passLabel: String,
    passValue: String,
    onPassChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = maxValue,
            onValueChange = { onMaxChange(it.filter(Char::isDigit).take(3)) },
            label = { Text(maxLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = passValue,
            onValueChange = { onPassChange(it.filter(Char::isDigit).take(3)) },
            label = { Text(passLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTimetableDialog(
    exam: ExaminationRecord,
    subjects: List<ExamSubjectConfig>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        subject: ExamSubjectConfig,
        component: ExamComponentType,
        examDate: String,
        timeSlot: String,
        roomOrHall: String
    ) -> Unit
) {
    var selectedSubject by remember { mutableStateOf(subjects.firstOrNull()) }
    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var component by remember { mutableStateOf(ExamComponentType.THEORY) }
    var examDate by remember { mutableStateOf("") }
    var timeSlot by remember { mutableStateOf("") }
    var roomOrHall by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Timetable Slot") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(exam.title, style = MaterialTheme.typography.bodySmall, color = StitchPrimary)
                ExposedDropdownMenuBox(
                    expanded = subjectMenuExpanded,
                    onExpandedChange = { subjectMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedSubject?.let { "${it.subjectCode} · ${it.subjectName}" } ?: "No subject available",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Subject") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = subjectMenuExpanded,
                        onDismissRequest = { subjectMenuExpanded = false }
                    ) {
                        subjects.forEach { subj ->
                            DropdownMenuItem(
                                text = { Text("${subj.subjectCode} · ${subj.subjectName}") },
                                onClick = {
                                    selectedSubject = subj
                                    subjectMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExamComponentType.entries.forEach { type ->
                        FilterChip(
                            selected = component == type,
                            onClick = { component = type },
                            label = { Text(type.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("Exam Date *") },
                    placeholder = { Text("e.g., 18 Jan 2027") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timeSlot,
                    onValueChange = { timeSlot = it },
                    label = { Text("Time Slot *") },
                    placeholder = { Text("e.g., 10:00 AM - 01:00 PM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = roomOrHall,
                    onValueChange = { roomOrHall = it },
                    label = { Text("Room / Examination Hall") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Save Slot",
                loading = isBusy,
                enabled = selectedSubject != null,
                onClick = {
                    selectedSubject?.let { onSubmit(it, component, examDate, timeSlot, roomOrHall) }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterExamFormDialog(
    exam: ExaminationRecord,
    students: List<StudentRecord>,
    ledgers: List<StudentFeeLedger>,
    existingRegistration: ExamRegistration? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        student: StudentRecord,
        rollNumber: String,
        feeBalance: Long,
        centreFeeVerified: Boolean,
        backlogCodes: List<String>,
        notes: String
    ) -> Unit
) {
    val initialStudent = if (existingRegistration != null) {
        students.firstOrNull { it.studentId == existingRegistration.studentId }
    } else {
        students.firstOrNull()
    }
    var selectedStudent by remember { mutableStateOf(initialStudent) }
    var studentMenuExpanded by remember { mutableStateOf(false) }

    val matchedLedger = remember(selectedStudent, ledgers) {
        ledgers.filter { it.studentId == selectedStudent?.studentId }.sumOf { it.balanceDue }
    }

    var rollNumber by remember { mutableStateOf(existingRegistration?.rollNumber.orEmpty()) }
    var centreFeeVerified by remember { mutableStateOf(existingRegistration?.centreFeeVerified ?: false) }
    var backlogText by remember { mutableStateOf(existingRegistration?.backlogSubjectCodes?.joinToString(", ").orEmpty()) }
    var notes by remember { mutableStateOf(existingRegistration?.notes.orEmpty()) }
    val feeCleared = matchedLedger == 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingRegistration == null) "Register Exam Form" else "Update Exam Form") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(exam.title, style = MaterialTheme.typography.bodySmall, color = StitchPrimary)
                ExposedDropdownMenuBox(
                    expanded = studentMenuExpanded && existingRegistration == null,
                    onExpandedChange = { if (existingRegistration == null) studentMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedStudent?.let { "${it.fullName} (${it.studentId})" } ?: "No eligible students",
                        onValueChange = {},
                        readOnly = true,
                        enabled = existingRegistration == null,
                        label = { Text("Student") },
                        trailingIcon = {
                            if (existingRegistration == null) {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentMenuExpanded)
                            }
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = studentMenuExpanded,
                        onDismissRequest = { studentMenuExpanded = false }
                    ) {
                        students.forEach { stu ->
                            DropdownMenuItem(
                                text = { Text("${stu.fullName} (${stu.studentId})") },
                                onClick = {
                                    selectedStudent = stu
                                    studentMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Live Fee Eligibility Snapshot from Phase 5 Ledger
                Surface(
                    color = if (feeCleared) StatusVerifiedBg else StatusErrorBg,
                    border = BorderStroke(1.dp, StitchOutlineVariant),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Fee Balance Check",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (feeCleared) StatusVerifiedFg else StatusErrorFg
                            )
                            Text(
                                text = "Due: ₹${String.format(Locale.getDefault(), "%,d", matchedLedger)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (feeCleared) StatusVerifiedFg else StatusErrorFg
                            )
                        }
                        NexoraStatusBadge(
                            label = if (feeCleared) "Fee Cleared" else if (exam.minFeeClearanceRequired) "Blocked" else "Override",
                            backgroundColor = if (feeCleared) StatusVerifiedBg else StatusErrorBg,
                            contentColor = if (feeCleared) StatusVerifiedFg else StatusErrorFg
                        )
                    }
                }

                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { rollNumber = it.uppercase(Locale.ROOT) },
                    label = { Text("Assigned Roll Number") },
                    placeholder = { Text("e.g., BSC26-001") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Examination Centre Fee Verified",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = centreFeeVerified, onCheckedChange = { centreFeeVerified = it })
                }
                if (exam.resolvedType() == ExamType.SUPPLEMENTARY) {
                    OutlinedTextField(
                        value = backlogText,
                        onValueChange = { backlogText = it.uppercase(Locale.ROOT) },
                        label = { Text("Backlog Subject Codes (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Remarks / Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Save Form",
                loading = isBusy,
                enabled = selectedStudent != null,
                onClick = {
                    val stu = selectedStudent ?: return@NexoraPrimaryButton
                    val codes = backlogText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSubmit(stu, rollNumber, matchedLedger, centreFeeVerified, codes, notes)
                },
                modifier = Modifier.testTag("confirm_register_exam_form_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}
