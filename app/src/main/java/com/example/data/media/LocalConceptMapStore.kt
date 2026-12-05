package com.example.data.media

import android.content.Context
import android.util.Log
import com.example.data.model.ConceptEdge
import com.example.data.model.ConceptNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local persistent store for deep multi-level (Tier 0 -> 1 -> 2 -> 3, up to 80+ nodes)
 * Concept Maps per StudyWorld, bypassing Firestore's 40-node document rule cap while keeping
 * instant offline access.
 */
object LocalConceptMapStore {
    private const val TAG = "LocalConceptMapStore"
    private const val ROOT_DIR = "concept_maps"

    private fun mapFile(context: Context, worldId: String): File {
        val safe = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val dir = File(context.filesDir, ROOT_DIR).apply { mkdirs() }
        return File(dir, "$safe.json")
    }

    suspend fun saveMap(
        context: Context,
        worldId: String,
        nodes: List<ConceptNode>,
        edges: List<ConceptEdge>
    ) = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put(
                    "nodes",
                    JSONArray().apply {
                        nodes.forEach { n ->
                            put(
                                JSONObject().apply {
                                    put("id", n.id)
                                    put("label", n.label)
                                    put("tier", n.tier)
                                    put("parentId", n.parentId)
                                    put("explanation", n.explanation)
                                    put("example", n.example)
                                    put("emoji", n.emoji)
                                }
                            )
                        }
                    }
                )
                put(
                    "edges",
                    JSONArray().apply {
                        edges.forEach { e ->
                            put(
                                JSONObject().apply {
                                    put("fromId", e.fromId)
                                    put("toId", e.toId)
                                    put("relationLabel", e.relationLabel)
                                }
                            )
                        }
                    }
                )
            }
            mapFile(context, worldId).writeText(root.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving deep concept map for $worldId", e)
        }
    }

    suspend fun loadMap(
        context: Context,
        worldId: String
    ): Pair<List<ConceptNode>, List<ConceptEdge>>? = withContext(Dispatchers.IO) {
        try {
            val file = mapFile(context, worldId)
            if (!file.exists()) return@withContext null
            val obj = JSONObject(file.readText())
            val nArr = obj.optJSONArray("nodes") ?: return@withContext null
            val nodes = (0 until nArr.length()).mapNotNull { i ->
                val n = nArr.optJSONObject(i) ?: return@mapNotNull null
                val id = n.optString("id")
                val label = n.optString("label")
                if (id.isBlank() || label.isBlank()) return@mapNotNull null
                ConceptNode(
                    id = id,
                    label = label,
                    tier = n.optInt("tier", 1),
                    parentId = n.optString("parentId"),
                    explanation = n.optString("explanation"),
                    example = n.optString("example"),
                    emoji = n.optString("emoji")
                )
            }
            val eArr = obj.optJSONArray("edges")
            val edges = if (eArr != null) {
                (0 until eArr.length()).mapNotNull { i ->
                    val e = eArr.optJSONObject(i) ?: return@mapNotNull null
                    val fromId = e.optString("fromId")
                    val toId = e.optString("toId")
                    if (fromId.isBlank() || toId.isBlank()) return@mapNotNull null
                    ConceptEdge(
                        fromId = fromId,
                        toId = toId,
                        relationLabel = e.optString("relationLabel", "comprende")
                    )
                }
            } else emptyList()
            if (nodes.isEmpty()) null else nodes to edges
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading deep concept map for $worldId: ${e.message}")
            null
        }
    }

    fun deleteForWorld(context: Context, worldId: String) {
        try {
            mapFile(context, worldId).delete()
        } catch (_: Exception) {
        }
    }
}
