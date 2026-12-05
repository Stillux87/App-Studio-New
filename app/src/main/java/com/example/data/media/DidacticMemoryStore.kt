package com.example.data.media

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 5 structured mastery levels for the Professor AI's persistent didactic memory.
 */
enum class MasteryLevel(val levelNum: Int, val labelIt: String, val emoji: String, val reviewIntervalDays: Int) {
    DA_IMPARARE(1, "Da imparare", "🌱", 1),
    IN_APPRENDIMENTO(2, "In apprendimento", "📘", 2),
    QUASI_ACQUISITO(3, "Quasi acquisito", "⭐", 4),
    ACQUISITO(4, "Acquisito", "🏅", 7),
    PADRONEGGIATO(5, "Padroneggiato", "🏆", 14);

    companion object {
        fun fromLevelNum(num: Int): MasteryLevel = entries.firstOrNull { it.levelNum == num } ?: DA_IMPARARE

        fun computeNext(current: MasteryLevel, gradeTen: Int, consecutiveSuccesses: Int): MasteryLevel {
            val target = when {
                gradeTen >= 9 && consecutiveSuccesses >= 2 -> PADRONEGGIATO
                gradeTen >= 8 -> ACQUISITO
                gradeTen >= 6 -> QUASI_ACQUISITO
                gradeTen >= 4 -> IN_APPRENDIMENTO
                else -> DA_IMPARARE
            }
            // Gradual progression/regression (never drops more than 1 level on a single bad attempt)
            return when {
                target.levelNum > current.levelNum -> fromLevelNum((current.levelNum + 1).coerceAtMost(5))
                target.levelNum < current.levelNum && gradeTen <= 5 -> fromLevelNum((current.levelNum - 1).coerceAtLeast(1))
                else -> current
            }
        }
    }
}

data class TopicMemoryRecord(
    val key: String,
    val worldId: String,
    val subject: String,
    val topicTitle: String,
    val masteryLevel: MasteryLevel = MasteryLevel.DA_IMPARARE,
    val attemptsCount: Int = 0,
    val correctCount: Int = 0,
    val consecutiveCorrect: Int = 0,
    val lastGradeTen: Int = 0,
    val bestGradeTen: Int = 0,
    val recurringErrors: List<String> = emptyList(),
    val preferredExplanationLevel: String = "SCOLASTICO",
    val lastReviewedEpochMs: Long = 0L,
    val nextReviewEpochMs: Long = 0L
)

/**
 * Persistent structured Didactic Memory for Il Professore AI.
 * Tracks every subject/topic's mastery (1..5), recurring mistakes, spaced-repetition due dates,
 * and preferred explanation style — giving the Professor real memory across sessions.
 */
object DidacticMemoryStore {
    private const val TAG = "DidacticMemoryStore"
    private const val FILE_NAME = "didactic_memory.json"

    private fun memoryFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun makeKey(subject: String, topicTitle: String): String =
        "${subject.trim().lowercase()}::${topicTitle.trim().lowercase()}"

    suspend fun loadAll(context: Context): List<TopicMemoryRecord> = withContext(Dispatchers.IO) {
        try {
            val file = memoryFile(context)
            if (!file.exists()) return@withContext emptyList()
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val key = o.optString("key")
                val topic = o.optString("topicTitle")
                if (key.isBlank() || topic.isBlank()) return@mapNotNull null
                val errArr = o.optJSONArray("recurringErrors")
                val errs = if (errArr != null) {
                    (0 until errArr.length()).mapNotNull { j -> errArr.optString(j).takeIf { it.isNotBlank() } }
                } else emptyList()
                TopicMemoryRecord(
                    key = key,
                    worldId = o.optString("worldId"),
                    subject = o.optString("subject", "Studio"),
                    topicTitle = topic,
                    masteryLevel = MasteryLevel.fromLevelNum(o.optInt("masteryLevel", 1)),
                    attemptsCount = o.optInt("attemptsCount", 0),
                    correctCount = o.optInt("correctCount", 0),
                    consecutiveCorrect = o.optInt("consecutiveCorrect", 0),
                    lastGradeTen = o.optInt("lastGradeTen", 0),
                    bestGradeTen = o.optInt("bestGradeTen", 0),
                    recurringErrors = errs,
                    preferredExplanationLevel = o.optString("preferredExplanationLevel", "SCOLASTICO"),
                    lastReviewedEpochMs = o.optLong("lastReviewedEpochMs", 0L),
                    nextReviewEpochMs = o.optLong("nextReviewEpochMs", 0L)
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading didactic memory: ${e.message}")
            emptyList()
        }
    }

    suspend fun saveAll(context: Context, records: List<TopicMemoryRecord>) = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray()
            records.take(300).forEach { r ->
                arr.put(
                    JSONObject().apply {
                        put("key", r.key)
                        put("worldId", r.worldId)
                        put("subject", r.subject)
                        put("topicTitle", r.topicTitle)
                        put("masteryLevel", r.masteryLevel.levelNum)
                        put("attemptsCount", r.attemptsCount)
                        put("correctCount", r.correctCount)
                        put("consecutiveCorrect", r.consecutiveCorrect)
                        put("lastGradeTen", r.lastGradeTen)
                        put("bestGradeTen", r.bestGradeTen)
                        put("recurringErrors", JSONArray(r.recurringErrors.takeLast(5)))
                        put("preferredExplanationLevel", r.preferredExplanationLevel)
                        put("lastReviewedEpochMs", r.lastReviewedEpochMs)
                        put("nextReviewEpochMs", r.nextReviewEpochMs)
                    }
                )
            }
            memoryFile(context).writeText(arr.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving didactic memory", e)
        }
    }

    suspend fun recordOutcome(
        context: Context,
        worldId: String,
        subject: String,
        topicTitle: String,
        gradeTen: Int,
        mistakeNote: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): List<TopicMemoryRecord> {
        val cleanTopic = topicTitle.trim().ifBlank { subject.trim().ifBlank { "Argomento" } }
        val cleanSubject = subject.trim().ifBlank { "Studio" }
        val key = makeKey(cleanSubject, cleanTopic)
        val existingList = loadAll(context).toMutableList()
        val idx = existingList.indexOfFirst { it.key == key }
        val prev = existingList.getOrNull(idx) ?: TopicMemoryRecord(
            key = key,
            worldId = worldId,
            subject = cleanSubject,
            topicTitle = cleanTopic
        )

        val isSuccess = gradeTen >= 7
        val nextConsecutive = if (isSuccess) prev.consecutiveCorrect + 1 else 0
        val nextMastery = MasteryLevel.computeNext(prev.masteryLevel, gradeTen, nextConsecutive)
        val updatedErrors = if (!mistakeNote.isNullOrBlank() && gradeTen < 8) {
            (prev.recurringErrors + mistakeNote.trim().take(160)).distinct().takeLast(5)
        } else {
            prev.recurringErrors
        }
        val nextDue = nowMs + nextMastery.reviewIntervalDays * 86_400_000L

        val updated = prev.copy(
            worldId = worldId.ifBlank { prev.worldId },
            masteryLevel = nextMastery,
            attemptsCount = prev.attemptsCount + 1,
            correctCount = prev.correctCount + if (isSuccess) 1 else 0,
            consecutiveCorrect = nextConsecutive,
            lastGradeTen = gradeTen,
            bestGradeTen = maxOf(prev.bestGradeTen, gradeTen),
            recurringErrors = updatedErrors,
            lastReviewedEpochMs = nowMs,
            nextReviewEpochMs = nextDue
        )

        if (idx >= 0) existingList[idx] = updated else existingList.add(0, updated)
        saveAll(context, existingList)
        return existingList
    }

    suspend fun deleteForWorld(context: Context, worldId: String): List<TopicMemoryRecord> {
        val remaining = loadAll(context).filterNot { it.worldId == worldId }
        saveAll(context, remaining)
        return remaining
    }

    fun getDueForReview(records: List<TopicMemoryRecord>, nowMs: Long = System.currentTimeMillis()): List<TopicMemoryRecord> =
        records.filter {
            it.masteryLevel.levelNum <= 2 || (it.nextReviewEpochMs in 1..nowMs)
        }.sortedWith(compareBy<TopicMemoryRecord> { it.masteryLevel.levelNum }.thenBy { it.nextReviewEpochMs })

    fun buildProfessorMemoryPromptDigest(records: List<TopicMemoryRecord>, activeSubject: String?): String {
        if (records.isEmpty()) return ""
        val relevant = if (!activeSubject.isNullOrBlank()) {
            records.filter { it.subject.equals(activeSubject, ignoreCase = true) }.ifEmpty { records }
        } else records
        val weak = relevant.filter { it.masteryLevel.levelNum <= 2 }.take(5)
        val strong = relevant.filter { it.masteryLevel.levelNum >= 4 }.take(4)
        return buildString {
            appendLine("MEMORIA DIDATTICA DI RICCARDO:")
            if (weak.isNotEmpty()) {
                appendLine("- Argomenti da rinforzare: " + weak.joinToString("; ") { r ->
                    val err = r.recurringErrors.lastOrNull()?.let { " (errore ricorrente: $it)" }.orEmpty()
                    "${r.topicTitle} [${r.masteryLevel.labelIt}, ultimo voto ${r.lastGradeTen}/10]$err"
                })
            }
            if (strong.isNotEmpty()) {
                appendLine("- Argomenti già acquisiti bene: " + strong.joinToString(", ") { "${it.topicTitle} (${it.masteryLevel.labelIt})" })
            }
        }.trim()
    }
}
