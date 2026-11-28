package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class StagedPage(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val isFromPdf: Boolean,
    val bitmap: Bitmap
)

object MaterialMediaLoader {
    private const val MAX_DIMENSION = 1280
    private const val MAX_PDF_PAGES = 8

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
            } catch (_: Exception) {
                null
            }
        }

    suspend fun loadPdfUri(context: Context, uri: Uri): List<StagedPage> =
        withContext(Dispatchers.IO) {
            val pages = mutableListOf<StagedPage>()
            val baseName = resolveDisplayName(context, uri)?.removeSuffix(".pdf") ?: "Documento PDF"
            try {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext emptyList()
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val count = renderer.pageCount.coerceAtMost(MAX_PDF_PAGES)
                        for (i in 0 until count) {
                            renderer.openPage(i).use { page ->
                                val scale = minOf(
                                    MAX_DIMENSION.toFloat() / page.width.coerceAtLeast(1),
                                    MAX_DIMENSION.toFloat() / page.height.coerceAtLeast(1),
                                    2.0f
                                )
                                val w = (page.width * scale).toInt().coerceAtLeast(320)
                                val h = (page.height * scale).toInt().coerceAtLeast(320)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(bmp)
                                canvas.drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pages += StagedPage(
                                    label = "$baseName — Pag. ${i + 1}",
                                    isFromPdf = true,
                                    bitmap = bmp
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Return any pages decoded before error
            }
            pages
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
