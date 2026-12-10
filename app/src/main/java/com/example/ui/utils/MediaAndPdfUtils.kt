package com.example.ui.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.ui.viewmodel.AttachedPdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_INLINE_PDF_BYTES = 19 * 1024 * 1024 // Keep under 20MB Gemini inline limit

suspend fun decodeBitmapFromUri(
    context: Context,
    uri: Uri,
    maxDimension: Int = 1280
): Bitmap? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
    }
    val rawWidth = bounds.outWidth
    val rawHeight = bounds.outHeight
    if (rawWidth <= 0 || rawHeight <= 0) return@withContext null

    var sampleSize = 1
    while (max(rawWidth / sampleSize, rawHeight / sampleSize) > maxDimension * 2) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = resolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, decodeOpts)
    } ?: return@withContext null

    val largest = max(decoded.width, decoded.height)
    if (largest <= maxDimension) {
        decoded
    } else {
        val scale = maxDimension.toFloat() / largest.toFloat()
        val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it != decoded) decoded.recycle()
        }
    }
}

suspend fun readPdfFromUri(
    context: Context,
    uri: Uri
): Result<AttachedPdf> = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        var displayName = "Document.pdf"
        var reportedSize = -1L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) {
                    displayName = cursor.getString(nameIndex) ?: displayName
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    reportedSize = cursor.getLong(sizeIndex)
                }
            }
        }

        if (reportedSize > MAX_INLINE_PDF_BYTES) {
            return@withContext Result.failure(
                IllegalArgumentException("PDF file is too large (${reportedSize / (1024 * 1024)} MB). Maximum inline size is 19 MB.")
            )
        }

        val bytes = resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(chunk)
                if (read == -1) break
                total += read
                if (total > MAX_INLINE_PDF_BYTES) {
                    return@withContext Result.failure(
                        IllegalArgumentException("PDF exceeds the 19 MB inline limit for Gemini analysis.")
                    )
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected PDF."))

        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Selected PDF file is empty."))
        }

        val previewBitmap = renderFirstPdfPage(context, uri)
        Result.success(
            AttachedPdf(
                fileName = displayName,
                sizeBytes = bytes.size.toLong(),
                bytes = bytes,
                previewBitmap = previewBitmap
            )
        )
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun renderFirstPdfPage(context: Context, uri: Uri): Bitmap? {
    return try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val targetWidth = 360
                    val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val targetHeight = (targetWidth * ratio).roundToInt().coerceIn(200, 560)
                    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
        }
    } catch (_: Exception) {
        null
    }
}

suspend fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    titlePrefix: String = "SAARA_AI"
): Result<Uri> = withContext(Dispatchers.IO) {
    try {
        val fileName = "${titlePrefix}_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SAARA_AI")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext Result.failure(IllegalStateException("Could not create MediaStore entry."))

        resolver.openOutputStream(uri)?.use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw IllegalStateException("Failed to encode PNG image.")
            }
        } ?: throw IllegalStateException("Unable to open gallery output stream.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        Result.success(uri)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun shareImageUri(context: Context, imageUri: Uri, prompt: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        putExtra(Intent.EXTRA_TEXT, "Created with SAARA AI: $prompt")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share SAARA AI Artwork"))
}

fun formatByteSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes / (1024f * 1024f))
    }
}
