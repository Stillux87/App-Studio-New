package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ConceptEdge
import com.example.data.model.ConceptNode
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import com.example.data.model.FlashcardItem
import com.example.data.model.InterrogationMessage
import com.example.data.model.InterrogationReport
import com.example.data.model.PedagogicalEvaluation
import com.example.data.model.ProfessorContext
import com.example.data.model.StudySection
import com.example.data.model.StudyWorld
import com.example.data.model.WorldArchetype
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SynthesizedAudio(
    val bytes: ByteArray,
    val mimeType: String
)

data class InterrogationTurnResponse(
    val professorMessage: String,
    val quickFeedback: String,
    val questionNumber: Int,
    val readyToConclude: Boolean
)

class GeminiProfessorService {

    companion object {
        private const val TAG = "GeminiProfessorService"
        private const val PRIMARY_MODEL = "gemini-3.8-flash"
        private const val FAST_MODEL = "gemini-3.5-flash-lite"
        private const val TTS_MODEL = "gemini-3.1-flash-tts-preview"
    }

    private val studyWorldSchema: Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Titolo principale dell'argomento studiato (max 80 caratteri)"),
            "subject" to Schema.string("Materia scolastica in italiano, es. Storia, Scienze, Geografia, Matematica, Italiano"),
            "worldArchetype" to Schema.enumeration(
                values = WorldArchetype.entries.map { it.name },
                description = "Archetipo del mondo 3D più adatto al contenuto reale delle pagine"
            ),
            "primaryHex" to Schema.string("Colore principale esadecimale del tema, es. #E59A38"),
            "accentHex" to Schema.string("Colore luminoso secondario esadecimale, es. #38E8FF"),
            "summary" to Schema.string("Introduzione coinvolgente per Riccardo (9 anni) basata SOLO sul materiale"),
            "illegibleNotes" to Schema.string("Segnala eventuali parti sfocate o illeggibili, oppure stringa vuota", nullable = true),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Titolo sottoargomento"),
                        "explanation" to Schema.string("Spiegazione chiara ma completa per un bambino di 9 anni"),
                        "coreConcepts" to Schema.array(Schema.string()),
                        "definitions" to Schema.array(Schema.string()),
                        "keywords" to Schema.array(Schema.string()),
                        "examples" to Schema.array(Schema.string()),
                        "datesAndFigures" to Schema.array(Schema.string()),
                        "causeEffect" to Schema.array(Schema.string()),
                        "curiosity" to Schema.string("Curiosità pertinente (distinta dal libro se aggiuntiva)"),
                        "summary" to Schema.string("Breve riepilogo da ricordare")
                    )
                ),
                description = "3-6 sottoargomenti completi basati sul materiale caricato"
            ),
            "conceptNodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string("ID breve univoco, es. n0, n1"),
                        "label" to Schema.string("Etichetta sintetica leggibile su smartphone (max 30 caratteri)"),
                        "tier" to Schema.integer("0 per nodo radice, 1 per sottoargomento, 2 per dettaglio/esempio"),
                        "parentId" to Schema.string("ID del nodo padre o stringa vuota per la radice"),
                        "explanation" to Schema.string("Spiegazione chiara del nodo"),
                        "example" to Schema.string("Esempio concreto del concetto"),
                        "emoji" to Schema.string("Singola emoji rappresentativa")
                    )
                ),
                description = "7-12 nodi gerarchici per la mappa concettuale interattiva"
            ),
            "conceptEdges" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "fromId" to Schema.string(),
                        "toId" to Schema.string(),
                        "relationLabel" to Schema.string("Verbo o legame breve, es. causa, comprende, porta a")
                    )
                )
            ),
            "exercises" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(ExerciseType.entries.map { it.name }),
                        "difficultyLevel" to Schema.integer("Livello progressivo da 1 a 5"),
                        "topicTag" to Schema.string("Sottoargomento collegato"),
                        "prompt" to Schema.string("Testo della domanda o sfida"),
                        "options" to Schema.array(Schema.string(), "Opzioni per MULTIPLE_CHOICE, TRUE_FALSE o elementi in ordine CORRETTO per SEQUENCE_ORDER; array vuoto per risposte aperte"),
                        "expectedAnswer" to Schema.string("Risposta corretta di riferimento completa"),
                        "hint" to Schema.string("Suggerimento pedagogico senza svelare tutta la risposta")
                    )
                ),
                description = "6-8 esercizi misti privilegiando risposte aperte, spiega con parole tue, causa-effetto, trova l'errore, sequenze e solo 1-2 scelta multipla"
            ),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string("Domanda chiara sul fronte"),
                        "back" to Schema.string("Risposta precisa e memorizzabile sul retro"),
                        "topicTag" to Schema.string("Sottoargomento"),
                        "memoryHook" to Schema.string("Trucco di memoria divertente per Riccardo")
                    )
                ),
                description = "6-10 flashcard basate sui punti chiave da memorizzare"
            )
        ),
        optionalProperties = listOf("illegibleNotes")
    )

    private val evaluationSchema: Schema = Schema.obj(
        properties = mapOf(
            "outcome" to Schema.enumeration(listOf("CORRECT", "PARTIAL", "NEEDS_RETRY")),
            "gradeTen" to Schema.integer("Voto coerente da 1 a 10"),
            "comprehensionScore" to Schema.integer("Comprensione del concetto da 0 a 5"),
            "correctnessScore" to Schema.integer("Correttezza da 0 a 5"),
            "completenessScore" to Schema.integer("Completezza da 0 a 5"),
            "precisionScore" to Schema.integer("Precisione da 0 a 5"),
            "expressionScore" to Schema.integer("Capacità di espressione da 0 a 5"),
            "professorFeedback" to Schema.string("Reazione calda, paziente e motivante del Professore rivolta direttamente a Riccardo"),
            "whatWasRight" to Schema.string("Evidenzia ciò che Riccardo ha colto bene"),
            "whatIsMissing" to Schema.string("Spiega cosa manca o va chiarito senza umiliare"),
            "retryPrompt" to Schema.string("Invito gentile a riprovare con parole proprie, es. 'Vuoi provare a dirlo di nuovo con parole tue?'"),
            "modelAnswer" to Schema.string("Risposta modello chiara e pronta per essere esposta a scuola"),
            "weakTopic" to Schema.string("Concetto da ripassare se non ancora perfetto, oppure stringa vuota", nullable = true)
        ),
        optionalProperties = listOf("weakTopic")
    )

    private val interrogationTurnSchema: Schema = Schema.obj(
        properties = mapOf(
            "professorMessage" to Schema.string("Risposta naturale del Professore in italiano: commenta brevemente la risposta precedente e fai UNA sola nuova domanda o approfondimento (es. 'Mi spieghi perché?', 'Mi fai un esempio?')"),
            "quickFeedback" to Schema.string("Breve valutazione pedagogica di 1 frase per l'indicatore visivo"),
            "questionNumber" to Schema.integer("Numero progressivo della domanda"),
            "readyToConclude" to Schema.boolean("True dopo almeno 5 scambi completi se l'interrogazione ha coperto l'argomento")
        )
    )

    private val interrogationReportSchema: Schema = Schema.obj(
        properties = mapOf(
            "gradeTen" to Schema.integer("Voto indicativo coerente da 1 a 10"),
            "overallComment" to Schema.string("Commento finale incoraggiante del Professore per Riccardo"),
            "strengths" to Schema.array(Schema.string(), "Cosa Riccardo sa molto bene"),
            "gapsToReview" to Schema.array(Schema.string(), "Cosa ripassare nei prossimi giorni"),
            "expressionNote" to Schema.string("Osservazione sulla chiarezza espositiva")
        )
    )

    private val worldGeneratorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyWorldSchema
                temperature = 0.35f
            }
        )
    }

    private val evaluatorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = evaluationSchema
                temperature = 0.25f
            }
        )
    }

    private val interrogationTurnModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = interrogationTurnSchema
                temperature = 0.45f
            }
        )
    }

    private val interrogationReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = interrogationReportSchema
                temperature = 0.25f
            }
        )
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.55f
            }
        )
    }

    private val fastHelperModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                temperature = 0.45f
            }
        )
    }

    private val ttsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            }
        )
    }

    suspend fun analyzeMaterialToWorld(
        userId: String,
        pages: List<Bitmap>,
        existingWorld: StudyWorld? = null
    ): StudyWorld {
        require(pages.isNotEmpty()) { "Carica almeno una foto o una pagina PDF." }
        val existingContext = if (existingWorld != null) {
            """
            Stai AGGIORNANDO E ARRICCHENDO un percorso esistente chiamato "${existingWorld.title}" (${existingWorld.subject}).
            Sottoargomenti già presenti: ${existingWorld.sections.joinToString(", ") { it.title }}.
            Integra i nuovi contenuti delle nuove pagine senza perdere i concetti precedenti!
            """.trimIndent()
        } else {
            "Stai creando un NUOVO mondo di studio interattivo a partire dalle pagine allegate."
        }

        val prompt = """
            Sei IL PROFESSORE, un pedagogista esperto per la scuola primaria (Riccardo ha 9 anni).
            Analizza INTEGRALMENTE e in profondità tutte le immagini/pagine scolastiche fornite.
            $existingContext

            REGOLE OBBLIGATORIE:
            1. Non inventare informazioni non presenti nel materiale caricato. Se aggiungi una curiosità o analogia chiarificatrice, scrivi esplicitamente "(Nota del Professore)".
            2. Se una parte del testo nelle immagini è sfocata o illeggibile, segnalalo nel campo "illegibleNotes".
            3. Estrai TUTTI i concetti importanti, definizioni, parole chiave, date, personaggi, luoghi, regole, esempi, sequenze, relazioni causa-effetto e informazioni oggetto di interrogazione.
            4. Adatta il linguaggio a un bambino curioso e intelligente di 9 anni: chiaro, coinvolgente, mai banale.
            5. Scegli "worldArchetype" in base al contenuto REALE (es. ANCIENT_HISTORY per Antica Roma/storia antica, COSMOS per sistema solare/spazio, BIOLOGY per corpo umano/piante/animali, GEOGRAPHY per regioni/clima/mappe, MATHEMATICS per geometria/numeri/frazioni, LITERATURE per grammatica/storie/poesie, SCIENCE_LAB per fisica/chimica/esperimenti).
            6. Tutta la conoscenza (sections, conceptNodes, conceptEdges, exercises, flashcards) deve derivare in modo 100% coerente dallo stesso materiale!
            7. Negli esercizi, alterna le tipologie privilegiando recupero attivo: OPEN_ANSWER, EXPLAIN_OWN_WORDS, CAUSE_EFFECT, FIND_ERROR, FILL_BLANK, SEQUENCE_ORDER, TRUE_FALSE e al massimo 1-2 MULTIPLE_CHOICE.
            8. Rispondi esclusivamente in italiano.
        """.trimIndent()

        val response = try {
            withTimeout(60_000L) {
                worldGeneratorModel.generateContent(
                    content {
                        text(prompt)
                        pages.take(8).forEach { bmp -> image(bmp) }
                    }
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Material analysis timed out", e)
            throw IllegalStateException("L'analisi ha impiegato troppo tempo (60s). Prova con meno pagine alla volta o riprova.")
        } catch (e: CancellationException) {
            throw e
        }

        val rawJson = response.text ?: throw IllegalStateException("Gemini ha restituito una risposta vuota.")
        return parseWorldJson(userId, rawJson, pages.size, existingWorld)
    }

    suspend fun explainSectionDifferently(
        section: StudySection,
        worldTitle: String
    ): String {
        val prompt = """
            Sei IL PROFESSORE. Parli a Riccardo (9 anni) in italiano naturale, caldo e avventuroso.
            Riccardo sta studiando "$worldTitle", capitolo "${section.title}".
            Contenuto del libro: ${section.explanation}
            Concetti chiave: ${section.coreConcepts.joinToString("; ")}.

            Riccardo ha premuto "SPIEGAMELO".
            Spiega questo stesso concetto in un modo NUOVO e semplicissimo usando una metafora divertente o un esempio della vita quotidiana di un bambino di 9 anni (es. sport, giochi, natura, cucina).
            Distingui chiaramente l'esempio immaginario dal contenuto del libro. Max 120 parole. Concludi chiedendo se adesso è più chiaro!
        """.trimIndent()

        return try {
            withTimeout(45_000L) {
                fastHelperModel.generateContent(prompt).text
                    ?: "Ecco un altro modo per vederlo: rileggiamo insieme il punto chiave di ${section.title}!"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "explainSectionDifferently failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Impossibile generare la spiegazione alternativa.")
        }
    }

    suspend fun generateQuickCheckUpQuestion(
        worldTitle: String,
        contextSnippet: String
    ): Pair<String, String> {
        val checkSchema = Schema.obj(
            properties = mapOf(
                "question" to Schema.string("Domanda breve e stimolante per Riccardo (9 anni) rivolta in seconda persona"),
                "expectedConcept" to Schema.string("Concetto chiave atteso nella risposta")
            )
        )
        val model = Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = checkSchema
                temperature = 0.4f
            }
        )
        val prompt = """
            Sei IL PROFESSORE. Genera UNA domanda lampo di verifica comprensione per Riccardo (9 anni) sull'argomento "$worldTitle".
            Contesto studiato: $contextSnippet
            Esempio di tono: "Riccardo, prima di proseguire: mi spieghi con parole tue...?"
        """.trimIndent()

        val resp = try {
            withTimeout(40_000L) { model.generateContent(prompt) }
        } catch (e: CancellationException) {
            throw e
        }
        val json = JSONObject(resp.text ?: throw IllegalStateException("Risposta vuota dal Professore."))
        return json.getString("question") to json.getString("expectedConcept")
    }

    suspend fun evaluateAnswer(
        worldTitle: String,
        question: String,
        expectedAnswer: String,
        studentAnswer: String,
        difficultyLevel: Int
    ): PedagogicalEvaluation {
        val prompt = """
            Sei IL PROFESSORE, tutor pedagogico paziente, simpatico e attento per Riccardo (9 anni).
            Argomento: "$worldTitle" (Livello difficoltà $difficultyLevel/5).
            Domanda: "$question"
            Risposta di riferimento dal libro: "$expectedAnswer"
            Risposta di Riccardo: "$studentAnswer"

            VALUTA IL SIGNIFICATO SEMANTICO (non un semplice confronto di parole!):
            - Non penalizzare sinonimi o frasi espresse con parole semplici ma corrette.
            - Non accettare risposte troppo vaghe o che non mostrano reale comprensione.
            - Se è parzialmente corretta (PARTIAL): evidenzia prima cosa ha capito bene, poi spiega con gentilezza cosa manca e invitalo a completare.
            - Se è sbagliata (NEEDS_RETRY): spiega l'errore con dolcezza (mai sarcastico o giudicante), incoraggialo e mostra una risposta modello chiara pronta per la scuola.
            - Se è corretta (CORRECT): festeggia il suo ragionamento e rafforza il concetto.
            - Scrivi sempre in italiano rivolgendoti direttamente a Riccardo.
        """.trimIndent()

        val response = try {
            withTimeout(50_000L) { evaluatorModel.generateContent(prompt) }
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("La valutazione ha impiegato troppo tempo. Riprova!")
        } catch (e: CancellationException) {
            throw e
        }

        val json = JSONObject(response.text ?: throw IllegalStateException("Valutazione vuota."))
        return PedagogicalEvaluation(
            outcome = json.optString("outcome", "PARTIAL"),
            gradeTen = json.optInt("gradeTen", 7).coerceIn(1, 10),
            comprehensionScore = json.optInt("comprehensionScore", 3).coerceIn(0, 5),
            correctnessScore = json.optInt("correctnessScore", 3).coerceIn(0, 5),
            completenessScore = json.optInt("completenessScore", 3).coerceIn(0, 5),
            precisionScore = json.optInt("precisionScore", 3).coerceIn(0, 5),
            expressionScore = json.optInt("expressionScore", 4).coerceIn(0, 5),
            professorFeedback = json.optString("professorFeedback", "Bravo per averci provato, Riccardo!"),
            whatWasRight = json.optString("whatWasRight", ""),
            whatIsMissing = json.optString("whatIsMissing", ""),
            retryPrompt = json.optString("retryPrompt", "Vuoi provare a dirlo di nuovo con parole tue?"),
            modelAnswer = json.optString("modelAnswer", expectedAnswer),
            weakTopic = json.optString("weakTopic", "").takeIf { it.isNotBlank() }
        )
    }

    suspend fun conductInterrogationTurn(
        world: StudyWorld,
        history: List<InterrogationMessage>,
        studentAnswer: String?
    ): InterrogationTurnResponse {
        val knowledgeBase = buildString {
            appendLine("Titolo: ${world.title} (${world.subject})")
            appendLine("Riassunto: ${world.summary}")
            world.sections.forEach { s ->
                appendLine("- ${s.title}: ${s.explanation} | Parole chiave: ${s.keywords.joinToString(", ")}")
            }
        }
        val transcript = history.joinToString("\n") { msg ->
            (if (msg.isProfessor) "Professore: " else "Riccardo: ") + msg.text
        }
        val prompt = """
            Sei IL PROFESSORE nella Torre dell'Interrogazione. Stai facendo un'interrogazione orale realistica ma rassicurante a Riccardo (9 anni).
            Base di conoscenza del libro:
            $knowledgeBase

            Conversazione finora:
            ${transcript.ifBlank { "(Inizio interrogazione)" }}
            ${if (studentAnswer != null) "Nuova risposta di Riccardo: $studentAnswer" else "Inizia tu con un saluto breve e la PRIMA domanda chiara e accogliente!"}

            REGOLE:
            - Fai UNA sola domanda alla volta.
            - Adatta la domanda successiva alla risposta di Riccardo: approfondisci ("Mi spieghi perché?", "Mi fai un esempio?", "Qual è la differenza?", "Come collegheresti questi due argomenti?", "Cosa è successo prima?", "Quali sono le conseguenze?").
            - Se ha risposto bene, elogia e passa a un collegamento più profondo. Se è incerto, guida con un piccolo spunto senza giudicare.
            - Mantieni le battute naturali, adatte ad essere ascoltate ad alta voce (max 65 parole).
        """.trimIndent()

        val resp = try {
            withTimeout(50_000L) { interrogationTurnModel.generateContent(prompt) }
        } catch (e: CancellationException) {
            throw e
        }
        val json = JSONObject(resp.text ?: throw IllegalStateException("Risposta interrogazione vuota."))
        val profCount = history.count { it.isProfessor } + 1
        return InterrogationTurnResponse(
            professorMessage = json.optString("professorMessage", "Ottimo Riccardo! Mi fai un esempio di ciò che abbiamo appena visto?"),
            quickFeedback = json.optString("quickFeedback", "Stai andando bene!"),
            questionNumber = json.optInt("questionNumber", profCount),
            readyToConclude = json.optBoolean("readyToConclude", profCount >= 6)
        )
    }

    suspend fun generateInterrogationReport(
        world: StudyWorld,
        history: List<InterrogationMessage>
    ): InterrogationReport {
        val transcript = history.joinToString("\n") { msg ->
            (if (msg.isProfessor) "Professore: " else "Riccardo: ") + msg.text
        }
        val prompt = """
            Sei IL PROFESSORE. Crea il resoconto finale realistico, trasparente e motivante dell'interrogazione orale di Riccardo (9 anni) su "${world.title}".
            Trascrizione:
            $transcript

            Assegna un voto indicativo da 1 a 10 coerente con quanto dimostrato davvero nella trascrizione.
            Elenca punti di forza concreti e argomenti precisi da ripassare.
        """.trimIndent()

        val resp = try {
            withTimeout(50_000L) { interrogationReportModel.generateContent(prompt) }
        } catch (e: CancellationException) {
            throw e
        }
        val json = JSONObject(resp.text ?: throw IllegalStateException("Resoconto vuoto."))
        val grade = json.optInt("gradeTen", 7).coerceIn(1, 10)
        return InterrogationReport(
            gradeTen = grade,
            overallComment = json.optString("overallComment", "Ottimo impegno nella Torre dell'Interrogazione, Riccardo!"),
            strengths = jsonArrayToStrings(json.optJSONArray("strengths")),
            gapsToReview = jsonArrayToStrings(json.optJSONArray("gapsToReview")),
            expressionNote = json.optString("expressionNote", "Esposizione chiara e spontanea."),
            xpEarned = 60 + grade * 5
        )
    }

    fun streamProfessorChat(
        context: ProfessorContext,
        recentHistory: List<Pair<Boolean, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val systemPrompt = """
            Sei IL PROFESSORE, il mentore AI avventuroso, paziente e simpatico di Riccardo (9 anni) nell'app "Il Mondo del Professore".
            CONTESTO ATTUALE DI RICCARDO (NON chiederglielo di nuovo, lo conosci già!):
            - Schermata attiva: ${context.screenName}
            - Mondo di studio attivo: ${context.worldTitle}
            - Riassunto mondo: ${context.worldSummary.take(500)}
            - Dettaglio aperto ora: ${context.focusedDetail.take(500)}

            REGOLE:
            - Parla direttamente a Riccardo in italiano naturale e coinvolgente.
            - Sii un tutor didattico attivo: spiega, fai esempi concreti, proponi mini-domande se utile, incoraggia sempre.
            - Mai sarcastico, mai giudicante, nessuna dipendenza emotiva: sei un grande maestro di scuola avventuroso.
            - Risposte concise e chiare per schermo smartphone e lettura vocale (max 110 parole).
        """.trimIndent()

        val conversation = buildString {
            appendLine(systemPrompt)
            appendLine("\nConversazione recente:")
            recentHistory.takeLast(6).forEach { (isProf, text) ->
                appendLine((if (isProf) "Professore: " else "Riccardo: ") + text)
            }
            appendLine("Riccardo: $userMessage")
            append("Professore:")
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(55_000L) {
                chatModel.generateContentStream(conversation).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Il Professore ci sta mettendo troppo tempo a rispondere. Riprova!")
        }
    }

    /**
     * Synthesizes natural Italian speech via Gemini's native TTS model (gemini-3.1-flash-tts-preview).
     * Returns null if audio output is unavailable on the current backend/model endpoint so caller can
     * transparently fall back to device Italian TTS.
     */
    suspend fun synthesizeProfessorSpeech(text: String): SynthesizedAudio? {
        return try {
            val cleaned = text.replace("*", "").replace("#", "").take(600)
            val resp = withTimeout(25_000L) {
                ttsModel.generateContent(
                    "Leggi in italiano con tono caldo, espressivo, paziente e avventuroso adatto a un bambino di 9 anni: $cleaned"
                )
            }
            val inlinePart = resp.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/") }
            if (inlinePart != null) {
                SynthesizedAudio(inlinePart.inlineData, inlinePart.mimeType)
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini native TTS unavailable, using fallback: ${e.message}")
            null
        }
    }

    private fun parseWorldJson(
        userId: String,
        rawJson: String,
        pageCount: Int,
        existingWorld: StudyWorld?
    ): StudyWorld {
        val json = JSONObject(rawJson)
        val archetype = WorldArchetype.fromRaw(json.optString("worldArchetype"))
        val sectionsArr = json.optJSONArray("sections") ?: JSONArray()
        val sections = (0 until sectionsArr.length()).map { i ->
            val obj = sectionsArr.getJSONObject(i)
            StudySection(
                id = "sec_${i + 1}_${UUID.randomUUID().toString().take(4)}",
                title = obj.optString("title", "Capitolo ${i + 1}"),
                explanation = obj.optString("explanation", ""),
                coreConcepts = jsonArrayToStrings(obj.optJSONArray("coreConcepts")),
                definitions = jsonArrayToStrings(obj.optJSONArray("definitions")),
                keywords = jsonArrayToStrings(obj.optJSONArray("keywords")),
                examples = jsonArrayToStrings(obj.optJSONArray("examples")),
                datesAndFigures = jsonArrayToStrings(obj.optJSONArray("datesAndFigures")),
                causeEffect = jsonArrayToStrings(obj.optJSONArray("causeEffect")),
                curiosity = obj.optString("curiosity", ""),
                summary = obj.optString("summary", "")
            )
        }

        val nodesArr = json.optJSONArray("conceptNodes") ?: JSONArray()
        val nodes = (0 until nodesArr.length()).map { i ->
            val obj = nodesArr.getJSONObject(i)
            ConceptNode(
                id = obj.optString("id", "n$i"),
                label = obj.optString("label", "Concetto ${i + 1}"),
                tier = obj.optInt("tier", if (i == 0) 0 else 1).coerceIn(0, 2),
                parentId = obj.optString("parentId", ""),
                explanation = obj.optString("explanation", ""),
                example = obj.optString("example", ""),
                emoji = obj.optString("emoji", "✦").take(4)
            )
        }

        val edgesArr = json.optJSONArray("conceptEdges") ?: JSONArray()
        val edges = (0 until edgesArr.length()).map { i ->
            val obj = edgesArr.getJSONObject(i)
            ConceptEdge(
                fromId = obj.optString("fromId", ""),
                toId = obj.optString("toId", ""),
                relationLabel = obj.optString("relationLabel", "collega")
            )
        }

        val exArr = json.optJSONArray("exercises") ?: JSONArray()
        val exercises = (0 until exArr.length()).map { i ->
            val obj = exArr.getJSONObject(i)
            ExerciseItem(
                id = "ex_${i + 1}_${UUID.randomUUID().toString().take(4)}",
                type = ExerciseType.fromRaw(obj.optString("type")),
                difficultyLevel = obj.optInt("difficultyLevel", (i % 5) + 1).coerceIn(1, 5),
                topicTag = obj.optString("topicTag", json.optString("title", "Studio")),
                prompt = obj.optString("prompt", ""),
                options = jsonArrayToStrings(obj.optJSONArray("options")),
                expectedAnswer = obj.optString("expectedAnswer", ""),
                hint = obj.optString("hint", "Rileggi con calma le parole chiave nella Biblioteca!")
            )
        }

        val fcArr = json.optJSONArray("flashcards") ?: JSONArray()
        val flashcards = (0 until fcArr.length()).map { i ->
            val obj = fcArr.getJSONObject(i)
            FlashcardItem(
                id = "fc_${i + 1}_${UUID.randomUUID().toString().take(4)}",
                front = obj.optString("front", ""),
                back = obj.optString("back", ""),
                topicTag = obj.optString("topicTag", json.optString("title", "Studio")),
                memoryHook = obj.optString("memoryHook", "")
            )
        }

        val illegible = json.optString("illegibleNotes", "").takeIf { it.isNotBlank() }

        return if (existingWorld != null) {
            existingWorld.copy(
                summary = json.optString("summary", existingWorld.summary),
                sourcePageCount = existingWorld.sourcePageCount + pageCount,
                illegibleNotes = illegible ?: existingWorld.illegibleNotes,
                sections = (existingWorld.sections + sections).take(25),
                conceptNodes = (existingWorld.conceptNodes + nodes).distinctBy { it.label }.take(40),
                conceptEdges = (existingWorld.conceptEdges + edges).take(60),
                exercises = (existingWorld.exercises + exercises).take(35),
                flashcards = (existingWorld.flashcards + flashcards).take(40)
            )
        } else {
            StudyWorld(
                userId = userId,
                title = json.optString("title", "Nuovo Mondo di Studio"),
                subject = json.optString("subject", "Studio"),
                worldArchetype = archetype,
                primaryHex = json.optString("primaryHex", archetype.defaultPrimaryHex),
                accentHex = json.optString("accentHex", archetype.defaultAccentHex),
                summary = json.optString("summary", ""),
                sourceType = "UPLOADED",
                sourcePageCount = pageCount,
                illegibleNotes = illegible,
                sections = sections,
                conceptNodes = nodes,
                conceptEdges = edges,
                exercises = exercises,
                flashcards = flashcards
            )
        }
    }

    private fun jsonArrayToStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { idx ->
            array.optString(idx, "").takeIf { it.isNotBlank() }
        }
    }
}
