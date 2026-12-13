package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class OcrExtractionOutput(
    val fileName: String,
    val extractedText: String
)

object OfflinePayslipOcrEngine {

    private const val MAX_PDF_PAGES = 5
    private const val TARGET_RENDER_WIDTH_PX = 1800

    suspend fun extractTextFromDocument(
        context: Context,
        uri: Uri
    ): Result<OcrExtractionOutput> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(context, uri)
            val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            val isPdf = mimeType == "application/pdf" || fileName.lowercase().endsWith(".pdf")

            val text = if (isPdf) {
                extractPdfTextOffline(context, uri)
            } else {
                extractImageTextOffline(context, uri)
            }

            if (text.isBlank()) {
                error("No se pudo detectar texto legible en el documento. Prueba con una imagen más nítida o un PDF con texto claro.")
            }

            OcrExtractionOutput(
                fileName = fileName,
                extractedText = text.trim()
            )
        }
    }

    private suspend fun extractPdfTextOffline(context: Context, uri: Uri): String {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("No se pudo abrir el archivo PDF seleccionado.")

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            descriptor.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val pageCount = minOf(renderer.pageCount, MAX_PDF_PAGES)
                    if (pageCount <= 0) error("El PDF no contiene páginas válidas.")

                    val pagesText = StringBuilder()
                    for (pageIndex in 0 until pageCount) {
                        renderer.openPage(pageIndex).use { page ->
                            val scale = (TARGET_RENDER_WIDTH_PX.toFloat() / page.width.coerceAtLeast(1))
                                .coerceIn(1.5f, 3.0f)
                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                            val height = (page.height * scale).toInt().coerceAtLeast(1)

                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            try {
                                val canvas = Canvas(bitmap)
                                canvas.drawColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                val inputImage = InputImage.fromBitmap(bitmap, 0)
                                val recognized = awaitTask(recognizer.process(inputImage))
                                if (recognized.text.isNotBlank()) {
                                    if (pagesText.isNotEmpty()) pagesText.append('\n')
                                    pagesText.append(recognized.text)
                                }
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                    pagesText.toString()
                }
            }
        } finally {
            recognizer.close()
        }
    }

    private suspend fun extractImageTextOffline(context: Context, uri: Uri): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val inputImage = InputImage.fromFilePath(context, uri)
            awaitTask(recognizer.process(inputImage)).text
        } finally {
            recognizer.close()
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "nomina"
    }

    private suspend fun <T> awaitTask(task: Task<T>): T = suspendCancellableCoroutine { cont ->
        task.addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }.addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }.addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}
