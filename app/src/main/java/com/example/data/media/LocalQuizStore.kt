package com.example.data.media

import android.content.Context
import android.util.Log
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local persistent per-category quiz bank per StudyWorld.
 * Allows EVERY ExerciseType category to hold a complete set covering ALL paragraphs
 * from start to finish (no 35-item total cap across all 12 categories).
 */
object LocalQuizStore {
    private const val TAG = "LocalQuizStore"
    private const val ROOT_DIR = "quiz_banks"

    private fun worldDir(context: Context, worldId: String): File {
        val safe = worldId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(File(context.filesDir, ROOT_DIR), safe)
    }

    suspend fun saveCategoryExercises(
        context: Context,
        worldId: String,
        type: ExerciseType,
        items: List<ExerciseItem>
    ) = withContext(Dispatchers.IO) {
        try {
            val dir = worldDir(context, worldId).apply { mkdirs() }
            val arr = JSONArray()
            items.forEach { ex ->
                arr.put(
                    JSONObject().apply {
                        put("id", ex.id)
                        put("type", ex.type.name)
                        put("difficultyLevel", ex.difficultyLevel)
                        put("topicTag", ex.topicTag)
                        put("prompt", ex.prompt)
                        put("options", JSONArray(ex.options))
                        put("expectedAnswer", ex.expectedAnswer)
                        put("hint", ex.hint)
                    }
                )
            }
            File(dir, "${type.name}.json").writeText(arr.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving local quizzes for $worldId/${type.name}", e)
        }
    }

    suspend fun loadAllLocalExercises(
        context: Context,
        worldId: String
    ): Map<ExerciseType, List<ExerciseItem>> = withContext(Dispatchers.IO) {
        val dir = worldDir(context, worldId)
        if (!dir.exists()) return@withContext emptyMap()
        val result = mutableMapOf<ExerciseType, List<ExerciseItem>>()
        dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.forEach { file ->
            try {
                val typeName = file.name.removeSuffix(".json")
                val type = ExerciseType.fromRaw(typeName)
                val arr = JSONArray(file.readText())
                val list = (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    val optArr = obj.optJSONArray("options")
                    val opts = if (optArr != null) {
                        (0 until optArr.length()).mapNotNull { j -> optArr.optString(j).takeIf { it.isNotBlank() } }
                    } else emptyList()
                    ExerciseItem(
                        id = obj.optString("id"),
                        type = ExerciseType.fromRaw(obj.optString("type", type.name)),
                        difficultyLevel = obj.optInt("difficultyLevel", 2),
                        topicTag = obj.optString("topicTag"),
                        prompt = obj.optString("prompt"),
                        options = opts,
                        expectedAnswer = obj.optString("expectedAnswer"),
                        hint = obj.optString("hint")
                    )
                }
                if (list.isNotEmpty()) {
                    result[type] = list
                }
            } catch (e: Exception) {
                Log.w(TAG, "Skipping corrupt quiz cache ${file.name}: ${e.message}")
            }
        }
        result
    }

    fun deleteForWorld(context: Context, worldId: String) {
        try {
            worldDir(context, worldId).deleteRecursively()
        } catch (_: Exception) {
        }
    }
}
