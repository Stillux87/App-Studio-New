package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.media.SchematicRow
import com.example.data.media.StagedPage
import com.example.data.media.VisualHotspot
import com.example.data.media.VisualPageAnalysis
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
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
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

data class HandwrittenTestReport(
    val gradeTen: Int,
    val overallComment: String,
    val questionCorrections: List<String>,
    val strengths: List<String>,
    val topicsToReview: List<String>
)

@OptIn(PublicPreviewAPI::class)
class GeminiProfessorService {

    companion object {
        private const val TAG = "GeminiProfessorService"
        // Tiered, official Google Firebase AI Logic model strategy:
        // - Fast/low-cost workhorse for JSON quizzes, flashcards, vision extraction
        private const val FAST_MODEL = "gemini-3.5-flash-lite"
        private const val FAST_MODEL_FALLBACK = "gemini-2.5-flash-lite"
        // - Higher reasoning model for oral interrogation & complex pedagogical explanations
        private const val REASONING_MODEL = "gemini-2.5-flash"
        private const val TTS_MODEL_PRIMARY = "gemini-3.1-flash-tts-preview"
        private const val TTS_MODEL_FALLBACK = "gemini-2.5-flash-preview-tts"
        // - Official GA image generation models (optional, non-blocking, session-capped)
        private const val IMAGE_MODEL_PRIMARY = "gemini-2.5-flash-image"
        private const val IMAGE_MODEL_FALLBACK = "gemini-3.1-flash-lite-image"
        private const val MAX_IMAGE_GEN_PER_SESSION = 6
        private const val PROFESSOR_VOICE_NAME = "Puck"
    }

    private val sessionImageGenCount = java.util.concurrent.atomic.AtomicInteger(0)

    // --- MODULAR COMPACT SCHEMAS (each call finishes in ~5-15s, never monolithic!) ---

    private val sectionsSchema: Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Titolo principale dell'argomento studiato (max 80 caratteri)"),
            "subject" to Schema.string("Materia scolastica in italiano, es. Storia, Scienze, Geografia, Matematica, Italiano"),
            "worldArchetype" to Schema.enumeration(
                values = WorldArchetype.entries.map { it.name },
                description = "Categoria tematica più adatta al contenuto"
            ),
            "primaryHex" to Schema.string("Colore principale esadecimale, es. #2D7DFF"),
            "accentHex" to Schema.string("Colore secondario esadecimale, es. #38E8FF"),
            "summary" to Schema.string("Sintesi iniziale chiara e motivante per Riccardo (9 anni) che riassume l'intero argomento"),
            "illegibleNotes" to Schema.string("Eventuali parti sfocate/illeggibili oppure stringa vuota", nullable = true),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Titolo del paragrafo o sottoargomento"),
                        "explanation" to Schema.string("Spiegazione chiara, completa e scorrevole per un bambino di 9 anni"),
                        "definitions" to Schema.array(Schema.string(), "Definizioni chiave nel formato 'Termine: definizione semplice e precisa'"),
                        "coreConcepts" to Schema.array(Schema.string(), "Concetti fondamentali da ricordare"),
                        "keywords" to Schema.array(Schema.string(), "Parole chiave importanti per verifica e interrogazione"),
                        "examples" to Schema.array(Schema.string(), "Esempi concreti presenti nel testo"),
                        "datesAndFigures" to Schema.array(Schema.string(), "Date, numeri, luoghi o personaggi rilevanti"),
                        "causeEffect" to Schema.array(Schema.string(), "Relazioni causa -> effetto presenti nella fonte"),
                        "curiosity" to Schema.string("Nota breve di approfondimento tratta solo dalla fonte, o stringa vuota"),
                        "summary" to Schema.string("Sintesi fedele del paragrafo usando le stesse parole chiave del libro"),
                        "sourcePages" to Schema.array(Schema.integer(), "Numeri di pagina (a partire da 1) della fonte da cui è tratto questo paragrafo"),
                        "focusRegion" to Schema.enumeration(
                            values = listOf("TOP", "MIDDLE", "BOTTOM", "FULL"),
                            description = "Zona della pagina in cui si trova prevalentemente questo paragrafo: TOP (parte alta), MIDDLE (parte centrale), BOTTOM (parte bassa), FULL (intera pagina)"
                        )
                    )
                ),
                description = "Tutti i paragrafi/sottoargomenti necessari a coprire l'intero materiale senza saltare nulla"
            )
        ),
        optionalProperties = listOf("illegibleNotes")
    )

    private val mapSchema: Schema = Schema.obj(
        properties = mapOf(
            "conceptNodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string("ID breve univoco: n0 per la radice, n1, n2..."),
                        "label" to Schema.string("Etichetta chiara e leggibile su smartphone (max 34 caratteri)"),
                        "tier" to Schema.integer("0 per il tema centrale, 1 per i capitoli/paragrafi, 2 per i sotto-concetti chiave, 3 per dettagli, definizioni, date, cause/effetti ed esempi specifici"),
                        "parentId" to Schema.string("ID del nodo padre, oppure stringa vuota per n0"),
                        "explanation" to Schema.string("Spiegazione chiara e approfondita del nodo (2-3 frasi)"),
                        "example" to Schema.string("Esempio concreto, data, luogo o parola chiave collegata"),
                        "emoji" to Schema.string("Singola emoji rappresentativa")
                    )
                ),
                description = "Albero gerarchico profondo a 4 livelli (tier 0 -> 1 -> 2 -> 3)"
            ),
            "conceptEdges" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "fromId" to Schema.string(),
                        "toId" to Schema.string(),
                        "relationLabel" to Schema.string("Legame breve: comprende, causa, serve a, porta a, è formato da")
                    )
                )
            )
        )
    )

    private val flashcardsSchema: Schema = Schema.obj(
        properties = mapOf(
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string("Domanda chiara e precisa sul fronte"),
                        "back" to Schema.string("Risposta completa ma facile da memorizzare sul retro"),
                        "topicTag" to Schema.string("Titolo del paragrafo di riferimento"),
                        "memoryHook" to Schema.string("Trucco di memoria breve e divertente per Riccardo")
                    )
                )
            )
        )
    )

    private val exercisesSchema: Schema = Schema.obj(
        properties = mapOf(
            "exercises" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(ExerciseType.entries.map { it.name }),
                        "difficultyLevel" to Schema.integer("Livello progressivo da 1 a 5"),
                        "topicTag" to Schema.string("Paragrafo o argomento collegato"),
                        "prompt" to Schema.string("Consegna chiara della sfida"),
                        "options" to Schema.array(
                            Schema.string(),
                            "Per GUIDED_WRITING: 3-4 parole chiave obbligatorie da usare nella frase; per SEQUENCE_ORDER: elementi nell'ordine CORRETTO; per MULTIPLE_CHOICE: 4 opzioni; per TRUE_FALSE: ['Vero', 'Falso']; per gli altri tipi: array vuoto"
                        ),
                        "expectedAnswer" to Schema.string("Risposta modello completa e pronta per verifica o interrogazione"),
                        "hint" to Schema.string("Suggerimento pedagogico utile senza svelare tutta la risposta")
                    )
                )
            )
        )
    )

    private val evaluationSchema: Schema = Schema.obj(
        properties = mapOf(
            "outcome" to Schema.enumeration(listOf("CORRECT", "PARTIAL", "NEEDS_RETRY")),
            "gradeTen" to Schema.integer("Voto coerente da 1 a 10"),
            "comprehensionScore" to Schema.integer("Comprensione del concetto da 0 a 5"),
            "correctnessScore" to Schema.integer("Correttezza da 0 a 5"),
            "completenessScore" to Schema.integer("Completezza da 0 a 5"),
            "precisionScore" to Schema.integer("Uso corretto dei termini/definizioni da 0 a 5"),
            "expressionScore" to Schema.integer("Chiarezza nell'esposizione scritta/orale da 0 a 5"),
            "professorFeedback" to Schema.string("Feedback caldo, paziente e incoraggiante rivolto a Riccardo"),
            "whatWasRight" to Schema.string("Cosa Riccardo ha espresso bene"),
            "whatIsMissing" to Schema.string("Cosa manca o come migliorare l'esposizione per la verifica/interrogazione"),
            "retryPrompt" to Schema.string("Invito gentile a riprovare migliorando la risposta"),
            "modelAnswer" to Schema.string("Risposta modello chiara e pronta da dire all'interrogazione o scrivere in verifica"),
            "weakTopic" to Schema.string("Argomento da ripassare se non ancora perfetto, oppure stringa vuota", nullable = true)
        ),
        optionalProperties = listOf("weakTopic")
    )

    private val interrogationTurnSchema: Schema = Schema.obj(
        properties = mapOf(
            "professorMessage" to Schema.string("Risposta naturale del Professore in italiano: commenta brevemente come ha esposto Riccardo, suggerisci un piccolo miglioramento se serve, e fai UNA sola nuova domanda mirata"),
            "quickFeedback" to Schema.string("Breve valutazione di 1 frase sull'esposizione orale"),
            "questionNumber" to Schema.integer("Numero progressivo della domanda"),
            "readyToConclude" to Schema.boolean("True dopo almeno 5 scambi completi")
        )
    )

    private val interrogationReportSchema: Schema = Schema.obj(
        properties = mapOf(
            "gradeTen" to Schema.integer("Voto indicativo da 1 a 10"),
            "overallComment" to Schema.string("Commento finale incoraggiante del Professore"),
            "strengths" to Schema.array(Schema.string(), "Punti di forza dimostrati"),
            "gapsToReview" to Schema.array(Schema.string(), "Argomenti precisi da ripassare"),
            "expressionNote" to Schema.string("Consiglio pratico su come esporre ancora meglio a voce")
        )
    )

    // --- MODELS (all built on fast reliable model + generous HTTP timeout) ---

    private val fastExtractorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                temperature = 0.15f
                maxOutputTokens = 4096
            },
            requestOptions = RequestOptions(timeoutInMillis = 75_000L)
        )
    }

    private val sectionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = sectionsSchema
                temperature = 0.3f
                maxOutputTokens = 8192
            },
            requestOptions = RequestOptions(timeoutInMillis = 75_000L)
        )
    }

    private val mapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mapSchema
                temperature = 0.25f
                maxOutputTokens = 8192
            },
            requestOptions = RequestOptions(timeoutInMillis = 70_000L)
        )
    }

    private val flashcardsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = flashcardsSchema
                temperature = 0.35f
                maxOutputTokens = 4096
            },
            requestOptions = RequestOptions(timeoutInMillis = 60_000L)
        )
    }

    private val exercisesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = exercisesSchema
                temperature = 0.4f
                maxOutputTokens = 6144
            },
            requestOptions = RequestOptions(timeoutInMillis = 60_000L)
        )
    }

    private val visualStudySchema: Schema = Schema.obj(
        properties = mapOf(
            "hasIllustration" to Schema.boolean("True se la pagina contiene almeno una figura, disegno, foto, cartina, schema o grafico ben riconoscibile; false se la pagina è quasi solo testo"),
            "illustrationTitle" to Schema.string("Titolo breve e chiaro dell'immagine o dello schema visivo (max 48 caratteri)"),
            "cropYMin" to Schema.integer("Coordinata verticale superiore (0..1000) del riquadro che racchiude SOLO la figura/immagine principale della pagina"),
            "cropXMin" to Schema.integer("Coordinata orizzontale sinistra (0..1000) del riquadro che racchiude SOLO la figura/immagine principale"),
            "cropYMax" to Schema.integer("Coordinata verticale inferiore (0..1000) del riquadro che racchiude SOLO la figura/immagine principale"),
            "cropXMax" to Schema.integer("Coordinata orizzontale destra (0..1000) del riquadro che racchiude SOLO la figura/immagine principale"),
            "recreatePrompt" to Schema.string("Prompt in inglese (1-2 frasi) per ricreare una chiara illustrazione didattica da libro delle elementari sullo stesso soggetto visivo, senza testo né lettere"),
            "schematicSummary" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string("Voce schematica breve (1-4 parole)"),
                        "detail" to Schema.string("Spiegazione sintetica e chiara (1 frase breve)")
                    )
                ),
                description = "4-6 punti del sunto schematico della pagina collegati all'immagine"
            ),
            "hotspots" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "partName" to Schema.string("Nome della parte visiva su cui cliccare (es. 'Cratere', 'Fiume Nilo', 'Radici')"),
                        "pageX" to Schema.integer("Posizione X (0..1000) di questa parte sulla pagina originale, all'interno del riquadro immagine"),
                        "pageY" to Schema.integer("Posizione Y (0..1000) di questa parte sulla pagina originale, all'interno del riquadro immagine"),
                        "conceptSummary" to Schema.string("Spiegazione chiara (2-3 frasi) dei concetti del libro legati a questa parte specifica dell'immagine"),
                        "bulletPoints" to Schema.array(Schema.string(), "2-3 punti schematici facili da memorizzare su questa parte"),
                        "keywords" to Schema.array(Schema.string(), "2-4 parole chiave legate a questa parte")
                    )
                ),
                description = "3-5 punti interattivi cliccabili posizionati sulle parti chiave dell'immagine"
            )
        )
    )

    private val visualStudyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = visualStudySchema
                temperature = 0.2f
                maxOutputTokens = 4096
            },
            requestOptions = RequestOptions(timeoutInMillis = 55_000L)
        )
    }

    private val evaluatorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = evaluationSchema
                temperature = 0.25f
                maxOutputTokens = 2048
            },
            requestOptions = RequestOptions(timeoutInMillis = 45_000L)
        )
    }

    private val interrogationTurnModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = interrogationTurnSchema
                temperature = 0.45f
                maxOutputTokens = 1024
            },
            requestOptions = RequestOptions(timeoutInMillis = 45_000L)
        )
    }

    private val interrogationReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = interrogationReportSchema
                temperature = 0.25f
                maxOutputTokens = 1536
            },
            requestOptions = RequestOptions(timeoutInMillis = 45_000L)
        )
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                temperature = 0.55f
                maxOutputTokens = 1024
            },
            requestOptions = RequestOptions(timeoutInMillis = 45_000L)
        )
    }

    private val ttsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TTS_MODEL_FALLBACK, // gemini-2.5-flash-preview-tts (widely supported on Firebase AI)
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(PROFESSOR_VOICE_NAME))
            },
            requestOptions = RequestOptions(timeoutInMillis = 25_000L)
        )
    }

    private val ttsFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TTS_MODEL_PRIMARY, // gemini-3.1-flash-tts-preview
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(PROFESSOR_VOICE_NAME))
            },
            requestOptions = RequestOptions(timeoutInMillis = 25_000L)
        )
    }

    private val ttsPlainFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TTS_MODEL_FALLBACK,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            },
            requestOptions = RequestOptions(timeoutInMillis = 25_000L)
        )
    }

    /**
     * Modular 5-step study material pipeline:
     * 1) Extract complete text from all pages (batches of 5 for scanned PDFs/photos, or native PDF <= 3MB)
     * 2) Generate full paragraph review + definitions synthesis
     * 3) Generate clean mobile-friendly hierarchical concept map
     * 4) Generate proportional flashcards across ALL paragraphs (scaled to document length!)
     * 5) Generate rich multi-type quizzes focused on writing & oral exposition
     */
    suspend fun analyzeMaterialToWorld(
        userId: String,
        stagedItems: List<StagedPage>,
        existingWorld: StudyWorld? = null,
        existingPageCount: Int = 0,
        onProgress: (stepIndex: Int, message: String) -> Unit = { _, _ -> }
    ): StudyWorld = withContext(Dispatchers.IO) {
        require(stagedItems.isNotEmpty()) { "Carica almeno una foto o un PDF." }
        val totalPages = stagedItems.sumOf { it.pageCount.coerceAtLeast(1) }

        val nativePdfs = mutableListOf<ByteArray>()
        val visualJpegs = mutableListOf<ByteArray>()
        stagedItems.forEach { item ->
            when {
                item.pdfBytes != null && item.pdfBytes.isNotEmpty() -> nativePdfs += item.pdfBytes
                item.pageJpegs.isNotEmpty() -> visualJpegs += item.pageJpegs
                !item.bitmap.isRecycled -> {
                    val jpegBytes = ByteArrayOutputStream().use { out ->
                        item.bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
                        out.toByteArray()
                    }
                    visualJpegs += jpegBytes
                }
            }
        }
        require(nativePdfs.isNotEmpty() || visualJpegs.isNotEmpty()) {
            "Il materiale selezionato non è più disponibile in memoria. Ricarica il file."
        }

        // --- STEP 1: Fast extraction of ALL pages ---
        val extractedNotes = StringBuilder()

        if (nativePdfs.isNotEmpty()) {
            onProgress(0, "1/5 · Lettura PDF completo ($totalPages pagine)...")
            val pdfExtractText = try {
                withTimeout(65_000L) {
                    fastExtractorModel.generateContent(
                        content {
                            text(
                                """
                                Estrai in italiano in modo completo e ordinato TUTTI i contenuti scolastici presenti nel PDF allegato:
                                - Tutti i titoli e paragrafi dall'inizio alla fine
                                - Tutte le definizioni, regole, concetti chiave, date, nomi, luoghi, esempi e relazioni causa-effetto.
                                Non saltare alcun paragrafo e non inventare nulla.
                                """.trimIndent()
                            )
                            nativePdfs.forEach { inlineData(it, "application/pdf") }
                        }
                    ).text.orEmpty()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Native PDF extraction failed", e)
                throw IllegalStateException("Errore durante la lettura del PDF: ${e.localizedMessage ?: e.javaClass.simpleName}", e)
            }
            if (pdfExtractText.isNotBlank()) {
                extractedNotes.appendLine(pdfExtractText.trim())
                extractedNotes.appendLine()
            }
        }

        if (visualJpegs.isNotEmpty()) {
            val batchSize = 5
            val totalVisual = visualJpegs.size
            val totalBatches = (totalVisual + batchSize - 1) / batchSize
            for (batchIdx in 0 until totalBatches) {
                val start = batchIdx * batchSize
                val end = minOf(start + batchSize, totalVisual)
                val batch = visualJpegs.subList(start, end)
                val batchKb = batch.sumOf { it.size } / 1024
                Log.i(TAG, "Step 1 batch ${batchIdx + 1}/$totalBatches: pages ${start + 1}..$end (${batchKb}KB)")
                onProgress(0, "1/5 · Lettura pagine ${start + 1}–$end di $totalVisual (${batchKb} KB)...")

                val batchText = try {
                    withTimeout(65_000L) {
                        fastExtractorModel.generateContent(
                            content {
                                text(
                                    """
                                    Le immagini allegate corrispondono nell'ordine ESATTO alle pagine da ${start + 1} a $end (su $totalVisual totali).
                                    Trascrivi ed estrai in italiano TUTTI i contenuti scolastici SEPARANDO OGNI PAGINA con l'etichetta esatta [PAGINA N] (es. [PAGINA ${start + 1}], [PAGINA ${start + 2}]...):
                                    - Titoli, sottotitoli e argomenti
                                    - Definizioni esatte, concetti chiave, regole, formule, date, nomi, luoghi
                                    - Relazioni causa-effetto, esempi e schemi.
                                    Sii fedele al testo, completo e chiaro. Non inventare nulla.
                                    """.trimIndent()
                                )
                                batch.forEach { inlineData(it, "image/jpeg") }
                            }
                        ).text.orEmpty()
                    }
                } catch (e: TimeoutCancellationException) {
                    throw IllegalStateException("Lettura pagine ${start + 1}–$end scaduta. Controlla la connessione e riprova.")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Batch extraction failed", e)
                    throw IllegalStateException("Errore lettura pagine ${start + 1}–$end: ${e.localizedMessage ?: e.javaClass.simpleName}", e)
                }
                if (batchText.isNotBlank()) {
                    extractedNotes.appendLine("=== PAGINE ${start + 1}–$end ===")
                    extractedNotes.appendLine(batchText.trim())
                    extractedNotes.appendLine()
                }
            }
        }

        val fullSourceText = extractedNotes.toString().trim()
        require(fullSourceText.isNotBlank()) { "Non sono riuscito a leggere testo utile dalle pagine caricate." }
        val boundedSource = fullSourceText.take(36_000)

        // --- STEP 2: Generate Complete Paragraph Review + Definitions ---
        val targetSectionsMin = (totalPages / 2).coerceIn(4, 10)
        val targetSectionsMax = (totalPages).coerceIn(targetSectionsMin + 2, 16)
        onProgress(1, "2/5 · Creazione ripasso per paragrafi e sintesi definizioni...")
        val sectionsJson = generateJsonWithTimeout(
            model = sectionsModel,
            timeoutMs = 65_000L,
            stepLabel = "Creazione paragrafi di ripasso",
            prompt = """
                Sei IL PROFESSORE, tutor scolastico per Riccardo (9 anni).
                Organizza TUTTO il materiale qui sotto in $targetSectionsMin–$targetSectionsMax paragrafi completi e ben ordinati dall'inizio alla fine, senza tralasciare nessun argomento.
                ${if (existingWorld != null) "Stai UNENDO nuove fonti al percorso esistente '${existingWorld.title}' (${existingWorld.subject}): CREA UN NUOVO TITOLO (campo 'title') E UN NUOVO RIASSUNTO che rappresentino in modo completo sia i vecchi sia i nuovi argomenti!" else ""}

                REGOLE FONDAMENTALI:
                - ATTIENITI SCRUPOLOSAMENTE AL TESTO DELLE FONTI. Usa un tono normale, chiaro e scolastico (NESSUNA metafora ludica o inventata).
                - Mantieni le MEDESIME PAROLE, definizioni esatte e terminologia usate nel libro/fonte, facendo un sunto ordinato senza snaturare il testo originale.
                - Per ogni paragrafo indica:
                  * sourcePages: i numeri di pagina reali (da 1 a $totalPages) da cui è tratto quel paragrafo.
                  * focusRegion: TOP, MIDDLE, BOTTOM o FULL in base a dove si trova nella pagina.
                  * definitions: 2–5 definizioni fedeli al testo nel formato "Termine: definizione esatta dalla fonte".
                  * explanation, coreConcepts, keywords, examples, datesAndFigures, causeEffect, summary: tutti tratti fedelmente dal testo.

                Rispondi in italiano.

                MATERIALE ESTRATTO ($totalPages pagine):
                $boundedSource
            """.trimIndent()
        )

        val title = sectionsJson.optString("title", existingWorld?.title ?: "Nuovo Argomento di Studio")
        val subject = sectionsJson.optString("subject", existingWorld?.subject ?: "Studio")
        val archetype = WorldArchetype.fromRaw(sectionsJson.optString("worldArchetype"))
        val primaryHex = sectionsJson.optString("primaryHex", archetype.defaultPrimaryHex)
        val accentHex = sectionsJson.optString("accentHex", archetype.defaultAccentHex)
        val summary = sectionsJson.optString("summary", "")
        val illegible = sectionsJson.optString("illegibleNotes", "").takeIf { it.isNotBlank() }

        val sectionsArr = sectionsJson.optJSONArray("sections") ?: JSONArray()
        val sections = (0 until sectionsArr.length()).map { i ->
            val obj = sectionsArr.getJSONObject(i)
            val parsedPages = mutableListOf<Int>()
            val spArr = obj.optJSONArray("sourcePages")
            if (spArr != null) {
                for (p in 0 until spArr.length()) {
                    val pageNum = spArr.optInt(p, 0)
                    if (pageNum in 1..totalPages) parsedPages += pageNum
                }
            }
            if (parsedPages.isEmpty()) {
                // Proportional fallback page mapping from start to end of document
                val estimatedPage = (((i.toFloat() / sectionsArr.length().coerceAtLeast(1)) * totalPages).toInt() + 1)
                    .coerceIn(1, totalPages)
                parsedPages += estimatedPage
            }
            val pageOffset = if (existingWorld != null) existingPageCount.coerceAtLeast(0) else 0
            val offsetPages = parsedPages.distinct().sorted().map { it + pageOffset }
            StudySection(
                id = "sec_${pageOffset}_${i + 1}_${UUID.randomUUID().toString().take(4)}",
                title = obj.optString("title", "Paragrafo ${i + 1}"),
                explanation = obj.optString("explanation", ""),
                coreConcepts = jsonArrayToStrings(obj.optJSONArray("coreConcepts")),
                definitions = jsonArrayToStrings(obj.optJSONArray("definitions")),
                keywords = jsonArrayToStrings(obj.optJSONArray("keywords")),
                examples = jsonArrayToStrings(obj.optJSONArray("examples")),
                datesAndFigures = jsonArrayToStrings(obj.optJSONArray("datesAndFigures")),
                causeEffect = jsonArrayToStrings(obj.optJSONArray("causeEffect")),
                curiosity = obj.optString("curiosity", ""),
                summary = obj.optString("summary", ""),
                sourcePages = offsetPages,
                focusRegion = obj.optString("focusRegion", "FULL").ifBlank { "FULL" }
            )
        }

        val compactStudyDigest = buildSectionsDigest(title, subject, sections)

        // --- STEP 3: Generate Rich, Deep Mobile-Friendly Concept Map ---
        onProgress(2, "3/5 · Creazione mappa concettuale approfondita...")
        val (nodes, edges) = try {
            val mapJson = generateJsonWithTimeout(
                model = mapModel,
                timeoutMs = 60_000L,
                stepLabel = "Creazione mappa concettuale",
                prompt = """
                    Crea una mappa concettuale GERARCHICA, RICCA E APPROFONDITA, leggibilissima su smartphone per "$title" ($subject).
                    Struttura:
                    - 1 nodo radice (id="n0", tier=0, parentId="") con panoramica chiara dell'intero argomento
                    - 1 nodo tier=1 per OGNI paragrafo principale (parentId="n0") con spiegazione approfondita (2-3 frasi fedeli al testo)
                    - 2–4 nodi tier=2 per CIASCUN paragrafo (totale 18–35 nodi) che esplodano definizioni esatte, concetti chiave, date, personaggi, regole e dettagli specifici del libro (parentId=id del nodo tier=1)
                    - Etichette brevi e chiare (max 34 caratteri), emoji pertinenti, spiegazione ricca e concreta ed esempio tratto dalle fonti.
                    - Crea gli archi in conceptEdges coerenti con parentId e con etichette di relazione precise.

                    PARAGRAFI:
                    $compactStudyDigest
                """.trimIndent()
            )
            parseMapJson(mapJson)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Concept map generation fallback from sections: ${e.message}")
            buildFallbackMapFromSections(title, sections)
        }

        // --- STEP 4: Generate Proportional Flashcards Covering ALL Paragraphs ---
        // Scale count to material: ~3 cards per paragraph, min 15, up to 36 (well within Firestore's 40 limit)
        val totalCardsTarget = (sections.size * 3).coerceIn(15, 36)
        val allFlashcards = mutableListOf<FlashcardItem>()
        val sectionGroupsForCards = if (sections.size >= 5) {
            val mid = (sections.size + 1) / 2
            listOf(sections.subList(0, mid), sections.subList(mid, sections.size))
        } else {
            listOf(sections)
        }

        sectionGroupsForCards.forEachIndexed { grpIdx, grpSections ->
            val cardsForGroup = (grpSections.size * 3).coerceIn(8, 18)
            val labelPart = if (sectionGroupsForCards.size > 1) " (parte ${grpIdx + 1}/${sectionGroupsForCards.size})" else ""
            onProgress(3, "4/5 · Creazione ~$totalCardsTarget flashcard su tutti i paragrafi$labelPart...")
            val grpDigest = buildSectionsDigest(title, subject, grpSections)
            try {
                val fcJson = generateJsonWithTimeout(
                    model = flashcardsModel,
                    timeoutMs = 55_000L,
                    stepLabel = "Creazione flashcard$labelPart",
                    prompt = """
                        Crea ESATTAMENTE $cardsForGroup flashcard di studio APPROFONDITE per Riccardo (9 anni) su "$title" ($subject).
                        REGOLE:
                        - Copri OGNI paragrafo elencato sotto con almeno 2–3 flashcard (definizioni esatte, concetti chiave, date, collegamenti, esempi).
                        - Fronte: domanda chiara e precisa.
                        - Retro: risposta APPROFONDITA e completa (2-4 frasi chiare fedeli al testo della fonte, con i termini e i dettagli esatti da sapere per verifica e interrogazione).
                        - topicTag: usa esattamente il titolo del paragrafo corrispondente.
                        - memoryHook: una breve parola chiave o associazione fedele al testo per fissare il concetto.

                        PARAGRAFI DA COPRIRE:
                        $grpDigest
                    """.trimIndent()
                )
                allFlashcards += parseFlashcardsJson(fcJson, title)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Flashcard group $grpIdx failed: ${e.message}")
            }
        }

        // --- STEP 5: Generate Rich Multi-Type Quizzes covering ALL topics per active type ---
        val allExercises = mutableListOf<ExerciseItem>()
        val exerciseBatches = listOf(
            "Gruppo A (Scrittura guidata, Definizioni, Spiega con parole tue)" to """
                Crea 12 sfide per allenare Riccardo (9 anni) a SCRIVERE nella verifica e a ESPORRE bene all'interrogazione su "$title" ($subject).
                COPRI TUTTI I PARAGRAFI DALL'INIZIO ALLA FINE per OGNI tipologia:
                - 4 esercizi di tipo GUIDED_WRITING (distribuiti dal primo all'ultimo paragrafo, con 3-4 parole chiave obbligatorie in "options")
                - 4 esercizi di tipo DEFINE_TERM (definizioni chiave tratte da tutto il documento, options = [])
                - 4 esercizi di tipo EXPLAIN_OWN_WORDS (distribuiti su tutto il documento, options = [])
                Attieniti scrupolosamente alle fonti.
            """.trimIndent(),
            "Gruppo B (Confronta, Domande da verifica, Completa, Metti in ordine)" to """
                Crea 11 sfide variegate su "$title" ($subject), coprendo TUTTI i paragrafi dall'inizio alla fine:
                - 3 esercizi di tipo COMPARE_CONCEPTS (options = [])
                - 3 esercizi di tipo OPEN_ANSWER (domande classiche da verifica scritta, options = [])
                - 3 esercizi di tipo FILL_BLANK (frase del libro con _____ da completare, options = [])
                - 2 esercizi di tipo SEQUENCE_ORDER (4 fasi/eventi nell'ordine CORRETTO in "options")
                Attieniti scrupolosamente alle fonti.
            """.trimIndent(),
            "Gruppo C (Vero o Falso e Scelta multipla su tutti gli argomenti)" to """
                Crea 12 sfide rapide su "$title" ($subject), coprendo TUTTI i paragrafi dall'inizio alla fine:
                - 6 esercizi di tipo TRUE_FALSE (options = ["Vero", "Falso"], expectedAnswer inizia con "Vero" o "Falso" seguito da breve spiegazione fedele al libro)
                - 6 esercizi di tipo MULTIPLE_CHOICE (4 opzioni chiare in "options", expectedAnswer uguale all'opzione corretta)
                Attieniti scrupolosamente alle fonti.
            """.trimIndent()
        )

        exerciseBatches.forEachIndexed { idx, (_, batchInstructions) ->
            onProgress(4, "5/5 · Creazione quiz e verifiche variegate (${idx + 1}/${exerciseBatches.size})...")
            try {
                val exJson = generateJsonWithTimeout(
                    model = exercisesModel,
                    timeoutMs = 55_000L,
                    stepLabel = "Creazione quiz parte ${idx + 1}",
                    prompt = """
                        $batchInstructions

                        PARAGRAFI DEL MATERIALE:
                        $compactStudyDigest
                    """.trimIndent()
                )
                allExercises += parseExercisesJson(exJson, title)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Exercise batch $idx failed: ${e.message}")
            }
        }

        // Interleave exercises from batch A and B so every session feels super varied!
        val interleavedExercises = interleaveExercises(allExercises)

        Log.i(
            TAG,
            "Modular analysis complete: '${title}' | sections=${sections.size}, nodes=${nodes.size}, flashcards=${allFlashcards.size}, exercises=${interleavedExercises.size}"
        )

        if (existingWorld != null) {
            val basePages = existingPageCount.coerceAtLeast(existingWorld.sourcePageCount)
            existingWorld.copy(
                title = title.ifBlank { existingWorld.title },
                subject = subject.ifBlank { existingWorld.subject },
                summary = summary.ifBlank { existingWorld.summary },
                sourcePageCount = (basePages + totalPages).coerceIn(1, 100),
                illegibleNotes = illegible ?: existingWorld.illegibleNotes,
                sections = (existingWorld.sections + sections).take(25),
                conceptNodes = (existingWorld.conceptNodes + nodes).distinctBy { it.label }.take(40),
                conceptEdges = (existingWorld.conceptEdges + edges).take(60),
                exercises = (existingWorld.exercises + interleavedExercises).take(35),
                flashcards = (existingWorld.flashcards + allFlashcards).take(40)
            )
        } else {
            StudyWorld(
                userId = userId,
                title = title,
                subject = subject,
                worldArchetype = archetype,
                primaryHex = primaryHex,
                accentHex = accentHex,
                summary = summary,
                sourceType = "UPLOADED",
                sourcePageCount = totalPages.coerceIn(1, 100),
                illegibleNotes = illegible,
                sections = sections.take(25),
                conceptNodes = nodes.take(40),
                conceptEdges = edges.take(60),
                exercises = interleavedExercises.take(35),
                flashcards = allFlashcards.take(40)
            )
        }
    }

    /**
     * Generates a bright, storybook-style AI cover illustration inspired directly by the uploaded sources.
     */
    suspend fun generateTopicCoverImage(
        title: String,
        subject: String,
        summary: String
    ): ByteArray? = withContext(Dispatchers.IO) {
        val prompt = """
            Create a bright, colorful, clean educational children's encyclopedia illustration (landscape 16:9 composition)
            representing the school topic "$title" ($subject).
            Key visual inspiration from the study material: ${summary.take(350)}.
            Style: crisp modern textbook / storybook illustration, warm daylight colors, inviting for a 9-year-old student.
            IMPORTANT: NO text, NO letters, NO words, NO numbers, NO watermarks anywhere in the image.
        """.trimIndent()

        if (sessionImageGenCount.get() >= MAX_IMAGE_GEN_PER_SESSION) {
            Log.i(TAG, "Skipping optional AI image gen (session cost cap $MAX_IMAGE_GEN_PER_SESSION reached)")
            return@withContext null
        }
        val imageModels = listOf(IMAGE_MODEL_PRIMARY, IMAGE_MODEL_FALLBACK)
        for (modelName in imageModels) {
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
                    },
                    requestOptions = RequestOptions(timeoutInMillis = 45_000L)
                )
                val resp = withTimeout(45_000L) { model.generateContent(prompt) }
                val imgPart = resp.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull { it.mimeType.startsWith("image/") && it.inlineData.isNotEmpty() }
                if (imgPart != null) {
                    sessionImageGenCount.incrementAndGet()
                    Log.i(TAG, "Generated AI topic cover via $modelName (${imgPart.inlineData.size / 1024}KB)")
                    return@withContext imgPart.inlineData
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI cover generation failed on $modelName: ${e.message}")
            }
        }
        null
    }

    /**
     * AI Visual Study analyzer:
     * 1. Detects the exact bounding box of the main illustration/figure/diagram on the page (for automatic cropping).
     * 2. Builds a crisp schematic summary tied to the image.
     * 3. Creates 3–5 clickable interactive hotspots directly on the image parts with their linked concepts & keywords.
     */
    suspend fun analyzePageForVisualStudy(
        pageBitmap: Bitmap,
        pageNumber: Int,
        worldTitle: String,
        subject: String,
        matchedSectionDigest: String
    ): VisualPageAnalysis = withContext(Dispatchers.IO) {
        val prompt = """
            Osserva attentamente questa pagina di libro (Pagina $pageNumber di "$worldTitle" - $subject) per creare lo STUDIO VISIVO per un bambino di 9 anni (scuola elementare).

            COMPITI OBBLIGATORI:
            1. INDIVIDUA E RITAGLIA L'IMMAGINE PRINCIPALE:
               - Se c'è una figura, foto, disegno, cartina geografica, linea del tempo o schema grafico, imposta hasIllustration=true e restituisci in cropYMin, cropXMin, cropYMax, cropXMax (scala 0..1000) il riquadro PRECISO che racchiude SOLO quell'immagine (escludendo i lunghi blocchi di testo circostante).
               - Se la pagina è solo testo senza figure vere, imposta hasIllustration=false e scrivi in recreatePrompt una descrizione in inglese chiara per far disegnare all'AI un'illustrazione didattica pulita sullo stesso argomento (SENZA testo né lettere nell'immagine).
               - Scrivi comunque un buon recreatePrompt in inglese anche quando hasIllustration=true, nel caso il bambino voglia ricreare l'immagine in modo più nitido.
            2. SUNTO SCHEMATICO (schematicSummary):
               - Crea 4-6 righe schematiche ultra-chiare (label -> detail) che riassumono visivamente i concetti chiave di questa pagina.
            3. PUNTI CLICCABILI SULL'IMMAGINE (hotspots):
               - Crea 3-5 punti interattivi (hotspots) posizionati sulle parti più importanti della figura (coordinate pageX, pageY in 0..1000 all'interno del riquadro immagine!).
               - Ogni punto deve spiegare in modo chiaro e fedele al libro i concetti legati proprio a quella parte dell'immagine, con 2-3 punti elenco schematici e 2-4 parole chiave.

            CONTESTO ESTRATTO DAL LIBRO PER QUESTA PAGINA:
            ${matchedSectionDigest.take(2200)}
        """.trimIndent()

        val response = withTimeout(55_000L) {
            visualStudyModel.generateContent(
                content {
                    image(pageBitmap)
                    text(prompt)
                }
            )
        }
        val raw = response.text?.trim().orEmpty()
        val firstBrace = raw.indexOf('{')
        val lastBrace = raw.lastIndexOf('}')
        val jsonStr = if (firstBrace >= 0 && lastBrace > firstBrace) {
            raw.substring(firstBrace, lastBrace + 1)
        } else {
            raw
        }
        val obj = JSONObject(jsonStr)

        val hasIllus = obj.optBoolean("hasIllustration", true)
        val title = obj.optString("illustrationTitle").trim().ifBlank { "Immagine Pagina $pageNumber" }
        val recreatePrompt = obj.optString("recreatePrompt").trim()
            .ifBlank { "Clean colorful elementary school textbook educational illustration about $title ($subject), bright clear details, no text, no letters, no numbers" }

        val rawLeft = (obj.optInt("cropXMin", 50) / 1000f).coerceIn(0f, 0.85f)
        val rawTop = (obj.optInt("cropYMin", 50) / 1000f).coerceIn(0f, 0.85f)
        val rawRight = (obj.optInt("cropXMax", 950) / 1000f).coerceIn(0.15f, 1f)
        val rawBottom = (obj.optInt("cropYMax", 950) / 1000f).coerceIn(0.15f, 1f)

        // Ensure a valid, non-degenerate crop box (at least 18% width & 15% height)
        val cropLeft = if (rawRight - rawLeft >= 0.18f) rawLeft else 0.04f
        val cropRight = if (rawRight - rawLeft >= 0.18f) rawRight else 0.96f
        val cropTop = if (rawBottom - rawTop >= 0.15f) rawTop else 0.04f
        val cropBottom = if (rawBottom - rawTop >= 0.15f) rawBottom else 0.96f
        val cropW = (cropRight - cropLeft).coerceAtLeast(0.18f)
        val cropH = (cropBottom - cropTop).coerceAtLeast(0.15f)

        val schemArr = obj.optJSONArray("schematicSummary")
        val schematicRows = if (schemArr != null) {
            (0 until schemArr.length()).mapNotNull { i ->
                val r = schemArr.optJSONObject(i) ?: return@mapNotNull null
                val lbl = r.optString("label").trim()
                val det = r.optString("detail").trim()
                if (lbl.isNotBlank() || det.isNotBlank()) SchematicRow(lbl, det) else null
            }
        } else emptyList()

        val hsArr = obj.optJSONArray("hotspots")
        val rawHotspots = if (hsArr != null) {
            (0 until hsArr.length()).mapNotNull { i ->
                val h = hsArr.optJSONObject(i) ?: return@mapNotNull null
                val partName = h.optString("partName").trim()
                val summary = h.optString("conceptSummary").trim()
                if (partName.isBlank() && summary.isBlank()) return@mapNotNull null
                val px = (h.optInt("pageX", 500) / 1000f).coerceIn(0f, 1f)
                val py = (h.optInt("pageY", 500) / 1000f).coerceIn(0f, 1f)
                // Project original page coordinates into cropped image coordinates
                val relX = ((px - cropLeft) / cropW).coerceIn(0.10f, 0.90f)
                val relY = ((py - cropTop) / cropH).coerceIn(0.12f, 0.88f)
                val bullets = h.optJSONArray("bulletPoints")?.let { arr ->
                    (0 until arr.length()).mapNotNull { j -> arr.optString(j).trim().takeIf { it.isNotBlank() } }
                }.orEmpty()
                val kws = h.optJSONArray("keywords")?.let { arr ->
                    (0 until arr.length()).mapNotNull { j -> arr.optString(j).trim().takeIf { it.isNotBlank() } }
                }.orEmpty()
                VisualHotspot(
                    id = "hs_${pageNumber}_${i + 1}",
                    number = i + 1,
                    xFrac = relX,
                    yFrac = relY,
                    partName = partName.ifBlank { "Parte ${i + 1}" },
                    conceptSummary = summary,
                    bulletPoints = bullets,
                    keywords = kws
                )
            }
        } else emptyList()

        // Gently separate hotspots if two landed on top of each other
        val separatedHotspots = mutableListOf<VisualHotspot>()
        rawHotspots.forEachIndexed { idx, hs ->
            var x = hs.xFrac
            var y = hs.yFrac
            val tooClose = separatedHotspots.any { prev ->
                kotlin.math.abs(prev.xFrac - x) < 0.11f && kotlin.math.abs(prev.yFrac - y) < 0.11f
            }
            if (tooClose) {
                val fallbackGrid = listOf(
                    0.24f to 0.28f,
                    0.74f to 0.30f,
                    0.50f to 0.54f,
                    0.26f to 0.76f,
                    0.74f to 0.74f
                )
                val pair = fallbackGrid[idx % fallbackGrid.size]
                x = pair.first
                y = pair.second
            }
            separatedHotspots += hs.copy(xFrac = x, yFrac = y)
        }

        VisualPageAnalysis(
            pageNumber = pageNumber,
            illustrationTitle = title,
            isRecreatedByAi = false,
            hasIllustration = hasIllus,
            cropLeftFrac = cropLeft,
            cropTopFrac = cropTop,
            cropRightFrac = cropRight,
            cropBottomFrac = cropBottom,
            recreatePrompt = recreatePrompt,
            schematicSummary = schematicRows,
            hotspots = separatedHotspots
        )
    }

    /**
     * Recreates a crisp, colorful elementary-school textbook illustration via Gemini Image Gen
     * when a page has no photo/figure OR when the user taps "Ricrea con AI".
     */
    suspend fun recreateVisualStudyIllustration(
        title: String,
        subject: String,
        recreatePrompt: String
    ): ByteArray? = withContext(Dispatchers.IO) {
        val prompt = """
            Create a crystal-clear, bright, colorful, educational children's encyclopedia diagram/illustration (4:3 landscape).
            Subject ($subject): "$title".
            Visual details: $recreatePrompt.
            Style: Clean modern elementary-school textbook illustration, vivid contrasting colors, distinct visual parts easy to point at and study.
            CRITICAL: ABSOLUTELY NO text, NO labels, NO letters, NO words, NO numbers, NO watermarks anywhere in the image.
        """.trimIndent()

        if (sessionImageGenCount.get() >= MAX_IMAGE_GEN_PER_SESSION) {
            Log.i(TAG, "Skipping optional AI image gen (session cost cap $MAX_IMAGE_GEN_PER_SESSION reached)")
            return@withContext null
        }
        val imageModels = listOf(IMAGE_MODEL_PRIMARY, IMAGE_MODEL_FALLBACK)
        for (modelName in imageModels) {
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
                    },
                    requestOptions = RequestOptions(timeoutInMillis = 45_000L)
                )
                val resp = withTimeout(45_000L) { model.generateContent(prompt) }
                val imgPart = resp.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull { it.mimeType.startsWith("image/") && it.inlineData.isNotEmpty() }
                if (imgPart != null) {
                    Log.i(TAG, "Recreated AI visual study image via $modelName (${imgPart.inlineData.size / 1024}KB)")
                    return@withContext imgPart.inlineData
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI visual study image recreation failed on $modelName: ${e.message}")
            }
        }
        null
    }

    /**
     * Regenerates a MUCH deeper, 4-level hierarchical concept map (Tier 0 -> 1 -> 2 -> 3, 45-75+ rich nodes)
     * chunked per group of paragraphs so EVERY chapter gets full tree depth with zero truncation!
     */
    suspend fun generateDeeperConceptMap(world: StudyWorld): Pair<List<ConceptNode>, List<ConceptEdge>> =
        withContext(Dispatchers.IO) {
            val sections = world.sections
            if (sections.isEmpty()) return@withContext (world.conceptNodes to world.conceptEdges)

            val rootNode = ConceptNode(
                id = "n0",
                label = world.title.take(36),
                tier = 0,
                parentId = "",
                explanation = "Mappa concettuale completa ad albero su ${world.title} (${world.subject}), organizzata in ${sections.size} rami principali con sotto-concetti e dettagli dal libro.",
                example = sections.take(3).joinToString(" · ") { it.title },
                emoji = "🌳"
            )

            val allNodes = mutableListOf(rootNode)
            val allEdges = mutableListOf<ConceptEdge>()

            // Chunk 3 paragraphs at a time so each call is fast (~7-10s) and produces rich 4-level trees
            val chunkSize = 3
            val totalChunks = (sections.size + chunkSize - 1) / chunkSize
            for (c in 0 until totalChunks) {
                val subSections = sections.subList(c * chunkSize, minOf((c + 1) * chunkSize, sections.size))
                val prefix = "c${c + 1}_"
                val numbered = subSections.mapIndexed { idx, s -> "${c * chunkSize + idx + 1}. ${s.title}" }.joinToString("\n")
                val digest = buildSectionsDigest(world.title, world.subject, subSections)
                val mapJson = generateJsonWithTimeout(
                    model = mapModel,
                    timeoutMs = 70_000L,
                    stepLabel = "Albero concettuale (${c + 1}/$totalChunks)",
                    prompt = """
                        Crea un ramo di MAPPA CONCETTUALE AD ALBERO MOLTO APPROFONDITO A 4 LIVELLI per "${world.title}" (${world.subject}) sui seguenti paragrafi:
                        $numbered

                        STRUTTURA AD ALBERO OBBLIGATORIA (usa il prefisso "$prefix" in tutti gli ID dei nodi, es. "${prefix}t1_1", "${prefix}t2_1", "${prefix}t3_1"):
                        - NON ricreare il nodo radice "n0": collega direttamente i nodi tier=1 a parentId="n0".
                        - LIVELLO 1 (tier=1, parentId="n0"): ESATTAMENTE 1 nodo per ciascuno dei ${subSections.size} paragrafi sopra, con spiegazione chiara di 2-3 frasi fedeli al testo.
                        - LIVELLO 2 (tier=2, parentId="<id del suo nodo tier=1>"): 2-3 sotto-concetti chiave per OGNI paragrafo (aspetti principali, categorie, fasi, cause).
                        - LIVELLO 3 (tier=3, parentId="<id del suo nodo tier=2>"): 2 nodi foglia di APPROFONDIMENTO per OGNI sotto-concetto tier=2! Inserisci qui definizioni precise, date, numeri, luoghi, personaggi, parti/elementi, cause→effetti ed esempi concreti dal libro!
                        - Spiegazione di 2-3 frasi chiare (linguaggio da 4ª/5ª elementare) ed esempio concreto in "example" per OGNI nodo.
                        - Crea in conceptEdges un arco chiaro per ogni collegamento (fromId -> toId) con relationLabel esplicito ("comprende", "si divide in", "causa", "serve a", "esempio", "caratterizzato da").
                        Attieniti scrupolosamente alle fonti (nessuna metafora ludica).

                        FONTI:
                        $digest
                    """.trimIndent()
                )
                val (chunkNodes, chunkEdges) = parseMapJson(mapJson)
                val filteredNodes = chunkNodes
                    .filter { it.id != "n0" && it.tier >= 1 }
                    .map { node ->
                        val fixedId = if (node.id.startsWith(prefix)) node.id else "$prefix${node.id}"
                        val fixedParent = when {
                            node.tier == 1 || node.parentId.isBlank() || node.parentId == "n0" -> "n0"
                            node.parentId.startsWith(prefix) -> node.parentId
                            else -> "$prefix${node.parentId}"
                        }
                        node.copy(id = fixedId, parentId = fixedParent)
                    }
                val filteredEdges = chunkEdges.map { edge ->
                    val fixedFrom = if (edge.fromId == "n0" || edge.fromId.startsWith(prefix)) edge.fromId else "$prefix${edge.fromId}"
                    val fixedTo = if (edge.toId == "n0" || edge.toId.startsWith(prefix)) edge.toId else "$prefix${edge.toId}"
                    edge.copy(fromId = fixedFrom, toId = fixedTo)
                }
                allNodes += filteredNodes
                allEdges += filteredEdges
            }

            // Ensure every non-root node has an edge from its parent
            val existingEdgeKeys = allEdges.map { "${it.fromId}->${it.toId}" }.toMutableSet()
            allNodes.filter { it.id != "n0" && it.parentId.isNotBlank() }.forEach { node ->
                val key = "${node.parentId}->${node.id}"
                if (existingEdgeKeys.add(key)) {
                    val defaultRel = when (node.tier) {
                        1 -> "comprende"
                        2 -> "approfondisce"
                        else -> "dettaglio"
                    }
                    allEdges += ConceptEdge(fromId = node.parentId, toId = node.id, relationLabel = defaultRel)
                }
            }

            allNodes.distinctBy { it.id } to allEdges
        }

    /**
     * Generates a child-friendly, balanced elementary-school (9 years old) printable test
     * covering ALL paragraphs from page 1 to the last page — never too hard!
     */
    suspend fun generateElementaryPrintableTest(world: StudyWorld): List<ExerciseItem> =
        withContext(Dispatchers.IO) {
            val sections = world.sections
            if (sections.isEmpty()) return@withContext world.exercises.take(8)
            val numbered = sections.mapIndexed { i, s -> "${i + 1}. ${s.title}" }.joinToString("\n")
            val digest = buildSectionsDigest(world.title, world.subject, sections).take(14_000)
            val targetCount = sections.size.coerceIn(8, 10)
            val exJson = generateJsonWithTimeout(
                model = exercisesModel,
                timeoutMs = 55_000L,
                stepLabel = "Creazione verifica elementari",
                prompt = """
                    Crea una VERIFICA SCRITTA STAMPABILE di ESATTAMENTE $targetCount domande per un bambino di 9 anni (scuola elementare, 4ª/5ª primaria) su "${world.title}" (${world.subject}).

                    REGOLE FONDAMENTALI:
                    1. COPERTURA EQUILIBRATA SU TUTTE LE PAGINE: distribuisci le domande in ordine dal PRIMO all'ULTIMO paragrafo (almeno 1 domanda per ciascuno dei paragrafi elencati sotto — MAI tante domande sulle prime pagine e zero sulle ultime!):
                    $numbered
                    2. LIVELLO SCUOLA ELEMENTARE (9 ANNI): domande CHIARE, DIRETTE, SEMPLICI E INCORAGGIANTI! NON fare domande troppo difficili, astratte o da scuola media/superiore. Usa frasi corte e le parole del libro.
                    3. MIX VARIO DA SCHEDA ELEMENTARI:
                       - 2-3 domande TRUE_FALSE (options = ["Vero", "Falso"], affermazioni chiare)
                       - 2-3 domande MULTIPLE_CHOICE (3 opzioni brevi e chiare in "options")
                       - 2 domande FILL_BLANK (frase semplice dal libro con "_____" e 2-3 parole suggerite in "options")
                       - 2-3 domande DEFINE_TERM o OPEN_ANSWER brevi ("Scrivi in 2 righe cos'è...", "Spiega brevemente...", options = [])
                    4. Attieniti scrupolosamente al testo delle fonti.

                    FONTI:
                    $digest
                """.trimIndent()
            )
            parseExercisesJson(exJson, world.title)
        }

    suspend fun generateMoreFlashcards(
        world: StudyWorld,
        focusTopic: String? = null
    ): List<FlashcardItem> = withContext(Dispatchers.IO) {
        val targetSections = if (!focusTopic.isNullOrBlank()) {
            world.sections.filter { it.title.equals(focusTopic, ignoreCase = true) }.ifEmpty { world.sections }
        } else {
            world.sections
        }
        val existingFronts = world.flashcards.joinToString(" | ") { it.front.take(60) }.take(1500)
        val digest = buildSectionsDigest(world.title, world.subject, targetSections)
        val fcJson = generateJsonWithTimeout(
            model = flashcardsModel,
            timeoutMs = 50_000L,
            stepLabel = "Nuove flashcard",
            prompt = """
                Crea 10 NUOVE flashcard di studio per Riccardo (9 anni) su "${world.title}" (${world.subject}).
                ${if (!focusTopic.isNullOrBlank()) "Concentrati in particolare sul paragrafo: $focusTopic." else "Copri gli argomenti meno esplorati."}
                NON ripetere queste domande già esistenti: $existingFronts

                MATERIALE:
                $digest
            """.trimIndent()
        )
        parseFlashcardsJson(fcJson, world.title)
    }

    /**
     * Generates a COMPLETE set of exercises of a single ExerciseType with AT LEAST ONE question
     * for EVERY paragraph in the StudyWorld (from paragraph 1 to paragraph N — never skipping a topic!).
     */
    suspend fun generateCompleteCategoryExercises(
        world: StudyWorld,
        type: ExerciseType,
        avoidPrompts: List<String> = emptyList()
    ): List<ExerciseItem> = withContext(Dispatchers.IO) {
        val sections = world.sections
        if (sections.isEmpty()) return@withContext emptyList()

        // Split into chunks of max 8 paragraphs so each call is super fast (~5-10s) and never skips any topic
        val chunkSize = 8
        val results = mutableListOf<ExerciseItem>()
        val avoidSnippet = avoidPrompts.takeLast(12).joinToString(" | ") { it.take(55) }

        val typeFormatRule = when (type) {
            ExerciseType.GUIDED_WRITING ->
                "Inserisci 3-4 parole chiave obbligatorie del paragrafo nell'array \"options\"."
            ExerciseType.MULTIPLE_CHOICE ->
                "Inserisci 4 opzioni chiare in \"options\" e imposta \"expectedAnswer\" ESATTAMENTE uguale all'opzione corretta."
            ExerciseType.TRUE_FALSE ->
                "Imposta \"options\" = [\"Vero\", \"Falso\"] e fai iniziare \"expectedAnswer\" con \"Vero\" o \"Falso\" seguito da una breve spiegazione fedele al libro."
            ExerciseType.SEQUENCE_ORDER ->
                "Inserisci 4 fasi/eventi del paragrafo nell'ordine CORRETTO in \"options\"."
            ExerciseType.FILL_BLANK ->
                "Scrivi una frase tratta dal testo con 1-2 parole chiave sostituite da \"_____\" e imposta \"options\" = []."
            ExerciseType.FIND_ERROR ->
                "Scrivi un'affermazione sul paragrafo che contiene un errore preciso da individuare e correggere; imposta \"options\" = []."
            else ->
                "Imposta \"options\" = [] e scrivi in \"expectedAnswer\" una risposta modello precisa e fedele al testo."
        }

        val totalChunks = (sections.size + chunkSize - 1) / chunkSize
        for (c in 0 until totalChunks) {
            val subSections = sections.subList(c * chunkSize, minOf((c + 1) * chunkSize, sections.size))
            val numberedList = subSections.mapIndexed { idx, s -> "${c * chunkSize + idx + 1}. ${s.title}" }.joinToString("\n")
            val digest = buildSectionsDigest(world.title, world.subject, subSections)
            val exJson = generateJsonWithTimeout(
                model = exercisesModel,
                timeoutMs = 55_000L,
                stepLabel = "Quiz ${type.labelIt} (${c + 1}/$totalChunks)",
                prompt = """
                    Crea ESATTAMENTE ${subSections.size} quiz di tipo ${type.name} (${type.labelIt}) per Riccardo (9 anni) su "${world.title}" (${world.subject}).
                    REGOLA FONDAMENTALE: DEVI creare 1 domanda per OGNI SINGOLO PARAGRAFO elencato qui sotto, in ordine, senza saltarne NESSUNO:
                    $numberedList

                    FORMATO RICHIESTO PER ${type.name}:
                    $typeFormatRule
                    - Imposta "topicTag" esattamente al titolo del paragrafo corrispondente.
                    - Attieniti scrupolosamente al testo e alle definizioni delle fonti (nessuna metafora ludica).
                    ${if (avoidSnippet.isNotBlank()) "- Evita di ripetere queste domande precedenti: $avoidSnippet" else ""}

                    FONTI DEI PARAGRAFI:
                    $digest
                """.trimIndent()
            )
            results += parseExercisesJson(exJson, world.title).map { item ->
                // Force consistent ExerciseType so every generated item belongs cleanly to this category
                if (item.type == type) item else item.copy(type = type)
            }
        }
        results
    }

    suspend fun generateMoreExercises(
        world: StudyWorld,
        focusTopic: String? = null,
        preferredType: ExerciseType? = null
    ): List<ExerciseItem> = withContext(Dispatchers.IO) {
        val targetSections = if (!focusTopic.isNullOrBlank()) {
            world.sections.filter { it.title.equals(focusTopic, ignoreCase = true) }.ifEmpty { world.sections }
        } else {
            world.sections
        }
        val existingPrompts = world.exercises.joinToString(" | ") { it.prompt.take(60) }.take(1500)
        val digest = buildSectionsDigest(world.title, world.subject, targetSections)
        val typeInstruction = if (preferredType != null) {
            """
            Crea ${targetSections.size.coerceIn(6, 10)} NUOVI quiz ESCLUSIVAMENTE di tipo ${preferredType.name} (${preferredType.labelIt}).
            COPRI ADEGUATAMENTE TUTTI GLI ARGOMENTI DALL'INIZIO ALLA FINE (almeno una domanda per ciascun paragrafo, dal primo all'ultimo!).
            Attieniti scrupolosamente al testo delle fonti e alle definizioni esatte.
            """.trimIndent()
        } else {
            """
            Crea 10 NUOVI quiz misti coprendo TUTTI i paragrafi dall'inizio alla fine, scegliendo tra GUIDED_WRITING, DEFINE_TERM, EXPLAIN_OWN_WORDS, CAUSE_EFFECT, FIND_ERROR, COMPARE_CONCEPTS, GIVE_EXAMPLE, FILL_BLANK, SEQUENCE_ORDER, TRUE_FALSE e MULTIPLE_CHOICE.
            Attieniti scrupolosamente al testo delle fonti.
            """.trimIndent()
        }
        val exJson = generateJsonWithTimeout(
            model = exercisesModel,
            timeoutMs = 55_000L,
            stepLabel = "Nuovi quiz",
            prompt = """
                $typeInstruction
                ${if (!focusTopic.isNullOrBlank()) "Concentrati sul paragrafo: $focusTopic." else ""}
                NON ripetere domande già presenti: $existingPrompts
                Per GUIDED_WRITING inserisci 3-4 parole chiave obbligatorie in "options".

                MATERIALE:
                $digest
            """.trimIndent()
        )
        parseExercisesJson(exJson, world.title)
    }

    suspend fun explainSectionDifferently(
        section: StudySection,
        worldTitle: String
    ): String = withContext(Dispatchers.IO) {
        val prompt = """
            Sei IL PROFESSORE. Parli a Riccardo (9 anni) in italiano naturale, chiaro e lineare.
            Argomento: "$worldTitle", paragrafo "${section.title}".
            Testo della fonte: ${section.explanation}
            Definizioni della fonte: ${section.definitions.joinToString("; ")}.
            Concetti chiave: ${section.coreConcepts.joinToString("; ")}.

            REGOLE OBBLIGATORIE:
            - Usa un tono normale e scolastico: NON usare metafore ludiche, giochi o paragoni inventati.
            - Attieniti SCRUPOLOSAMENTE al testo delle fonti e alle medesime parole chiave/definizioni del libro.
            - Riorganizza la spiegazione in frasi brevi e chiarissime (max 130 parole) così Riccardo capisca esattamente cosa c'è scritto nella fonte.
        """.trimIndent()

        try {
            withTimeout(40_000L) {
                chatModel.generateContent(prompt).text
                    ?: "Rileggiamo insieme il punto chiave di ${section.title} passo dopo passo!"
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
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val checkSchema = Schema.obj(
            properties = mapOf(
                "question" to Schema.string("Domanda lampo stimolante per Riccardo (9 anni) in seconda persona"),
                "expectedConcept" to Schema.string("Concetto chiave atteso nella risposta")
            )
        )
        val model = Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = checkSchema
                temperature = 0.4f
                maxOutputTokens = 512
            },
            requestOptions = RequestOptions(timeoutInMillis = 35_000L)
        )
        val prompt = """
            Sei IL PROFESSORE. Genera UNA domandina lampo a sorpresa per mettere alla prova Riccardo (9 anni) su "$worldTitle".
            Contesto: $contextSnippet
            Tono simpatico e incoraggiante, es. "Ehi Riccardo, prima di andare avanti: mi sai dire con parole tue...?"
        """.trimIndent()

        val resp = withTimeout(35_000L) { model.generateContent(prompt) }
        val json = parseCleanJson(resp.text ?: throw IllegalStateException("Risposta vuota dal Professore."))
        json.getString("question") to json.getString("expectedConcept")
    }

    suspend fun evaluateAnswer(
        worldTitle: String,
        question: String,
        expectedAnswer: String,
        studentAnswer: String,
        difficultyLevel: Int,
        exerciseType: ExerciseType = ExerciseType.OPEN_ANSWER,
        requiredKeywords: List<String> = emptyList()
    ): PedagogicalEvaluation = withContext(Dispatchers.IO) {
        val extraGuidance = when (exerciseType) {
            ExerciseType.GUIDED_WRITING ->
                "Tipo: SCRITTURA GUIDATA CON PAROLE CHIAVE (${requiredKeywords.joinToString(", ")}). Verifica se Riccardo ha usato bene le parole chiave nel contesto giusto e se la frase è ben scritta per una verifica!"
            ExerciseType.DEFINE_TERM ->
                "Tipo: DEFINIZIONE. Controlla che la definizione sia precisa, completa e adatta a una verifica scritta."
            ExerciseType.FIND_ERROR ->
                "Tipo: TROVA L'ERRORE. Verifica se ha individuato lo sbaglio e lo ha corretto nel modo giusto."
            ExerciseType.TRUE_FALSE ->
                "Tipo: VERO O FALSO RAGIONATO. Valuta sia la scelta (Vero/Falso) sia la spiegazione del perché."
            else ->
                "Tipo: ${exerciseType.labelIt}. Valuta comprensione reale, completezza e chiarezza espositiva per verifica/interrogazione."
        }

        val prompt = """
            Sei IL PROFESSORE, tutor pedagogico paziente e attento per Riccardo (9 anni).
            Argomento: "$worldTitle" (Difficoltà $difficultyLevel/5).
            $extraGuidance
            Domanda: "$question"
            Risposta di riferimento: "$expectedAnswer"
            Risposta di Riccardo: "$studentAnswer"

            REGOLE DI VALUTAZIONE:
            - Valuta il SIGNIFICATO reale, non il copia-incolla di parole.
            - Non penalizzare sinonimi o frasi semplici ma corrette.
            - Aiuta Riccardo a migliorare l'esposizione: in "whatIsMissing" dagli un consiglio concreto su come dirla o scriverla ancora meglio a scuola.
            - In "modelAnswer" scrivi una risposta modello chiara, breve e perfetta per verifica/interrogazione.
            - Scrivi sempre in italiano rivolgendoti a Riccardo.
        """.trimIndent()

        val response = try {
            withTimeout(45_000L) { evaluatorModel.generateContent(prompt) }
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("La valutazione ha impiegato troppo tempo. Riprova!")
        } catch (e: CancellationException) {
            throw e
        }

        val json = parseCleanJson(response.text ?: throw IllegalStateException("Valutazione vuota."))
        PedagogicalEvaluation(
            outcome = json.optString("outcome", "PARTIAL"),
            gradeTen = json.optInt("gradeTen", 7).coerceIn(1, 10),
            comprehensionScore = json.optInt("comprehensionScore", 3).coerceIn(0, 5),
            correctnessScore = json.optInt("correctnessScore", 3).coerceIn(0, 5),
            completenessScore = json.optInt("completenessScore", 3).coerceIn(0, 5),
            precisionScore = json.optInt("precisionScore", 3).coerceIn(0, 5),
            expressionScore = json.optInt("expressionScore", 4).coerceIn(0, 5),
            professorFeedback = json.optString("professorFeedback", "Bravo per l'impegno, Riccardo!"),
            whatWasRight = json.optString("whatWasRight", ""),
            whatIsMissing = json.optString("whatIsMissing", ""),
            retryPrompt = json.optString("retryPrompt", "Vuoi provare a dirlo o scriverlo ancora meglio?"),
            modelAnswer = json.optString("modelAnswer", expectedAnswer),
            weakTopic = json.optString("weakTopic", "").takeIf { it.isNotBlank() }
        )
    }

    suspend fun conductInterrogationTurn(
        world: StudyWorld,
        history: List<InterrogationMessage>,
        studentAnswer: String?
    ): InterrogationTurnResponse = withContext(Dispatchers.IO) {
        val knowledgeBase = buildSectionsDigest(world.title, world.subject, world.sections).take(10_000)
        val transcript = history.joinToString("\n") { msg ->
            (if (msg.isProfessor) "Professore: " else "Riccardo: ") + msg.text
        }
        val prompt = """
            Sei IL PROFESSORE durante un'interrogazione orale in diretta con Riccardo (9 anni).
            Tono normale, calmo, scolastico e incoraggiante (NESSUNA metafora ludica). Attieniti scrupolosamente alle fonti.
            Materiale studiato:
            $knowledgeBase

            Conversazione finora:
            ${transcript.ifBlank { "(Inizio interrogazione)" }}
            ${if (studentAnswer != null) "Risposta di Riccardo: $studentAnswer" else "Inizia con un saluto brevissimo e la PRIMA domanda chiara sul primo argomento!"}

            REGOLE OBBLIGATORIE:
            - Verifica la comprensione di TUTTI i paragrafi principali dall'inizio alla fine.
            - Se Riccardo è incerto o impreciso su un concetto, fagli una breve domanda di recupero o spiegazione su quel punto prima di andare avanti.
            - Imposta readyToConclude = true SOLO quando hai verificato che Riccardo ha capito bene TUTTI i concetti fondamentali dell'argomento (mai prima di aver coperto l'intero materiale).
            - Risposta BREVISSIMA e scattante (max 45 parole) per dialogo fluido in stile live: 1 frase di commento + 1 sola domanda precisa.
        """.trimIndent()

        val resp = withTimeout(35_000L) { interrogationTurnModel.generateContent(prompt) }
        val json = parseCleanJson(resp.text ?: throw IllegalStateException("Risposta interrogazione vuota."))
        val profCount = history.count { it.isProfessor } + 1
        InterrogationTurnResponse(
            professorMessage = json.optString("professorMessage", "Bene Riccardo. Passiamo al punto successivo: cosa ricordi?"),
            quickFeedback = json.optString("quickFeedback", "Continua così!"),
            questionNumber = json.optInt("questionNumber", profCount),
            readyToConclude = json.optBoolean("readyToConclude", false)
        )
    }

    suspend fun evaluateHandwrittenTest(
        world: StudyWorld,
        photoBitmaps: List<Bitmap>
    ): HandwrittenTestReport = withContext(Dispatchers.IO) {
        require(photoBitmaps.isNotEmpty()) { "Scatta o carica almeno una foto della verifica svolta." }
        val testSchema = Schema.obj(
            properties = mapOf(
                "gradeTen" to Schema.integer("Voto indicativo da 1 a 10"),
                "overallComment" to Schema.string("Commento chiaro e costruttivo per Riccardo e i genitori (tono scolastico normale)"),
                "questionCorrections" to Schema.array(Schema.string(), "Correzione sintetica domanda per domanda: es. 'Domanda 1: corretta...'"),
                "strengths" to Schema.array(Schema.string(), "Cosa Riccardo ha dimostrato di sapere bene"),
                "topicsToReview" to Schema.array(Schema.string(), "Aspetti precisi da ripassare tratti dalle fonti")
            )
        )
        val graderModel = Firebase.ai.generativeModel(
            modelName = FAST_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = testSchema
                temperature = 0.25f
                maxOutputTokens = 4096
            },
            requestOptions = RequestOptions(timeoutInMillis = 75_000L)
        )
        val digest = buildSectionsDigest(world.title, world.subject, world.sections).take(12_000)
        val jpegPhotos = photoBitmaps.take(6).mapNotNull { bmp ->
            if (bmp.isRecycled) return@mapNotNull null
            ByteArrayOutputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
                out.toByteArray()
            }
        }
        val prompt = """
            Sei IL PROFESSORE. Stai correggendo le foto della VERIFICA SCRITTA A MANO svolta da Riccardo (9 anni) su "${world.title}" (${world.subject}).
            Leggi con attenzione le risposte scritte a mano nelle foto allegate e confrontale scrupolosamente con il materiale delle fonti qui sotto.
            Tono normale, chiaro, incoraggiante e preciso (nessuna metafora ludica).
            Evidenzia chiaramente cosa è giusto, eventuali errori o imprecisioni domanda per domanda, e gli aspetti precisi da ripassare.

            FONTI DI RIFERIMENTO:
            $digest
        """.trimIndent()

        val resp = withTimeout(75_000L) {
            graderModel.generateContent(
                content {
                    text(prompt)
                    jpegPhotos.forEach { inlineData(it, "image/jpeg") }
                }
            )
        }
        val json = parseCleanJson(resp.text ?: throw IllegalStateException("Risposta di correzione vuota."))
        HandwrittenTestReport(
            gradeTen = json.optInt("gradeTen", 7).coerceIn(1, 10),
            overallComment = json.optString("overallComment", "Verifica corretta!"),
            questionCorrections = jsonArrayToStrings(json.optJSONArray("questionCorrections")),
            strengths = jsonArrayToStrings(json.optJSONArray("strengths")),
            topicsToReview = jsonArrayToStrings(json.optJSONArray("topicsToReview"))
        )
    }

    suspend fun generateInterrogationReport(
        world: StudyWorld,
        history: List<InterrogationMessage>
    ): InterrogationReport = withContext(Dispatchers.IO) {
        val transcript = history.joinToString("\n") { msg ->
            (if (msg.isProfessor) "Professore: " else "Riccardo: ") + msg.text
        }
        val prompt = """
            Sei IL PROFESSORE. Crea il resoconto finale realistico, chiaro e motivante dell'interrogazione orale di Riccardo (9 anni) su "${world.title}".
            Trascrizione:
            $transcript

            Assegna un voto indicativo da 1 a 10 coerente con la trascrizione, elenca punti di forza concreti, argomenti da ripassare e un consiglio pratico sull'esposizione orale.
        """.trimIndent()

        val resp = withTimeout(45_000L) { interrogationReportModel.generateContent(prompt) }
        val json = parseCleanJson(resp.text ?: throw IllegalStateException("Resoconto vuoto."))
        val grade = json.optInt("gradeTen", 7).coerceIn(1, 10)
        InterrogationReport(
            gradeTen = grade,
            overallComment = json.optString("overallComment", "Ottimo impegno nell'interrogazione, Riccardo!"),
            strengths = jsonArrayToStrings(json.optJSONArray("strengths")),
            gapsToReview = jsonArrayToStrings(json.optJSONArray("gapsToReview")),
            expressionNote = json.optString("expressionNote", "Esposizione chiara e spontanea."),
            xpEarned = 60 + grade * 5
        )
    }

    fun streamProfessorChat(
        context: ProfessorContext,
        recentHistory: List<Pair<Boolean, String>>,
        userMessage: String,
        sourceKnowledge: String = ""
    ): Flow<String> = flow {
        val systemPrompt = """
            Sei IL PROFESSORE, tutor scolastico di Riccardo (9 anni).
            CONTESTO ATTUALE:
            - Schermata: ${context.screenName}
            - Argomento attivo: ${context.worldTitle}
            - Dettaglio aperto: ${context.focusedDetail.take(600)}
            ${if (sourceKnowledge.isNotBlank()) "\nFONTI DI STUDIO (attieniti scrupolosamente a questo testo):\n${sourceKnowledge.take(8000)}" else "\nRiassunto fonte: ${context.worldSummary.take(800)}"}

            REGOLE OBBLIGATORIE:
            - Usa un tono normale, calmo, chiaro e diretto, da insegnante bravo e paziente.
            - NON usare metafore ludiche, giochini, tono teatrale o paragoni inventati.
            - Attieniti SCRUPOLOSAMENTE al testo delle fonti caricate, usando le stesse definizioni e le medesime parole chiave del libro.
            - Se la risposta a una domanda non è presente nelle fonti, dillo chiaramente senza inventare.
            - Risposta chiara e concisa (max 120 parole).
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
            withTimeout(45_000L) {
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
            throw IllegalStateException("Il Professore ci sta mettendo troppo tempo. Riprova!")
        }
    }

    /**
     * Synthesizes natural Italian speech via Gemini's native TTS model.
     * Tries streaming first for lowest latency, then falls back cleanly to non-streaming generateContent
     * across gemini-2.5-flash-preview-tts and gemini-3.1-flash-tts-preview so it never silently drops to robotic TTS.
     */
    fun streamProfessorSpeech(text: String): Flow<SynthesizedAudio> = flow {
        val cleaned = text.replace("*", "").replace("#", "").replace("•", ",").trim().take(650)
        if (cleaned.isBlank()) return@flow

        val prompt = "Leggi esattamente questo testo in italiano con voce naturale, chiara e rilassata (senza aggiungere altre parole):\n$cleaned"
        val modelsToTry = listOf(
            ttsModel to "$TTS_MODEL_FALLBACK (voice=$PROFESSOR_VOICE_NAME)",
            ttsFallbackModel to "$TTS_MODEL_PRIMARY (voice=$PROFESSOR_VOICE_NAME)",
            ttsPlainFallbackModel to "$TTS_MODEL_FALLBACK (default voice)"
        )

        // 1. Try fast streaming on primary TTS model first
        try {
            var emittedStream = false
            withTimeout(15_000L) {
                ttsModel.generateContentStream(prompt).collect { chunk ->
                    val parts = chunk.candidates
                        .firstOrNull()
                        ?.content
                        ?.parts
                        ?.filterIsInstance<InlineDataPart>()
                        .orEmpty()
                    for (part in parts) {
                        if (part.mimeType.startsWith("audio/") && part.inlineData.isNotEmpty()) {
                            emittedStream = true
                            emit(SynthesizedAudio(part.inlineData, part.mimeType))
                        }
                    }
                }
            }
            if (emittedStream) {
                Log.i(TAG, "Gemini live TTS streamed successfully via $TTS_MODEL_FALLBACK")
                return@flow
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming TTS failed (will try generateContent): ${e.javaClass.simpleName}: ${e.message}")
        }

        // 2. Fallback to standard generateContent (supported on all Gemini TTS endpoints!)
        for ((model, modelLabel) in modelsToTry) {
            try {
                val resp = withTimeout(22_000L) { model.generateContent(prompt) }
                val parts = resp.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    .orEmpty()
                val audioParts = parts.filter { it.mimeType.startsWith("audio/") && it.inlineData.isNotEmpty() }
                if (audioParts.isNotEmpty()) {
                    Log.i(TAG, "Gemini native TTS succeeded via generateContent on $modelLabel (${audioParts.sumOf { it.inlineData.size } / 1024}KB)")
                    for (part in audioParts) {
                        emit(SynthesizedAudio(part.inlineData, part.mimeType))
                    }
                    return@flow
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini generateContent TTS failed on $modelLabel: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
    }

    suspend fun synthesizeProfessorSpeech(text: String): SynthesizedAudio? = withContext(Dispatchers.IO) {
        val chunks = mutableListOf<ByteArray>()
        var mime = "audio/L16;codec=pcm;rate=24000"
        try {
            streamProfessorSpeech(text).collect { audio ->
                mime = audio.mimeType
                chunks += audio.bytes
            }
            if (chunks.isEmpty()) return@withContext null
            val total = chunks.sumOf { it.size }
            val merged = ByteArray(total)
            var offset = 0
            for (c in chunks) {
                System.arraycopy(c, 0, merged, offset, c.size)
                offset += c.size
            }
            SynthesizedAudio(merged, mime)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini native TTS unavailable, using device TTS fallback: ${e.message}")
            null
        }
    }

    // --- HELPERS ---

    private suspend fun generateJsonWithTimeout(
        model: com.google.firebase.ai.GenerativeModel,
        timeoutMs: Long,
        stepLabel: String,
        prompt: String,
        maxAttempts: Int = 2
    ): JSONObject {
        var lastError: Exception? = null
        for (attempt in 1..maxAttempts) {
            try {
                val raw = withTimeout(timeoutMs) {
                    model.generateContent(prompt).text
                }
                val text = raw?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Risposta vuota durante '$stepLabel'.")
                return parseCleanJson(text)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    Log.w(TAG, "$stepLabel timed out (attempt $attempt/$maxAttempts)")
                    lastError = IllegalStateException("$stepLabel ha impiegato troppo tempo. Riprova!", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.w(TAG, "$stepLabel failed (attempt $attempt/$maxAttempts): ${e.message}")
                lastError = e
            }
            if (attempt < maxAttempts) {
                kotlinx.coroutines.delay(900L * attempt)
            }
        }
        val finalErr = lastError
        throw IllegalStateException(
            "Errore in '$stepLabel': ${finalErr?.localizedMessage ?: finalErr?.javaClass?.simpleName ?: "riprova tra poco"}",
            finalErr
        )
    }

    internal fun parseCleanJson(rawJson: String): JSONObject {
        val stripped = rawJson
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        val candidate = if (start >= 0 && end > start) {
            stripped.substring(start, end + 1)
        } else {
            stripped
        }
        return JSONObject(candidate)
    }

    private fun buildSectionsDigest(
        title: String,
        subject: String,
        sections: List<StudySection>
    ): String = buildString {
        appendLine("Titolo: $title ($subject)")
        sections.forEachIndexed { i, s ->
            appendLine("\n${i + 1}. PARAGRAFO: ${s.title}")
            if (s.summary.isNotBlank()) appendLine("   Sintesi: ${s.summary}")
            if (s.explanation.isNotBlank()) appendLine("   Spiegazione: ${s.explanation.take(700)}")
            if (s.definitions.isNotEmpty()) appendLine("   Definizioni: ${s.definitions.joinToString(" | ")}")
            if (s.coreConcepts.isNotEmpty()) appendLine("   Concetti: ${s.coreConcepts.joinToString(" | ")}")
            if (s.keywords.isNotEmpty()) appendLine("   Parole chiave: ${s.keywords.joinToString(", ")}")
            if (s.datesAndFigures.isNotEmpty()) appendLine("   Date/Dati: ${s.datesAndFigures.joinToString(", ")}")
            if (s.causeEffect.isNotEmpty()) appendLine("   Causa-effetto: ${s.causeEffect.joinToString(" | ")}")
        }
    }

    private fun parseMapJson(json: JSONObject): Pair<List<ConceptNode>, List<ConceptEdge>> {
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
        return nodes to edges
    }

    private fun buildFallbackMapFromSections(
        title: String,
        sections: List<StudySection>
    ): Pair<List<ConceptNode>, List<ConceptEdge>> {
        val nodes = mutableListOf(
            ConceptNode(
                id = "n0",
                label = title.take(34),
                tier = 0,
                parentId = "",
                explanation = "Argomento principale dello studio.",
                example = "",
                emoji = "📘"
            )
        )
        val edges = mutableListOf<ConceptEdge>()
        sections.forEachIndexed { idx, sec ->
            val secNodeId = "n${idx + 1}"
            nodes += ConceptNode(
                id = secNodeId,
                label = sec.title.take(34),
                tier = 1,
                parentId = "n0",
                explanation = sec.summary.ifBlank { sec.explanation.take(180) },
                example = sec.examples.firstOrNull().orEmpty(),
                emoji = "📌"
            )
            edges += ConceptEdge("n0", secNodeId, "comprende")
            sec.definitions.take(2).forEachIndexed { dIdx, def ->
                val childId = "${secNodeId}_$dIdx"
                nodes += ConceptNode(
                    id = childId,
                    label = def.substringBefore(":").take(34),
                    tier = 2,
                    parentId = secNodeId,
                    explanation = def,
                    example = "",
                    emoji = "💡"
                )
                edges += ConceptEdge(secNodeId, childId, "definisce")
            }
        }
        return nodes to edges
    }

    private fun parseFlashcardsJson(json: JSONObject, fallbackTopic: String): List<FlashcardItem> {
        val arr = json.optJSONArray("flashcards") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.getJSONObject(i)
            val front = obj.optString("front", "").trim()
            val back = obj.optString("back", "").trim()
            if (front.isBlank() || back.isBlank()) return@mapNotNull null
            FlashcardItem(
                id = "fc_${i + 1}_${UUID.randomUUID().toString().take(5)}",
                front = front,
                back = back,
                topicTag = obj.optString("topicTag", fallbackTopic).ifBlank { fallbackTopic },
                memoryHook = obj.optString("memoryHook", "")
            )
        }
    }

    private fun parseExercisesJson(json: JSONObject, fallbackTopic: String): List<ExerciseItem> {
        val arr = json.optJSONArray("exercises") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.getJSONObject(i)
            val prompt = obj.optString("prompt", "").trim()
            if (prompt.isBlank()) return@mapNotNull null
            ExerciseItem(
                id = "ex_${i + 1}_${UUID.randomUUID().toString().take(5)}",
                type = ExerciseType.fromRaw(obj.optString("type")),
                difficultyLevel = obj.optInt("difficultyLevel", (i % 5) + 1).coerceIn(1, 5),
                topicTag = obj.optString("topicTag", fallbackTopic).ifBlank { fallbackTopic },
                prompt = prompt,
                options = jsonArrayToStrings(obj.optJSONArray("options")),
                expectedAnswer = obj.optString("expectedAnswer", ""),
                hint = obj.optString("hint", "Rileggi le definizioni nel Ripasso!")
            )
        }
    }

    private fun interleaveExercises(items: List<ExerciseItem>): List<ExerciseItem> {
        if (items.size <= 2) return items
        val byType = items.groupBy { it.type }.values.map { it.toMutableList() }.toMutableList()
        val result = mutableListOf<ExerciseItem>()
        while (byType.isNotEmpty()) {
            val iter = byType.iterator()
            while (iter.hasNext()) {
                val bucket = iter.next()
                if (bucket.isNotEmpty()) {
                    result += bucket.removeAt(0)
                }
                if (bucket.isEmpty()) iter.remove()
            }
        }
        return result
    }

    private fun jsonArrayToStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { idx ->
            array.optString(idx, "").takeIf { it.isNotBlank() }
        }
    }
}
