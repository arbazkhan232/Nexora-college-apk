package com.example.core.print

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream

/**
 * Generates real, ISO-compliant, camera-scannable QR codes using ZXing Core.
 * Payloads carry verifiable institutional metadata (never unmasked PII or fake URLs).
 */
object QrCodeGenerator {

    fun buildVerificationPayload(
        collegeShortName: String,
        documentNumber: String,
        documentType: String,
        studentId: String,
        issueDate: String,
        verificationCode: String
    ): String {
        val org = collegeShortName.ifBlank { "NEXORA" }.take(24)
        return "NXVERIFY|ORG=$org|DOC=$documentNumber|TYPE=$documentType|SID=$studentId|DATE=$issueDate|CODE=$verificationCode"
    }

    fun generateBitmap(content: String, sizePx: Int = 256): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val ink = Color.parseColor("#15345B")
            val bg = Color.WHITE
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) ink else bg
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun generateDataUri(content: String, sizePx: Int = 220): String? {
        val bmp = generateBitmap(content, sizePx) ?: return null
        return try {
            val stream = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val b64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            "data:image/png;base64,$b64"
        } catch (_: Exception) {
            null
        } finally {
            bmp.recycle()
        }
    }
}
