package com.example.core.print

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.TextUtils
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.core.model.CollegeSettings
import com.example.core.model.FeeTransactionRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private var retainedPrintWebView: WebView? = null

fun printFeeReceipt(
    context: Context,
    transaction: FeeTransactionRecord,
    settings: CollegeSettings?
) {
    val collegeName = esc(settings?.collegeName?.ifBlank { "NEXORA COLLEGE OF NURSING" } ?: "NEXORA COLLEGE OF NURSING")
    val address = esc(settings?.campusAddress?.ifBlank { "Address not configured" } ?: "Address not configured")
    val receiptNo = esc(transaction.receiptNumber)
    val studentName = esc(transaction.studentName)
    val studentId = esc(transaction.studentId)
    val courseInfo = esc("${transaction.courseName} — ${transaction.periodLabel}")
    val feeHead = esc(transaction.feeHead)
    val mode = esc(transaction.paymentMode)
    val typeLabel = esc(transaction.resolvedType().displayName)
    val dateStr = esc(
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            .format(transaction.createdAt?.toDate() ?: Date())
    )
    val amountFormatted = String.format(Locale.getDefault(), "%,d.00", transaction.amount)
    val balanceFormatted = String.format(Locale.getDefault(), "%,d.00", transaction.balanceAfter)
    val refBlock = if (transaction.referenceNumber.isNotBlank()) {
        "<div><strong>Ref:</strong> ${esc(transaction.referenceNumber)}</div>"
    } else ""

    // Strictly follows approved Stitch printable_fee_receipt_fe2aa8d1.html design
    val html = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8">
          <title>Fee Receipt $receiptNo</title>
          <style>
            body { font-family: Arial, sans-serif; background: #ffffff; color: #172B4D; margin: 24px; }
            .receipt { max-width: 600px; margin: 0 auto; border: 1.5px solid #15345B; padding: 20px; }
            .header { display: flex; justify-content: space-between; border-bottom: 1px solid #E0E2EC; padding-bottom: 14px; margin-bottom: 14px; }
            .title { color: #15345B; font-size: 16px; font-weight: bold; margin: 0; }
            .sub { color: #718096; font-size: 12px; margin: 4px 0 0 0; }
            .badge { display: inline-block; background: #15345B; color: #ffffff; font-size: 11px; padding: 4px 8px; text-transform: uppercase; border-radius: 3px; }
            .mono { font-family: monospace; color: #15345B; font-size: 13px; margin: 6px 0 0 0; }
            .meta { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; background: #F5F7FA; border: 1px solid #E0E2EC; padding: 12px; font-size: 12px; margin-bottom: 14px; }
            table { width: 100%; border-collapse: collapse; font-size: 13px; }
            th, td { border: 1px solid #E0E2EC; padding: 8px 10px; text-align: left; }
            th { background: #F1F0F4; color: #172B4D; }
            .right { text-align: right; }
            tfoot td { background: #EBF1FF; color: #15345B; font-weight: bold; }
            .footer { display: flex; justify-content: space-between; align-items: flex-end; margin-top: 24px; font-size: 12px; }
            .sig-line { border-bottom: 1px solid #74777F; width: 150px; height: 28px; margin-bottom: 4px; }
          </style>
        </head>
        <body>
          <article class="receipt">
            <div class="header">
              <div>
                <h1 class="title">$collegeName</h1>
                <p class="sub">$address</p>
              </div>
              <div class="right">
                <span class="badge">$typeLabel</span>
                <p class="mono">#$receiptNo</p>
              </div>
            </div>
            <div class="meta">
              <div><strong>Student Name</strong><br>$studentName</div>
              <div><strong>Payment Date</strong><br>$dateStr</div>
              <div><strong>Student ID</strong><br><span style="font-family:monospace;color:#15345B;">$studentId</span></div>
              <div><strong>Course &amp; Period</strong><br>$courseInfo</div>
              $refBlock
            </div>
            <table>
              <thead>
                <tr>
                  <th>Fee Head</th>
                  <th class="right">Amount (₹)</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>$feeHead</td>
                  <td class="right">$amountFormatted</td>
                </tr>
              </tbody>
              <tfoot>
                <tr>
                  <td>Total Recorded (Mode: $mode)</td>
                  <td class="right">₹$amountFormatted</td>
                </tr>
              </tfoot>
            </table>
            <div class="footer">
              <div>
                <div>Balance Remaining: <strong style="color:#16865B;">₹$balanceFormatted</strong></div>
                <div class="sub">System-generated immutable receipt • Valid with authorized seal</div>
              </div>
              <div class="right">
                <div class="sig-line"></div>
                <div style="color:#15345B;font-weight:bold;">Authorized Signature</div>
              </div>
            </div>
          </article>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context).apply {
        this.settings.javaScriptEnabled = false
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null && view != null) {
                    val jobName = "Nexora_Receipt_${transaction.receiptNumber}"
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    val attrs = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build()
                    printManager.print(jobName, adapter, attrs)
                }
            }
        }
    }
    retainedPrintWebView = webView
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun esc(value: String): String = TextUtils.htmlEncode(value)
