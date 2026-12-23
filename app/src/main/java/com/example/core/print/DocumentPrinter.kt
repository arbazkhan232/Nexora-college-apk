package com.example.core.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.TextUtils
import android.util.Base64
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.R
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
import java.io.ByteArrayOutputStream
import java.util.Locale

private var retainedDocPrintWebView: WebView? = null

enum class MarksheetFormat(val bannerLabel: String, val chipLabel: String) {
    INTERNAL("INTERNAL COLLEGE ASSESSMENT STATEMENT", "Internal College"),
    EXTERNAL("EXTERNAL UNIVERSITY / NURSING BOARD MARKSHEET FORMAT", "University / Board")
}

private fun esc(value: String): String = TextUtils.htmlEncode(value)

private fun initialsOf(fullName: String): String =
    fullName.trim().split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "NX" }

private fun logoDataUri(context: Context): String {
    return try {
        val raw = BitmapFactory.decodeResource(context.resources, R.drawable.nexora_logo) ?: return ""
        val scaled = Bitmap.createScaledBitmap(raw, 128, 128, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
        if (scaled !== raw) scaled.recycle()
        raw.recycle()
        "data:image/png;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
    } catch (_: Exception) {
        ""
    }
}

private fun imgTagOrFallback(uri: String, alt: String, cssClass: String): String =
    if (uri.isNotBlank()) {
        """<img src="$uri" alt="${esc(alt)}" class="$cssClass">"""
    } else {
        """<div class="$cssClass fallback">${esc(alt.take(2).uppercase(Locale.ROOT))}</div>"""
    }

private fun qrImgHtml(context: Context, payload: String, sizeClass: String): String {
    val qrUri = QrCodeGenerator.generateDataUri(payload, 220)
    return if (qrUri != null) {
        """<img src="$qrUri" alt="QR Verification" class="$sizeClass">"""
    } else {
        """<div class="$sizeClass qr-empty">QR</div>"""
    }
}

private fun launchPrint(context: Context, html: String, jobName: String) {
    val webView = WebView(context).apply {
        this.settings.javaScriptEnabled = false
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null && view != null) {
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    val attrs = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build()
                    printManager.print(jobName, adapter, attrs)
                }
            }
        }
    }
    retainedDocPrintWebView = webView
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun commonStyles(): String = """
  * { box-sizing: border-box; }
  body { font-family: Arial, Helvetica, sans-serif; background: #ffffff; color: #172B4D; margin: 16px; }
  .mono { font-family: "Courier New", Courier, monospace; }
  .logo { width: 68px; height: 68px; object-fit: contain; border: 1px solid #E0E2EC; border-radius: 4px; padding: 4px; flex-shrink: 0; }
  .logo-sm { width: 40px; height: 40px; object-fit: contain; background: #ffffff; border-radius: 4px; padding: 2px; flex-shrink: 0; }
  .qr { width: 72px; height: 72px; object-fit: contain; border: 1px solid #E0E2EC; border-radius: 4px; padding: 3px; background: #ffffff; }
  .qr-sm { width: 64px; height: 64px; object-fit: contain; border: 1px solid #E0E2EC; border-radius: 4px; padding: 2px; background: #ffffff; }
  .fallback { display: flex; align-items: center; justify-content: center; font-weight: bold; color: #15345B; background: #EBF1FF; }
  .qr-empty { display: flex; align-items: center; justify-content: center; font-size: 11px; color: #718096; background: #F5F7FA; }
  .muted { color: #718096; font-size: 11px; }
  .primary { color: #15345B; }
  .stamp { width: 82px; height: 82px; border-radius: 50%; border: 2px dashed #74777F; margin: 0 auto; display: flex; align-items: center; justify-content: center; text-align: center; font-size: 10px; color: #718096; padding: 6px; }
  .sig-line { border-bottom: 1px solid #74777F; height: 32px; margin-bottom: 6px; }
  .photo-box { width: 96px; height: 112px; border: 1px solid #15345B; border-radius: 3px; background: #F5F7FA; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #15345B; }
  .photo-initials { font-size: 26px; font-weight: bold; letter-spacing: 1px; }
  .photo-label { font-size: 10px; color: #718096; margin-top: 6px; }
  .footer-3 { display: grid; grid-template-columns: 1fr 1fr 1fr; align-items: end; gap: 16px; margin-top: 28px; padding-top: 16px; border-top: 1px solid #E0E2EC; font-size: 11px; }
""".trimIndent()

/**
 * Strictly mirrors Stitch template: bonafide_certificate_a4_portrait_280098a2.html
 */
fun printBonafideCertificate(
    context: Context,
    student: StudentRecord,
    settings: CollegeSettings?,
    certificateType: CertificateType,
    certificateNumber: String,
    issueDate: String,
    purpose: String,
    verificationCode: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val affiliation = settings?.affiliationDisclosure?.ifBlank { "Affiliation details not configured" } ?: "Affiliation details not configured"
    val address = settings?.campusAddress?.ifBlank { "Campus address not configured" } ?: "Campus address not configured"
    val phone = settings?.contactPhone?.ifBlank { "Not configured" } ?: "Not configured"
    val email = settings?.contactEmail?.ifBlank { "Not configured" } ?: "Not configured"
    val shortName = settings?.shortName?.ifBlank { "NEXORA" } ?: "NEXORA"

    val payload = QrCodeGenerator.buildVerificationPayload(
        collegeShortName = shortName,
        documentNumber = certificateNumber,
        documentType = certificateType.name,
        studentId = student.studentId,
        issueDate = issueDate,
        verificationCode = verificationCode
    )
    val pronoun = when (student.gender.lowercase(Locale.ROOT)) {
        "male" -> Triple("Mr.", "S/o", "He")
        "female" -> Triple("Ms.", "D/o", "She")
        else -> Triple("", "C/o", "They")
    }
    val enrollmentVerb = if (pronoun.third == "They") "are" else "is"
    val poss = when (pronoun.third) {
        "He" -> "his"
        "She" -> "her"
        else -> "their"
    }
    val titleUpper = certificateType.displayName.uppercase(Locale.ROOT)
    val logo = logoDataUri(context)

    val html = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8">
          <title>${esc(certificateNumber)}</title>
          <style>
            ${commonStyles()}
            .frame { max-width: 720px; margin: 0 auto; border: 4px double #15345B; padding: 28px; }
            .letterhead { display: flex; align-items: center; gap: 16px; border-bottom: 2px solid #15345B; padding-bottom: 16px; }
            .lh-center { flex: 1; text-align: center; }
            .lh-center h1 { margin: 0; font-size: 20px; color: #15345B; letter-spacing: 0.5px; }
            .lh-center p { margin: 3px 0 0 0; font-size: 11px; color: #718096; }
            .meta-bar { display: flex; justify-content: space-between; font-size: 13px; margin: 20px 0 12px 0; }
            .doc-title { text-align: center; margin: 16px 0 24px 0; }
            .doc-title h2 { display: inline-block; margin: 0; padding: 0 20px 6px 20px; font-size: 17px; color: #15345B; letter-spacing: 2px; border-bottom: 2px solid #159C9A; }
            .body-grid { display: flex; align-items: flex-start; gap: 22px; }
            .body-copy { flex: 1; font-size: 13.5px; line-height: 1.75; color: #172B4D; }
            .body-copy p { margin: 0 0 14px 0; }
          </style>
        </head>
        <body>
          <article class="frame">
            <header class="letterhead">
              ${imgTagOrFallback(logo, collegeName, "logo")}
              <div class="lh-center">
                <h1>${esc(collegeName)}</h1>
                <p>${esc(affiliation)}</p>
                <p>${esc(address)}</p>
                <p>Tel: ${esc(phone)} &bull; Email: ${esc(email)}</p>
              </div>
            </header>
            <div class="meta-bar">
              <div>Cert. No: <strong class="mono primary">${esc(certificateNumber)}</strong></div>
              <div>Date: <strong>${esc(issueDate)}</strong></div>
            </div>
            <div class="doc-title">
              <h2>${esc(titleUpper)}</h2>
            </div>
            <div class="body-grid">
              <div class="body-copy">
                <p>
                  This is to certify that <strong class="primary">${esc(pronoun.first)} ${esc(student.fullName)}</strong>,
                  ${esc(pronoun.second)} <strong class="primary">${esc(student.fatherName)}</strong>, bearing Student ID
                  <span class="mono primary"><strong>${esc(student.studentId)}</strong></span>
                  (Admission No. <span class="mono">${esc(student.admissionNumber)}</span>), is a bonafide regular student of
                  <strong>${esc(collegeName)}</strong>.
                </p>
                <p>
                  ${esc(pronoun.third)} $enrollmentVerb currently enrolled in the
                  <strong class="primary">${esc(student.courseName)}</strong> program,
                  <strong class="primary">${esc(student.currentPeriodLabel)}</strong>, for the academic session
                  <strong>${esc(student.academicSession)}</strong>.
                  During $poss stay at this institution, $poss conduct and academic progress have been recorded as satisfactory.
                </p>
                <p class="muted" style="font-size:12.5px;color:#39475A;">
                  This certificate is issued upon request for <strong>${esc(purpose)}</strong>.
                </p>
              </div>
              <div style="text-align:center;flex-shrink:0;">
                <div class="photo-box">
                  <div class="photo-initials">${esc(initialsOf(student.fullName))}</div>
                  <div class="photo-label">Student Photo</div>
                </div>
                <div class="muted" style="margin-top:4px;">Attested Photo</div>
              </div>
            </div>
            <footer class="footer-3">
              <div>
                ${qrImgHtml(context, payload, "qr")}
                <div class="muted" style="margin-top:4px;">Code: <span class="mono">${esc(verificationCode)}</span></div>
              </div>
              <div style="text-align:center;">
                <div class="stamp">College Stamp / Official Seal</div>
              </div>
              <div style="text-align:right;">
                <div class="sig-line"></div>
                <div class="primary" style="font-weight:bold;font-size:12px;">Principal Signature</div>
                <div class="muted">Principal, ${esc(collegeName)}</div>
              </div>
            </footer>
          </article>
        </body>
        </html>
    """.trimIndent()
    launchPrint(context, html, "Nexora_${certificateNumber.replace('/', '_')}")
}

/**
 * Strictly mirrors Stitch template: student_id_card_front_back_pvc_4c59d0e7.html
 */
fun printStudentIdCard(
    context: Context,
    student: StudentRecord,
    settings: CollegeSettings?,
    documentNumber: String,
    issueDate: String,
    validUpto: String,
    verificationCode: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val address = settings?.campusAddress?.ifBlank { "Campus address not configured" } ?: "Campus address not configured"
    val phone = settings?.contactPhone?.ifBlank { "Not configured" } ?: "Not configured"
    val shortName = settings?.shortName?.ifBlank { "NEXORA" } ?: "NEXORA"

    val payload = QrCodeGenerator.buildVerificationPayload(
        collegeShortName = shortName,
        documentNumber = documentNumber,
        documentType = "STUDENT_ID_CARD",
        studentId = student.studentId,
        issueDate = issueDate,
        verificationCode = verificationCode
    )
    val logo = logoDataUri(context)
    val blood = student.bloodGroup.ifBlank { "—" }

    val html = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8">
          <title>Student ID ${esc(student.studentId)}</title>
          <style>
            ${commonStyles()}
            .sheet { max-width: 680px; margin: 16px auto; }
            .sheet-title { text-align: center; font-size: 12px; color: #718096; margin-bottom: 18px; letter-spacing: 1px; text-transform: uppercase; }
            .cards { display: flex; justify-content: center; gap: 28px; flex-wrap: wrap; }
            .card { width: 258px; height: 408px; border: 1.5px solid #15345B; border-radius: 12px; overflow: hidden; background: #ffffff; display: flex; flex-direction: column; }
            .c-head { background: #15345B; color: #ffffff; padding: 14px 12px; border-bottom: 4px solid #159C9A; display: flex; align-items: center; gap: 10px; }
            .c-head-text h2 { margin: 0; font-size: 12.5px; letter-spacing: 0.4px; }
            .c-head-text p { margin: 2px 0 0 0; font-size: 9px; color: #AEFFFC; letter-spacing: 0.8px; text-transform: uppercase; }
            .c-body { flex: 1; padding: 14px 16px; display: flex; flex-direction: column; align-items: center; }
            .c-photo { width: 92px; height: 108px; border: 2px solid #15345B; border-radius: 6px; background: #F5F7FA; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #15345B; }
            .c-name { font-size: 15px; font-weight: bold; color: #15345B; margin: 10px 0 2px 0; text-align: center; }
            .c-course { font-size: 11px; font-weight: bold; color: #006B69; text-align: center; }
            .c-dl { width: 100%; border-top: 1px solid #E0E2EC; margin-top: 12px; padding-top: 10px; font-size: 10.5px; }
            .c-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
            .c-label { color: #718096; }
            .c-val { font-weight: bold; color: #172B4D; }
            .blood-pill { background: #FFDAD6; color: #410002; padding: 2px 8px; border-radius: 999px; font-weight: bold; font-size: 10px; }
            .c-foot { background: #15345B; color: #ffffff; text-align: center; padding: 8px; font-size: 10px; font-weight: bold; letter-spacing: 0.5px; }
            .back-band { background: #F5F7FA; border-bottom: 1px solid #E0E2EC; text-align: center; padding: 8px; font-size: 10px; font-weight: bold; color: #15345B; letter-spacing: 0.6px; }
            .back-body { flex: 1; padding: 14px 16px; display: flex; flex-direction: column; gap: 10px; font-size: 10.5px; }
            .qr-panel { display: flex; align-items: center; gap: 10px; background: #F5F7FA; border: 1px solid #E0E2EC; border-radius: 6px; padding: 8px; }
            .sig-pair { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; margin-top: auto; padding-top: 12px; text-align: center; font-size: 9.5px; color: #718096; }
            .sig-small { border-bottom: 1px solid #74777F; height: 22px; margin-bottom: 3px; }
            .back-foot { background: #F1F0F4; border-top: 1px solid #E0E2EC; padding: 7px; text-align: center; font-size: 9px; color: #718096; }
          </style>
        </head>
        <body>
          <div class="sheet">
            <div class="sheet-title">CR80 PVC Student Identity Card &bull; Front &amp; Back &bull; Ref ${esc(documentNumber)}</div>
            <div class="cards">
              <!-- FRONT -->
              <article class="card">
                <header class="c-head">
                  ${imgTagOrFallback(logo, collegeName, "logo-sm")}
                  <div class="c-head-text">
                    <h2>${esc(collegeName)}</h2>
                    <p>Student Identity Card</p>
                  </div>
                </header>
                <div class="c-body">
                  <div class="c-photo">
                    <div style="font-size:24px;font-weight:bold;">${esc(initialsOf(student.fullName))}</div>
                    <div style="font-size:9px;color:#718096;margin-top:4px;">ID Photo</div>
                  </div>
                  <div class="c-name">${esc(student.fullName)}</div>
                  <div class="c-course">${esc(student.courseName)} (${esc(student.currentPeriodLabel)})</div>
                  <div class="c-dl">
                    <div class="c-row"><span class="c-label">Student ID</span><span class="mono c-val primary">${esc(student.studentId)}</span></div>
                    <div class="c-row"><span class="c-label">Admission No</span><span class="mono c-val">${esc(student.admissionNumber)}</span></div>
                    <div class="c-row"><span class="c-label">Session</span><span class="c-val">${esc(student.academicSession)}</span></div>
                    <div class="c-row"><span class="c-label">Blood Group</span><span class="blood-pill">${esc(blood)}</span></div>
                  </div>
                </div>
                <footer class="c-foot">VALID UPTO: ${esc(validUpto.ifBlank { "End of Course" })}</footer>
              </article>

              <!-- BACK -->
              <article class="card">
                <div class="back-band">OFFICIAL CARD HOLDER INFORMATION</div>
                <div class="back-body">
                  <div>
                    <div style="font-weight:bold;color:#15345B;font-size:9.5px;text-transform:uppercase;">College Address</div>
                    <div class="muted" style="color:#39475A;margin-top:2px;">${esc(address)}</div>
                  </div>
                  <div>
                    <div style="font-weight:bold;color:#15345B;font-size:9.5px;text-transform:uppercase;">Student Emergency Contact</div>
                    <div class="mono" style="margin-top:2px;color:#172B4D;">${esc(student.mobile)}</div>
                  </div>
                  <div>
                    <div style="font-weight:bold;color:#15345B;font-size:9.5px;text-transform:uppercase;">College Helpline</div>
                    <div class="mono" style="margin-top:2px;color:#172B4D;">${esc(phone)}</div>
                  </div>
                  <div class="qr-panel">
                    ${qrImgHtml(context, payload, "qr-sm")}
                    <div>
                      <div style="font-weight:bold;color:#15345B;font-size:10px;">QR Identity Verify</div>
                      <div class="mono muted">${esc(verificationCode)}</div>
                      <div class="muted">Issued: ${esc(issueDate)}</div>
                    </div>
                  </div>
                  <div class="sig-pair">
                    <div><div class="sig-small"></div>Student Sign</div>
                    <div><div class="sig-small"></div><span class="primary" style="font-weight:bold;">Principal Sign</span></div>
                  </div>
                </div>
                <footer class="back-foot">If found, please return to ${esc(collegeName)}.</footer>
              </article>
            </div>
          </div>
        </body>
        </html>
    """.trimIndent()
    launchPrint(context, html, "Nexora_ID_${student.studentId}")
}

/**
 * Strictly mirrors Stitch template: examination_admit_card_a4_portrait_656e44d7.html
 */
fun printAdmitCard(
    context: Context,
    student: StudentRecord,
    exam: ExaminationRecord,
    registration: ExamRegistration,
    timetable: List<ExamTimetableEntry>,
    settings: CollegeSettings?,
    documentNumber: String,
    issueDate: String,
    verificationCode: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val address = settings?.campusAddress?.ifBlank { "Campus address not configured" } ?: "Campus address not configured"
    val shortName = settings?.shortName?.ifBlank { "NEXORA" } ?: "NEXORA"
    val payload = QrCodeGenerator.buildVerificationPayload(
        collegeShortName = shortName,
        documentNumber = documentNumber,
        documentType = "ADMIT_CARD",
        studentId = student.studentId,
        issueDate = issueDate,
        verificationCode = verificationCode
    )
    val logo = logoDataUri(context)
    val rowsHtml = if (timetable.isEmpty()) {
        """<tr><td colspan="5" style="text-align:center;color:#718096;padding:12px;">No timetable slots published for this examination yet.</td></tr>"""
    } else {
        timetable.joinToString("") { slot ->
            """
            <tr>
              <td>${esc(slot.examDate)}</td>
              <td>${esc(slot.timeSlot)}</td>
              <td class="mono">${esc(slot.subjectCode)}</td>
              <td>${esc(slot.subjectName)} (${esc(slot.resolvedComponent().displayName)})</td>
              <td style="width:90px;"></td>
            </tr>
            """.trimIndent()
        }
    }

    val html = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8">
          <title>Admit Card ${esc(documentNumber)}</title>
          <style>
            ${commonStyles()}
            .frame { max-width: 720px; margin: 0 auto; border: 2px solid #15345B; padding: 24px; }
            .hdr { display: flex; align-items: center; gap: 14px; border-bottom: 2px solid #15345B; padding-bottom: 14px; }
            .hdr-c { flex: 1; text-align: center; }
            .hdr-c h1 { margin: 0; font-size: 19px; color: #15345B; }
            .hdr-c .sub { margin: 3px 0 0 0; font-size: 11px; color: #718096; }
            .hdr-c .banner { margin: 6px 0 0 0; font-size: 12.5px; font-weight: bold; color: #006B69; text-transform: uppercase; }
            .cand-grid { display: flex; gap: 14px; margin: 16px 0; align-items: flex-start; }
            .cand-dl { flex: 1; display: grid; grid-template-columns: 120px 1fr; row-gap: 6px; column-gap: 10px; font-size: 12px; background: #F5F7FA; border: 1px solid #E0E2EC; border-radius: 4px; padding: 12px; }
            .cand-dt { color: #718096; }
            .cand-dd { font-weight: bold; color: #172B4D; }
            table { width: 100%; border-collapse: collapse; font-size: 11.5px; margin-top: 8px; }
            th, td { border: 1px solid #E0E2EC; padding: 7px 8px; text-align: left; }
            th { background: #15345B; color: #ffffff; border-color: #39475A; }
            .inst { margin-top: 16px; background: #F5F7FA; border: 1px solid #E0E2EC; border-radius: 4px; padding: 10px 14px; font-size: 11px; color: #39475A; }
            .inst ul { margin: 6px 0 0 0; padding-left: 18px; }
          </style>
        </head>
        <body>
          <article class="frame">
            <header class="hdr">
              ${imgTagOrFallback(logo, collegeName, "logo")}
              <div class="hdr-c">
                <h1>${esc(collegeName)}</h1>
                <p class="sub">${esc(address)}</p>
                <p class="banner">Examination Admit Card &mdash; ${esc(exam.academicSession)}</p>
              </div>
              ${qrImgHtml(context, payload, "qr")}
            </header>

            <section class="cand-grid">
              <div class="cand-dl">
                <div class="cand-dt">Student Name</div><div class="cand-dd">${esc(student.fullName)}</div>
                <div class="cand-dt">Father's Name</div><div class="cand-dd">${esc(student.fatherName)}</div>
                <div class="cand-dt">Course &amp; Term</div><div class="cand-dd primary">${esc(student.courseName)} &mdash; ${esc(exam.periodLabel)}</div>
                <div class="cand-dt">Roll Number</div><div class="cand-dd mono primary">${esc(registration.rollNumber.ifBlank { "Not Assigned" })}</div>
                <div class="cand-dt">Registration No.</div><div class="cand-dd mono">${esc(student.registrationNumber.ifBlank { student.admissionNumber })}</div>
                <div class="cand-dt">Exam Centre</div><div class="cand-dd">${esc(exam.centreName.ifBlank { "Not configured" })}</div>
                <div class="cand-dt">Eligibility</div><div class="cand-dd">${esc(registration.resolvedEligibility().displayName)}</div>
                <div class="cand-dt">Admit Ref</div><div class="cand-dd mono">${esc(documentNumber)}</div>
              </div>
              <div style="text-align:center;">
                <div class="photo-box">
                  <div class="photo-initials">${esc(initialsOf(student.fullName))}</div>
                  <div class="photo-label">Candidate Photo</div>
                </div>
                <div style="width:96px;height:26px;border:1px solid #E0E2EC;margin-top:6px;display:flex;align-items:center;justify-content:center;font-size:10px;color:#718096;">Student Sign</div>
              </div>
            </section>

            <section>
              <div class="primary" style="font-weight:bold;font-size:12px;text-transform:uppercase;">Examination Schedule &amp; Subjects (${esc(exam.examCode)})</div>
              <table>
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Time</th>
                    <th>Code</th>
                    <th>Subject Title</th>
                    <th style="text-align:center;">Invigilator Sign</th>
                  </tr>
                </thead>
                <tbody>
                  $rowsHtml
                </tbody>
              </table>
            </section>

            <section class="inst">
              <strong class="primary" style="text-transform:uppercase;font-size:11px;">Important Examination Instructions</strong>
              <ul>
                <li>Candidates must report to the Examination Hall 30 minutes prior to commencement.</li>
                <li>Possession of this Admit Card and valid College ID Card is mandatory for entry.</li>
                <li>Electronic gadgets, smartwatches, and unauthorized notes are strictly prohibited.</li>
              </ul>
            </section>

            <footer class="footer-3">
              <div>
                <div class="sig-line"></div>
                <div class="muted">Exam Controller Signature</div>
              </div>
              <div style="text-align:center;">
                <div class="stamp">College Stamp</div>
              </div>
              <div style="text-align:right;">
                <div class="sig-line"></div>
                <div class="primary" style="font-weight:bold;">Principal Signature</div>
                <div class="muted">Issued ${esc(issueDate)} &bull; ${esc(verificationCode)}</div>
              </div>
            </footer>
          </article>
        </body>
        </html>
    """.trimIndent()
    launchPrint(context, html, "Nexora_Admit_${student.studentId}_${exam.examCode}")
}

/**
 * Strictly mirrors Stitch template: marksheet_template_a4_portrait_cbff318f.html
 */
fun printMarksheet(
    context: Context,
    student: StudentRecord,
    exam: ExaminationRecord,
    marks: List<ExamMarkRecord>,
    result: ExamResultSummary?,
    format: MarksheetFormat,
    settings: CollegeSettings?,
    documentNumber: String,
    issueDate: String,
    verificationCode: String
) {
    val collegeName = settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING"
    val affiliation = settings?.affiliationDisclosure?.ifBlank { "Affiliated board / university not configured" } ?: "Affiliated board / university not configured"
    val shortName = settings?.shortName?.ifBlank { "NEXORA" } ?: "NEXORA"
    val payload = QrCodeGenerator.buildVerificationPayload(
        collegeShortName = shortName,
        documentNumber = documentNumber,
        documentType = if (format == MarksheetFormat.INTERNAL) "MARKSHEET_INTERNAL" else "MARKSHEET_EXTERNAL",
        studentId = student.studentId,
        issueDate = issueDate,
        verificationCode = verificationCode
    )
    val logo = logoDataUri(context)
    val rollNo = result?.rollNumber?.ifBlank { null }
        ?: marks.firstOrNull { it.rollNumber.isNotBlank() }?.rollNumber
        ?: "Not Assigned"

    val totalMax = result?.totalMax ?: marks.sumOf { it.totalMax }
    val totalObt = result?.totalObtained ?: marks.sumOf { it.totalObtained }
    val pct = result?.percentage ?: if (totalMax > 0L) (totalObt * 100.0 / totalMax) else 0.0
    val pctStr = String.format(Locale.getDefault(), "%.1f%%", pct)
    val backlogs = result?.backlogSubjectCodes
        ?: marks.filter { it.resolvedStatus() != MarkComponentStatus.PASS }.map { it.subjectCode }
    val isPass = (result?.resolvedStatus() == ExamResultStatus.PASS) || (result == null && marks.isNotEmpty() && backlogs.isEmpty())
    val bannerBg = if (isPass) "#BFFFDA" else "#FFDAD6"
    val bannerFg = if (isPass) "#002113" else "#410002"
    val statusText = when {
        marks.isEmpty() && result == null -> "PENDING MARKS ENTRY"
        isPass -> "PASSED (${result?.gradeLabel ?: "Pass"})"
        else -> "BACKLOG / SUPPLEMENTARY REQUIRED"
    }

    val rowsHtml = if (marks.isEmpty()) {
        """<tr><td colspan="8" style="text-align:center;color:#718096;padding:12px;">No subject marks recorded for this student in ${esc(exam.examCode)}.</td></tr>"""
    } else {
        marks.joinToString("") { m ->
            val theoryCell = if (m.theoryMax > 0) "${m.theoryObtained} / ${m.theoryMax}" else "—"
            val pracCell = if (m.practicalMax > 0) "${m.practicalObtained} / ${m.practicalMax}" else "—"
            val intCell = if (m.internalMax > 0) "${m.internalObtained} / ${m.internalMax}" else "—"
            val clinCell = if (m.clinicalMax > 0) "${m.clinicalObtained} / ${m.clinicalMax}" else "—"
            val color = if (m.resolvedStatus() == MarkComponentStatus.PASS) "#16865B" else "#D94A4A"
            """
            <tr>
              <td>${esc(m.subjectName)}</td>
              <td class="right">$theoryCell</td>
              <td class="right">$pracCell</td>
              <td class="right">$intCell</td>
              <td class="right">$clinCell</td>
              <td class="right">${m.totalMax}</td>
              <td class="right"><strong>${m.totalObtained}</strong></td>
              <td class="center" style="color:$color;font-weight:bold;">${esc(m.resolvedStatus().displayName.uppercase(Locale.ROOT))}</td>
            </tr>
            """.trimIndent()
        }
    }

    val html = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8">
          <title>Marksheet ${esc(documentNumber)}</title>
          <style>
            ${commonStyles()}
            .frame { max-width: 740px; margin: 0 auto; border: 4px double #15345B; padding: 24px; }
            .hdr { display: flex; align-items: center; gap: 14px; border-bottom: 2px solid #15345B; padding-bottom: 14px; }
            .hdr-c { flex: 1; text-align: center; }
            .banner { margin: 0 0 4px 0; font-size: 10.5px; color: #006B69; font-weight: bold; letter-spacing: 0.8px; text-transform: uppercase; }
            .hdr-c h1 { margin: 0; font-size: 19px; color: #15345B; }
            .hdr-c .sub { margin: 3px 0 0 0; font-size: 11px; color: #718096; }
            .stmt { text-align: center; font-size: 13px; font-weight: bold; text-transform: uppercase; margin: 14px 0; color: #172B4D; }
            .meta { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; background: #F5F7FA; border: 1px solid #E0E2EC; border-radius: 4px; padding: 10px 12px; font-size: 11.5px; margin-bottom: 14px; }
            .meta span { color: #718096; display: block; font-size: 10px; }
            table { width: 100%; border-collapse: collapse; font-size: 11px; }
            th, td { border: 1px solid #E0E2EC; padding: 6px 7px; text-align: left; }
            th { background: #15345B; color: #ffffff; border-color: #39475A; }
            .right { text-align: right; }
            .center { text-align: center; }
            tfoot td { background: #EBF1FF; color: #15345B; font-weight: bold; }
            .result-bar { display: flex; justify-content: space-between; align-items: center; margin-top: 14px; padding: 10px 14px; background: $bannerBg; color: $bannerFg; border-radius: 4px; font-size: 12px; }
          </style>
        </head>
        <body>
          <article class="frame">
            <header class="hdr">
              ${imgTagOrFallback(logo, collegeName, "logo")}
              <div class="hdr-c">
                <p class="banner">${esc(format.bannerLabel)}</p>
                <h1>${esc(collegeName)}</h1>
                <p class="sub">${esc(affiliation)}</p>
              </div>
              ${qrImgHtml(context, payload, "qr")}
            </header>

            <div class="stmt">Statement of Marks &mdash; ${esc(exam.courseName)} (${esc(exam.periodLabel)}) &bull; ${esc(exam.academicSession)}</div>

            <div class="meta">
              <div><span>Student Name</span><strong>${esc(student.fullName)}</strong></div>
              <div><span>Father's Name</span><strong>${esc(student.fatherName)}</strong></div>
              <div><span>Roll Number</span><strong class="mono primary">${esc(rollNo)}</strong></div>
              <div><span>Registration No.</span><strong class="mono">${esc(student.registrationNumber.ifBlank { student.admissionNumber })}</strong></div>
            </div>

            <table>
              <thead>
                <tr>
                  <th>Subject</th>
                  <th class="right">Theory</th>
                  <th class="right">Practical</th>
                  <th class="right">Internal</th>
                  <th class="right">Clinical</th>
                  <th class="right">Max</th>
                  <th class="right">Obtained</th>
                  <th class="center">Status</th>
                </tr>
              </thead>
              <tbody>
                $rowsHtml
              </tbody>
              <tfoot>
                <tr>
                  <td colspan="5" class="right">Grand Total</td>
                  <td class="right">$totalMax</td>
                  <td class="right">$totalObt</td>
                  <td class="center">$pctStr</td>
                </tr>
              </tfoot>
            </table>

            <div class="result-bar">
              <div><strong>Result Status:</strong> ${esc(statusText)}</div>
              <div><strong>Backlogs:</strong> ${esc(if (backlogs.isEmpty()) "Nil" else backlogs.joinToString(", "))} &bull; <strong>Ref:</strong> <span class="mono">${esc(documentNumber)}</span></div>
            </div>

            <footer class="footer-3">
              <div>
                <div class="sig-line"></div>
                <div class="muted">Exam Controller Signature</div>
              </div>
              <div style="text-align:center;">
                <div class="stamp">College Stamp</div>
              </div>
              <div style="text-align:right;">
                <div class="sig-line"></div>
                <div class="primary" style="font-weight:bold;">Principal / Registrar Signature</div>
                <div class="muted">Issued ${esc(issueDate)} &bull; ${esc(verificationCode)}</div>
              </div>
            </footer>
          </article>
        </body>
        </html>
    """.trimIndent()
    launchPrint(context, html, "Nexora_Marksheet_${student.studentId}_${exam.examCode}")
}
