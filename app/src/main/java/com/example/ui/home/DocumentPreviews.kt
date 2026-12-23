package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.CertificateType
import com.example.core.model.CollegeSettings
import com.example.core.model.ExamMarkRecord
import com.example.core.model.ExamRegistration
import com.example.core.model.ExamResultStatus
import com.example.core.model.ExamResultSummary
import com.example.core.model.ExamTimetableEntry
import com.example.core.model.ExaminationRecord
import com.example.core.model.MarkComponentStatus
import com.example.core.model.StudentRecord
import com.example.core.print.MarksheetFormat
import com.example.core.print.QrCodeGenerator
import com.example.core.ui.components.NexoraLogoBadge
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.NexoraMonoBody
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedFg
import com.example.ui.theme.StitchPrimary
import com.example.ui.theme.StitchPrimary95
import com.example.ui.theme.StitchSecondary
import com.example.ui.theme.StitchSecondaryContainer
import java.util.Locale

@Composable
fun QrCodePreviewImage(
    payload: String,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(payload) { QrCodeGenerator.generateBitmap(payload, 220)?.asImageBitmap() }
    Box(
        modifier = modifier
            .size(size)
            .background(Color.White, RoundedCornerShape(4.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Scannable QR verification code",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size - 6.dp)
            )
        } else {
            Text("QR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun previewInitials(name: String): String =
    name.trim().split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "NX" }

@Composable
fun BonafidePreviewCard(
    student: StudentRecord,
    settings: CollegeSettings?,
    certType: CertificateType,
    purpose: String,
    serialLabel: String,
    verifyCode: String,
    issueDate: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val address = settings?.campusAddress?.ifBlank { "Campus address not configured" } ?: "Campus address not configured"
    val affiliation = settings?.affiliationDisclosure?.ifBlank { "Affiliation details not configured" } ?: "Affiliation details not configured"
    val qrPayload = QrCodeGenerator.buildVerificationPayload(
        settings?.shortName ?: "NEXORA",
        serialLabel,
        certType.name,
        student.studentId,
        issueDate,
        verifyCode
    )

    // Nested double-border frame mirroring bonafide_certificate_a4_portrait_280098a2.html
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(2.dp, StitchPrimary)
    ) {
        Column(
            modifier = Modifier
                .padding(4.dp)
                .border(1.dp, StitchPrimary)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NexoraLogoBadge(size = 44.dp)
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = collegeName,
                        style = MaterialTheme.typography.titleSmall,
                        color = StitchPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = affiliation,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(thickness = 2.dp, color = StitchPrimary)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "No: $serialLabel",
                    style = NexoraMonoBody,
                    color = StitchPrimary
                )
                Text(
                    text = "Date: $issueDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = certType.displayName.uppercase(Locale.ROOT),
                    style = MaterialTheme.typography.titleSmall,
                    color = StitchPrimary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(2.dp)
                        .background(StitchSecondary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "This certifies that ${student.fullName}, C/o ${student.fatherName}, bearing Student ID ${student.studentId}, is a bonafide regular student of $collegeName.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enrolled in ${student.courseName}, ${student.currentPeriodLabel} (Session ${student.academicSession}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Purpose: ${purpose.ifBlank { "Enter purpose above" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StitchPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(width = 62.dp, height = 74.dp)
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(3.dp))
                            .border(1.dp, StitchPrimary, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = previewInitials(student.fullName),
                            style = MaterialTheme.typography.titleMedium,
                            color = StitchPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Attested",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    QrCodePreviewImage(payload = qrPayload, size = 56.dp)
                    Text(
                        text = verifyCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SEAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Principal",
                        style = MaterialTheme.typography.labelSmall,
                        color = StitchPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun StudentIdCardPreview(
    student: StudentRecord,
    settings: CollegeSettings?,
    documentNumber: String,
    validUpto: String,
    verifyCode: String,
    issueDate: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val address = settings?.campusAddress?.ifBlank { "Campus address not configured" } ?: "Campus address not configured"
    val phone = settings?.contactPhone?.ifBlank { "Not configured" } ?: "Not configured"
    val qrPayload = QrCodeGenerator.buildVerificationPayload(
        settings?.shortName ?: "NEXORA",
        documentNumber,
        "STUDENT_ID_CARD",
        student.studentId,
        issueDate,
        verifyCode
    )

    // Front + Back stacked cleanly for mobile width (mirrors student_id_card_front_back_pvc_4c59d0e7.html)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // FRONT
        Surface(
            modifier = Modifier.width(280.dp),
            color = Color.White,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, StitchPrimary)
        ) {
            Column {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StitchPrimary)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NexoraLogoBadge(size = 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = collegeName,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2
                            )
                            Text(
                                text = "STUDENT IDENTITY CARD",
                                style = MaterialTheme.typography.labelSmall,
                                color = StitchSecondaryContainer
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(StitchSecondary)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 88.dp)
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(6.dp))
                            .border(2.dp, StitchPrimary, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = previewInitials(student.fullName),
                            style = MaterialTheme.typography.headlineSmall,
                            color = StitchPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        color = StitchPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${student.courseName} (${student.currentPeriodLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = StitchSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    PreviewKvRow("Student ID", student.studentId, mono = true)
                    PreviewKvRow("Admission No", student.admissionNumber, mono = true)
                    PreviewKvRow("Academic Session", student.academicSession)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Blood Group",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        NexoraStatusBadge(
                            label = student.bloodGroup.ifBlank { "—" },
                            backgroundColor = StatusErrorBg,
                            contentColor = StatusErrorFg
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StitchPrimary)
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "VALID UPTO: ${validUpto.ifBlank { "End of Course" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // BACK
        Surface(
            modifier = Modifier.width(280.dp),
            color = Color.White,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, StitchPrimary)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "OFFICIAL CARD HOLDER INFORMATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = StitchPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column {
                        Text("College Address", style = MaterialTheme.typography.labelSmall, color = StitchPrimary, fontWeight = FontWeight.Bold)
                        Text(address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column {
                        Text("Emergency Contact", style = MaterialTheme.typography.labelSmall, color = StitchPrimary, fontWeight = FontWeight.Bold)
                        Text(student.mobile, style = NexoraMonoBody, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column {
                        Text("College Helpline", style = MaterialTheme.typography.labelSmall, color = StitchPrimary, fontWeight = FontWeight.Bold)
                        Text(phone, style = NexoraMonoBody, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(6.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QrCodePreviewImage(payload = qrPayload, size = 56.dp)
                        Column {
                            Text("QR Verify", style = MaterialTheme.typography.labelMedium, color = StitchPrimary, fontWeight = FontWeight.Bold)
                            Text(verifyCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Issued $issueDate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
                            Text("Student Sign", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
                            Text("Principal Sign", style = MaterialTheme.typography.labelSmall, color = StitchPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "If found, return to $collegeName.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AdmitCardPreview(
    student: StudentRecord,
    exam: ExaminationRecord,
    registration: ExamRegistration,
    timetable: List<ExamTimetableEntry>,
    settings: CollegeSettings?,
    documentNumber: String,
    verifyCode: String,
    issueDate: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val qrPayload = QrCodeGenerator.buildVerificationPayload(
        settings?.shortName ?: "NEXORA",
        documentNumber,
        "ADMIT_CARD",
        student.studentId,
        issueDate,
        verifyCode
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(2.dp, StitchPrimary)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexoraLogoBadge(size = 40.dp)
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(collegeName, style = MaterialTheme.typography.titleSmall, color = StitchPrimary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text("ADMIT CARD • ${exam.academicSession}", style = MaterialTheme.typography.labelSmall, color = StitchSecondary, fontWeight = FontWeight.Bold)
                }
                QrCodePreviewImage(payload = qrPayload, size = 48.dp)
            }
            HorizontalDivider(thickness = 2.dp, color = StitchPrimary)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(4.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                    .padding(10.dp)
            ) {
                PreviewKvRow("Candidate", student.fullName)
                PreviewKvRow("Course & Term", "${student.courseName} — ${exam.periodLabel}")
                PreviewKvRow("Roll Number", registration.rollNumber.ifBlank { "Not Assigned" }, mono = true)
                PreviewKvRow("Exam Centre", exam.centreName.ifBlank { "Not configured" })
                PreviewKvRow("Eligibility", registration.resolvedEligibility().displayName)
            }
            Text(
                text = "Scheduled Papers (${timetable.size})",
                style = MaterialTheme.typography.labelMedium,
                color = StitchPrimary,
                fontWeight = FontWeight.Bold
            )
            if (timetable.isEmpty()) {
                Text(
                    text = "No timetable entries added for ${exam.examCode} yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                timetable.forEach { slot ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${slot.subjectCode} • ${slot.subjectName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${slot.examDate} · ${slot.timeSlot}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(slot.resolvedComponent().displayName, style = MaterialTheme.typography.labelSmall, color = StitchPrimary)
                    }
                }
            }
        }
    }
}

@Composable
fun MarksheetPreview(
    student: StudentRecord,
    exam: ExaminationRecord,
    marks: List<ExamMarkRecord>,
    result: ExamResultSummary?,
    format: MarksheetFormat,
    settings: CollegeSettings?,
    documentNumber: String,
    verifyCode: String,
    issueDate: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val qrPayload = QrCodeGenerator.buildVerificationPayload(
        settings?.shortName ?: "NEXORA",
        documentNumber,
        if (format == MarksheetFormat.INTERNAL) "MARKSHEET_INTERNAL" else "MARKSHEET_EXTERNAL",
        student.studentId,
        issueDate,
        verifyCode
    )
    val totalMax = result?.totalMax ?: marks.sumOf { it.totalMax }
    val totalObt = result?.totalObtained ?: marks.sumOf { it.totalObtained }
    val pct = result?.percentage ?: if (totalMax > 0L) (totalObt * 100.0 / totalMax) else 0.0
    val isPass = result?.resolvedStatus() == ExamResultStatus.PASS ||
        (result == null && marks.isNotEmpty() && marks.all { it.resolvedStatus() == MarkComponentStatus.PASS })

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(2.dp, StitchPrimary)
    ) {
        Column(
            modifier = Modifier
                .padding(4.dp)
                .border(1.dp, StitchPrimary)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexoraLogoBadge(size = 40.dp)
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = format.bannerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = StitchSecondary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Text(
                        text = collegeName,
                        style = MaterialTheme.typography.titleSmall,
                        color = StitchPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
                QrCodePreviewImage(payload = qrPayload, size = 48.dp)
            }
            HorizontalDivider(thickness = 2.dp, color = StitchPrimary)
            PreviewKvRow("Student", student.fullName)
            PreviewKvRow("Exam", "${exam.examCode} — ${exam.periodLabel}")
            PreviewKvRow("Roll No", result?.rollNumber?.ifBlank { "Not Assigned" } ?: "Not Assigned", mono = true)

            if (marks.isEmpty()) {
                Text(
                    text = "No subject marks recorded for this student yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                marks.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.subjectName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(m.subjectCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${m.totalObtained} / ${m.totalMax}",
                            style = NexoraMonoBody,
                            color = StitchPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        NexoraStatusBadge(
                            label = m.resolvedStatus().displayName,
                            backgroundColor = if (m.resolvedStatus() == MarkComponentStatus.PASS) StatusVerifiedBg else StatusErrorBg,
                            contentColor = if (m.resolvedStatus() == MarkComponentStatus.PASS) StatusVerifiedFg else StatusErrorFg
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StitchPrimary95)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Grand Total", style = MaterialTheme.typography.labelLarge, color = StitchPrimary)
                    Text(
                        text = "$totalObt / $totalMax (${String.format(Locale.getDefault(), "%.1f%%", pct)})",
                        style = NexoraMonoBody,
                        color = StitchPrimary
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isPass) StatusVerifiedBg else StatusErrorBg,
                shape = RoundedCornerShape(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            marks.isEmpty() && result == null -> "PENDING MARKS ENTRY"
                            isPass -> "PASSED (${result?.gradeLabel ?: "Pass"})"
                            else -> "BACKLOG / SUPPLEMENTARY"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isPass) StatusVerifiedFg else StatusErrorFg,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Backlogs: ${result?.backlogSubjectCodes?.size ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPass) StatusVerifiedFg else StatusErrorFg
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewKvRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = if (mono) NexoraMonoBody else MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
