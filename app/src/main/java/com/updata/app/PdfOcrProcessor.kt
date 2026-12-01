package com.updata.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class PdfOcrProcessor(private val context: Context) {
    suspend fun readPdf(uri: Uri): String {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalArgumentException("PDF tidak dapat dibuka")
        val renderer = PdfRenderer(pfd)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val text = StringBuilder()

        try {
            for (i in 0 until renderer.pageCount) {
                renderer.openPage(i).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    text.append(recognize(recognizer, bitmap)).append('\n')
                    bitmap.recycle()
                }
            }
        } finally {
            recognizer.close()
            renderer.close()
            pfd.close()
        }
        return text.toString()
    }

    private suspend fun recognize(recognizer: com.google.mlkit.vision.text.TextRecognizer, bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { cont.resume(it.text) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

    fun rowFromOcr(source: String, text: String): DataRow {
        val fields = mutableMapOf<String, String>()
        ExcelHeaders.headers.forEach { header -> fields[header] = "" }

        text.lines().forEach { line ->
            val clean = line.trim()
            if (clean.isBlank()) return@forEach
            for (header in ExcelHeaders.headers) {
                val normalizedHeader = header.lowercase()
                    .replace("/", " ")
                    .replace(Regex("[^a-z0-9 ]"), "")
                val normalizedLine = clean.lowercase().replace(":", "").replace("-", " ")
                if (normalizedLine.startsWith(normalizedHeader)) {
                    var value = clean.substringAfter(":", "")
                        .substringAfter("=", "")
                        .trim()
                    if (value.isBlank()) {
                        value = clean.replace(Regex("(?i)^${Regex.escape(header)}"), "")
                            .trim().trimStart(':', '-', '=').trim()
                    }
                    fields[header] = value
                    break
                }
            }
        }

        val id = fields["ID PELANGGAN"].orEmpty().ifBlank {
            fields["NO METER"].orEmpty().ifBlank { "${System.currentTimeMillis()}" }
        }
        fields["no"] = id
        return DataRow(id, source, fields)
    }
}
