package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiProfessorService
import com.example.data.media.MaterialMediaLoader
import com.example.data.media.ProfessorVoiceController
import com.example.data.media.StagedPage
import com.example.data.media.VoiceEngineStatus
import com.example.data.model.ActivityAttempt
import com.example.data.model.ChatMessage
import com.example.data.model.DemoWorlds
import com.example.data.model.InterrogationMessage
import com.example.data.model.InterrogationReport
import com.example.data.model.PedagogicalEvaluation
import com.example.data.model.ProfessorContext
import com.example.data.model.ReviewScheduleItem
import com.example.data.model.StudySection
import com.example.data.model.StudyWorld
import com.example.data.model.UserProfile
import com.example.data.model.WorldZone
import com.example.data.repository.WorldRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data class Processing(val stepIndex: Int, val stepMessage: String) : AnalysisUiState
    data class Completed(val worldId: String, val worldTitle: String) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

data class MiniCheckUpState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val question: String = "",
    val expectedConcept: String = "",
    val preferVoice: Boolean = false,
    val evaluating: Boolean = false,
    val evaluation: PedagogicalEvaluation? = null,
    val error: String? = null
)

data class AlternativeExplanationState(
    val visible: Boolean = false,
    val sectionTitle: String = "",
    val loading: Boolean = false,
    val text: String = "",
    val error: String? = null
)

data class InterrogationUiState(
    val active: Boolean = false,
    val loading: Boolean = false,
    val messages: List<InterrogationMessage> = emptyList(),
    val questionCount: Int = 0,
    val readyToConclude: Boolean = false,
    val report: InterrogationReport? = null,
    val error: String? = null
)

data class ArenaUiState(
    val currentIndex: Int = 0,
    val evaluating: Boolean = false,
    val evaluation: PedagogicalEvaluation? = null,
    val showHint: Boolean = false,
    val error: String? = null
)

class AppViewModel(
    private val repository: WorldRepository,
    private val geminiService: GeminiProfessorService,
    private val voiceController: ProfessorVoiceController,
    val currentUserId: String
) : ViewModel() {

    companion object {
        private const val TAG = "AppViewModel"
    }

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    val profile: StateFlow<UserProfile> = repository.observeProfile(currentUserId)
        .map { it ?: UserProfile(userId = currentUserId) }
        .catch { error ->
            handleStreamError(error, "Impossibile caricare il profilo.")
            emit(UserProfile(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserProfile(userId = currentUserId)
        )

    val worlds: StateFlow<List<StudyWorld>> = repository.observeWorlds(currentUserId)
        .catch { error ->
            handleStreamError(error, "Impossibile caricare i mondi di studio.")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val attempts: StateFlow<List<ActivityAttempt>> = repository.observeAttempts(currentUserId)
        .catch { error ->
            handleStreamError(error, "Impossibile caricare i risultati.")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val reviews: StateFlow<List<ReviewScheduleItem>> = repository.observeReviews(currentUserId)
        .catch { error ->
            handleStreamError(error, "Impossibile caricare il piano di ripasso.")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _selectedWorldId = MutableStateFlow<String?>(null)

    val activeWorld: StateFlow<StudyWorld?> = combine(worlds, profile, _selectedWorldId) { list, prof, sel ->
        val desiredId = sel ?: prof.activeWorldId
        list.firstOrNull { it.id == desiredId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    // Material Staging & Gemini Analysis
    private val _stagedPages = MutableStateFlow<List<StagedPage>>(emptyList())
    val stagedPages: StateFlow<List<StagedPage>> = _stagedPages.asStateFlow()

    private val _analysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    // Biblioteca Interactive Helpers
    private val _altExplanation = MutableStateFlow(AlternativeExplanationState())
    val altExplanation: StateFlow<AlternativeExplanationState> = _altExplanation.asStateFlow()

    // Arena Exercises State
    private val _arenaState = MutableStateFlow(ArenaUiState())
    val arenaState: StateFlow<ArenaUiState> = _arenaState.asStateFlow()

    // Interrogation Tower State
    private val _interrogationState = MutableStateFlow(InterrogationUiState())
    val interrogationState: StateFlow<InterrogationUiState> = _interrogationState.asStateFlow()

    // Professor Overlay Chat & Voice State
    private val _professorContext = MutableStateFlow(ProfessorContext())
    val professorContext: StateFlow<ProfessorContext> = _professorContext.asStateFlow()

    private val _professorMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_prof",
                isProfessor = true,
                text = "Ciao Riccardo! Sono il Professore. Pronto a trasformare le tue pagine in una nuova avventura? Chiedimi tutto quello che vuoi!"
            )
        )
    )
    val professorMessages: StateFlow<List<ChatMessage>> = _professorMessages.asStateFlow()

    private val _professorSending = MutableStateFlow(false)
    val professorSending: StateFlow<Boolean> = _professorSending.asStateFlow()

    // Voice Controller Flows
    val voiceStatus: StateFlow<VoiceEngineStatus> = voiceController.status
    val isListening: StateFlow<Boolean> = voiceController.isListening
    val isSpeaking: StateFlow<Boolean> = voiceController.isSpeaking
    val soundLevel: StateFlow<Float> = voiceController.soundLevel
    val partialTranscript: StateFlow<String> = voiceController.partialTranscript

    // Mini Check-Up State
    private val _checkUpState = MutableStateFlow(MiniCheckUpState())
    val checkUpState: StateFlow<MiniCheckUpState> = _checkUpState.asStateFlow()

    private var checkUpTimerJob: Job? = null
    private var studyMinutesJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId)
        }
        startSessionTrackers()
    }

    private fun startSessionTrackers() {
        studyMinutesJob?.cancel()
        studyMinutesJob = viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val p = profile.value
                if (p.userId.isNotBlank()) {
                    repository.updateProfileProgress(
                        userId = currentUserId,
                        newXp = p.xp,
                        newLevel = p.level,
                        streakDays = p.streakDays.coerceAtLeast(1),
                        totalStudyMinutes = p.totalStudyMinutes + 1,
                        unlockedBadges = p.unlockedBadges,
                        activeWorldId = activeWorld.value?.id
                    )
                }
            }
        }

        checkUpTimerJob?.cancel()
        checkUpTimerJob = viewModelScope.launch {
            var checkCount = 0
            while (true) {
                val intervalMinutes = profile.value.checkUpIntervalMinutes
                val waitMinutes = if (intervalMinutes <= 0) 15 else intervalMinutes.coerceIn(5, 60)
                delay(waitMinutes * 60_000L)
                if (profile.value.checkUpIntervalMinutes > 0 && activeWorld.value != null && !_checkUpState.value.visible) {
                    checkCount++
                    triggerMiniCheckUp(preferVoice = checkCount % 2 == 0)
                }
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun clearSyncError() {
        _syncError.value = null
    }

    fun updateProfessorContext(screenName: String, focusedDetail: String = "") {
        val world = activeWorld.value
        _professorContext.value = ProfessorContext(
            screenName = screenName,
            worldTitle = world?.title ?: "Isola dell'Osservatorio",
            worldSummary = world?.summary ?: "Nessun argomento caricato ancora.",
            focusedDetail = focusedDetail
        )
    }

    fun selectActiveWorld(worldId: String) {
        _selectedWorldId.value = worldId
        _arenaState.value = ArenaUiState()
        _interrogationState.value = InterrogationUiState()
        val p = profile.value
        viewModelScope.launch {
            repository.updateProfileProgress(
                userId = currentUserId,
                newXp = p.xp,
                newLevel = p.level,
                streakDays = p.streakDays,
                totalStudyMinutes = p.totalStudyMinutes,
                unlockedBadges = p.unlockedBadges,
                activeWorldId = worldId
            )
        }
    }

    fun markZoneExplored(zone: WorldZone) {
        val world = activeWorld.value ?: return
        if (world.exploredZones.contains(zone.key)) return
        val updatedZones = (world.exploredZones + zone.key).distinct()
        val mastery = computeWorldMastery(world.copy(exploredZones = updatedZones))
        viewModelScope.launch {
            repository.updateWorldProgress(
                userId = currentUserId,
                worldId = world.id,
                flashcards = world.flashcards,
                exploredZones = updatedZones,
                studiedSectionIds = world.studiedSectionIds,
                masteryPercent = mastery
            )
            if (zone == WorldZone.MAPPA) {
                awardXpAndBadge(20, "map_navigator")
            }
        }
    }

    // --- MATERIAL STAGING & MULTIMODAL GEMINI ANALYSIS ---

    fun addImagesFromUris(context: Context, uris: List<Uri>) {
        viewModelScope.launch {
            val loaded = mutableListOf<StagedPage>()
            uris.forEachIndexed { idx, uri ->
                val page = MaterialMediaLoader.loadImageUri(context, uri, "Foto ${_stagedPages.value.size + idx + 1}")
                if (page != null) loaded += page
            }
            if (loaded.isEmpty()) {
                _bannerMessage.value = "Impossibile leggere le immagini selezionate."
            } else {
                _stagedPages.value = (_stagedPages.value + loaded).take(12)
            }
        }
    }

    fun addPdfFromUris(context: Context, uris: List<Uri>) {
        viewModelScope.launch {
            val loaded = mutableListOf<StagedPage>()
            uris.forEach { uri ->
                loaded += MaterialMediaLoader.loadPdfUri(context, uri)
            }
            if (loaded.isEmpty()) {
                _bannerMessage.value = "PDF non leggibile o protetto da password. Prova con un altro file o scatta una foto!"
            } else {
                _stagedPages.value = (_stagedPages.value + loaded).take(12)
                _bannerMessage.value = "Caricate ${loaded.size} pagine dal PDF!"
            }
        }
    }

    fun removeStagedPage(pageId: String) {
        _stagedPages.value = _stagedPages.value.filterNot { it.id == pageId }
    }

    fun moveStagedPage(index: Int, delta: Int) {
        val list = _stagedPages.value.toMutableList()
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        _stagedPages.value = list
    }

    fun resetAnalysisState() {
        _analysisState.value = AnalysisUiState.Idle
    }

    fun analyzeStagedMaterial(appendToActiveWorld: Boolean) {
        val pages = _stagedPages.value
        if (pages.isEmpty()) {
            _analysisState.value = AnalysisUiState.Error("Carica almeno una foto o una pagina PDF prima di iniziare.")
            return
        }
        val targetWorld = if (appendToActiveWorld) activeWorld.value else null
        viewModelScope.launch {
            try {
                _analysisState.value = AnalysisUiState.Processing(0, "Lettura delle ${pages.size} pagine con Gemini...")
                delay(400)
                _analysisState.value = AnalysisUiState.Processing(1, "Estrazione concetti, date, definizioni e relazioni...")
                val generated = geminiService.analyzeMaterialToWorld(
                    userId = currentUserId,
                    pages = pages.map { it.bitmap },
                    existingWorld = targetWorld
                )
                _analysisState.value = AnalysisUiState.Processing(2, "Trasformazione del Mondo 3D e creazione mappa e sfide...")

                val worldId = if (targetWorld != null) {
                    val res = repository.enrichStudyWorld(currentUserId, targetWorld.id, generated)
                    res.getOrThrow()
                    targetWorld.id
                } else {
                    val res = repository.createStudyWorld(currentUserId, generated)
                    res.getOrThrow()
                }

                // Schedule initial adaptive review step
                scheduleAdaptiveReview(
                    worldId = worldId,
                    worldTitle = generated.title,
                    topicTitle = generated.sections.firstOrNull()?.title ?: generated.title,
                    activity = "FLASHCARD",
                    daysFromNow = 1,
                    intervalLabel = "Domani",
                    difficultyWeight = 3
                )

                selectActiveWorld(worldId)
                awardXpAndBadge(80, "first_world")
                _stagedPages.value = emptyList()
                _analysisState.value = AnalysisUiState.Completed(worldId, generated.title)
                if (profile.value.voiceEnabled) {
                    voiceController.speak("Fantastico Riccardo! Ho creato il tuo nuovo mondo: ${generated.title}. Andiamo a esplorarlo!")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "analyzeStagedMaterial failed", e)
                _analysisState.value = AnalysisUiState.Error(
                    e.localizedMessage ?: "Analisi non riuscita. Controlla la connessione e riprova."
                )
            }
        }
    }

    fun installOptionalRomeDemoWorld() {
        viewModelScope.launch {
            _analysisState.value = AnalysisUiState.Processing(2, "Preparazione del mondo di prova L'Antica Roma...")
            val demo = DemoWorlds.ancientRomeSample(currentUserId)
            val res = repository.createStudyWorld(currentUserId, demo)
            res.onSuccess { newId ->
                selectActiveWorld(newId)
                scheduleAdaptiveReview(
                    worldId = newId,
                    worldTitle = demo.title,
                    topicTitle = "Origini e Repubblica Romana",
                    activity = "FLASHCARD",
                    daysFromNow = 0,
                    intervalLabel = "Oggi",
                    difficultyWeight = 3
                )
                awardXpAndBadge(30, "first_world")
                _analysisState.value = AnalysisUiState.Completed(newId, demo.title)
            }.onFailure { err ->
                _analysisState.value = AnalysisUiState.Error(err.localizedMessage ?: "Errore salvataggio mondo demo.")
            }
        }
    }

    // --- BIBLIOTECA DEL SAPERE ---

    fun markSectionStudied(sectionId: String) {
        val world = activeWorld.value ?: return
        if (world.studiedSectionIds.contains(sectionId)) return
        val newSections = (world.studiedSectionIds + sectionId).distinct()
        val newZones = (world.exploredZones + WorldZone.BIBLIOTECA.key).distinct()
        val mastery = computeWorldMastery(world.copy(studiedSectionIds = newSections, exploredZones = newZones))
        viewModelScope.launch {
            repository.updateWorldProgress(
                userId = currentUserId,
                worldId = world.id,
                flashcards = world.flashcards,
                exploredZones = newZones,
                studiedSectionIds = newSections,
                masteryPercent = mastery
            )
            awardXpAndBadge(25, "curious_reader")
        }
    }

    fun requestAlternativeExplanation(section: StudySection) {
        val worldTitle = activeWorld.value?.title ?: "Studio"
        viewModelScope.launch {
            _altExplanation.value = AlternativeExplanationState(
                visible = true,
                sectionTitle = section.title,
                loading = true
            )
            try {
                val explanation = geminiService.explainSectionDifferently(section, worldTitle)
                _altExplanation.value = AlternativeExplanationState(
                    visible = true,
                    sectionTitle = section.title,
                    loading = false,
                    text = explanation
                )
                if (profile.value.voiceEnabled) {
                    voiceController.speak(explanation)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _altExplanation.value = AlternativeExplanationState(
                    visible = true,
                    sectionTitle = section.title,
                    loading = false,
                    error = e.localizedMessage ?: "Errore del Professore."
                )
            }
        }
    }

    fun dismissAlternativeExplanation() {
        voiceController.stopSpeaking()
        _altExplanation.value = AlternativeExplanationState()
    }

    // --- ARENA DELLE SFIDE (ADAPTIVE EXERCISES) ---

    fun selectExerciseIndex(index: Int) {
        _arenaState.value = ArenaUiState(currentIndex = index)
    }

    fun toggleExerciseHint() {
        _arenaState.value = _arenaState.value.copy(showHint = !_arenaState.value.showHint)
    }

    fun retryCurrentExercise() {
        _arenaState.value = _arenaState.value.copy(evaluation = null, error = null)
    }

    fun submitExerciseAnswer(studentAnswer: String) {
        val world = activeWorld.value ?: return
        val exercises = world.exercises
        val idx = _arenaState.value.currentIndex.coerceIn(0, (exercises.size - 1).coerceAtLeast(0))
        val exercise = exercises.getOrNull(idx) ?: return
        if (studentAnswer.isBlank()) {
            _arenaState.value = _arenaState.value.copy(error = "Scrivi o pronuncia la tua risposta prima di inviare!")
            return
        }

        val wasRetrying = _arenaState.value.evaluation != null
        viewModelScope.launch {
            _arenaState.value = _arenaState.value.copy(evaluating = true, error = null)
            try {
                val eval = geminiService.evaluateAnswer(
                    worldTitle = world.title,
                    question = exercise.prompt,
                    expectedAnswer = exercise.expectedAnswer,
                    studentAnswer = studentAnswer,
                    difficultyLevel = exercise.difficultyLevel
                )
                val xp = when (eval.outcome) {
                    "CORRECT" -> if (wasRetrying) 45 else 40
                    "PARTIAL" -> 25
                    else -> 15 // Reward effort, never punish errors!
                }
                repository.recordAttempt(
                    userId = currentUserId,
                    attempt = ActivityAttempt(
                        userId = currentUserId,
                        worldId = world.id,
                        worldTitle = world.title,
                        activityType = "EXERCISE",
                        questionText = exercise.prompt,
                        studentAnswer = studentAnswer,
                        outcome = eval.outcome,
                        gradeTen = eval.gradeTen,
                        comprehensionScore = eval.comprehensionScore,
                        correctnessScore = eval.correctnessScore,
                        completenessScore = eval.completenessScore,
                        precisionScore = eval.precisionScore,
                        expressionScore = eval.expressionScore,
                        feedback = eval.professorFeedback,
                        modelAnswer = eval.modelAnswer,
                        weakTopic = eval.weakTopic ?: if (eval.outcome != "CORRECT") exercise.topicTag else null,
                        xpEarned = xp
                    )
                )

                val badge = if (wasRetrying && eval.outcome == "CORRECT") "error_master" else "brave_challenger"
                awardXpAndBadge(xp, badge)
                markZoneExplored(WorldZone.ARENA)

                // Adapt review plan automatically when concept needs strengthening
                if (eval.outcome != "CORRECT") {
                    val topic = eval.weakTopic ?: exercise.topicTag
                    scheduleAdaptiveReview(
                        worldId = world.id,
                        worldTitle = world.title,
                        topicTitle = topic,
                        activity = if (eval.outcome == "NEEDS_RETRY") "BIBLIOTECA" else "ARENA",
                        daysFromNow = if (eval.outcome == "NEEDS_RETRY") 0 else 1,
                        intervalLabel = if (eval.outcome == "NEEDS_RETRY") "Ripasso breve oggi" else "Ripasso domani",
                        difficultyWeight = if (eval.outcome == "NEEDS_RETRY") 5 else 4
                    )
                } else {
                    scheduleAdaptiveReview(
                        worldId = world.id,
                        worldTitle = world.title,
                        topicTitle = exercise.topicTag,
                        activity = "FLASHCARD",
                        daysFromNow = 3,
                        intervalLabel = "Consolida tra 3 giorni",
                        difficultyWeight = 2
                    )
                }

                _arenaState.value = _arenaState.value.copy(evaluating = false, evaluation = eval)
                if (profile.value.voiceEnabled) {
                    voiceController.speak(eval.professorFeedback)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _arenaState.value = _arenaState.value.copy(
                    evaluating = false,
                    error = e.localizedMessage ?: "Errore durante la correzione con Gemini."
                )
            }
        }
    }

    // --- SALA DELLE FLASHCARD (SPACED REPETITION) ---

    fun rateFlashcard(cardId: String, rating: Int) {
        // rating: 0 = Non lo ricordavo, 1 = Ci sono quasi, 2 = Lo sapevo
        val world = activeWorld.value ?: return
        val now = System.currentTimeMillis()
        val updatedCards = world.flashcards.map { card ->
            if (card.id != cardId) card
            else {
                val newBox = when (rating) {
                    0 -> 0
                    1 -> 1
                    else -> (card.masteryBox + 1).coerceAtMost(3)
                }
                val nextMs = when (newBox) {
                    0 -> now + 2 * 60_000L // repeat very soon
                    1 -> now + 12 * 3600_000L
                    2 -> now + 3 * 86400_000L
                    else -> now + 7 * 86400_000L
                }
                card.copy(
                    masteryBox = newBox,
                    nextReviewEpochMs = nextMs,
                    reviewCount = card.reviewCount + 1
                )
            }
        }
        val newZones = (world.exploredZones + WorldZone.FLASHCARD.key).distinct()
        val mastery = computeWorldMastery(world.copy(flashcards = updatedCards, exploredZones = newZones))
        viewModelScope.launch {
            repository.updateWorldProgress(
                userId = currentUserId,
                worldId = world.id,
                flashcards = updatedCards,
                exploredZones = newZones,
                studiedSectionIds = world.studiedSectionIds,
                masteryPercent = mastery
            )
            awardXpAndBadge(if (rating == 2) 15 else 10, "flash_memory")
            val targetCard = world.flashcards.firstOrNull { it.id == cardId }
            if (rating == 0 && targetCard != null) {
                scheduleAdaptiveReview(
                    worldId = world.id,
                    worldTitle = world.title,
                    topicTitle = targetCard.topicTag.ifBlank { targetCard.front.take(40) },
                    activity = "FLASHCARD",
                    daysFromNow = 0,
                    intervalLabel = "Ripeti oggi",
                    difficultyWeight = 5
                )
            }
        }
    }

    // --- TORRE DELL'INTERROGAZIONE ---

    fun startInterrogation() {
        val world = activeWorld.value ?: return
        viewModelScope.launch {
            _interrogationState.value = InterrogationUiState(active = true, loading = true)
            try {
                val firstTurn = geminiService.conductInterrogationTurn(world, emptyList(), null)
                val msg = InterrogationMessage(
                    id = UUID.randomUUID().toString(),
                    isProfessor = true,
                    text = firstTurn.professorMessage,
                    evaluationHint = "Inizio interrogazione"
                )
                _interrogationState.value = InterrogationUiState(
                    active = true,
                    loading = false,
                    messages = listOf(msg),
                    questionCount = 1,
                    readyToConclude = false
                )
                markZoneExplored(WorldZone.TORRE)
                if (profile.value.voiceEnabled) {
                    voiceController.speak(firstTurn.professorMessage)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _interrogationState.value = InterrogationUiState(
                    active = false,
                    loading = false,
                    error = e.localizedMessage ?: "Impossibile avviare l'interrogazione."
                )
            }
        }
    }

    fun sendInterrogationAnswer(answer: String) {
        val world = activeWorld.value ?: return
        if (answer.isBlank()) return
        val current = _interrogationState.value
        val studentMsg = InterrogationMessage(
            id = UUID.randomUUID().toString(),
            isProfessor = false,
            text = answer.trim()
        )
        val updatedHistory = current.messages + studentMsg
        _interrogationState.value = current.copy(messages = updatedHistory, loading = true, error = null)

        viewModelScope.launch {
            try {
                val turn = geminiService.conductInterrogationTurn(world, updatedHistory, answer.trim())
                val profMsg = InterrogationMessage(
                    id = UUID.randomUUID().toString(),
                    isProfessor = true,
                    text = turn.professorMessage,
                    evaluationHint = turn.quickFeedback
                )
                _interrogationState.value = _interrogationState.value.copy(
                    loading = false,
                    messages = updatedHistory + profMsg,
                    questionCount = turn.questionNumber,
                    readyToConclude = turn.readyToConclude
                )
                if (profile.value.voiceEnabled) {
                    voiceController.speak(turn.professorMessage)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _interrogationState.value = _interrogationState.value.copy(
                    loading = false,
                    error = e.localizedMessage ?: "Errore di connessione con il Professore."
                )
            }
        }
    }

    fun concludeInterrogation() {
        val world = activeWorld.value ?: return
        val history = _interrogationState.value.messages
        if (history.size < 2) {
            _interrogationState.value = InterrogationUiState()
            return
        }
        viewModelScope.launch {
            _interrogationState.value = _interrogationState.value.copy(loading = true, error = null)
            try {
                val report = geminiService.generateInterrogationReport(world, history)
                repository.recordAttempt(
                    userId = currentUserId,
                    attempt = ActivityAttempt(
                        userId = currentUserId,
                        worldId = world.id,
                        worldTitle = world.title,
                        activityType = "INTERROGATION",
                        questionText = "Interrogazione orale su ${world.title}",
                        studentAnswer = history.filter { !it.isProfessor }.joinToString(" | ") { it.text }.take(1800),
                        outcome = if (report.gradeTen >= 8) "CORRECT" else if (report.gradeTen >= 6) "PARTIAL" else "NEEDS_RETRY",
                        gradeTen = report.gradeTen,
                        comprehensionScore = (report.gradeTen / 2).coerceIn(1, 5),
                        correctnessScore = (report.gradeTen / 2).coerceIn(1, 5),
                        completenessScore = ((report.gradeTen - 1) / 2).coerceIn(1, 5),
                        precisionScore = ((report.gradeTen - 1) / 2).coerceIn(1, 5),
                        expressionScore = (report.gradeTen / 2).coerceIn(1, 5),
                        feedback = report.overallComment,
                        modelAnswer = report.strengths.joinToString("; "),
                        weakTopic = report.gapsToReview.firstOrNull(),
                        xpEarned = report.xpEarned
                    )
                )
                report.gapsToReview.take(2).forEach { gap ->
                    scheduleAdaptiveReview(
                        worldId = world.id,
                        worldTitle = world.title,
                        topicTitle = gap,
                        activity = "INTERROGATION",
                        daysFromNow = 1,
                        intervalLabel = "Ripasso post-interrogazione",
                        difficultyWeight = 4
                    )
                }
                awardXpAndBadge(report.xpEarned, "tower_speaker")
                _interrogationState.value = _interrogationState.value.copy(
                    loading = false,
                    report = report
                )
                if (profile.value.voiceEnabled) {
                    voiceController.speak("Interrogazione completata! ${report.overallComment}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _interrogationState.value = _interrogationState.value.copy(
                    loading = false,
                    error = e.localizedMessage ?: "Errore nella creazione del resoconto."
                )
            }
        }
    }

    fun resetInterrogation() {
        voiceController.stopSpeaking()
        _interrogationState.value = InterrogationUiState()
    }

    // --- IL PROFESSORE VOCALE & CONTESTUALE ---

    fun sendProfessorMessage(userText: String, speakReply: Boolean = true) {
        if (userText.isBlank()) return
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), isProfessor = false, text = userText.trim())
        val replyId = UUID.randomUUID().toString()
        val recent = _professorMessages.value.map { it.isProfessor to it.text }
        _professorMessages.value = _professorMessages.value + userMsg + ChatMessage(
            id = replyId,
            isProfessor = true,
            text = "",
            isStreaming = true
        )
        _professorSending.value = true

        viewModelScope.launch {
            var finalReply = ""
            try {
                geminiService.streamProfessorChat(
                    context = _professorContext.value,
                    recentHistory = recent,
                    userMessage = userText.trim()
                ).collect { accumulated ->
                    finalReply = accumulated
                    _professorMessages.value = _professorMessages.value.map { m ->
                        if (m.id == replyId) m.copy(text = accumulated, isStreaming = true) else m
                    }
                }
                _professorMessages.value = _professorMessages.value.map { m ->
                    if (m.id == replyId) m.copy(text = finalReply.ifBlank { "Eccomi Riccardo! Riproviamo insieme." }, isStreaming = false)
                    else m
                }
                _professorSending.value = false
                if (speakReply && profile.value.voiceEnabled && finalReply.isNotBlank()) {
                    voiceController.speak(finalReply)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _professorSending.value = false
                _professorMessages.value = _professorMessages.value.map { m ->
                    if (m.id == replyId) m.copy(
                        text = "Ops, problema di connessione con Gemini: ${e.localizedMessage ?: "riprova tra poco"}",
                        isStreaming = false
                    ) else m
                }
            }
        }
    }

    fun speakText(text: String) {
        voiceController.speak(text, voiceEnabled = true)
    }

    fun stopProfessorAudio() {
        voiceController.stopSpeaking()
    }

    fun repeatProfessorAudio() {
        voiceController.repeatLast(voiceEnabled = true)
    }

    fun startVoiceRecognition(onRecognized: (String) -> Unit) {
        voiceController.startListening(
            onFinalResult = onRecognized,
            onError = { err -> _bannerMessage.value = err }
        )
    }

    fun stopVoiceRecognition() {
        voiceController.stopListening()
    }

    // --- MINI CHECK-UP INTELLIGENTI ---

    fun triggerMiniCheckUp(customContext: String? = null, preferVoice: Boolean = false) {
        val world = activeWorld.value ?: return
        val snippet = customContext
            ?: _professorContext.value.focusedDetail.takeIf { it.isNotBlank() }
            ?: world.sections.randomOrNull()?.let { "${it.title}: ${it.summary}" }
            ?: world.summary
        viewModelScope.launch {
            _checkUpState.value = MiniCheckUpState(visible = true, loading = true, preferVoice = preferVoice)
            try {
                val (q, expected) = geminiService.generateQuickCheckUpQuestion(world.title, snippet)
                _checkUpState.value = MiniCheckUpState(
                    visible = true,
                    loading = false,
                    question = q,
                    expectedConcept = expected,
                    preferVoice = preferVoice
                )
                if (profile.value.voiceEnabled) {
                    voiceController.speak(q)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _checkUpState.value = MiniCheckUpState(
                    visible = true,
                    loading = false,
                    error = e.localizedMessage ?: "Impossibile preparare il Mini Check-Up."
                )
            }
        }
    }

    fun submitMiniCheckUpAnswer(answer: String) {
        val world = activeWorld.value ?: return
        val state = _checkUpState.value
        if (answer.isBlank()) return
        viewModelScope.launch {
            _checkUpState.value = state.copy(evaluating = true, error = null)
            try {
                val eval = geminiService.evaluateAnswer(
                    worldTitle = world.title,
                    question = state.question,
                    expectedAnswer = state.expectedConcept,
                    studentAnswer = answer,
                    difficultyLevel = 2
                )
                repository.recordAttempt(
                    userId = currentUserId,
                    attempt = ActivityAttempt(
                        userId = currentUserId,
                        worldId = world.id,
                        worldTitle = world.title,
                        activityType = "CHECKUP",
                        questionText = state.question,
                        studentAnswer = answer,
                        outcome = eval.outcome,
                        gradeTen = eval.gradeTen,
                        comprehensionScore = eval.comprehensionScore,
                        correctnessScore = eval.correctnessScore,
                        completenessScore = eval.completenessScore,
                        precisionScore = eval.precisionScore,
                        expressionScore = eval.expressionScore,
                        feedback = eval.professorFeedback,
                        modelAnswer = eval.modelAnswer,
                        weakTopic = eval.weakTopic,
                        xpEarned = 25
                    )
                )
                awardXpAndBadge(25, "checkup_star")
                _checkUpState.value = _checkUpState.value.copy(evaluating = false, evaluation = eval)
                if (profile.value.voiceEnabled) {
                    voiceController.speak(eval.professorFeedback)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _checkUpState.value = _checkUpState.value.copy(
                    evaluating = false,
                    error = e.localizedMessage ?: "Errore valutazione check-up."
                )
            }
        }
    }

    fun dismissMiniCheckUp() {
        voiceController.stopSpeaking()
        _checkUpState.value = MiniCheckUpState()
    }

    // --- ADAPTIVE REVIEW PLAN & PARENT AREA ---

    fun toggleReviewItem(review: ReviewScheduleItem) {
        viewModelScope.launch {
            val res = repository.toggleReviewCompleted(currentUserId, review.id, !review.completed)
            if (res.isSuccess && !review.completed) {
                awardXpAndBadge(20, null)
            }
        }
    }

    fun updateParentSettings(
        explorerName: String,
        checkUpIntervalMinutes: Int,
        highQuality3d: Boolean,
        voiceEnabled: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateParentPreferences(
                userId = currentUserId,
                explorerName = explorerName,
                checkUpIntervalMinutes = checkUpIntervalMinutes,
                highQuality3d = highQuality3d,
                voiceEnabled = voiceEnabled,
                activeWorldId = activeWorld.value?.id
            )
            if (res.isSuccess) {
                _bannerMessage.value = "Impostazioni salvate!"
                startSessionTrackers()
            } else {
                _bannerMessage.value = "Errore nel salvataggio delle impostazioni."
            }
        }
    }

    fun deleteWorld(worldId: String) {
        viewModelScope.launch {
            val res = repository.deleteStudyWorld(currentUserId, worldId)
            if (res.isSuccess) {
                if (_selectedWorldId.value == worldId) _selectedWorldId.value = null
                _bannerMessage.value = "Percorso eliminato."
            }
        }
    }

    fun clearAllMemory() {
        viewModelScope.launch {
            val res = repository.clearAllUserMemory(currentUserId)
            if (res.isSuccess) {
                _selectedWorldId.value = null
                _arenaState.value = ArenaUiState()
                _interrogationState.value = InterrogationUiState()
                _bannerMessage.value = "Memoria e progressi azzerati correttamente."
            } else {
                _bannerMessage.value = "Impossibile azzerare la memoria."
            }
        }
    }

    private suspend fun awardXpAndBadge(xpGain: Int, badgeId: String?) {
        val current = profile.value
        val newXp = current.xp + xpGain
        val newLevel = (newXp / 200) + 1
        val newBadges = if (badgeId != null && !current.unlockedBadges.contains(badgeId)) {
            current.unlockedBadges + badgeId
        } else {
            current.unlockedBadges
        }
        repository.updateProfileProgress(
            userId = currentUserId,
            newXp = newXp,
            newLevel = newLevel,
            streakDays = current.streakDays.coerceAtLeast(1),
            totalStudyMinutes = current.totalStudyMinutes,
            unlockedBadges = newBadges,
            activeWorldId = activeWorld.value?.id
        )
    }

    private suspend fun scheduleAdaptiveReview(
        worldId: String,
        worldTitle: String,
        topicTitle: String,
        activity: String,
        daysFromNow: Int,
        intervalLabel: String,
        difficultyWeight: Int
    ) {
        val alreadyPending = reviews.value.any {
            !it.completed && it.worldId == worldId && it.topicTitle.equals(topicTitle, ignoreCase = true)
        }
        if (alreadyPending) return
        val dueMs = System.currentTimeMillis() + daysFromNow * 86_400_000L
        repository.createReviewTask(
            userId = currentUserId,
            review = ReviewScheduleItem(
                userId = currentUserId,
                worldId = worldId,
                worldTitle = worldTitle,
                topicTitle = topicTitle,
                recommendedActivity = activity,
                intervalLabel = intervalLabel,
                dueDateEpochMs = dueMs,
                difficultyWeight = difficultyWeight,
                completed = false
            )
        )
    }

    private fun computeWorldMastery(world: StudyWorld): Int {
        val sectionScore = if (world.sections.isEmpty()) 0f
        else world.studiedSectionIds.size.toFloat() / world.sections.size.toFloat()
        val cardScore = if (world.flashcards.isEmpty()) 0f
        else world.flashcards.map { it.masteryBox.coerceAtMost(3) / 3f }.average().toFloat()
        val zoneScore = (world.exploredZones.size / 6f).coerceIn(0f, 1f)
        return ((sectionScore * 0.35f + cardScore * 0.40f + zoneScore * 0.25f) * 100f).toInt().coerceIn(0, 100)
    }

    private fun handleStreamError(error: Throwable, fallbackMsg: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error", root)
        _syncError.value = root.localizedMessage ?: fallbackMsg
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
