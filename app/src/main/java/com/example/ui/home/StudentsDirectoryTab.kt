package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.AdmissionDocType
import com.example.core.model.StudentRecord
import com.example.core.model.StudentStatus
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
import java.util.Locale

@Composable
fun StudentsDirectoryTab(
    currentUser: UserAccount?,
    studentsState: UiState<List<StudentRecord>>,
    isBusy: Boolean,
    onOpenNewAdmission: () -> Unit,
    onUpdateStudentLifecycle: (StudentRecord, StudentStatus, Long, String, () -> Unit) -> Unit
) {
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    var searchQuery by remember { mutableStateOf("") }
    var courseFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf<StudentStatus?>(null) }
    var selectedStudent by remember { mutableStateOf<StudentRecord?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("students_directory_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraSectionHeader(
                title = "Student Directory",
                subtitle = "Master profiles linked by unique Student ID & Admission No."
            )
        }

        if (isSuperAdmin) {
            item {
                NexoraOutlinedButton(
                    text = "New 6-Step Admission",
                    onClick = onOpenNewAdmission,
                    leadingIcon = Icons.Rounded.School,
                    modifier = Modifier.fillMaxWidth().testTag("students_new_admission_button")
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search name, Student ID, Adm No., or mobile") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("students_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All Courses", "ANM" to "ANM", "GNM" to "GNM", "BSC_NURSING" to "B.Sc").forEach { (code, label) ->
                    FilterChip(
                        selected = courseFilter == code,
                        onClick = { courseFilter = code },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("Any Status") }
                )
                StudentStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.displayName) }
                    )
                }
            }
        }

        when (studentsState) {
            is UiState.Loading -> item { NexoraLoadingState(label = "Loading student directory…") }
            is UiState.Error -> item { NexoraErrorBanner(message = studentsState.message) }
            is UiState.Success -> {
                val filtered = studentsState.data.filter { stu ->
                    val courseOk = courseFilter == "ALL" || stu.courseCode == courseFilter
                    val statusOk = statusFilter == null || stu.resolvedStatus() == statusFilter
                    val q = searchQuery.trim().lowercase(Locale.ROOT)
                    val queryOk = q.isEmpty() ||
                        stu.fullName.lowercase(Locale.ROOT).contains(q) ||
                        stu.studentId.lowercase(Locale.ROOT).contains(q) ||
                        stu.admissionNumber.lowercase(Locale.ROOT).contains(q) ||
                        stu.registrationNumber.lowercase(Locale.ROOT).contains(q) ||
                        stu.mobile.contains(q)
                    courseOk && statusOk && queryOk
                }

                if (filtered.isEmpty()) {
                    item {
                        NexoraEmptyState(
                            title = if (searchQuery.isNotBlank()) "No Matching Students" else "No Enrolled Students Yet",
                            description = if (searchQuery.isNotBlank()) {
                                "Try clearing your search or course/status filters."
                            } else {
                                "Complete a 6-step admission and approve it to populate the student directory."
                            },
                            icon = Icons.Rounded.School
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { stu ->
                        val (bg, fg) = studentStatusColors(stu.resolvedStatus())
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("student_card_${stu.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stu.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    NexoraStatusBadge(stu.resolvedStatus().displayName, bg, fg)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text("${stu.studentId} · ${stu.admissionNumber}", style = NexoraMonoBody, color = StitchPrimary)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NexoraStatusBadge(stu.courseCode.replace('_', ' '), StatusInfoBg, StatusInfoFg)
                                    NexoraStatusBadge(stu.currentPeriodLabel, StatusInfoBg, StatusInfoFg)
                                    NexoraStatusBadge(
                                        "Docs ${stu.verifiedDocCodes.size}/${AdmissionDocType.entries.size}",
                                        if (stu.verifiedDocCodes.size == AdmissionDocType.entries.size) StatusVerifiedBg else StatusPendingBg,
                                        if (stu.verifiedDocCodes.size == AdmissionDocType.entries.size) StatusVerifiedFg else StatusPendingFg
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                NexoraOutlinedButton(
                                    text = "View Profile & Lifecycle",
                                    onClick = { selectedStudent = stu },
                                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    modifier = Modifier.fillMaxWidth().testTag("open_student_${stu.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    selectedStudent?.let { stu ->
        val liveStudent = (studentsState as? UiState.Success)?.data?.firstOrNull { it.id == stu.id } ?: stu
        StudentProfileDialog(
            student = liveStudent,
            canManage = isSuperAdmin,
            isBusy = isBusy,
            onDismiss = { selectedStudent = null },
            onLifecycleUpdate = { nextStatus, nextPeriod, notes ->
                onUpdateStudentLifecycle(liveStudent, nextStatus, nextPeriod, notes) {}
            }
        )
    }
}

@Composable
private fun StudentProfileDialog(
    student: StudentRecord,
    canManage: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onLifecycleUpdate: (StudentStatus, Long, String) -> Unit
) {
    var actionNote by remember(student.id) { mutableStateOf("") }
    val (bg, fg) = studentStatusColors(student.resolvedStatus())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(student.fullName) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NexoraStatusBadge(student.resolvedStatus().displayName, bg, fg)
                    NexoraStatusBadge("${student.courseCode.replace('_', ' ')} · ${student.currentPeriodLabel}", StatusInfoBg, StatusInfoFg)
                }
                Text("Student ID: ${student.studentId}\nAdmission No: ${student.admissionNumber}" +
                    if (student.registrationNumber.isNotBlank()) "\nReg No: ${student.registrationNumber}" else "",
                    style = NexoraMonoBody, color = StitchPrimary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ProfileLine("Session", student.academicSession)
                ProfileLine("Parents", "${student.fatherName} / ${student.motherName}")
                ProfileLine("DOB · Gender", "${student.dateOfBirth} · ${student.gender}" + if (student.bloodGroup.isNotBlank()) " · ${student.bloodGroup}" else "")
                ProfileLine("Mobile", student.mobile)
                ProfileLine("Address", student.permanentAddress)
                ProfileLine("Previous Qual.", "${student.previousQualification} (${student.previousInstitution})")
                ProfileLine("Documents", "${student.verifiedDocCodes.size}/${AdmissionDocType.entries.size} verified · ${student.attachedDocNames.size} file(s) attached")
                ProfileLine("Fee Commitment", "₹${student.initialNetFee} (${student.installmentCount} inst.) · Manage receipts in Fees")
                ProfileLine("Exams & Attendance", "Live in Exams & Attendance modules")

                if (canManage) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Promotion & Status Actions", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = actionNote,
                        onValueChange = { actionNote = it },
                        label = { Text("Note / Reason (logged in history)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (student.canPromote()) {
                        NexoraPrimaryButton(
                            text = "Promote to ${student.resolvedExamSystem().unitLabel} ${student.currentPeriod + 1}",
                            loading = isBusy,
                            leadingIcon = Icons.Rounded.TrendingUp,
                            onClick = {
                                onLifecycleUpdate(
                                    StudentStatus.PROMOTED,
                                    student.currentPeriod + 1,
                                    actionNote.ifBlank { "Promoted to next academic period" }
                                )
                                actionNote = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NexoraOutlinedButton(
                            text = "Complete",
                            enabled = !isBusy && student.resolvedStatus() != StudentStatus.COMPLETED,
                            onClick = {
                                onLifecycleUpdate(
                                    StudentStatus.COMPLETED,
                                    student.totalPeriods,
                                    actionNote.ifBlank { "Course completed" }
                                )
                                actionNote = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        NexoraOutlinedButton(
                            text = "Transfer",
                            enabled = !isBusy && student.resolvedStatus() != StudentStatus.TRANSFERRED,
                            onClick = {
                                onLifecycleUpdate(
                                    StudentStatus.TRANSFERRED,
                                    student.currentPeriod,
                                    actionNote.ifBlank { "Student transferred" }
                                )
                                actionNote = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("History Log (${student.historyLog.size})", style = MaterialTheme.typography.titleSmall)
                student.historyLog.asReversed().forEach { line ->
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun studentStatusColors(status: StudentStatus) = when (status) {
    StudentStatus.ACTIVE, StudentStatus.PROMOTED -> StatusVerifiedBg to StatusVerifiedFg
    StudentStatus.COMPLETED -> StatusInfoBg to StatusInfoFg
    StudentStatus.TRANSFERRED, StudentStatus.INACTIVE -> StatusErrorBg to StatusErrorFg
}
