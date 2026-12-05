package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class StagedPage(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val isFromPdf: Boolean,
    val bitmap: Bitmap,
    val pdfBytes: ByteArray? = null,
    val pageJpegs: List<ByteArray> = emptyList(),
    val pageCount: Int = 1
)

object MaterialMediaLoader {
    private const val TAG = "MaterialMediaLoader"
    private const val MAX_DIMENSION = 1024
    private const val THUMB_DIMENSION = 320
    private const val MAX_INLINE_PDF_BYTES = 3 * 1024 * 1024 // 3 MB threshold for native PDF
    private const val FALLBACK_MAX_PDF_PAGES = 50

    fun createCameraOutputUri(context: Context): Uri {
        val dir = File(context.cacheDir, "captured_pages").apply { mkdirs() }
        val file = File(dir, "page_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun loadImageUri(context: Context, uri: Uri, indexLabel: String): StagedPage? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext null

                val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION)
                if (scaled !== decoded) decoded.recycle()
                val name = resolveDisplayName(context, uri) ?: indexLabel
                StagedPage(label = name, isFromPdf = false, bitmap = scaled)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load image URI: $uri", e)
                null
            }
        }

    suspend fun loadPdfUri(context: Context, uri: Uri): List<StagedPage> =
        withContext(Dispatchers.IO) {
            val baseName = resolveDisplayName(context, uri)?.removeSuffix(".pdf") ?: "Documento PDF"
            try {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                // ALWAYS copy to a local seekable temp file before opening PdfRenderer!
                // Many Android/MIUI/Drive SAF URIs return non-seekable streams that cause PdfRenderer to fail.
                val jpegPages = mutableListOf<ByteArray>()
                var thumbBitmap: Bitmap? = null
                var totalPages = 1
                var tempPdfFile: File? = null
                try {
                    if (rawBytes != null && rawBytes.isNotEmpty()) {
                        tempPdfFile = File(context.cacheDir, "render_${System.currentTimeMillis()}.pdf").apply {
                            writeBytes(rawBytes)
                        }
                        ParcelFileDescriptor.open(tempPdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                            PdfRenderer(descriptor).use { renderer ->
                                totalPages = renderer.pageCount.coerceAtLeast(1)
                                val count = totalPages.coerceAtMost(FALLBACK_MAX_PDF_PAGES)
                                for (i in 0 until count) {
                                    renderer.openPage(i).use { page ->
                                        val scale = minOf(
                                            1100f / page.width.coerceAtLeast(1),
                                            1100f / page.height.coerceAtLeast(1),
                                            1.8f
                                        )
                                        val w = (page.width * scale).toInt().coerceAtLeast(320)
                                        val h = (page.height * scale).toInt().coerceAtLeast(320)
                                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                        Canvas(bmp).drawColor(Color.WHITE)
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                        val bytes = ByteArrayOutputStream().use { out ->
                                            bmp.compress(Bitmap.CompressFormat.JPEG, 76, out)
                                            out.toByteArray()
                                        }
                                        jpegPages += bytes

                                        if (i == 0) {
                                            thumbBitmap = scaleDownIfNeeded(bmp, THUMB_DIMENSION)
                                            if (thumbBitmap !== bmp) bmp.recycle()
                                        } else {
                                            bmp.recycle()
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "PdfRenderer failed on local temp file for $baseName: ${e.message}", e)
                } finally {
                    tempPdfFile?.delete()
                }

                val preview = thumbBitmap ?: Bitmap.createBitmap(160, 200, Bitmap.Config.ARGB_8888).apply {
                    Canvas(this).drawColor(Color.WHITE)
                }

                if (rawBytes != null && rawBytes.isNotEmpty() && rawBytes.size <= MAX_INLINE_PDF_BYTES) {
                    Log.d(TAG, "Loaded native PDF '$baseName': $totalPages pages, ${rawBytes.size / 1024}KB (+${jpegPages.size} saved page images)")
                    return@withContext listOf(
                        StagedPage(
                            label = "$baseName ($totalPages pag.)",
                            isFromPdf = true,
                            bitmap = preview,
                            pdfBytes = rawBytes,
                            pageJpegs = jpegPages,
                            pageCount = totalPages
                        )
                    )
                }

                if (jpegPages.isEmpty()) return@withContext emptyList()
                val totalKb = jpegPages.sumOf { it.size } / 1024
                Log.d(TAG, "Compressed heavy PDF '$baseName': ${jpegPages.size} pages -> ${totalKb}KB total")
                listOf(
                    StagedPage(
                        label = "$baseName (${jpegPages.size} pag.)",
                        isFromPdf = true,
                        bitmap = preview,
                        pageJpegs = jpegPages,
                        pageCount = jpegPages.size
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load PDF URI: $uri", e)
                emptyList()
            }
        }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var w = width
        var h = height
        while (w / 2 > maxDim || h / 2 > maxDim) {
            w /= 2
            h /= 2
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
