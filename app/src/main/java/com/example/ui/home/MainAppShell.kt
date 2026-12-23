package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.firebase.AttendanceClinicalRepository
import com.example.core.firebase.DocumentRepository
import com.example.core.firebase.ExamRepository
import com.example.core.firebase.NexoraRepository
import com.example.core.firebase.signOutUser
import com.example.core.model.UiState
import com.example.core.ui.components.NexoraLogoBadge
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StitchPrimary
import com.example.ui.theme.StitchPrimary30
import com.example.ui.theme.StitchPrimary95
import com.example.ui.theme.StitchSecondary
import com.example.ui.theme.StitchSecondaryContainer
import kotlinx.coroutines.launch

enum class NexoraTab(
    val labelRes: Int,
    val headerTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val showInBottomBar: Boolean
) {
    HOME(R.string.nav_home, "Executive Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_home", true),
    STUDENTS(R.string.nav_students, "Student Directory", Icons.Rounded.School, Icons.Outlined.School, "nav_students", true),
    FEES(R.string.nav_fees, "Fee Management", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_fees", true),
    EXAMS(R.string.nav_exams, "Examination & Marks", Icons.Rounded.Assignment, Icons.Outlined.Assignment, "nav_exams", true),
    USERS(R.string.nav_users, "Users & RBAC", Icons.Rounded.Group, Icons.Outlined.Group, "nav_users", true),
    ADMISSIONS(R.string.nav_admit, "Admissions (6-Step)", Icons.Rounded.HowToReg, Icons.Outlined.HowToReg, "nav_admit", false),
    DOCUMENTS(R.string.nav_documents, "Documents & ID Cards", Icons.Rounded.Description, Icons.Outlined.Description, "nav_documents", false),
    ATTENDANCE(R.string.nav_attendance, "Attendance & Clinical", Icons.Rounded.EventAvailable, Icons.Outlined.EventAvailable, "nav_attendance", false),
    ROLES(R.string.nav_roles, "Roles & Matrix", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_roles", false),
    COURSES(R.string.nav_courses, "Course Setup", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_courses", false),
    AUDIT(R.string.nav_audit, "Audit & Settings", Icons.Rounded.History, Icons.Outlined.History, "nav_audit", false)
}

@Composable
fun MainAppShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NexoraViewModel = viewModel(
        key = "nexora_vm_$currentUserId",
        factory = remember(context) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NexoraViewModel(NexoraRepository(context.applicationContext)) as T
                }
            }
        }
    )

    val examViewModel: ExamViewModel = viewModel(
        key = "nexora_exam_vm_$currentUserId",
        factory = remember(context) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ExamViewModel(ExamRepository(context.applicationContext)) as T
                }
            }
        }
    )

    val documentViewModel: DocumentViewModel = viewModel(
        key = "nexora_doc_vm_$currentUserId",
        factory = remember(context) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DocumentViewModel(DocumentRepository(context.applicationContext)) as T
                }
            }
        }
    )

    val attendanceViewModel: AttendanceClinicalViewModel = viewModel(
        key = "nexora_att_vm_$currentUserId",
        factory = remember(context) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AttendanceClinicalViewModel(AttendanceClinicalRepository(context.applicationContext)) as T
                }
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val rolesState by viewModel.rolesState.collectAsStateWithLifecycle()
    val permissionsState by viewModel.permissionsState.collectAsStateWithLifecycle()
    val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val admissionsState by viewModel.admissionsState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val feeStructuresState by viewModel.feeStructuresState.collectAsStateWithLifecycle()
    val feeLedgersState by viewModel.feeLedgersState.collectAsStateWithLifecycle()
    val feeTransactionsState by viewModel.feeTransactionsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val bootstrapError by viewModel.bootstrapError.collectAsStateWithLifecycle()

    val examSubjectsState by examViewModel.subjectsState.collectAsStateWithLifecycle()
    val examinationsState by examViewModel.examinationsState.collectAsStateWithLifecycle()
    val examTimetablesState by examViewModel.timetablesState.collectAsStateWithLifecycle()
    val examRegistrationsState by examViewModel.registrationsState.collectAsStateWithLifecycle()
    val examMarksState by examViewModel.marksState.collectAsStateWithLifecycle()
    val examResultsState by examViewModel.resultsState.collectAsStateWithLifecycle()
    val examBusy by examViewModel.isBusy.collectAsStateWithLifecycle()
    val examFeedback by examViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val certificatesState by documentViewModel.certificatesState.collectAsStateWithLifecycle()
    val generatedDocumentsState by documentViewModel.generatedDocumentsState.collectAsStateWithLifecycle()
    val docBusy by documentViewModel.isBusy.collectAsStateWithLifecycle()
    val docFeedback by documentViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val attendanceState by attendanceViewModel.attendanceState.collectAsStateWithLifecycle()
    val clinicalPostingsState by attendanceViewModel.postingsState.collectAsStateWithLifecycle()
    val practicalAssessmentsState by attendanceViewModel.assessmentsState.collectAsStateWithLifecycle()
    val attBusy by attendanceViewModel.isBusy.collectAsStateWithLifecycle()
    val attFeedback by attendanceViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val currentUser = (userProfileState as? UiState.Success)?.data
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val activeSessionChip = sessions.firstOrNull { it.current }?.label
        ?.replace("-20", "–") ?: "No Session"

    var selectedTab by rememberSaveable { mutableStateOf(NexoraTab.HOME) }
    var showCreateUserDialog by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val bottomBarTabs = remember { NexoraTab.entries.filter { it.showInBottomBar } }

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(examFeedback) {
        examFeedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            examViewModel.clearFeedback()
        }
    }

    LaunchedEffect(docFeedback) {
        docFeedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            documentViewModel.clearFeedback()
        }
    }

    LaunchedEffect(attFeedback) {
        attFeedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            attendanceViewModel.clearFeedback()
        }
    }

    BackHandler(enabled = drawerState.isOpen || selectedTab != NexoraTab.HOME) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            selectedTab = NexoraTab.HOME
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NexoraLogoBadge(size = 40.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NEXORA ERP",
                                style = MaterialTheme.typography.titleSmall,
                                color = StitchPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentUser?.resolvedRole()?.displayName ?: "Authenticated",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(id = R.string.action_close)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "LIVE MODULES (PHASES 1–8)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    NexoraTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clickable {
                                    selectedTab = tab
                                    scope.launch { drawerState.close() }
                                },
                            color = if (active) StitchPrimary95 else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = null,
                                    tint = if (active) StitchPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = tab.headerTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) StitchPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "UPCOMING ROADMAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    listOf(
                        "Faculty & Library" to "Phase 9",
                        "Notices & Reports" to "Phase 10"
                    ).forEach { (title, phaseLabel) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            NexoraStatusBadge(
                                label = phaseLabel,
                                backgroundColor = StatusPendingBg,
                                contentColor = StatusPendingFg
                            )
                        }
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StitchPrimary)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("drawer_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Open navigation menu",
                                    tint = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.college_full_name),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StitchSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedTab.headerTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            NexoraStatusBadge(
                                label = activeSessionChip,
                                backgroundColor = StitchSecondary,
                                contentColor = Color.White,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(StitchPrimary30)
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            bottomBarTabs.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(id = tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(id = tab.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StitchPrimary,
                                        selectedTextColor = StitchPrimary,
                                        indicatorColor = StatusInfoBg,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            bottomBarTabs.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(id = tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(id = tab.labelRes)) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            when (selectedTab) {
                                NexoraTab.HOME -> SuperAdminDashboardTab(
                                    currentUser = currentUser,
                                    usersState = usersState,
                                    rolesState = rolesState,
                                    coursesState = coursesState,
                                    sessionsState = sessionsState,
                                    settingsState = settingsState,
                                    auditLogsState = auditLogsState,
                                    admissionsState = admissionsState,
                                    studentsState = studentsState,
                                    feeLedgersState = feeLedgersState,
                                    feeTransactionsState = feeTransactionsState,
                                    examinationsState = examinationsState,
                                    examRegistrationsState = examRegistrationsState,
                                    examResultsState = examResultsState,
                                    generatedDocumentsState = generatedDocumentsState,
                                    attendanceState = attendanceState,
                                    clinicalPostingsState = clinicalPostingsState,
                                    bootstrapError = bootstrapError,
                                    isBusy = isBusy,
                                    onRetryBootstrap = viewModel::bootstrapSession,
                                    onInitializeDefaults = viewModel::initializeInstitutionalDefaults,
                                    onSeedRbacDefaults = viewModel::seedRbacDefaults,
                                    onNavigateToTab = { selectedTab = it },
                                    onOpenCreateUser = {
                                        selectedTab = NexoraTab.USERS
                                        showCreateUserDialog = true
                                    }
                                )
                                NexoraTab.STUDENTS -> StudentsDirectoryTab(
                                    currentUser = currentUser,
                                    studentsState = studentsState,
                                    isBusy = isBusy,
                                    onOpenNewAdmission = { selectedTab = NexoraTab.ADMISSIONS },
                                    onUpdateStudentLifecycle = viewModel::updateStudentLifecycle
                                )
                                NexoraTab.FEES -> FeesTab(
                                    currentUser = currentUser,
                                    coursesState = coursesState,
                                    sessionsState = sessionsState,
                                    settingsState = settingsState,
                                    studentsState = studentsState,
                                    feeStructuresState = feeStructuresState,
                                    feeLedgersState = feeLedgersState,
                                    feeTransactionsState = feeTransactionsState,
                                    isBusy = isBusy,
                                    onSaveFeeStructure = viewModel::saveFeeStructure,
                                    onCreateLedger = viewModel::createStudentLedger,
                                    onRecordTransaction = viewModel::recordFeeTransaction
                                )
                                NexoraTab.EXAMS -> ExamsTab(
                                    currentUser = currentUser,
                                    coursesState = coursesState,
                                    sessionsState = sessionsState,
                                    studentsState = studentsState,
                                    feeLedgersState = feeLedgersState,
                                    subjectsState = examSubjectsState,
                                    examinationsState = examinationsState,
                                    timetablesState = examTimetablesState,
                                    registrationsState = examRegistrationsState,
                                    marksState = examMarksState,
                                    resultsState = examResultsState,
                                    isBusy = examBusy,
                                    onSaveSubject = examViewModel::saveSubject,
                                    onCreateExam = examViewModel::createExamination,
                                    onUpdateExamStatus = examViewModel::updateExamStatus,
                                    onAddTimetableEntry = examViewModel::addTimetableEntry,
                                    onRegisterExamForm = examViewModel::registerExamForm,
                                    onSaveMarksAndProcessResults = examViewModel::saveMarksAndProcessResults,
                                    onToggleResultPublished = examViewModel::toggleResultPublished
                                )
                                NexoraTab.ADMISSIONS -> AdmissionsTab(
                                    currentUser = currentUser,
                                    coursesState = coursesState,
                                    sessionsState = sessionsState,
                                    admissionsState = admissionsState,
                                    isBusy = isBusy,
                                    onSubmitAdmission = viewModel::submitAdmission,
                                    onReviewAdmission = viewModel::reviewAdmission,
                                    onToggleDocVerified = viewModel::toggleAdmissionDocVerified
                                )
                                NexoraTab.DOCUMENTS -> DocumentsTab(
                                    currentUser = currentUser,
                                    settingsState = settingsState,
                                    studentsState = studentsState,
                                    examinationsState = examinationsState,
                                    timetablesState = examTimetablesState,
                                    registrationsState = examRegistrationsState,
                                    marksState = examMarksState,
                                    resultsState = examResultsState,
                                    certificatesState = certificatesState,
                                    generatedDocumentsState = generatedDocumentsState,
                                    isBusy = docBusy,
                                    onIssueCertificate = documentViewModel::issueCertificate,
                                    onIssueDocument = documentViewModel::issueDocument,
                                    onRevokeDocument = documentViewModel::revokeDocument
                                )
                                NexoraTab.ATTENDANCE -> AttendanceClinicalTab(
                                    currentUser = currentUser,
                                    studentsState = studentsState,
                                    subjectsState = examSubjectsState,
                                    attendanceState = attendanceState,
                                    postingsState = clinicalPostingsState,
                                    assessmentsState = practicalAssessmentsState,
                                    isBusy = attBusy,
                                    onSaveAttendanceSession = attendanceViewModel::saveAttendanceSession,
                                    onCreatePosting = attendanceViewModel::createClinicalPosting,
                                    onUpdatePosting = attendanceViewModel::updateClinicalPosting,
                                    onRecordAssessment = attendanceViewModel::recordPracticalAssessment
                                )
                                NexoraTab.USERS -> UsersRbacTab(
                                    currentUser = currentUser,
                                    usersState = usersState,
                                    rolesState = rolesState,
                                    auditLogsState = auditLogsState,
                                    isBusy = isBusy,
                                    showCreateDialogExternal = showCreateUserDialog,
                                    onDismissCreateDialogExternal = { showCreateUserDialog = false },
                                    onOpenCreateDialog = { showCreateUserDialog = true },
                                    onPreProvisionUser = { loginId, name, email, role, status, perms, dept, phone, notes, done ->
                                        viewModel.preProvisionUser(
                                            loginId, name, email, role, status, perms, dept, phone, notes, done
                                        )
                                    },
                                    onUpdateUserRbac = { id, loginId, role, status, perms, dept, phone, notes, prev, done ->
                                        viewModel.updateUserRbac(
                                            id, loginId, role, status, perms, dept, phone, notes, prev, done
                                        )
                                    }
                                )
                                NexoraTab.ROLES -> RolesMatrixTab(
                                    currentUser = currentUser,
                                    usersState = usersState,
                                    rolesState = rolesState,
                                    permissionsState = permissionsState,
                                    isBusy = isBusy,
                                    onSeedRbacDefaults = viewModel::seedRbacDefaults,
                                    onUpdateRoleDefaults = { id, name, desc, perms, active, done ->
                                        viewModel.updateRoleDefaults(id, name, desc, perms, active, done)
                                    }
                                )
                                NexoraTab.COURSES -> CoursesConfigTab(
                                    currentUser = currentUser,
                                    coursesState = coursesState,
                                    sessionsState = sessionsState,
                                    isBusy = isBusy,
                                    onInitializeDefaults = viewModel::initializeInstitutionalDefaults,
                                    onSaveCourse = { id, name, desc, years, system, periods, active, done ->
                                        viewModel.saveCourse(id, name, desc, years, system, periods, active, done)
                                    }
                                )
                                NexoraTab.AUDIT -> AuditAndSettingsTab(
                                    currentUser = currentUser,
                                    settingsState = settingsState,
                                    auditLogsState = auditLogsState,
                                    isBusy = isBusy,
                                    onSaveSettings = { name, tagline, email, phone, address, affiliation, done ->
                                        viewModel.saveCollegeSettings(name, tagline, email, phone, address, affiliation, done)
                                    },
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
