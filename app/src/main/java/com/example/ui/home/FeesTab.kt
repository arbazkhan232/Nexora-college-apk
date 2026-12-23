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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.AcademicSession
import com.example.core.model.CollegeSettings
import com.example.core.model.CourseConfig
import com.example.core.model.FeeLedgerStatus
import com.example.core.model.FeeStructureConfig
import com.example.core.model.FeeTransactionRecord
import com.example.core.model.FeeTransactionType
import com.example.core.model.StudentFeeLedger
import com.example.core.model.StudentRecord
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.print.printFeeReceipt
import com.example.core.ui.components.NexoraEmptyState
import com.example.core.ui.components.NexoraErrorBanner
import com.example.core.ui.components.NexoraLoadingState
import com.example.core.ui.components.NexoraLogoBadge
import com.example.core.ui.components.NexoraOutlinedButton
import com.example.core.ui.components.NexoraPrimaryButton
import com.example.core.ui.components.NexoraSectionHeader
import com.example.core.ui.components.NexoraStatCard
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
import com.example.ui.theme.StitchWarning
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class FeesMode(val label: String) {
    LEDGER("Ledger"),
    RECEIPTS("Receipts"),
    STRUCTURES("Structures")
}

private enum class ReportWindow(val label: String) {
    ALL("All"),
    TODAY("Today"),
    THIS_MONTH("This Month")
}

private val feeHeadOptions = listOf(
    "Tuition Fee",
    "Admission Fee",
    "Development Fee",
    "Practical & Clinical Fee",
    "Library Fee",
    "Examination Fee",
    "Examination Centre Fee",
    "Late Fine",
    "Concession / Adjustment",
    "Other Charges"
)

private val paymentModeOptions = listOf(
    "UPI / QR",
    "NEFT / Bank",
    "Cash",
    "DD / Cheque"
)

@Composable
fun FeesTab(
    currentUser: UserAccount?,
    coursesState: UiState<List<CourseConfig>>,
    sessionsState: UiState<List<AcademicSession>>,
    settingsState: UiState<CollegeSettings?>,
    studentsState: UiState<List<StudentRecord>>,
    feeStructuresState: UiState<List<FeeStructureConfig>>,
    feeLedgersState: UiState<List<StudentFeeLedger>>,
    feeTransactionsState: UiState<List<FeeTransactionRecord>>,
    isBusy: Boolean,
    onSaveFeeStructure: (
        CourseConfig, String, Long, Long, Long, Long, Long, Long, Long, Long, Long, Long, () -> Unit
    ) -> Unit,
    onCreateLedger: (StudentRecord, Long, Long, Long, Long, () -> Unit) -> Unit,
    onRecordTransaction: (
        StudentFeeLedger, FeeTransactionType, String, Long, String, String, String, (FeeTransactionRecord) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val courses = (coursesState as? UiState.Success)?.data.orEmpty().filter { it.active }
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val settings = (settingsState as? UiState.Success)?.data
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val structures = (feeStructuresState as? UiState.Success)?.data.orEmpty()
    val ledgers = (feeLedgersState as? UiState.Success)?.data.orEmpty()
    val transactions = (feeTransactionsState as? UiState.Success)?.data.orEmpty()
    val activeSessionLabel = sessions.firstOrNull { it.current }?.label ?: "2026-2027"

    var mode by rememberSaveable { mutableStateOf(FeesMode.LEDGER) }
    var searchQuery by remember { mutableStateOf("") }
    var reportWindow by remember { mutableStateOf(ReportWindow.ALL) }

    var showCreateLedgerDialog by remember { mutableStateOf(false) }
    var showStructureDialog by remember { mutableStateOf(false) }
    var paymentTargetLedger by remember { mutableStateOf<StudentFeeLedger?>(null) }
    var adjustmentTargetLedger by remember { mutableStateOf<StudentFeeLedger?>(null) }
    var previewReceipt by remember { mutableStateOf<FeeTransactionRecord?>(null) }

    val nowCal = Calendar.getInstance()
    val totalCollected = transactions
        .filter { it.resolvedType() == FeeTransactionType.PAYMENT }
        .sumOf { it.amount }
    val collectedToday = transactions
        .filter { tx ->
            if (tx.resolvedType() != FeeTransactionType.PAYMENT) return@filter false
            val dt = tx.createdAt?.toDate() ?: return@filter false
            val c = Calendar.getInstance().apply { time = dt }
            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                c.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
        }.sumOf { it.amount }
    val collectedThisMonth = transactions
        .filter { tx ->
            if (tx.resolvedType() != FeeTransactionType.PAYMENT) return@filter false
            val dt = tx.createdAt?.toDate() ?: return@filter false
            val c = Calendar.getInstance().apply { time = dt }
            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH)
        }.sumOf { it.amount }
    val totalOutstanding = ledgers.sumOf { it.balanceDue }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeesMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) },
                            modifier = Modifier.testTag("fees_mode_${m.name.lowercase()}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("fees_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live KPI Summary Strip
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NexoraStatCard(
                        label = "Total Collected",
                        value = "₹${formatInr(totalCollected)}",
                        supportingText = "Today: ₹${formatInr(collectedToday)}",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = StitchSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    NexoraStatCard(
                        label = "Outstanding",
                        value = "₹${formatInr(totalOutstanding)}",
                        supportingText = "Month: ₹${formatInr(collectedThisMonth)}",
                        icon = Icons.Rounded.ReceiptLong,
                        accentColor = if (totalOutstanding > 0L) StitchWarning else StitchPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (mode) {
                FeesMode.LEDGER -> {
                    item {
                        NexoraSectionHeader(
                            title = "Student Fee Ledgers",
                            subtitle = "Concessions, scholarships, fines, payments & balances"
                        )
                    }
                    if (isSuperAdmin) {
                        item {
                            NexoraPrimaryButton(
                                text = "Initialize Student Fee Ledger",
                                leadingIcon = Icons.Rounded.Add,
                                onClick = { showCreateLedgerDialog = true },
                                modifier = Modifier.fillMaxWidth().testTag("create_ledger_button")
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search student name, ID, or course") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Close, "Clear") }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    when (feeLedgersState) {
                        is UiState.Loading -> item { NexoraLoadingState("Loading fee ledgers…") }
                        is UiState.Error -> item { NexoraErrorBanner(feeLedgersState.message) }
                        is UiState.Success -> {
                            val filtered = ledgers.filter { l ->
                                val q = searchQuery.trim().lowercase(Locale.ROOT)
                                q.isEmpty() || l.studentName.lowercase(Locale.ROOT).contains(q) ||
                                    l.studentId.lowercase(Locale.ROOT).contains(q) ||
                                    l.courseName.lowercase(Locale.ROOT).contains(q)
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    NexoraEmptyState(
                                        title = "No Fee Ledgers Yet",
                                        description = "Initialize a fee ledger for an enrolled student to record immutable payments and print receipts.",
                                        icon = Icons.Rounded.AccountBalanceWallet
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { ldg ->
                                    val (bg, fg) = when (ldg.resolvedStatus()) {
                                        FeeLedgerStatus.PAID -> StatusVerifiedBg to StatusVerifiedFg
                                        FeeLedgerStatus.PARTIAL -> StatusPendingBg to StatusPendingFg
                                        FeeLedgerStatus.UNPAID -> StatusErrorBg to StatusErrorFg
                                    }
                                    Card(
                                        modifier = Modifier.fillMaxWidth().testTag("ledger_card_${ldg.id}"),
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
                                                Text(ldg.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                                NexoraStatusBadge(ldg.resolvedStatus().displayName, bg, fg)
                                            }
                                            Text("${ldg.studentId} · ${ldg.courseCode.replace('_', ' ')} (${ldg.periodLabel})", style = NexoraMonoBody, color = StitchPrimary)
                                            Spacer(Modifier.height(8.dp))
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Net: ₹${formatInr(ldg.netPayable)}", style = MaterialTheme.typography.bodySmall)
                                                Text("Paid: ₹${formatInr(ldg.totalPaid)}", style = MaterialTheme.typography.bodySmall, color = StatusVerifiedFg)
                                                Text("Due: ₹${formatInr(ldg.balanceDue)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (ldg.balanceDue > 0) StatusErrorFg else StatusVerifiedFg)
                                            }
                                            if (ldg.concessionAmount > 0 || ldg.scholarshipAmount > 0 || ldg.lateFineAmount > 0) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    "Conc: ₹${formatInr(ldg.concessionAmount)} · Schol: ₹${formatInr(ldg.scholarshipAmount)} · Fines: ₹${formatInr(ldg.lateFineAmount)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isSuperAdmin) {
                                                Spacer(Modifier.height(10.dp))
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(Modifier.height(8.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    NexoraPrimaryButton(
                                                        text = "Collect",
                                                        enabled = !isBusy && ldg.balanceDue > 0L,
                                                        leadingIcon = Icons.Rounded.ReceiptLong,
                                                        onClick = { paymentTargetLedger = ldg },
                                                        modifier = Modifier.weight(1f).testTag("collect_fee_${ldg.id}")
                                                    )
                                                    NexoraOutlinedButton(
                                                        text = "Adjust",
                                                        enabled = !isBusy,
                                                        leadingIcon = Icons.Rounded.Tune,
                                                        onClick = { adjustmentTargetLedger = ldg },
                                                        modifier = Modifier.weight(1f).testTag("adjust_fee_${ldg.id}")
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

                FeesMode.RECEIPTS -> {
                    item {
                        NexoraSectionHeader(
                            title = "Immutable Receipts & Reports",
                            subtitle = "Payment records cannot be modified or deleted; corrections use adjustments"
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            ReportWindow.entries.forEach { w ->
                                FilterChip(
                                    selected = reportWindow == w,
                                    onClick = { reportWindow = w },
                                    label = { Text(w.label) }
                                )
                            }
                        }
                    }
                    when (feeTransactionsState) {
                        is UiState.Loading -> item { NexoraLoadingState("Loading receipts…") }
                        is UiState.Error -> item { NexoraErrorBanner(feeTransactionsState.message) }
                        is UiState.Success -> {
                            val filteredTx = transactions.filter { tx ->
                                val dt = tx.createdAt?.toDate()
                                when (reportWindow) {
                                    ReportWindow.ALL -> true
                                    ReportWindow.TODAY -> {
                                        if (dt == null) true else {
                                            val c = Calendar.getInstance().apply { time = dt }
                                            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                                                c.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
                                        }
                                    }
                                    ReportWindow.THIS_MONTH -> {
                                        if (dt == null) true else {
                                            val c = Calendar.getInstance().apply { time = dt }
                                            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                                                c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH)
                                        }
                                    }
                                }
                            }
                            if (filteredTx.isEmpty()) {
                                item {
                                    NexoraEmptyState(
                                        title = "No Transactions Recorded",
                                        description = "Record a payment or adjustment on a student ledger to generate a unique printable receipt.",
                                        icon = Icons.Rounded.ReceiptLong
                                    )
                                }
                            } else {
                                items(filteredTx, key = { it.id }) { tx ->
                                    val (bg, fg) = when (tx.resolvedType()) {
                                        FeeTransactionType.PAYMENT -> StatusVerifiedBg to StatusVerifiedFg
                                        FeeTransactionType.ADJUSTMENT_CREDIT -> StatusInfoBg to StatusInfoFg
                                        FeeTransactionType.ADJUSTMENT_DEBIT -> StatusPendingBg to StatusPendingFg
                                    }
                                    Card(
                                        modifier = Modifier.fillMaxWidth().testTag("tx_card_${tx.id}"),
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
                                                Text(tx.receiptNumber, style = NexoraMonoBody, color = StitchPrimary, fontWeight = FontWeight.Bold)
                                                NexoraStatusBadge(tx.resolvedType().displayName, bg, fg)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(tx.studentName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                Text("₹${formatInr(tx.amount)}", style = NexoraMonoBody, fontWeight = FontWeight.Bold, color = StitchPrimary)
                                            }
                                            Text("${tx.feeHead} · ${tx.paymentMode} · Bal after: ₹${formatInr(tx.balanceAfter)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.height(8.dp))
                                            NexoraOutlinedButton(
                                                text = "View & Print Receipt",
                                                leadingIcon = Icons.Rounded.Print,
                                                onClick = { previewReceipt = tx },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FeesMode.STRUCTURES -> {
                    item {
                        NexoraSectionHeader(
                            title = "Course Fee Structures",
                            subtitle = "Configure official ANM, GNM (year-wise) & B.Sc Nursing (semester-wise) heads"
                        )
                    }
                    if (isSuperAdmin) {
                        item {
                            NexoraPrimaryButton(
                                text = "Configure Fee Structure",
                                leadingIcon = Icons.Rounded.Add,
                                enabled = courses.isNotEmpty(),
                                onClick = { showStructureDialog = true },
                                modifier = Modifier.fillMaxWidth().testTag("configure_structure_button")
                            )
                        }
                    }
                    when (feeStructuresState) {
                        is UiState.Loading -> item { NexoraLoadingState("Loading fee structures…") }
                        is UiState.Error -> item { NexoraErrorBanner(feeStructuresState.message) }
                        is UiState.Success -> {
                            if (structures.isEmpty()) {
                                item {
                                    NexoraEmptyState(
                                        title = "No Fee Structures Configured",
                                        description = "No sample amounts are preloaded. Tap above to define your college's official fee heads.",
                                        icon = Icons.Rounded.Tune
                                    )
                                }
                            } else {
                                items(structures, key = { it.id }) { fs ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${fs.courseCode.replace('_', ' ')} — ${fs.periodLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("₹${formatInr(fs.totalAmount)}", style = NexoraMonoBody, color = StitchPrimary, fontWeight = FontWeight.Bold)
                                            }
                                            Text("Session ${fs.academicSession} · ${fs.installmentCount} installment(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                "Adm ₹${fs.admissionFee} · Tuition ₹${fs.tuitionFee} · Dev ₹${fs.developmentFee} · Practical ₹${fs.practicalFee} · Lib ₹${fs.libraryFee} · Exam ₹${fs.examFee} · Centre ₹${fs.examCentreFee} · Other ₹${fs.otherCharges}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showStructureDialog && isSuperAdmin) {
        FeeStructureDialog(
            courses = courses,
            academicSession = activeSessionLabel,
            isBusy = isBusy,
            onDismiss = { showStructureDialog = false },
            onSave = { course, period, adm, tut, dev, prac, lib, ex, ctr, oth, inst ->
                onSaveFeeStructure(course, activeSessionLabel, period, adm, tut, dev, prac, lib, ex, ctr, oth, inst) {
                    showStructureDialog = false
                }
            }
        )
    }

    if (showCreateLedgerDialog && isSuperAdmin) {
        CreateLedgerDialog(
            students = students,
            structures = structures,
            isBusy = isBusy,
            onDismiss = { showCreateLedgerDialog = false },
            onSave = { stu, assessed, conc, schol, inst ->
                onCreateLedger(stu, assessed, conc, schol, inst) { showCreateLedgerDialog = false }
            }
        )
    }

    paymentTargetLedger?.let { ldg ->
        RecordTransactionDialog(
            ledger = ldg,
            isAdjustment = false,
            isBusy = isBusy,
            onDismiss = { paymentTargetLedger = null },
            onSubmit = { type, head, amount, modeStr, ref, notes ->
                onRecordTransaction(ldg, type, head, amount, modeStr, ref, notes) { receipt ->
                    paymentTargetLedger = null
                    previewReceipt = receipt
                }
            }
        )
    }

    adjustmentTargetLedger?.let { ldg ->
        RecordTransactionDialog(
            ledger = ldg,
            isAdjustment = true,
            isBusy = isBusy,
            onDismiss = { adjustmentTargetLedger = null },
            onSubmit = { type, head, amount, modeStr, ref, notes ->
                onRecordTransaction(ldg, type, head, amount, modeStr, ref, notes) { receipt ->
                    adjustmentTargetLedger = null
                    previewReceipt = receipt
                }
            }
        )
    }

    previewReceipt?.let { tx ->
        PrintableFeeReceiptDialog(
            transaction = tx,
            settings = settings,
            onDismiss = { previewReceipt = null },
            onPrintPdf = { printFeeReceipt(context, tx, settings) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeeStructureDialog(
    courses: List<CourseConfig>,
    academicSession: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (CourseConfig, Long, Long, Long, Long, Long, Long, Long, Long, Long, Long) -> Unit
) {
    var selectedCourse by remember { mutableStateOf(courses.first()) }
    var period by remember { mutableLongStateOf(1L) }
    var expanded by remember { mutableStateOf(false) }
    var adm by remember { mutableStateOf("0") }
    var tut by remember { mutableStateOf("0") }
    var dev by remember { mutableStateOf("0") }
    var prac by remember { mutableStateOf("0") }
    var lib by remember { mutableStateOf("0") }
    var ex by remember { mutableStateOf("0") }
    var ctr by remember { mutableStateOf("0") }
    var oth by remember { mutableStateOf("0") }
    var inst by remember { mutableStateOf("1") }

    val total = listOf(adm, tut, dev, prac, lib, ex, ctr, oth).sumOf { it.toLongOrNull() ?: 0L }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Fee Structure") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Session: $academicSession", style = MaterialTheme.typography.labelMedium, color = StitchPrimary)
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedCourse.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Course") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        courses.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                selectedCourse = c; period = 1L; expanded = false
                            })
                        }
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1L..selectedCourse.totalPeriods).forEach { p ->
                        FilterChip(selected = period == p, onClick = { period = p }, label = { Text("${selectedCourse.resolvedExamSystem().unitLabel} $p") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(adm, { adm = it.filter(Char::isDigit) }, label = { Text("Admission") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(tut, { tut = it.filter(Char::isDigit) }, label = { Text("Tuition") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dev, { dev = it.filter(Char::isDigit) }, label = { Text("Development") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(prac, { prac = it.filter(Char::isDigit) }, label = { Text("Practical") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(lib, { lib = it.filter(Char::isDigit) }, label = { Text("Library") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(ex, { ex = it.filter(Char::isDigit) }, label = { Text("Exam Fee") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(ctr, { ctr = it.filter(Char::isDigit) }, label = { Text("Centre Fee") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(oth, { oth = it.filter(Char::isDigit) }, label = { Text("Other") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(inst, { inst = it.filter(Char::isDigit) }, label = { Text("Installments (1–12)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Total: ₹${formatInr(total)}", style = NexoraMonoBody, color = StitchPrimary, fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Save Structure",
                loading = isBusy,
                onClick = {
                    onSave(
                        selectedCourse, period,
                        adm.toLongOrNull() ?: 0L, tut.toLongOrNull() ?: 0L,
                        dev.toLongOrNull() ?: 0L, prac.toLongOrNull() ?: 0L,
                        lib.toLongOrNull() ?: 0L, ex.toLongOrNull() ?: 0L,
                        ctr.toLongOrNull() ?: 0L, oth.toLongOrNull() ?: 0L,
                        (inst.toLongOrNull() ?: 1L).coerceIn(1L, 12L)
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateLedgerDialog(
    students: List<StudentRecord>,
    structures: List<FeeStructureConfig>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (StudentRecord, Long, Long, Long, Long) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var assessed by remember { mutableStateOf(selectedStudent?.initialNetFee?.toString() ?: "0") }
    var concession by remember { mutableStateOf("0") }
    var scholarship by remember { mutableStateOf("0") }
    var installments by remember { mutableStateOf(selectedStudent?.installmentCount?.toString() ?: "1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Initialize Student Fee Ledger") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (students.isEmpty()) {
                    Text("Approve at least one student in Phase 4 Admissions before creating a fee ledger.", style = MaterialTheme.typography.bodySmall)
                } else {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = selectedStudent?.let { "${it.fullName} (${it.studentId})" } ?: "Select student",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Student") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            students.forEach { stu ->
                                DropdownMenuItem(
                                    text = { Text("${stu.fullName} — ${stu.courseCode.replace('_', ' ')} ${stu.currentPeriodLabel}") },
                                    onClick = {
                                        selectedStudent = stu
                                        val matching = structures.firstOrNull {
                                            it.courseId == stu.courseId && it.periodLabel == stu.currentPeriodLabel
                                        }
                                        assessed = (matching?.totalAmount ?: stu.initialNetFee).toString()
                                        installments = (matching?.installmentCount ?: stu.installmentCount).toString()
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(assessed, { assessed = it.filter(Char::isDigit) }, label = { Text("Total Assessed Fee (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(concession, { concession = it.filter(Char::isDigit) }, label = { Text("Concession (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(scholarship, { scholarship = it.filter(Char::isDigit) }, label = { Text("Scholarship (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(installments, { installments = it.filter(Char::isDigit) }, label = { Text("Installments (1–12)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            if (selectedStudent != null) {
                NexoraPrimaryButton(
                    text = "Create Ledger",
                    loading = isBusy,
                    onClick = {
                        onSave(
                            selectedStudent!!,
                            assessed.toLongOrNull() ?: 0L,
                            concession.toLongOrNull() ?: 0L,
                            scholarship.toLongOrNull() ?: 0L,
                            (installments.toLongOrNull() ?: 1L).coerceIn(1L, 12L)
                        )
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordTransactionDialog(
    ledger: StudentFeeLedger,
    isAdjustment: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (FeeTransactionType, String, Long, String, String, String) -> Unit
) {
    var txType by remember {
        mutableStateOf(if (isAdjustment) FeeTransactionType.ADJUSTMENT_CREDIT else FeeTransactionType.PAYMENT)
    }
    var feeHead by remember { mutableStateOf(if (isAdjustment) "Concession / Adjustment" else "Tuition Fee") }
    var headExpanded by remember { mutableStateOf(false) }
    var modeStr by remember { mutableStateOf(if (isAdjustment) "Adjustment" else "UPI / QR") }
    var modeExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var refNo by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAdjustment) "Traceable Fee Adjustment" else "Record Fee Payment") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${ledger.studentName} · ${ledger.studentId}\nBalance Due: ₹${formatInr(ledger.balanceDue)}", style = NexoraMonoBody, color = StitchPrimary)
                if (isAdjustment) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = txType == FeeTransactionType.ADJUSTMENT_CREDIT,
                            onClick = { txType = FeeTransactionType.ADJUSTMENT_CREDIT },
                            label = { Text("Credit (-)") }
                        )
                        FilterChip(
                            selected = txType == FeeTransactionType.ADJUSTMENT_DEBIT,
                            onClick = { txType = FeeTransactionType.ADJUSTMENT_DEBIT },
                            label = { Text("Fine / Debit (+)") }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Amount (₹) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )
                ExposedDropdownMenuBox(expanded = headExpanded, onExpandedChange = { headExpanded = it }) {
                    OutlinedTextField(
                        value = feeHead,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Fee Head") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(headExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = headExpanded, onDismissRequest = { headExpanded = false }) {
                        feeHeadOptions.forEach { h ->
                            DropdownMenuItem(text = { Text(h) }, onClick = { feeHead = h; headExpanded = false })
                        }
                    }
                }
                if (!isAdjustment) {
                    ExposedDropdownMenuBox(expanded = modeExpanded, onExpandedChange = { modeExpanded = it }) {
                        OutlinedTextField(
                            value = modeStr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Payment Mode") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(modeExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = modeExpanded, onDismissRequest = { modeExpanded = false }) {
                            paymentModeOptions.forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = { modeStr = m; modeExpanded = false })
                            }
                        }
                    }
                }
                OutlinedTextField(refNo, { refNo = it }, label = { Text("Reference / UTR No. (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes / Reason") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val amt = amountText.toLongOrNull() ?: 0L
            NexoraPrimaryButton(
                text = if (isAdjustment) "Post Adjustment" else "Record & Print",
                loading = isBusy,
                enabled = amt > 0L,
                onClick = { onSubmit(txType, feeHead, amt, modeStr, refNo, notes) },
                modifier = Modifier.testTag("confirm_tx_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
private fun PrintableFeeReceiptDialog(
    transaction: FeeTransactionRecord,
    settings: CollegeSettings?,
    onDismiss: () -> Unit,
    onPrintPdf: () -> Unit
) {
    val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        .format(transaction.createdAt?.toDate() ?: Date())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            // Exact Stitch printable_fee_receipt_fe2aa8d1.html native preview
            Surface(
                color = Color.White,
                border = BorderStroke(1.5.dp, StitchPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            NexoraLogoBadge(size = 38.dp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    settings?.collegeName ?: "NEXORA COLLEGE OF NURSING",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StitchPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    settings?.campusAddress?.ifBlank { "Address not configured" } ?: "Address not configured",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            NexoraStatusBadge(transaction.resolvedType().displayName, StitchPrimary, Color.White)
                            Spacer(Modifier.height(4.dp))
                            Text("#${transaction.receiptNumber}", style = NexoraMonoBody, color = StitchPrimary)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Student: ${transaction.studentName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("ID: ${transaction.studentId} · Date: $dateStr", style = MaterialTheme.typography.labelSmall)
                            Text("Course: ${transaction.courseName} — ${transaction.periodLabel}", style = MaterialTheme.typography.bodySmall)
                            if (transaction.referenceNumber.isNotBlank()) {
                                Text("Ref: ${transaction.referenceNumber}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Surface(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Fee Head", style = MaterialTheme.typography.labelMedium)
                                Text("Amount (₹)", style = MaterialTheme.typography.labelMedium)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(transaction.feeHead, style = MaterialTheme.typography.bodySmall)
                                Text("${formatInr(transaction.amount)}.00", style = NexoraMonoBody)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Surface(color = StatusInfoBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total (${transaction.paymentMode})", style = MaterialTheme.typography.labelLarge, color = StitchPrimary)
                                    Text("₹${formatInr(transaction.amount)}.00", style = NexoraMonoBody, color = StitchPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Text(
                        "Balance Remaining: ₹${formatInr(transaction.balanceAfter)}.00",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusVerifiedFg,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "System-generated immutable receipt • Valid with authorized seal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Print / Save PDF",
                leadingIcon = Icons.Rounded.Print,
                onClick = onPrintPdf,
                modifier = Modifier.testTag("print_receipt_pdf_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
        }
    )
}

private fun formatInr(amount: Long): String = String.format(Locale.getDefault(), "%,d", amount)
