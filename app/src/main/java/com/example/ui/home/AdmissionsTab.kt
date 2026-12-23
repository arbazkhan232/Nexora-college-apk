package com.example.ui.home

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import com.example.core.model.AcademicSession
import com.example.core.model.AdmissionApplication
import com.example.core.model.AdmissionDocType
import com.example.core.model.AdmissionStatus
import com.example.core.model.CourseConfig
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
import com.example.ui.theme.StitchOnSecondaryContainer
import com.example.ui.theme.StitchPrimary
import com.example.ui.theme.StitchPrimaryContainer
import com.example.ui.theme.StitchSecondaryContainer
import com.example.ui.theme.StitchSuccess
import com.example.ui.theme.StitchSurfaceContainerLow

private enum class AdmissionsMode(val label: String) {
    WIZARD("6-Step Form"),
    APPLICATIONS("Applications")
}

private val stepLabels = listOf("1. Bio", "2. Acad", "3. Course", "4. Docs", "5. Fees", "6. Review")
private val qualificationOptions = listOf(
    "10+2 (PCB / Science)",
    "10+2 (Arts / Commerce - ANM/GNM)",
    "10th Standard"
)
private val genderOptions = listOf("Female", "Male", "Other")
private val bloodGroups = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdmissionsTab(
    currentUser: UserAccount?,
    coursesState: UiState<List<CourseConfig>>,
    sessionsState: UiState<List<AcademicSession>>,
    admissionsState: UiState<List<AdmissionApplication>>,
    isBusy: Boolean,
    onSubmitAdmission: (
        admissionNumber: String,
        registrationNumber: String,
        studentId: String,
        fullName: String,
        fatherName: String,
        motherName: String,
        dateOfBirth: String,
        gender: String,
        bloodGroup: String,
        mobile: String,
        aadhaarLast4: String,
        permanentAddress: String,
        previousQualification: String,
        tenthBoard: String,
        tenthYear: String,
        tenthMarks: String,
        twelfthBoard: String,
        twelfthYear: String,
        twelfthMarks: String,
        previousInstitution: String,
        course: CourseConfig,
        academicSession: String,
        entryPeriod: Long,
        verifiedDocCodes: List<String>,
        attachedDocNames: List<String>,
        admissionFee: Long,
        tuitionFee: Long,
        practicalFee: Long,
        examCentreFee: Long,
        concessionAmount: Long,
        installmentCount: Long,
        approveImmediately: Boolean,
        onComplete: () -> Unit
    ) -> Unit,
    onReviewAdmission: (AdmissionApplication, Boolean, String, () -> Unit) -> Unit,
    onToggleDocVerified: (AdmissionApplication, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val courses = (coursesState as? UiState.Success)?.data.orEmpty().filter { it.active }
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val admissions = (admissionsState as? UiState.Success)?.data.orEmpty()
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR).toLong() }
    val activeSessionLabel = sessions.firstOrNull { it.current }?.label ?: "$currentYear-${currentYear + 1}"
    val sessionYear = sessions.firstOrNull { it.current }?.startYear ?: currentYear

    var mode by rememberSaveable { mutableStateOf(AdmissionsMode.WIZARD) }
    var currentStep by rememberSaveable { mutableIntStateOf(1) }

    // Step 1: Personal (empty by default — zero sample data)
    var fullName by rememberSaveable { mutableStateOf("") }
    var fatherName by rememberSaveable { mutableStateOf("") }
    var motherName by rememberSaveable { mutableStateOf("") }
    var dob by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("") }
    var bloodGroup by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }
    var aadhaarLast4 by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }

    // Step 2: Academic
    var prevQualification by rememberSaveable { mutableStateOf(qualificationOptions.first()) }
    var tenthBoard by rememberSaveable { mutableStateOf("") }
    var tenthYear by rememberSaveable { mutableStateOf("") }
    var tenthMarks by rememberSaveable { mutableStateOf("") }
    var twelfthBoard by rememberSaveable { mutableStateOf("") }
    var twelfthYear by rememberSaveable { mutableStateOf("") }
    var twelfthMarks by rememberSaveable { mutableStateOf("") }
    var previousInstitution by rememberSaveable { mutableStateOf("") }

    // Step 3: Course & IDs
    var admissionNumber by rememberSaveable { mutableStateOf("") }
    var registrationNumber by rememberSaveable { mutableStateOf("") }
    var studentId by rememberSaveable { mutableStateOf("") }
    var selectedCourseId by rememberSaveable { mutableStateOf("") }
    var entryPeriod by rememberSaveable { mutableLongStateOf(1L) }

    // Step 4: Documents (zero-permission photo & document pickers)
    val verifiedDocCodes = remember { mutableStateListOf<String>() }
    val attachedDocNames = remember { mutableStateListOf<String>() }

    // Step 5: Fee Configuration (honest zeros until admin enters actual figures)
    var admissionFeeText by rememberSaveable { mutableStateOf("0") }
    var tuitionFeeText by rememberSaveable { mutableStateOf("0") }
    var practicalFeeText by rememberSaveable { mutableStateOf("0") }
    var examCentreFeeText by rememberSaveable { mutableStateOf("0") }
    var concessionText by rememberSaveable { mutableStateOf("0") }
    var installmentText by rememberSaveable { mutableStateOf("1") }

    // Step 6: Approval toggle
    var approveImmediately by rememberSaveable { mutableStateOf(true) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "student_photo.jpg"
            val entry = "Photo: $fileName"
            if (!attachedDocNames.contains(entry)) attachedDocNames.add(entry)
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "document.pdf"
            val entry = "Doc: $fileName"
            if (!attachedDocNames.contains(entry)) attachedDocNames.add(entry)
        }
    }

    fun resetForm() {
        currentStep = 1
        fullName = ""; fatherName = ""; motherName = ""; dob = ""; gender = ""
        bloodGroup = ""; mobile = ""; aadhaarLast4 = ""; address = ""
        prevQualification = qualificationOptions.first()
        tenthBoard = ""; tenthYear = ""; tenthMarks = ""
        twelfthBoard = ""; twelfthYear = ""; twelfthMarks = ""; previousInstitution = ""
        admissionNumber = ""; registrationNumber = ""; studentId = ""
        entryPeriod = 1L
        verifiedDocCodes.clear(); attachedDocNames.clear()
        admissionFeeText = "0"; tuitionFeeText = "0"; practicalFeeText = "0"
        examCentreFeeText = "0"; concessionText = "0"; installmentText = "1"
        approveImmediately = true
        validationMessage = null
    }

    fun generateNextIds() {
        val nextNum = admissions.size + 1
        val padded = nextNum.toString().padStart(3, '0')
        if (admissionNumber.isBlank()) admissionNumber = "NX-ADM-$sessionYear-$padded"
        if (studentId.isBlank()) studentId = "NX-STU-$sessionYear-$padded"
    }

    val admissionFee = admissionFeeText.toLongOrNull() ?: 0L
    val tuitionFee = tuitionFeeText.toLongOrNull() ?: 0L
    val practicalFee = practicalFeeText.toLongOrNull() ?: 0L
    val examCentreFee = examCentreFeeText.toLongOrNull() ?: 0L
    val concession = concessionText.toLongOrNull() ?: 0L
    val grossFee = admissionFee + tuitionFee + practicalFee + examCentreFee
    val netPayable = (grossFee - concession).coerceAtLeast(0L)
    val installments = (installmentText.toLongOrNull() ?: 1L).coerceIn(1L, 12L)

    val mandatoryValidationError: String? = when {
        fullName.trim().length < 2 -> "Enter student full name in Step 1."
        fatherName.trim().isEmpty() || motherName.trim().isEmpty() -> "Enter Father's and Mother's names in Step 1."
        dob.trim().length < 4 -> "Enter date of birth in Step 1."
        gender.isBlank() -> "Select gender in Step 1."
        mobile.trim().length < 6 -> "Enter valid mobile number in Step 1."
        address.trim().length < 3 -> "Enter permanent address in Step 1."
        previousInstitution.trim().length < 2 -> "Enter previous school/college in Step 2."
        admissionNumber.trim().length < 2 -> "Enter or generate Admission No in Step 3."
        studentId.trim().length < 3 -> "Enter or generate Student ID in Step 3."
        selectedCourse == null -> "Select a nursing course in Step 3."
        else -> null
    }

    fun submitCurrentAdmission() {
        val c = selectedCourse
        val err = mandatoryValidationError
        if (err != null || c == null) {
            validationMessage = err ?: "Select a nursing course in Step 3."
            return
        }
        validationMessage = null
        onSubmitAdmission(
            admissionNumber, registrationNumber, studentId,
            fullName, fatherName, motherName, dob, gender, bloodGroup,
            mobile, aadhaarLast4, address,
            prevQualification, tenthBoard, tenthYear, tenthMarks,
            twelfthBoard, twelfthYear, twelfthMarks, previousInstitution,
            c, activeSessionLabel, entryPeriod,
            verifiedDocCodes.toList(), attachedDocNames.toList(),
            admissionFee, tuitionFee, practicalFee, examCentreFee,
            concession, installments, approveImmediately
        ) {
            resetForm()
            mode = AdmissionsMode.APPLICATIONS
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Mode Switcher Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mode == AdmissionsMode.WIZARD,
                        onClick = { mode = AdmissionsMode.WIZARD },
                        label = { Text(AdmissionsMode.WIZARD.label) },
                        leadingIcon = { Icon(Icons.Rounded.PersonAdd, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("admissions_mode_wizard")
                    )
                    FilterChip(
                        selected = mode == AdmissionsMode.APPLICATIONS,
                        onClick = { mode = AdmissionsMode.APPLICATIONS },
                        label = { Text("${AdmissionsMode.APPLICATIONS.label} (${admissions.size})") },
                        leadingIcon = { Icon(Icons.Rounded.HowToReg, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("admissions_mode_list")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        if (mode == AdmissionsMode.WIZARD) {
            if (!isSuperAdmin) {
                Box(modifier = Modifier.padding(16.dp)) {
                    NexoraEmptyState(
                        title = "Admission Entry Restricted",
                        description = "Only Super Admin can submit and approve admissions in this build. Switch to Applications to view your submitted records.",
                        icon = Icons.Rounded.Info
                    )
                }
            } else if (courses.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    NexoraEmptyState(
                        title = "Initialize Courses First",
                        description = "Go to Home and tap 'Initialize College Defaults' so ANM, GNM, and B.Sc Nursing are available for admission.",
                        icon = Icons.Rounded.Info
                    )
                }
            } else {
                // Stitch 6-Step Interactive Stepper Header
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "NEXORA COLLEGE OF NURSING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StitchPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "New Student Admission",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            NexoraStatusBadge(
                                label = "Step $currentStep / 6",
                                backgroundColor = StatusInfoBg,
                                contentColor = StatusInfoFg
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            stepLabels.forEachIndexed { idx, label ->
                                val stepNum = idx + 1
                                val active = stepNum == currentStep
                                val completed = stepNum < currentStep
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            validationMessage = null
                                            currentStep = stepNum
                                        }
                                        .testTag("adm_step_pill_$stepNum"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = when {
                                            active -> StitchPrimary
                                            completed -> StitchSecondaryContainer
                                            else -> StitchSurfaceContainerLow
                                        },
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                active -> Color.White
                                                completed -> StitchOnSecondaryContainer
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Wizard Step Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!validationMessage.isNullOrBlank()) {
                        NexoraErrorBanner(message = validationMessage!!)
                    }

                    when (currentStep) {
                        1 -> StepCard(title = "Step 1: Personal Information") {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Student Full Name *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("adm_full_name")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = fatherName,
                                    onValueChange = { fatherName = it },
                                    label = { Text("Father's Name *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("adm_father_name")
                                )
                                OutlinedTextField(
                                    value = motherName,
                                    onValueChange = { motherName = it },
                                    label = { Text("Mother's Name *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("adm_mother_name")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = dob,
                                    onValueChange = { dob = it },
                                    label = { Text("DOB *") },
                                    placeholder = { Text("YYYY-MM-DD") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("adm_dob")
                                )
                                OutlinedTextField(
                                    value = mobile,
                                    onValueChange = { mobile = it },
                                    label = { Text("Mobile Number *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("adm_mobile")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                var genderExpanded by remember { mutableStateOf(false) }
                                ExposedDropdownMenuBox(
                                    expanded = genderExpanded,
                                    onExpandedChange = { genderExpanded = it },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = gender,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Gender *") },
                                        placeholder = { Text("Select") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(genderExpanded) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                            .testTag("adm_gender")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = genderExpanded,
                                        onDismissRequest = { genderExpanded = false }
                                    ) {
                                        genderOptions.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option) },
                                                onClick = { gender = option; genderExpanded = false }
                                            )
                                        }
                                    }
                                }
                                var bloodExpanded by remember { mutableStateOf(false) }
                                ExposedDropdownMenuBox(
                                    expanded = bloodExpanded,
                                    onExpandedChange = { bloodExpanded = it },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = bloodGroup,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Blood Group") },
                                        placeholder = { Text("Optional") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bloodExpanded) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                            .testTag("adm_blood_group")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = bloodExpanded,
                                        onDismissRequest = { bloodExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Not specified") },
                                            onClick = { bloodGroup = ""; bloodExpanded = false }
                                        )
                                        bloodGroups.forEach { bg ->
                                            DropdownMenuItem(
                                                text = { Text(bg) },
                                                onClick = { bloodGroup = bg; bloodExpanded = false }
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = aadhaarLast4,
                                onValueChange = { aadhaarLast4 = it.filter(Char::isDigit).take(4) },
                                label = { Text("Aadhaar (Optional)") },
                                placeholder = { Text("Last 4 digits only") },
                                supportingText = { Text("Stored masked (last 4 digits only) for privacy.") },
                                textStyle = NexoraMonoBody,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("adm_aadhaar_last4")
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text("Permanent Address *") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("adm_address")
                            )
                        }

                        2 -> StepCard(title = "Step 2: Academic Information") {
                            var qualExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = qualExpanded,
                                onExpandedChange = { qualExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = prevQualification,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Previous Qualification *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(qualExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = qualExpanded,
                                    onDismissRequest = { qualExpanded = false }
                                ) {
                                    qualificationOptions.forEach { q ->
                                        DropdownMenuItem(
                                            text = { Text(q) },
                                            onClick = { prevQualification = q; qualExpanded = false }
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("10th Board Details", style = MaterialTheme.typography.labelLarge, color = StitchPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(tenthBoard, { tenthBoard = it }, label = { Text("Board") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(tenthYear, { tenthYear = it.filter(Char::isDigit).take(4) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                        OutlinedTextField(tenthMarks, { tenthMarks = it }, label = { Text("%") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("12th Board Details (Where Applicable)", style = MaterialTheme.typography.labelLarge, color = StitchPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(twelfthBoard, { twelfthBoard = it }, label = { Text("Board") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(twelfthYear, { twelfthYear = it.filter(Char::isDigit).take(4) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                        OutlinedTextField(twelfthMarks, { twelfthMarks = it }, label = { Text("%") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = previousInstitution,
                                onValueChange = { previousInstitution = it },
                                label = { Text("Previous School / College *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("adm_prev_school")
                            )
                        }

                        3 -> StepCard(title = "Step 3: Admission Information") {
                            NexoraOutlinedButton(
                                text = "Generate Sequential IDs",
                                onClick = ::generateNextIds,
                                leadingIcon = Icons.Rounded.Verified,
                                modifier = Modifier.fillMaxWidth().testTag("adm_auto_id_button")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = admissionNumber,
                                    onValueChange = { admissionNumber = it },
                                    label = { Text("Admission No *") },
                                    textStyle = NexoraMonoBody,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("adm_number_input")
                                )
                                OutlinedTextField(
                                    value = studentId,
                                    onValueChange = { studentId = it },
                                    label = { Text("Student ID *") },
                                    textStyle = NexoraMonoBody,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("adm_student_id_input")
                                )
                            }
                            OutlinedTextField(
                                value = registrationNumber,
                                onValueChange = { registrationNumber = it },
                                label = { Text("Registration No") },
                                textStyle = NexoraMonoBody,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            var courseExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = courseExpanded,
                                onExpandedChange = { courseExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedCourse?.let { "${it.name} (${it.durationYears} Yr · ${it.resolvedExamSystem().displayName})" } ?: "Select Course",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Course Selection *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(courseExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = courseExpanded,
                                    onDismissRequest = { courseExpanded = false }
                                ) {
                                    courses.forEach { c ->
                                        DropdownMenuItem(
                                            text = { Text("${c.name} — ${c.periodSummary()}") },
                                            onClick = {
                                                selectedCourseId = c.id
                                                entryPeriod = 1L
                                                courseExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (selectedCourse != null) {
                                Text(
                                    text = "Academic Session: $activeSessionLabel · Entry ${selectedCourse.resolvedExamSystem().unitLabel}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1L..selectedCourse.totalPeriods).forEach { p ->
                                        FilterChip(
                                            selected = entryPeriod == p,
                                            onClick = { entryPeriod = p },
                                            label = { Text("${selectedCourse.resolvedExamSystem().unitLabel} $p") }
                                        )
                                    }
                                }
                            }
                        }

                        4 -> StepCard(title = "Step 4: Document Verification") {
                            Text(
                                text = "Use the zero-permission Android Photo Picker or Document Picker to record attachments, and toggle verification status for each required item.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NexoraOutlinedButton(
                                    text = "Pick Photo",
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    leadingIcon = Icons.Rounded.Image,
                                    modifier = Modifier.weight(1f)
                                )
                                NexoraOutlinedButton(
                                    text = "Attach Doc",
                                    onClick = {
                                        documentPicker.launch(arrayOf("application/pdf", "image/*"))
                                    },
                                    leadingIcon = Icons.Rounded.AttachFile,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (attachedDocNames.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Attached File Metadata (${attachedDocNames.size})", style = MaterialTheme.typography.labelMedium)
                                        attachedDocNames.forEach { fileName ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(fileName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                TextButton(onClick = { attachedDocNames.remove(fileName) }) {
                                                    Icon(Icons.Rounded.Close, "Remove $fileName", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AdmissionDocType.entries.forEach { doc ->
                                val isVerified = verifiedDocCodes.contains(doc.code)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isVerified,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                if (!verifiedDocCodes.contains(doc.code)) verifiedDocCodes.add(doc.code)
                                            } else {
                                                verifiedDocCodes.remove(doc.code)
                                            }
                                        }
                                    )
                                    Text(doc.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    NexoraStatusBadge(
                                        label = if (isVerified) "Verified" else "Pending",
                                        backgroundColor = if (isVerified) StatusVerifiedBg else StatusPendingBg,
                                        contentColor = if (isVerified) StatusVerifiedFg else StatusPendingFg
                                    )
                                }
                            }
                            Text(
                                text = "Checklist metadata saves to Firestore. Binary cloud file uploads activate when Firebase Storage is provisioned.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        5 -> StepCard(title = "Step 5: Fee Configuration") {
                            Text(
                                text = "Enter actual fee figures for this admission (defaults to ₹0). Fees sync directly with the live Fee Management ledger upon enrollment.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(admissionFeeText, { admissionFeeText = it.filter(Char::isDigit) }, label = { Text("Admission Fee (₹)") }, textStyle = NexoraMonoBody, singleLine = true, modifier = Modifier.weight(1f).testTag("adm_fee_admission"))
                                OutlinedTextField(tuitionFeeText, { tuitionFeeText = it.filter(Char::isDigit) }, label = { Text("Tuition Fee (₹)") }, textStyle = NexoraMonoBody, singleLine = true, modifier = Modifier.weight(1f).testTag("adm_fee_tuition"))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(practicalFeeText, { practicalFeeText = it.filter(Char::isDigit) }, label = { Text("Practical / Clinical (₹)") }, textStyle = NexoraMonoBody, singleLine = true, modifier = Modifier.weight(1f).testTag("adm_fee_practical"))
                                OutlinedTextField(examCentreFeeText, { examCentreFeeText = it.filter(Char::isDigit) }, label = { Text("Exam & Centre (₹)") }, textStyle = NexoraMonoBody, singleLine = true, modifier = Modifier.weight(1f).testTag("adm_fee_exam"))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(concessionText, { concessionText = it.filter(Char::isDigit) }, label = { Text("Merit Concession (₹)") }, textStyle = NexoraMonoBody, singleLine = true, modifier = Modifier.weight(1f).testTag("adm_fee_concession"))
                                OutlinedTextField(installmentText, { installmentText = it.filter(Char::isDigit) }, label = { Text("Installments (1–12)") }, textStyle = NexoraMonoBody, singleLine = true, modifier = Modifier.weight(1f).testTag("adm_fee_installments"))
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FeeSummaryRow("Admission Fee", "₹${formatAdmissionInr(admissionFee)}")
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    FeeSummaryRow(
                                        "Tuition Fee (${selectedCourse?.resolvedExamSystem()?.unitLabel ?: "Term"} $entryPeriod)",
                                        "₹${formatAdmissionInr(tuitionFee)}"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    FeeSummaryRow("Practical & Clinical Fee", "₹${formatAdmissionInr(practicalFee)}")
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    FeeSummaryRow("Examination & Centre Fee", "₹${formatAdmissionInr(examCentreFee)}")
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    FeeSummaryRow(
                                        "Merit Concession",
                                        "- ₹${formatAdmissionInr(concession)}",
                                        valueColor = StitchSuccess,
                                        labelColor = StitchSuccess
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Total Payable", style = MaterialTheme.typography.titleMedium, color = StitchPrimary, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "₹${formatAdmissionInr(netPayable)}",
                                            style = NexoraMonoBody.copy(fontWeight = FontWeight.Bold),
                                            color = StitchPrimary
                                        )
                                    }
                                }
                            }
                        }

                        6 -> StepCard(title = "Step 6: Final Review & Submit") {
                            Surface(
                                color = StatusInfoBg,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, StitchPrimaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = fullName.ifBlank { "Student Name Missing" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StitchPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${admissionNumber.ifBlank { "Admission No Missing" }} • ${studentId.ifBlank { "Student ID Missing" }}",
                                        style = NexoraMonoBody,
                                        color = StatusInfoFg
                                    )
                                    Text(
                                        text = "${selectedCourse?.name ?: "No Course"} (${selectedCourse?.resolvedExamSystem()?.unitLabel ?: "Year"} $entryPeriod • $activeSessionLabel)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusInfoFg
                                    )
                                    Text(
                                        text = "Net Payable: ₹${formatAdmissionInr(netPayable)} ($installments ${if (installments == 1L) "Installment" else "Installments"}) • Docs: ${verifiedDocCodes.size}/${AdmissionDocType.entries.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusInfoFg
                                    )
                                }
                            }
                            val allMandatoryComplete = mandatoryValidationError == null
                            Surface(
                                color = if (allMandatoryComplete) StatusVerifiedBg else StatusPendingBg,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (allMandatoryComplete) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = if (allMandatoryComplete) StatusVerifiedFg else StatusPendingFg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = mandatoryValidationError ?: "All mandatory academic and personal records verified.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (allMandatoryComplete) StatusVerifiedFg else StatusPendingFg
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Approve & Enroll Immediately", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Creates the linked Student Directory record atomically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = approveImmediately, onCheckedChange = { approveImmediately = it })
                            }
                            NexoraPrimaryButton(
                                text = if (approveImmediately) "Submit Admission & Generate ID" else "Save as Pending Review",
                                loading = isBusy,
                                leadingIcon = Icons.Rounded.CheckCircle,
                                onClick = ::submitCurrentAdmission,
                                modifier = Modifier.fillMaxWidth().testTag("submit_admission_button")
                            )
                        }
                    }
                }

                // Sticky Stitch Wizard Navigation Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NexoraOutlinedButton(
                            text = "Previous",
                            enabled = currentStep > 1,
                            onClick = {
                                validationMessage = null
                                currentStep = (currentStep - 1).coerceAtLeast(1)
                            },
                            modifier = Modifier.weight(1f).testTag("adm_prev_step")
                        )
                        NexoraPrimaryButton(
                            text = if (currentStep < 6) "Save & Continue" else "Confirm & Submit",
                            loading = currentStep == 6 && isBusy,
                            onClick = {
                                if (currentStep < 6) {
                                    validationMessage = null
                                    currentStep = (currentStep + 1).coerceAtMost(6)
                                } else {
                                    submitCurrentAdmission()
                                }
                            },
                            modifier = Modifier.weight(1.4f).testTag("adm_next_step")
                        )
                    }
                }
            }
        } else {
            // Applications Review Queue
            var statusFilter by remember { mutableStateOf<AdmissionStatus?>(null) }
            var reviewingAdm by remember { mutableStateOf<AdmissionApplication?>(null) }

            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("admissions_queue_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    NexoraSectionHeader(
                        title = "Admission Applications",
                        subtitle = "Review pending requests, verify documents, and approve enrollment"
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All (${admissions.size})") }
                        )
                        AdmissionStatus.entries.forEach { st ->
                            val count = admissions.count { it.resolvedStatus() == st }
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text("${st.displayName} ($count)") }
                            )
                        }
                    }
                }

                when (admissionsState) {
                    is UiState.Loading -> item { NexoraLoadingState(label = "Loading applications…") }
                    is UiState.Error -> item { NexoraErrorBanner(message = admissionsState.message) }
                    is UiState.Success -> {
                        val list = admissions.filter { statusFilter == null || it.resolvedStatus() == statusFilter }
                        if (list.isEmpty()) {
                            item {
                                NexoraEmptyState(
                                    title = "No Admission Applications Yet",
                                    description = "Use the 6-Step Form to register and enroll students.",
                                    icon = Icons.Rounded.HowToReg
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { adm ->
                                val (bg, fg) = when (adm.resolvedStatus()) {
                                    AdmissionStatus.APPROVED -> StatusVerifiedBg to StatusVerifiedFg
                                    AdmissionStatus.PENDING -> StatusPendingBg to StatusPendingFg
                                    AdmissionStatus.REJECTED -> StatusErrorBg to StatusErrorFg
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth().testTag("adm_card_${adm.id}"),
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
                                            Text(adm.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            NexoraStatusBadge(adm.resolvedStatus().displayName, bg, fg)
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text("${adm.admissionNumber} · ${adm.studentId}", style = NexoraMonoBody, color = StitchPrimary)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "${adm.courseCode.replace('_', ' ')} (${adm.entryPeriodLabel}) · ${adm.academicSession} · Docs ${adm.verifiedDocCodes.size}/${AdmissionDocType.entries.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isSuperAdmin) {
                                            Spacer(Modifier.height(10.dp))
                                            NexoraOutlinedButton(
                                                text = "Review & Verify Docs",
                                                onClick = { reviewingAdm = adm },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            reviewingAdm?.let { adm ->
                var notes by remember(adm.id) { mutableStateOf(adm.reviewNotes) }
                AlertDialog(
                    onDismissRequest = { reviewingAdm = null },
                    title = { Text("Review: ${adm.fullName}") },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("${adm.admissionNumber} · ${adm.studentId}", style = NexoraMonoBody, color = StitchPrimary)
                            Text("${adm.courseName} (${adm.entryPeriodLabel})", style = MaterialTheme.typography.bodySmall)
                            Text("Mobile: ${adm.mobile} · Net Fee: ₹${adm.netPayableFee}", style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Document Checklist", style = MaterialTheme.typography.titleSmall)
                            val liveAdm = admissions.firstOrNull { it.id == adm.id } ?: adm
                            AdmissionDocType.entries.forEach { doc ->
                                val verified = liveAdm.verifiedDocCodes.contains(doc.code)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = verified,
                                        enabled = !isBusy,
                                        onCheckedChange = { checked ->
                                            onToggleDocVerified(liveAdm, doc.code, checked)
                                        }
                                    )
                                    Text(doc.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                }
                            }
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Review Notes") },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        if (adm.resolvedStatus() != AdmissionStatus.APPROVED) {
                            NexoraPrimaryButton(
                                text = "Approve & Enroll",
                                loading = isBusy,
                                onClick = {
                                    onReviewAdmission(adm, true, notes) { reviewingAdm = null }
                                }
                            )
                        } else {
                            TextButton(onClick = { reviewingAdm = null }) { Text("Done") }
                        }
                    },
                    dismissButton = {
                        Row {
                            if (adm.resolvedStatus() == AdmissionStatus.PENDING) {
                                TextButton(onClick = {
                                    onReviewAdmission(adm, false, notes) { reviewingAdm = null }
                                }) { Text("Reject", color = StatusErrorFg) }
                            }
                            TextButton(onClick = { reviewingAdm = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Close")
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StepCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            content()
        }
    }
}

@Composable
private fun FeeSummaryRow(
    label: String,
    value: String,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = labelColor)
        Text(text = value, style = NexoraMonoBody, color = valueColor)
    }
}

private fun formatAdmissionInr(amount: Long): String {
    return NumberFormat.getNumberInstance(Locale("en", "IN")).format(amount)
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}
