package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Local persistent store of original source pages (PDF pages / book photos) per StudyWorld.
 * Allows instant offline browsing, pinch-to-zoom, paragraph page crops, keyword zoom,
 * and visual enrichment across the app without hitting Firestore's 1 MB document limit.
 */
object SourcePageStore {
    private const val TAG = "SourcePageStore"
    private const val ROOT_DIR = "source_pages"
    private const val COVERS_DIR = "world_covers"
    private const val VISUAL_CROPS_DIR = "visual_crops"
    private const val CHILD_AVATAR_FILE = "child_profile_avatar.jpg"

    private fun visualCropFile(context: Context, worldId: String, pageNumber1Based: Int): File {
        val safe = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val dir = File(File(context.filesDir, VISUAL_CROPS_DIR), safe).apply { mkdirs() }
        return File(dir, "crop_%03d.jpg".format(pageNumber1Based))
    }

    suspend fun saveVisualCrop(
        context: Context,
        worldId: String,
        pageNumber1Based: Int,
        sourceBitmap: Bitmap,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val l = (sourceBitmap.width * leftFrac.coerceIn(0f, 0.92f)).toInt()
            val t = (sourceBitmap.height * topFrac.coerceIn(0f, 0.92f)).toInt()
            val r = (sourceBitmap.width * rightFrac.coerceIn(leftFrac + 0.08f, 1f)).toInt()
            val b = (sourceBitmap.height * bottomFrac.coerceIn(topFrac + 0.08f, 1f)).toInt()
            val w = (r - l).coerceAtLeast(32).coerceAtMost(sourceBitmap.width - l)
            val h = (b - t).coerceAtLeast(32).coerceAtMost(sourceBitmap.height - t)
            val cropped = Bitmap.createBitmap(sourceBitmap, l, t, w, h)
            val file = visualCropFile(context, worldId, pageNumber1Based)
            file.outputStream().use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            cropped
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving visual crop for $worldId page $pageNumber1Based", e)
            null
        }
    }

    suspend fun saveVisualCropBytes(
        context: Context,
        worldId: String,
        pageNumber1Based: Int,
        imageBytes: ByteArray
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = visualCropFile(context, worldId, pageNumber1Based)
            file.writeBytes(imageBytes)
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving AI recreated visual crop for $worldId page $pageNumber1Based", e)
            null
        }
    }

    suspend fun loadVisualCrop(
        context: Context,
        worldId: String,
        pageNumber1Based: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = visualCropFile(context, worldId, pageNumber1Based)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteVisualCrop(context: Context, worldId: String, pageNumber1Based: Int) {
        try {
            visualCropFile(context, worldId, pageNumber1Based).delete()
        } catch (_: Exception) {
        }
    }

    private fun coverFile(context: Context, worldId: String): File {
        val safe = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(File(context.filesDir, COVERS_DIR).apply { mkdirs() }, "$safe.jpg")
    }

    suspend fun saveWorldCoverImage(context: Context, worldId: String, imageBytes: ByteArray): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val file = coverFile(context, worldId)
                file.writeBytes(imageBytes)
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving AI cover for $worldId", e)
                null
            }
        }

    suspend fun loadWorldCoverImage(context: Context, worldId: String): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val file = coverFile(context, worldId)
                if (!file.exists()) return@withContext null
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (_: Exception) {
                null
            }
        }

    fun hasWorldCoverImage(context: Context, worldId: String): Boolean =
        coverFile(context, worldId).exists()

    fun deleteWorldCoverImage(context: Context, worldId: String) {
        try {
            coverFile(context, worldId).delete()
        } catch (_: Exception) {
        }
    }

    suspend fun copyPagesToNewWorld(
        context: Context,
        oldWorldId: String,
        newWorldId: String
    ) = withContext(Dispatchers.IO) {
        val oldFiles = getPageFiles(context, oldWorldId)
        if (oldFiles.isNotEmpty()) {
            val destDir = worldDir(context, newWorldId).apply { mkdirs() }
            oldFiles.forEachIndexed { idx, src ->
                try {
                    src.copyTo(File(destDir, "page_%03d.jpg".format(idx + 1)), overwrite = true)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed copying page ${src.name}: ${e.message}")
                }
            }
        }
        // Also carry over any existing pre-cropped visual study images so pages 1..N stay intact!
        val safeOld = oldWorldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeNew = newWorldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val oldCropDir = File(File(context.filesDir, VISUAL_CROPS_DIR), safeOld)
        if (oldCropDir.exists()) {
            val newCropDir = File(File(context.filesDir, VISUAL_CROPS_DIR), safeNew).apply { mkdirs() }
            oldCropDir.listFiles()?.forEach { f ->
                try {
                    f.copyTo(File(newCropDir, f.name), overwrite = true)
                } catch (_: Exception) {
                }
            }
        }
    }

    suspend fun saveChildAvatar(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val loaded = MaterialMediaLoader.loadImageUri(context, uri, "avatar")?.bitmap ?: return@withContext null
            val side = minOf(loaded.width, loaded.height)
            val x = ((loaded.width - side) / 2).coerceAtLeast(0)
            val y = ((loaded.height - side) / 2).coerceAtLeast(0)
            val square = Bitmap.createBitmap(loaded, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(square, 512, 512, true)
            if (square !== loaded) square.recycle()
            if (loaded !== scaled) loaded.recycle()
            val outFile = File(context.filesDir, CHILD_AVATAR_FILE)
            outFile.outputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            scaled
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving child profile avatar", e)
            null
        }
    }

    suspend fun loadChildAvatar(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, CHILD_AVATAR_FILE)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    private fun worldDir(context: Context, worldId: String): File {
        val safeId = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(File(context.filesDir, ROOT_DIR), safeId)
    }

    suspend fun saveStagedPagesForWorld(
        context: Context,
        worldId: String,
        stagedItems: List<StagedPage>,
        append: Boolean
    ): Int = withContext(Dispatchers.IO) {
        val dir = worldDir(context, worldId).apply { mkdirs() }
        val startIndex = if (append) {
            getPageFiles(context, worldId).size + 1
        } else {
            dir.listFiles()?.forEach { it.delete() }
            1
        }

        var nextPage = startIndex
        for (item in stagedItems) {
            if (item.pageJpegs.isNotEmpty()) {
                for (jpegBytes in item.pageJpegs) {
                    writePageFile(dir, nextPage++, jpegBytes)
                }
            } else if (!item.bitmap.isRecycled) {
                val bytes = ByteArrayOutputStream().use { out ->
                    item.bitmap.compress(Bitmap.CompressFormat.JPEG, 84, out)
                    out.toByteArray()
                }
                writePageFile(dir, nextPage++, bytes)
            }
        }
        val savedCount = nextPage - startIndex
        Log.i(TAG, "Saved $savedCount source pages for world=$worldId in ${dir.absolutePath}")
        savedCount
    }

    private fun writePageFile(dir: File, pageNumber: Int, bytes: ByteArray) {
        try {
            val file = File(dir, "page_%03d.jpg".format(pageNumber))
            file.writeBytes(bytes)
        } catch (e: Exception) {
            Log.e(TAG, "Failed writing page $pageNumber", e)
        }
    }

    fun getPageFiles(context: Context, worldId: String): List<File> {
        val dir = worldDir(context, worldId)
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".jpg", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    fun getPageFile(context: Context, worldId: String, pageNumber1Based: Int): File? {
        val files = getPageFiles(context, worldId)
        if (files.isEmpty()) return null
        val idx = (pageNumber1Based - 1).coerceIn(0, files.lastIndex)
        return files.getOrNull(idx)
    }

    fun deletePagesForWorld(context: Context, worldId: String) {
        try {
            worldDir(context, worldId).deleteRecursively()
            coverFile(context, worldId).delete()
            val safe = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            File(File(context.filesDir, VISUAL_CROPS_DIR), safe).deleteRecursively()
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting source pages for $worldId: ${e.message}")
        }
    }

    /**
     * Loads a crisp cropped region of a source page ("TOP", "MIDDLE", "BOTTOM", or "FULL")
     * with generous overlap so lines of text are never clipped mid-sentence.
     */
    suspend fun loadRegionBitmap(
        file: File,
        region: String = "FULL",
        maxSampleWidth: Int = 1200
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / (sample * 2) >= maxSampleWidth) {
                sample *= 2
            }
            val full = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return@withContext null

            val norm = region.trim().uppercase()
            if (norm == "FULL" || full.height < 200) return@withContext full

            val (startFrac, heightFrac) = when (norm) {
                "TOP" -> 0.0f to 0.46f
                "MIDDLE" -> 0.26f to 0.48f
                "BOTTOM" -> 0.52f to 0.48f
                else -> 0.0f to 1.0f
            }
            val y = (full.height * startFrac).toInt().coerceIn(0, full.height - 1)
            val h = (full.height * heightFrac).toInt().coerceIn(1, full.height - y)
            val cropped = Bitmap.createBitmap(full, 0, y, full.width, h)
            if (cropped !== full) full.recycle()
            cropped
        } catch (e: Exception) {
            Log.e(TAG, "Failed loading bitmap from ${file.name}", e)
            null
        }
    }
}
