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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AcademicSession
import com.example.core.model.AuditLogEntry
import com.example.core.model.CollegeSettings
import com.example.core.model.CourseConfig
import com.example.core.model.ExamSystem
import com.example.core.model.NexoraRoadmap
import com.example.core.model.PhaseStatus
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.ui.components.NexoraAccountStatusBadge
import com.example.core.ui.components.NexoraCourseCard
import com.example.core.ui.components.NexoraEmptyState
import com.example.core.ui.components.NexoraErrorBanner
import com.example.core.ui.components.NexoraLoadingState
import com.example.core.ui.components.NexoraOutlinedButton
import com.example.core.ui.components.NexoraPrimaryButton
import com.example.core.ui.components.NexoraRoleBadge
import com.example.core.ui.components.NexoraSectionHeader
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedFg
import com.example.ui.theme.StitchPrimary

@Composable
fun CoursesConfigTab(
    currentUser: UserAccount?,
    coursesState: UiState<List<CourseConfig>>,
    sessionsState: UiState<List<AcademicSession>>,
    isBusy: Boolean,
    onInitializeDefaults: () -> Unit,
    onSaveCourse: (
        courseId: String,
        name: String,
        shortDescription: String,
        durationYears: Long,
        examSystem: ExamSystem,
        totalPeriods: Long,
        active: Boolean,
        onComplete: () -> Unit
    ) -> Unit
) {
    val canEdit = currentUser?.canManageInstitution() == true
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    var editingCourse by remember { mutableStateOf<CourseConfig?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("courses_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraSectionHeader(
                title = "Nursing Programs",
                subtitle = "ANM (2 yr yearly), GNM (3 yr yearly), B.Sc Nursing (4 yr · 8 semesters)"
            )
        }

        if (sessions.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Current Academic Session",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = sessions.firstOrNull { it.current }?.label ?: sessions.first().label,
                                style = MaterialTheme.typography.titleMedium,
                                color = StitchPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        NexoraStatusBadge(
                            label = "Active Session",
                            backgroundColor = StatusVerifiedBg,
                            contentColor = StatusVerifiedFg
                        )
                    }
                }
            }
        }

        when (coursesState) {
            is UiState.Loading -> item { NexoraLoadingState(label = "Loading nursing programs…") }
            is UiState.Error -> item { NexoraErrorBanner(message = coursesState.message) }
            is UiState.Success -> {
                if (coursesState.data.isEmpty()) {
                    item {
                        NexoraEmptyState(
                            title = "Courses Not Initialized",
                            description = "Initialize ANM, GNM, and B.Sc Nursing along with default settings and RBAC roles.",
                            icon = Icons.Rounded.MenuBook,
                            action = if (canEdit) {
                                {
                                    NexoraPrimaryButton(
                                        text = stringResource(id = R.string.action_initialize_defaults),
                                        onClick = onInitializeDefaults,
                                        loading = isBusy,
                                        leadingIcon = Icons.Rounded.VerifiedUser
                                    )
                                }
                            } else null
                        )
                    }
                } else {
                    items(coursesState.data, key = { it.id }) { course ->
                        NexoraCourseCard(
                            course = course,
                            canEdit = canEdit,
                            onEditClick = { editingCourse = course }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    editingCourse?.let { target ->
        EditCourseDialog(
            course = target,
            isBusy = isBusy,
            onDismiss = { editingCourse = null },
            onSave = { name, desc, years, system, periods, active ->
                onSaveCourse(target.id, name, desc, years, system, periods, active) {
                    editingCourse = null
                }
            }
        )
    }
}

private enum class AuditFilter(val label: String) {
    ALL("All"),
    AUTH("Auth"),
    RBAC("RBAC"),
    CONFIG("Config")
}

@Composable
fun AuditAndSettingsTab(
    currentUser: UserAccount?,
    settingsState: UiState<CollegeSettings?>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    isBusy: Boolean,
    onSaveSettings: (
        collegeName: String,
        tagline: String,
        contactEmail: String,
        contactPhone: String,
        campusAddress: String,
        affiliationDisclosure: String,
        onComplete: () -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val settings = (settingsState as? UiState.Success)?.data
    var showSettingsEditor by remember { mutableStateOf(false) }
    var auditFilter by remember { mutableStateOf(AuditFilter.ALL) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("audit_settings_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraSectionHeader(
                title = "Account & Session",
                subtitle = "Verified Google Sign-In session"
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (currentUser != null) {
                        Text(
                            text = currentUser.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentUser.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NexoraRoleBadge(role = currentUser.resolvedRole())
                            NexoraAccountStatusBadge(status = currentUser.resolvedStatus())
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    NexoraOutlinedButton(
                        text = stringResource(id = R.string.action_sign_out),
                        onClick = onSignOut,
                        leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    )
                }
            }
        }

        item {
            NexoraSectionHeader(
                title = "Institution Settings",
                subtitle = "Stored in Cloud Firestore · Official details only"
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    when (settingsState) {
                        is UiState.Loading -> NexoraLoadingState(label = "Loading college settings…")
                        is UiState.Error -> NexoraErrorBanner(message = settingsState.message)
                        is UiState.Success -> {
                            val data = settingsState.data
                            if (data == null) {
                                Text(
                                    text = "Institutional settings have not been initialized yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                SettingRow("College Name", data.collegeName)
                                SettingRow("Tagline", data.tagline)
                                SettingRow("Contact Email", data.contactEmail.ifBlank { "Not configured" })
                                SettingRow("Contact Phone", data.contactPhone.ifBlank { "Not configured" })
                                SettingRow("Address", data.campusAddress.ifBlank { "Not configured" })
                                SettingRow("Affiliation", data.affiliationDisclosure)
                            }
                        }
                    }

                    if (isSuperAdmin && settings != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        NexoraOutlinedButton(
                            text = "Edit College Settings",
                            onClick = { showSettingsEditor = true },
                            leadingIcon = Icons.Rounded.Edit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_settings_button")
                        )
                    }
                }
            }
        }

        item {
            NexoraSectionHeader(
                title = "Audit & Login History",
                subtitle = "Append-only immutable Cloud Firestore trail"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = auditFilter == filter,
                        onClick = { auditFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("audit_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        when (auditLogsState) {
            is UiState.Loading -> item { NexoraLoadingState(label = "Loading audit trail…") }
            is UiState.Error -> item { NexoraErrorBanner(message = auditLogsState.message) }
            is UiState.Success -> {
                val filtered = auditLogsState.data.filter { entry ->
                    when (auditFilter) {
                        AuditFilter.ALL -> true
                        AuditFilter.AUTH -> entry.action.contains("SIGN_IN") || entry.action.contains("REGISTERED") || entry.action.contains("BOOTSTRAPPED")
                        AuditFilter.RBAC -> entry.action.contains("USER_") || entry.action.contains("ROLE_") || entry.action.contains("RBAC_")
                        AuditFilter.CONFIG -> entry.action.contains("COURSE_") || entry.action.contains("SETTINGS_") || entry.action.contains("INITIALIZE")
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        NexoraEmptyState(
                            title = "No Events in Filter",
                            description = "Switch filter or perform an action to record an immutable log entry.",
                            icon = Icons.Rounded.History
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { entry ->
                        AuditLogCompactRow(entry = entry)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            NexoraSectionHeader(
                title = "12-Phase Rollout Status",
                subtitle = "Phases 1–8 complete · Controlled phase progression"
            )
        }

        items(NexoraRoadmap.phases, key = { it.number }) { phase ->
            val (bg, fg) = when (phase.status) {
                PhaseStatus.COMPLETED -> StatusVerifiedBg to StatusVerifiedFg
                PhaseStatus.ACTIVE -> StatusInfoBg to StatusInfoFg
                PhaseStatus.UPCOMING -> StatusPendingBg to StatusPendingFg
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Phase ${phase.number} · ${phase.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        NexoraStatusBadge(label = phase.status.label, backgroundColor = bg, contentColor = fg)
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = phase.scope,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showSettingsEditor && settings != null) {
        EditSettingsDialog(
            settings = settings,
            isBusy = isBusy,
            onDismiss = { showSettingsEditor = false },
            onSave = { name, tagline, email, phone, address, affiliation ->
                onSaveSettings(name, tagline, email, phone, address, affiliation) {
                    showSettingsEditor = false
                }
            }
        )
    }
}

@Composable
private fun SettingRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun EditCourseDialog(
    course: CourseConfig,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        shortDescription: String,
        durationYears: Long,
        examSystem: ExamSystem,
        totalPeriods: Long,
        active: Boolean
    ) -> Unit
) {
    var name by remember(course.id) { mutableStateOf(course.name) }
    var desc by remember(course.id) { mutableStateOf(course.shortDescription) }
    var yearsText by remember(course.id) { mutableStateOf(course.durationYears.toString()) }
    var periodsText by remember(course.id) { mutableStateOf(course.totalPeriods.toString()) }
    var examSystem by remember(course.id) { mutableStateOf(course.resolvedExamSystem()) }
    var active by remember(course.id) { mutableStateOf(course.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure ${course.code.replace('_', ' ')}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Course Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearsText,
                        onValueChange = { yearsText = it.filter(Char::isDigit) },
                        label = { Text("Years") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = periodsText,
                        onValueChange = { periodsText = it.filter(Char::isDigit) },
                        label = { Text("Periods") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExamSystem.entries.forEach { sys ->
                        FilterChip(
                            selected = examSystem == sys,
                            onClick = { examSystem = sys },
                            label = { Text(sys.displayName) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Course Active", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = stringResource(id = R.string.action_save),
                loading = isBusy,
                onClick = {
                    onSave(
                        name,
                        desc,
                        yearsText.toLongOrNull() ?: course.durationYears,
                        examSystem,
                        periodsText.toLongOrNull() ?: course.totalPeriods,
                        active
                    )
                },
                modifier = Modifier.testTag("confirm_edit_course_button")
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
private fun EditSettingsDialog(
    settings: CollegeSettings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        collegeName: String,
        tagline: String,
        contactEmail: String,
        contactPhone: String,
        campusAddress: String,
        affiliationDisclosure: String
    ) -> Unit
) {
    var collegeName by remember(settings.id) { mutableStateOf(settings.collegeName) }
    var tagline by remember(settings.id) { mutableStateOf(settings.tagline) }
    var email by remember(settings.id) { mutableStateOf(settings.contactEmail) }
    var phone by remember(settings.id) { mutableStateOf(settings.contactPhone) }
    var address by remember(settings.id) { mutableStateOf(settings.campusAddress) }
    var affiliation by remember(settings.id) { mutableStateOf(settings.affiliationDisclosure) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit College Settings") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = collegeName,
                    onValueChange = { collegeName = it },
                    label = { Text("Official College Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Tagline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Contact Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Contact Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Campus Address") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = affiliation,
                    onValueChange = { affiliation = it },
                    label = { Text("Verified Affiliation Details") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = stringResource(id = R.string.action_save),
                loading = isBusy,
                onClick = { onSave(collegeName, tagline, email, phone, address, affiliation) },
                modifier = Modifier.testTag("confirm_edit_settings_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}
