package com.example.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.ClinicalPostingRecord
import com.example.core.model.ClinicalPostingStatus
import com.example.core.model.ClinicalPostingType
import com.example.core.model.PracticalOutcome
import com.example.core.model.StudentRecord
import com.example.core.ui.components.NexoraOutlinedButton
import com.example.core.ui.components.NexoraPrimaryButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CreateClinicalPostingDialog(
    students: List<StudentRecord>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        student: StudentRecord,
        hospitalName: String,
        wardDepartment: String,
        postingType: ClinicalPostingType,
        startDate: String,
        endDate: String,
        requiredHours: Long,
        supervisorName: String,
        remarks: String
    ) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) }
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var studentMenuExpanded by remember { mutableStateOf(false) }
    var hospitalName by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("") }
    var postingType by remember { mutableStateOf(ClinicalPostingType.CLINICAL_POSTING) }
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today) }
    var requiredHoursText by remember { mutableStateOf("120") }
    var supervisor by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Clinical Posting") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box {
                    NexoraOutlinedButton(
                        text = selectedStudent?.let { "${it.fullName} (${it.studentId})" } ?: "Select student",
                        onClick = { studentMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(expanded = studentMenuExpanded, onDismissRequest = { studentMenuExpanded = false }) {
                        students.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.fullName} (${st.studentId}) — ${st.courseCode}") },
                                onClick = {
                                    selectedStudent = st
                                    studentMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClinicalPostingType.entries.forEach { t ->
                        FilterChip(
                            selected = postingType == t,
                            onClick = { postingType = t },
                            label = { Text(t.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = hospitalName,
                    onValueChange = { hospitalName = it },
                    label = { Text("Hospital / Health Centre Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ward,
                    onValueChange = { ward = it },
                    label = { Text("Ward / Department (e.g., ICU, OBG, PHC)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = requiredHoursText,
                    onValueChange = { requiredHoursText = it.filter(Char::isDigit) },
                    label = { Text("Required Duty Hours") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = supervisor,
                    onValueChange = { supervisor = it },
                    label = { Text("Clinical Instructor / Supervisor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Assign Posting",
                loading = isBusy,
                enabled = selectedStudent != null && hospitalName.trim().length >= 2 && ward.trim().length >= 2,
                onClick = {
                    val st = selectedStudent ?: return@NexoraPrimaryButton
                    onSave(
                        st,
                        hospitalName,
                        ward,
                        postingType,
                        startDate,
                        endDate,
                        requiredHoursText.toLongOrNull() ?: 120L,
                        supervisor,
                        remarks
                    )
                },
                modifier = Modifier.testTag("confirm_create_posting_button")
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
fun UpdateClinicalPostingDialog(
    posting: ClinicalPostingRecord,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        completedHours: Long,
        supervisorName: String,
        logbookVerified: Boolean,
        status: ClinicalPostingStatus,
        remarks: String
    ) -> Unit
) {
    var hoursText by remember(posting.id) { mutableStateOf(posting.completedHours.toString()) }
    var supervisor by remember(posting.id) { mutableStateOf(posting.supervisorName) }
    var verified by remember(posting.id) { mutableStateOf(posting.logbookVerified) }
    var status by remember(posting.id) { mutableStateOf(posting.resolvedStatus()) }
    var remarks by remember(posting.id) { mutableStateOf(posting.remarks) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${posting.postingCode}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${posting.studentName} • ${posting.hospitalName} (${posting.wardDepartment})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it.filter(Char::isDigit) },
                    label = { Text("Completed Hours (of ${posting.requiredHours}h)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = supervisor,
                    onValueChange = { supervisor = it },
                    label = { Text("Supervisor Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClinicalPostingStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.displayName) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Logbook Verified", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = verified, onCheckedChange = { verified = it })
                }
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = stringResource(id = R.string.action_save),
                loading = isBusy,
                onClick = {
                    onSave(
                        hoursText.toLongOrNull() ?: posting.completedHours,
                        supervisor,
                        verified,
                        status,
                        remarks
                    )
                },
                modifier = Modifier.testTag("confirm_update_posting_button")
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
fun RecordPracticalAssessmentDialog(
    students: List<StudentRecord>,
    postings: List<ClinicalPostingRecord>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        student: StudentRecord,
        postingId: String,
        assessmentTitle: String,
        procedureOrSkill: String,
        assessmentDate: String,
        evaluatorName: String,
        scoreObtained: Long,
        maxScore: Long,
        outcome: PracticalOutcome,
        remarks: String
    ) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) }
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var studentMenuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var procedure by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var evaluator by remember { mutableStateOf("") }
    var scoreText by remember { mutableStateOf("0") }
    var maxScoreText by remember { mutableStateOf("100") }
    var outcome by remember { mutableStateOf(PracticalOutcome.COMPETENT) }
    var remarks by remember { mutableStateOf("") }

    val matchedPosting = postings.firstOrNull { it.studentId == selectedStudent?.studentId && it.resolvedStatus() == ClinicalPostingStatus.ACTIVE }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Logbook Evaluation") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box {
                    NexoraOutlinedButton(
                        text = selectedStudent?.let { "${it.fullName} (${it.studentId})" } ?: "Select student",
                        onClick = { studentMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(expanded = studentMenuExpanded, onDismissRequest = { studentMenuExpanded = false }) {
                        students.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.fullName} (${st.studentId})") },
                                onClick = {
                                    selectedStudent = st
                                    studentMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Evaluation Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = procedure,
                    onValueChange = { procedure = it },
                    label = { Text("Procedure / Clinical Skill") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = evaluator,
                        onValueChange = { evaluator = it },
                        label = { Text("Evaluator") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it.filter(Char::isDigit) },
                        label = { Text("Score") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxScoreText,
                        onValueChange = { maxScoreText = it.filter(Char::isDigit) },
                        label = { Text("Max Score") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PracticalOutcome.entries.forEach { out ->
                        FilterChip(
                            selected = outcome == out,
                            onClick = { outcome = out },
                            label = { Text(out.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Save Evaluation",
                loading = isBusy,
                enabled = selectedStudent != null && title.trim().length >= 2 && procedure.trim().length >= 2 && evaluator.trim().length >= 2,
                onClick = {
                    val st = selectedStudent ?: return@NexoraPrimaryButton
                    onSave(
                        st,
                        matchedPosting?.id.orEmpty(),
                        title,
                        procedure,
                        date,
                        evaluator,
                        scoreText.toLongOrNull() ?: 0L,
                        maxScoreText.toLongOrNull() ?: 100L,
                        outcome,
                        remarks
                    )
                },
                modifier = Modifier.testTag("confirm_record_eval_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}
