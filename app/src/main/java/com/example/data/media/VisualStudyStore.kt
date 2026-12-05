package com.example.data.media

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class VisualHotspot(
    val id: String,
    val number: Int,
    val xFrac: Float,
    val yFrac: Float,
    val partName: String,
    val conceptSummary: String,
    val bulletPoints: List<String> = emptyList(),
    val keywords: List<String> = emptyList()
)

data class SchematicRow(
    val label: String,
    val detail: String
)

data class VisualPageAnalysis(
    val pageNumber: Int,
    val illustrationTitle: String,
    val isRecreatedByAi: Boolean = false,
    val hasIllustration: Boolean = true,
    val cropLeftFrac: Float = 0.05f,
    val cropTopFrac: Float = 0.05f,
    val cropRightFrac: Float = 0.95f,
    val cropBottomFrac: Float = 0.95f,
    val recreatePrompt: String = "",
    val schematicSummary: List<SchematicRow> = emptyList(),
    val hotspots: List<VisualHotspot> = emptyList()
)

/**
 * Persistent local cache of AI Visual Study analyses (auto-crop coordinates,
 * schematic summaries, and clickable interactive image hotspots) per world & page.
 */
object VisualStudyStore {
    private const val TAG = "VisualStudyStore"
    private const val ROOT_DIR = "visual_study"

    private fun pageFile(context: Context, worldId: String, pageNumber1Based: Int): File {
        val safe = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val dir = File(File(context.filesDir, ROOT_DIR), safe).apply { mkdirs() }
        return File(dir, "page_%03d.json".format(pageNumber1Based))
    }

    suspend fun saveAnalysis(
        context: Context,
        worldId: String,
        analysis: VisualPageAnalysis
    ) = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("pageNumber", analysis.pageNumber)
                put("illustrationTitle", analysis.illustrationTitle)
                put("isRecreatedByAi", analysis.isRecreatedByAi)
                put("hasIllustration", analysis.hasIllustration)
                put("cropLeftFrac", analysis.cropLeftFrac.toDouble())
                put("cropTopFrac", analysis.cropTopFrac.toDouble())
                put("cropRightFrac", analysis.cropRightFrac.toDouble())
                put("cropBottomFrac", analysis.cropBottomFrac.toDouble())
                put("recreatePrompt", analysis.recreatePrompt)
                put(
                    "schematicSummary",
                    JSONArray().apply {
                        analysis.schematicSummary.forEach { row ->
                            put(
                                JSONObject().apply {
                                    put("label", row.label)
                                    put("detail", row.detail)
                                }
                            )
                        }
                    }
                )
                put(
                    "hotspots",
                    JSONArray().apply {
                        analysis.hotspots.forEach { hs ->
                            put(
                                JSONObject().apply {
                                    put("id", hs.id)
                                    put("number", hs.number)
                                    put("xFrac", hs.xFrac.toDouble())
                                    put("yFrac", hs.yFrac.toDouble())
                                    put("partName", hs.partName)
                                    put("conceptSummary", hs.conceptSummary)
                                    put("bulletPoints", JSONArray(hs.bulletPoints))
                                    put("keywords", JSONArray(hs.keywords))
                                }
                            )
                        }
                    }
                )
            }
            pageFile(context, worldId, analysis.pageNumber).writeText(root.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving visual study analysis for $worldId page ${analysis.pageNumber}", e)
        }
    }

    suspend fun loadAnalysis(
        context: Context,
        worldId: String,
        pageNumber1Based: Int
    ): VisualPageAnalysis? = withContext(Dispatchers.IO) {
        try {
            val file = pageFile(context, worldId, pageNumber1Based)
            if (!file.exists()) return@withContext null
            val obj = JSONObject(file.readText())
            val schemArr = obj.optJSONArray("schematicSummary")
            val schem = if (schemArr != null) {
                (0 until schemArr.length()).mapNotNull { i ->
                    val r = schemArr.optJSONObject(i) ?: return@mapNotNull null
                    val lbl = r.optString("label").trim()
                    val det = r.optString("detail").trim()
                    if (lbl.isNotBlank() || det.isNotBlank()) SchematicRow(lbl, det) else null
                }
            } else emptyList()

            val hsArr = obj.optJSONArray("hotspots")
            val hotspots = if (hsArr != null) {
                (0 until hsArr.length()).mapNotNull { i ->
                    val h = hsArr.optJSONObject(i) ?: return@mapNotNull null
                    val bulletsArr = h.optJSONArray("bulletPoints")
                    val bullets = if (bulletsArr != null) {
                        (0 until bulletsArr.length()).mapNotNull { j -> bulletsArr.optString(j).takeIf { it.isNotBlank() } }
                    } else emptyList()
                    val kwArr = h.optJSONArray("keywords")
                    val kws = if (kwArr != null) {
                        (0 until kwArr.length()).mapNotNull { j -> kwArr.optString(j).takeIf { it.isNotBlank() } }
                    } else emptyList()
                    VisualHotspot(
                        id = h.optString("id", "hs_${i + 1}"),
                        number = h.optInt("number", i + 1),
                        xFrac = h.optDouble("xFrac", 0.5).toFloat().coerceIn(0.06f, 0.94f),
                        yFrac = h.optDouble("yFrac", 0.5).toFloat().coerceIn(0.06f, 0.94f),
                        partName = h.optString("partName", "Parte ${i + 1}"),
                        conceptSummary = h.optString("conceptSummary"),
                        bulletPoints = bullets,
                        keywords = kws
                    )
                }
            } else emptyList()

            VisualPageAnalysis(
                pageNumber = obj.optInt("pageNumber", pageNumber1Based),
                illustrationTitle = obj.optString("illustrationTitle", "Immagine Pagina $pageNumber1Based"),
                isRecreatedByAi = obj.optBoolean("isRecreatedByAi", false),
                hasIllustration = obj.optBoolean("hasIllustration", true),
                cropLeftFrac = obj.optDouble("cropLeftFrac", 0.05).toFloat(),
                cropTopFrac = obj.optDouble("cropTopFrac", 0.05).toFloat(),
                cropRightFrac = obj.optDouble("cropRightFrac", 0.95).toFloat(),
                cropBottomFrac = obj.optDouble("cropBottomFrac", 0.95).toFloat(),
                recreatePrompt = obj.optString("recreatePrompt"),
                schematicSummary = schem,
                hotspots = hotspots
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading visual study analysis for $worldId page $pageNumber1Based: ${e.message}")
            null
        }
    }

    suspend fun copyToNewWorld(context: Context, oldWorldId: String, newWorldId: String) =
        withContext(Dispatchers.IO) {
            try {
                val safeOld = oldWorldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val safeNew = newWorldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val oldDir = File(File(context.filesDir, ROOT_DIR), safeOld)
                if (!oldDir.exists()) return@withContext
                val newDir = File(File(context.filesDir, ROOT_DIR), safeNew).apply { mkdirs() }
                oldDir.listFiles()?.forEach { f ->
                    try {
                        f.copyTo(File(newDir, f.name), overwrite = true)
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
            }
        }

    fun deleteForWorld(context: Context, worldId: String) {
        try {
            val safe = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            File(File(context.filesDir, ROOT_DIR), safe).deleteRecursively()
        } catch (_: Exception) {
        }
    }
}
