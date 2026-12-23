package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AcademicSession
import com.example.core.model.AccountStatus
import com.example.core.model.AdmissionApplication
import com.example.core.model.AdmissionStatus
import com.example.core.model.AttendanceRecord
import com.example.core.model.AttendanceStatus
import com.example.core.model.AuditLogEntry
import com.example.core.model.ClinicalPostingRecord
import com.example.core.model.ClinicalPostingStatus
import com.example.core.model.CollegeSettings
import com.example.core.model.CourseConfig
import com.example.core.model.ExamRegistration
import com.example.core.model.ExamResultStatus
import com.example.core.model.ExamResultSummary
import com.example.core.model.ExaminationRecord
import com.example.core.model.FeeTransactionRecord
import com.example.core.model.FeeTransactionType
import com.example.core.model.GeneratedDocumentRecord
import com.example.core.model.RoleDefinition
import com.example.core.model.StudentFeeLedger
import com.example.core.model.StudentRecord
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.ui.components.NexoraAccountStatusBadge
import com.example.core.ui.components.NexoraEmptyState
import com.example.core.ui.components.NexoraErrorBanner
import com.example.core.ui.components.NexoraLoadingState
import com.example.core.ui.components.NexoraLogoBadge
import com.example.core.ui.components.NexoraPrimaryButton
import com.example.core.ui.components.NexoraRoleBadge
import com.example.core.ui.components.NexoraSectionHeader
import com.example.core.ui.components.NexoraStatCard
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.NexoraMonoBody
import com.example.ui.theme.NexoraMonoMetric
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
import com.example.ui.theme.StitchWarning
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SuperAdminDashboardTab(
    currentUser: UserAccount?,
    usersState: UiState<List<UserAccount>>,
    rolesState: UiState<List<RoleDefinition>>,
    coursesState: UiState<List<CourseConfig>>,
    sessionsState: UiState<List<AcademicSession>>,
    settingsState: UiState<CollegeSettings?>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    admissionsState: UiState<List<AdmissionApplication>>,
    studentsState: UiState<List<StudentRecord>>,
    feeLedgersState: UiState<List<StudentFeeLedger>>,
    feeTransactionsState: UiState<List<FeeTransactionRecord>>,
    examinationsState: UiState<List<ExaminationRecord>>,
    examRegistrationsState: UiState<List<ExamRegistration>>,
    examResultsState: UiState<List<ExamResultSummary>>,
    generatedDocumentsState: UiState<List<GeneratedDocumentRecord>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    clinicalPostingsState: UiState<List<ClinicalPostingRecord>>,
    bootstrapError: String?,
    isBusy: Boolean,
    onRetryBootstrap: () -> Unit,
    onInitializeDefaults: () -> Unit,
    onSeedRbacDefaults: () -> Unit,
    onNavigateToTab: (NexoraTab) -> Unit,
    onOpenCreateUser: () -> Unit
) {
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val isPending = currentUser != null && currentUser.resolvedStatus() == AccountStatus.PENDING_APPROVAL
    val isDeactivated = currentUser != null && currentUser.resolvedStatus() == AccountStatus.DEACTIVATED

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val roles = (rolesState as? UiState.Success)?.data.orEmpty()
    val courses = (coursesState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val settings = (settingsState as? UiState.Success)?.data
    val logs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val admissions = (admissionsState as? UiState.Success)?.data.orEmpty()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val feeLedgers = (feeLedgersState as? UiState.Success)?.data.orEmpty()
    val feeTransactions = (feeTransactionsState as? UiState.Success)?.data.orEmpty()
    val examinations = (examinationsState as? UiState.Success)?.data.orEmpty()
    val examRegistrations = (examRegistrationsState as? UiState.Success)?.data.orEmpty()
    val examResults = (examResultsState as? UiState.Success)?.data.orEmpty()
    val generatedDocuments = (generatedDocumentsState as? UiState.Success)?.data.orEmpty()
    val attendanceRecords = (attendanceState as? UiState.Success)?.data.orEmpty()
    val clinicalPostings = (clinicalPostingsState as? UiState.Success)?.data.orEmpty()
    val activePostingsCount = clinicalPostings.count { it.resolvedStatus() == ClinicalPostingStatus.ACTIVE }
    val attendedCount = attendanceRecords.count {
        val st = it.resolvedStatus()
        st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE || st == AttendanceStatus.EXCUSED
    }
    val avgAttendancePct = if (attendanceRecords.isNotEmpty()) (attendedCount * 100) / attendanceRecords.size else 0
    val backlogResultsCount = examResults.count { it.resolvedStatus() == ExamResultStatus.BACKLOG }

    val totalCollected = feeTransactions
        .filter { it.resolvedType() == FeeTransactionType.PAYMENT }
        .sumOf { it.amount }
    val totalOutstanding = feeLedgers.sumOf { it.balanceDue }
    val receiptCount = feeTransactions.count { it.resolvedType() == FeeTransactionType.PAYMENT }

    val pendingAdmissionsCount = admissions.count { it.resolvedStatus() == AdmissionStatus.PENDING }
    val anmCount = students.count { it.courseCode == "ANM" }
    val gnmCount = students.count { it.courseCode == "GNM" }
    val bscCount = students.count { it.courseCode == "BSC_NURSING" }

    val pendingCount = users.count { it.resolvedStatus() == AccountStatus.PENDING_APPROVAL }
    val activeUserCount = users.count { it.resolvedStatus() == AccountStatus.ACTIVE }
    val currentSessionLabel = sessions.firstOrNull { it.current }?.label ?: "Not Set"
    val needsInitialSetup = isSuperAdmin && coursesState is UiState.Success && courses.isEmpty()
    val needsRbacSeed = isSuperAdmin && rolesState is UiState.Success && roles.isEmpty() && !needsInitialSetup

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!bootstrapError.isNullOrBlank()) {
            item {
                NexoraErrorBanner(message = bootstrapError, onRetry = onRetryBootstrap)
            }
        }

        // Strict account status banners for non-active accounts
        if (isDeactivated) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = StatusErrorBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, StatusErrorFg.copy(alpha = 0.25f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = StatusErrorFg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(id = R.string.deactivated_account_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = StatusErrorFg
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(id = R.string.deactivated_account_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusErrorFg
                            )
                        }
                    }
                }
            }
        } else if (isPending && !isSuperAdmin) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = StatusPendingBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, StitchWarning.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.PendingActions,
                            contentDescription = null,
                            tint = StatusPendingFg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(id = R.string.pending_approval_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = StatusPendingFg
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(id = R.string.pending_approval_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusPendingFg
                            )
                        }
                    }
                }
            }
        }

        // Institutional Identity & Account Header Card (flat Stitch surface)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexoraLogoBadge(size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings?.collegeName ?: stringResource(id = R.string.college_full_name),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUser?.email ?: "Session syncing…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentUser != null) {
                                NexoraRoleBadge(role = currentUser.resolvedRole())
                                NexoraAccountStatusBadge(status = currentUser.resolvedStatus())
                            }
                        }
                    }
                }
            }
        }

        // One-tap initialization banners for Super Admin
        if (needsInitialSetup) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StatusInfoBg),
                    border = BorderStroke(1.dp, StitchPrimary.copy(alpha = 0.2f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Complete Initial College Setup",
                            style = MaterialTheme.typography.titleSmall,
                            color = StitchPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Seed ANM (2 yr), GNM (3 yr), B.Sc Nursing (4 yr / 8 sem), academic session 2026-2027, institutional settings, 8 role definitions, and 12 module permissions into Firestore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        NexoraPrimaryButton(
                            text = stringResource(id = R.string.action_initialize_defaults),
                            onClick = onInitializeDefaults,
                            loading = isBusy,
                            leadingIcon = Icons.Rounded.VerifiedUser,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("init_defaults_button")
                        )
                    }
                }
            }
        } else if (needsRbacSeed) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StatusInfoBg),
                    border = BorderStroke(1.dp, StitchPrimary.copy(alpha = 0.2f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Sync Phase 3 Role & Permission Catalog",
                            style = MaterialTheme.typography.titleSmall,
                            color = StitchPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your courses are already configured. Tap below to write the 8 institutional role definitions and 12 module permission records to Firestore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        NexoraPrimaryButton(
                            text = stringResource(id = R.string.action_seed_rbac),
                            onClick = onSeedRbacDefaults,
                            loading = isBusy,
                            leadingIcon = Icons.Rounded.Shield,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seed_rbac_button")
                        )
                    }
                }
            }
        }

        // Executive Live KPI Grid (Zero fake numbers — strictly live Firestore counts)
        item {
            NexoraSectionHeader(
                title = "Live Institutional Overview",
                subtitle = "Academic session: $currentSessionLabel · Real-time Firestore counts"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NexoraStatCard(
                    label = if (isSuperAdmin) "Total Users" else "My Access",
                    value = if (usersState is UiState.Success) users.size.toString() else "—",
                    supportingText = if (isSuperAdmin) "$activeUserCount active" else (currentUser?.resolvedStatus()?.displayName ?: "Syncing"),
                    icon = Icons.Rounded.Group,
                    accentColor = StitchPrimary,
                    modifier = Modifier.weight(1f)
                )
                NexoraStatCard(
                    label = "Pending",
                    value = if (usersState is UiState.Success) pendingCount.toString() else "—",
                    supportingText = if (pendingCount > 0) "Needs review" else "All reviewed",
                    icon = Icons.Rounded.PendingActions,
                    accentColor = if (pendingCount > 0) StitchWarning else StitchSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NexoraStatCard(
                    label = "Roles Defined",
                    value = if (rolesState is UiState.Success) roles.size.toString() else "—",
                    supportingText = "Out of 8 roles",
                    icon = Icons.Rounded.AdminPanelSettings,
                    accentColor = StitchSecondary,
                    modifier = Modifier.weight(1f)
                )
                NexoraStatCard(
                    label = "Active Courses",
                    value = if (coursesState is UiState.Success) courses.count { it.active }.toString() else "—",
                    supportingText = "ANM · GNM · B.Sc",
                    icon = Icons.Rounded.MenuBook,
                    accentColor = StitchPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Program Breakdown Strip (live Firestore counts from Phase 4 Student Directory)
        item {
            NexoraSectionHeader(
                title = "Programs & Enrollment",
                subtitle = if (studentsState is UiState.Success) {
                    "${students.size} enrolled · $pendingAdmissionsCount pending admission(s)"
                } else {
                    "Syncing live enrollment counts…"
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgramMiniCard(
                    code = "ANM",
                    structure = "2 Yrs · Yearly",
                    studentCount = if (studentsState is UiState.Success) anmCount.toString() else "—",
                    modifier = Modifier.weight(1f)
                )
                ProgramMiniCard(
                    code = "GNM",
                    structure = "3 Yrs · Yearly",
                    studentCount = if (studentsState is UiState.Success) gnmCount.toString() else "—",
                    modifier = Modifier.weight(1f)
                )
                ProgramMiniCard(
                    code = "B.Sc",
                    structure = "4 Yrs · 8 Sem",
                    studentCount = if (studentsState is UiState.Success) bscCount.toString() else "—",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Live Fee Collection Ledger Card (Phase 5)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToTab(NexoraTab.FEES) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = StatusVerifiedBg,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = StatusVerifiedFg,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fee Collection Ledger",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (feeTransactionsState is UiState.Success) {
                                "₹${String.format(Locale.getDefault(), "%,d", totalCollected)} collected · ₹${String.format(Locale.getDefault(), "%,d", totalOutstanding)} due"
                            } else {
                                "Syncing live fee totals…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NexoraStatusBadge(
                        label = "$receiptCount rcpts",
                        backgroundColor = StatusInfoBg,
                        contentColor = StatusInfoFg
                    )
                }
            }
        }

        // Live Examinations & Results Card (Phase 6)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToTab(NexoraTab.EXAMS) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = StatusInfoBg,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Assignment,
                            contentDescription = null,
                            tint = StitchPrimary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Examinations & Results",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (examinationsState is UiState.Success) {
                                "${examinations.size} exam(s) · ${examRegistrations.size} forms · $backlogResultsCount backlog(s)"
                            } else {
                                "Syncing live examination status…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NexoraStatusBadge(
                        label = "${examResults.size} results",
                        backgroundColor = if (backlogResultsCount > 0) StatusPendingBg else StatusVerifiedBg,
                        contentColor = if (backlogResultsCount > 0) StatusPendingFg else StatusVerifiedFg
                    )
                }
            }
        }

        // Live Documents & ID Cards Card (Phase 7)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToTab(NexoraTab.DOCUMENTS) }
                    .testTag("dashboard_documents_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = StatusInfoBg,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = StitchSecondary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Documents & ID Cards",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (generatedDocumentsState is UiState.Success) {
                                "Bonafide · PVC ID · Admit Card · Marksheets"
                            } else {
                                "Syncing issued document register…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NexoraStatusBadge(
                        label = "${generatedDocuments.size} issued",
                        backgroundColor = StatusInfoBg,
                        contentColor = StatusInfoFg
                    )
                }
            }
        }

        // Live Attendance & Clinical Card (Phase 8)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToTab(NexoraTab.ATTENDANCE) }
                    .testTag("dashboard_attendance_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = StatusVerifiedBg,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = StatusVerifiedFg,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Attendance & Clinical",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (attendanceState is UiState.Success) {
                                "${attendanceRecords.size} session logs · $activePostingsCount active posting(s)"
                            } else {
                                "Syncing live attendance & postings…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NexoraStatusBadge(
                        label = if (attendanceRecords.isEmpty()) "—" else "$avgAttendancePct%",
                        backgroundColor = if (attendanceRecords.isEmpty() || avgAttendancePct >= 75) StatusVerifiedBg else StatusPendingBg,
                        contentColor = if (attendanceRecords.isEmpty() || avgAttendancePct >= 75) StatusVerifiedFg else StatusPendingFg
                    )
                }
            }
        }

        // Quick Actions (strictly wired to real Phase 1-3 screens/dialogs)
        if (isSuperAdmin) {
            item {
                NexoraSectionHeader(title = "Quick Actions")
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        label = "Admit",
                        icon = Icons.Rounded.School,
                        testTag = "quick_admit",
                        onClick = { onNavigateToTab(NexoraTab.ADMISSIONS) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Students",
                        icon = Icons.Rounded.Group,
                        testTag = "quick_students",
                        onClick = { onNavigateToTab(NexoraTab.STUDENTS) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Add User",
                        icon = Icons.Rounded.PersonAdd,
                        testTag = "quick_add_user",
                        onClick = onOpenCreateUser,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Audit",
                        icon = Icons.Rounded.Settings,
                        testTag = "quick_settings",
                        onClick = { onNavigateToTab(NexoraTab.AUDIT) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Recent Activity from Firestore auditLogs
        item {
            NexoraSectionHeader(
                title = "Recent Activity",
                subtitle = if (isSuperAdmin) "Latest institutional events" else "Your session events"
            )
        }

        when (auditLogsState) {
            is UiState.Loading -> item { NexoraLoadingState(label = "Loading activity log…") }
            is UiState.Error -> item { NexoraErrorBanner(message = auditLogsState.message) }
            is UiState.Success -> {
                if (logs.isEmpty()) {
                    item {
                        NexoraEmptyState(
                            title = "No Activity Recorded Yet",
                            description = "Sign-ins, account changes, and configuration updates appear here automatically.",
                            icon = Icons.Rounded.History
                        )
                    }
                } else {
                    items(logs.take(5), key = { it.id }) { entry ->
                        AuditLogCompactRow(entry = entry)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ProgramMiniCard(
    code: String,
    structure: String,
    studentCount: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = code,
                style = MaterialTheme.typography.titleSmall,
                color = StitchPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = studentCount,
                style = NexoraMonoMetric,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Students",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = structure,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = StitchPrimary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuditLogCompactRow(entry: AuditLogEntry) {
    val formatter = SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault())
    val timeText = entry.createdAt?.toDate()?.let { formatter.format(it) } ?: "Pending"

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
                    text = entry.action.replace('_', ' '),
                    style = NexoraMonoBody,
                    color = StitchPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (entry.actorEmail.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.actorEmail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
