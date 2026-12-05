package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorldArchetype(
    val displayName: String,
    val landmarkSubtitle: String,
    val defaultPrimaryHex: String,
    val defaultAccentHex: String
) {
    ANCIENT_HISTORY("Regno della Storia", "Colosseo, Foro e Acquedotti", "#E59A38", "#38E8FF"),
    COSMOS("Galassia del Sapere", "Pianeti, Orbite e Costellazioni", "#7C3AED", "#38E8FF"),
    BIOLOGY("Bio-Isola Vivente", "Albero della Vita e Bio-Cupole", "#10B981", "#38E8FF"),
    GEOGRAPHY("Atlante Sospeso", "Vette, Fiumi e Continenti", "#0EA5E9", "#FFC83D"),
    MATHEMATICS("Cittadella Geometrica", "Torri Cristallo e Poliedri", "#2D7DFF", "#EC4899"),
    LITERATURE("Valle delle Storie", "Archi di Libri e Penne d'Oro", "#A855F7", "#FFC83D"),
    SCIENCE_LAB("Laboratorio Stellare", "Reattori, Atomi e Bussole", "#06B6D4", "#FF9838"),
    ADVENTURE_ISLAND("Isola dell'Osservatorio", "Il Mondo del Professore", "#2D7DFF", "#38E8FF");

    companion object {
        fun fromRaw(raw: String?): WorldArchetype =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ADVENTURE_ISLAND
    }
}

enum class WorldZone(
    val key: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val accentHex: String
) {
    BIBLIOTECA("BIBLIOTECA", "Biblioteca del Sapere", "Biblioteca", "Ripasso immersivo illustrato e audio", "#38E8FF"),
    MAPPA("MAPPA", "Mappa dei Concetti", "Mappa", "Costellazione interattiva di idee", "#8B5CF6"),
    ARENA("ARENA", "Arena delle Sfide", "Arena", "Esercizi misti con correzione AI", "#FF9838"),
    FLASHCARD("FLASHCARD", "Sala delle Flashcard", "Flashcard", "Carte 3D a ripetizione intelligente", "#EC4899"),
    LABORATORIO("LABORATORIO", "Laboratorio", "Carica", "Foto, galleria e PDF del libro", "#2D7DFF"),
    VISIVO("VISIVO", "Studio Visivo", "Visivo", "Pagina per pagina con immagini e parole chiave", "#0284C7"),
    FONTI("FONTI", "Sfoglia le Fonti", "Fonti", "Sfoglia e ingrandisci le pagine del libro", "#10B981"),
    TORRE("TORRE", "Torre dell'Interrogazione", "Interroga", "Interrogazione orale con il Professore", "#FFC83D"),
    RISULTATI("RISULTATI", "Sala dei Risultati", "Risultati", "Progressi, voto e piano di ripasso", "#22D37A")
}

enum class ExerciseType(val labelIt: String, val shortHintIt: String) {
    GUIDED_WRITING("Scrivi con parole chiave", "Usa tutte le parole chiave nella tua risposta"),
    DEFINE_TERM("Definisci il concetto", "Scrivi una definizione chiara e precisa"),
    EXPLAIN_OWN_WORDS("Spiega con parole tue", "Racconta il concetto come a un compagno"),
    CAUSE_EFFECT("Causa ed effetto", "Spiega perché succede o cosa provoca"),
    FIND_ERROR("Trova e correggi l'errore", "Individua lo sbaglio e scrivi la frase giusta"),
    COMPARE_CONCEPTS("Confronta e collega", "Spiega somiglianze, differenze o legami"),
    GIVE_EXAMPLE("Fai un esempio concreto", "Applica la regola con un esempio reale"),
    OPEN_ANSWER("Domanda da verifica", "Rispondi in modo completo come in verifica"),
    FILL_BLANK("Completa la frase", "Inserisci le parole mancanti"),
    SEQUENCE_ORDER("Metti in ordine", "Riordina i passaggi dal primo all'ultimo"),
    TRUE_FALSE("Vero o Falso ragionato", "Scegli Vero o Falso e spiega perché"),
    MULTIPLE_CHOICE("Scelta multipla", "Scegli la risposta corretta");

    val isWritingOrOral: Boolean
        get() = this !in setOf(MULTIPLE_CHOICE, SEQUENCE_ORDER)

    companion object {
        fun fromRaw(raw: String?): ExerciseType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN_ANSWER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val explorerName: String = "Riccardo",
    val xp: Int = 0,
    val level: Int = 1,
    val streakDays: Int = 1,
    val totalStudyMinutes: Int = 0,
    val unlockedBadges: List<String> = emptyList(),
    val activeWorldId: String? = null,
    val checkUpIntervalMinutes: Int = 10,
    val highQuality3d: Boolean = true,
    val voiceEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val xpForNextLevel: Int get() = level * 200
    val xpInCurrentLevel: Int get() = xp % 200
    val levelTitle: String
        get() = when {
            level >= 10 -> "Gran Maestro dei Mondi"
            level >= 7 -> "Architetto delle Stelle"
            level >= 5 -> "Custode della Biblioteca"
            level >= 3 -> "Navigatore delle Idee"
            level >= 2 -> "Esploratore Curioso"
            else -> "Apprendista Avventuriero"
        }
}

data class StudySection(
    val id: String = "",
    val title: String = "",
    val explanation: String = "",
    val coreConcepts: List<String> = emptyList(),
    val definitions: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val examples: List<String> = emptyList(),
    val datesAndFigures: List<String> = emptyList(),
    val causeEffect: List<String> = emptyList(),
    val curiosity: String = "",
    val summary: String = "",
    val sourcePages: List<Int> = emptyList(),
    val focusRegion: String = "FULL" // TOP, MIDDLE, BOTTOM, FULL
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "explanation" to explanation,
        "coreConcepts" to coreConcepts,
        "definitions" to definitions,
        "keywords" to keywords,
        "examples" to examples,
        "datesAndFigures" to datesAndFigures,
        "causeEffect" to causeEffect,
        "curiosity" to curiosity,
        "summary" to summary,
        "sourcePages" to sourcePages,
        "focusRegion" to focusRegion
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): StudySection = StudySection(
            id = map["id"] as? String ?: "",
            title = map["title"] as? String ?: "",
            explanation = map["explanation"] as? String ?: "",
            coreConcepts = (map["coreConcepts"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            definitions = (map["definitions"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            keywords = (map["keywords"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            examples = (map["examples"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            datesAndFigures = (map["datesAndFigures"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            causeEffect = (map["causeEffect"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            curiosity = map["curiosity"] as? String ?: "",
            summary = map["summary"] as? String ?: "",
            sourcePages = (map["sourcePages"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
            focusRegion = (map["focusRegion"] as? String)?.ifBlank { "FULL" } ?: "FULL"
        )
    }
}

data class ConceptNode(
    val id: String = "",
    val label: String = "",
    val tier: Int = 1, // 0 = root, 1 = subtopic, 2 = detail/example
    val parentId: String = "",
    val explanation: String = "",
    val example: String = "",
    val emoji: String = "✦"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "label" to label,
        "tier" to tier,
        "parentId" to parentId,
        "explanation" to explanation,
        "example" to example,
        "emoji" to emoji
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ConceptNode = ConceptNode(
            id = map["id"] as? String ?: "",
            label = map["label"] as? String ?: "",
            tier = (map["tier"] as? Number)?.toInt() ?: 1,
            parentId = map["parentId"] as? String ?: "",
            explanation = map["explanation"] as? String ?: "",
            example = map["example"] as? String ?: "",
            emoji = map["emoji"] as? String ?: "✦"
        )
    }
}

data class ConceptEdge(
    val fromId: String = "",
    val toId: String = "",
    val relationLabel: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "fromId" to fromId,
        "toId" to toId,
        "relationLabel" to relationLabel
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ConceptEdge = ConceptEdge(
            fromId = map["fromId"] as? String ?: "",
            toId = map["toId"] as? String ?: "",
            relationLabel = map["relationLabel"] as? String ?: ""
        )
    }
}

data class ExerciseItem(
    val id: String = "",
    val type: ExerciseType = ExerciseType.OPEN_ANSWER,
    val difficultyLevel: Int = 1, // 1..5
    val topicTag: String = "",
    val prompt: String = "",
    val options: List<String> = emptyList(), // For MULTIPLE_CHOICE / SEQUENCE_ORDER / TRUE_FALSE
    val expectedAnswer: String = "",
    val hint: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "type" to type.name,
        "difficultyLevel" to difficultyLevel,
        "topicTag" to topicTag,
        "prompt" to prompt,
        "options" to options,
        "expectedAnswer" to expectedAnswer,
        "hint" to hint
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ExerciseItem = ExerciseItem(
            id = map["id"] as? String ?: "",
            type = ExerciseType.fromRaw(map["type"] as? String),
            difficultyLevel = (map["difficultyLevel"] as? Number)?.toInt() ?: 1,
            topicTag = map["topicTag"] as? String ?: "",
            prompt = map["prompt"] as? String ?: "",
            options = (map["options"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            expectedAnswer = map["expectedAnswer"] as? String ?: "",
            hint = map["hint"] as? String ?: ""
        )
    }
}

data class FlashcardItem(
    val id: String = "",
    val front: String = "",
    val back: String = "",
    val topicTag: String = "",
    val memoryHook: String = "",
    val masteryBox: Int = 0, // 0 = new/forgot, 1 = almost, 2 = consolidating, 3 = mastered
    val nextReviewEpochMs: Long = 0L,
    val reviewCount: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "front" to front,
        "back" to back,
        "topicTag" to topicTag,
        "memoryHook" to memoryHook,
        "masteryBox" to masteryBox,
        "nextReviewEpochMs" to nextReviewEpochMs,
        "reviewCount" to reviewCount
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): FlashcardItem = FlashcardItem(
            id = map["id"] as? String ?: "",
            front = map["front"] as? String ?: "",
            back = map["back"] as? String ?: "",
            topicTag = map["topicTag"] as? String ?: "",
            memoryHook = map["memoryHook"] as? String ?: "",
            masteryBox = (map["masteryBox"] as? Number)?.toInt() ?: 0,
            nextReviewEpochMs = (map["nextReviewEpochMs"] as? Number)?.toLong() ?: 0L,
            reviewCount = (map["reviewCount"] as? Number)?.toInt() ?: 0
        )
    }
}

data class StudyWorld(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val worldArchetype: WorldArchetype = WorldArchetype.ADVENTURE_ISLAND,
    val primaryHex: String = "#2D7DFF",
    val accentHex: String = "#38E8FF",
    val summary: String = "",
    val sourceType: String = "UPLOADED", // UPLOADED or DEMO_SAMPLE
    val sourcePageCount: Int = 1,
    val illegibleNotes: String? = null,
    val sections: List<StudySection> = emptyList(),
    val conceptNodes: List<ConceptNode> = emptyList(),
    val conceptEdges: List<ConceptEdge> = emptyList(),
    val exercises: List<ExerciseItem> = emptyList(),
    val flashcards: List<FlashcardItem> = emptyList(),
    val exploredZones: List<String> = emptyList(),
    val studiedSectionIds: List<String> = emptyList(),
    val masteryPercent: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val worldId: String = "",
    val worldTitle: String = "",
    val activityType: String = "EXERCISE",
    val questionText: String = "",
    val studentAnswer: String = "",
    val outcome: String = "CORRECT",
    val gradeTen: Int = 8,
    val comprehensionScore: Int = 4,
    val correctnessScore: Int = 4,
    val completenessScore: Int = 4,
    val precisionScore: Int = 4,
    val expressionScore: Int = 4,
    val feedback: String = "",
    val modelAnswer: String = "",
    val weakTopic: String? = null,
    val xpEarned: Int = 25,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReviewScheduleItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val worldId: String = "",
    val worldTitle: String = "",
    val topicTitle: String = "",
    val recommendedActivity: String = "FLASHCARD",
    val intervalLabel: String = "Domani",
    val dueDateEpochMs: Long = 0L,
    val difficultyWeight: Int = 3,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PedagogicalEvaluation(
    val outcome: String, // CORRECT, PARTIAL, NEEDS_RETRY
    val gradeTen: Int,
    val comprehensionScore: Int,
    val correctnessScore: Int,
    val completenessScore: Int,
    val precisionScore: Int,
    val expressionScore: Int,
    val professorFeedback: String,
    val whatWasRight: String,
    val whatIsMissing: String,
    val retryPrompt: String,
    val modelAnswer: String,
    val weakTopic: String?
)

data class InterrogationMessage(
    val id: String,
    val isProfessor: Boolean,
    val text: String,
    val evaluationHint: String = ""
)

data class InterrogationReport(
    val gradeTen: Int,
    val overallComment: String,
    val strengths: List<String>,
    val gapsToReview: List<String>,
    val expressionNote: String,
    val xpEarned: Int
)

data class ChatMessage(
    val id: String,
    val isProfessor: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class ProfessorContext(
    val screenName: String = "Mondo 3D",
    val worldTitle: String = "Isola dell'Osservatorio",
    val worldSummary: String = "",
    val focusedDetail: String = ""
)

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String
)

object BadgeCatalog {
    val all: List<BadgeInfo> = listOf(
        BadgeInfo("first_world", "Creatore di Mondi", "Hai trasformato le tue prime pagine in un mondo 3D!", "🌍"),
        BadgeInfo("curious_reader", "Esploratore della Biblioteca", "Hai completato un capitolo nella Biblioteca del Sapere.", "📚"),
        BadgeInfo("map_navigator", "Cartografo Stellare", "Hai esplorato i collegamenti nella Mappa dei Concetti.", "🧭"),
        BadgeInfo("brave_challenger", "Campione dell'Arena", "Hai completato esercizi ragionati con parole tue.", "⚔️"),
        BadgeInfo("error_master", "Forza dell'Impegno", "Hai trasformato un errore in una risposta ancora più forte!", "🔥"),
        BadgeInfo("flash_memory", "Memoria Lampo", "Hai allenato le Flashcard con la ripetizione intelligente.", "⚡"),
        BadgeInfo("tower_speaker", "Voce della Torre", "Hai affrontato un'interrogazione orale con il Professore!", "🏰"),
        BadgeInfo("checkup_star", "Mente Pronta", "Hai superato un Mini Check-Up del Professore.", "🌟")
    )
}
