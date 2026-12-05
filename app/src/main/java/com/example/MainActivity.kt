package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.GeminiProfessorService
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.data.media.ProfessorVoiceController
import com.example.data.model.WorldZone
import com.example.data.repository.WorldRepository
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BibliotecaScreen
import com.example.ui.screens.ConceptMapScreen
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.HomeWorldScreen
import com.example.ui.screens.InterrogationScreen
import com.example.ui.screens.MiniCheckUpDialog
import com.example.ui.screens.ParentAreaScreen
import com.example.ui.screens.ProfessorOverlaySheet
import com.example.ui.screens.ResultsAndPlanScreen
import com.example.ui.screens.SourceViewerScreen
import com.example.ui.screens.UploadLabScreen
import com.example.ui.screens.VisualStudyScreen
import com.example.ui.theme.BookThemePalette
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LocalBookPalette
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MondoProfessoreTheme
import com.example.ui.theme.ProfessorFloatingButton
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.AppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private enum class RootTab(val label: String, val icon: ImageVector, val testTag: String) {
    MONDO("Mondo", Icons.Default.Public, "nav_tab_mondo"),
    PROGRESSI("Progressi", Icons.Default.Insights, "nav_tab_progressi"),
    MISSIONI("Missioni", Icons.Default.EmojiEvents, "nav_tab_missioni"),
    GENITORE("Genitore", Icons.Default.Shield, "nav_tab_genitore")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Initialize Firebase App Check BEFORE any Firebase AI / Firestore / Auth usage.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        setContent {
            MondoProfessoreTheme {
                MondoProfessoreRoot()
            }
        }
    }
}

@Composable
private fun MondoProfessoreRoot() {
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email
        key(uid) {
            AuthenticatedWorldHost(
                userId = uid,
                userEmail = email
            )
        }
    }
}

@Composable
private fun AuthenticatedWorldHost(
    userId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val uiScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AppViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val repo = WorldRepository(appContext)
                val gemini = GeminiProfessorService()
                val voiceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
                val voice = ProfessorVoiceController(appContext, gemini, voiceScope)
                AppViewModel(
                    appContext = appContext,
                    repository = repo,
                    geminiService = gemini,
                    voiceController = voice,
                    currentUserId = userId
                )
            }
        }
    )

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val worlds by viewModel.worlds.collectAsStateWithLifecycle()
    val attempts by viewModel.attempts.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val activeWorld by viewModel.activeWorld.collectAsStateWithLifecycle()
    val stagedPages by viewModel.stagedPages.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val generatingExtra by viewModel.generatingExtra.collectAsStateWithLifecycle()
    val worldCoverVersion by viewModel.worldCoverVersion.collectAsStateWithLifecycle()
    val visualStudyBusyPage by viewModel.visualStudyBusyPage.collectAsStateWithLifecycle()
    val visualStudyVersion by viewModel.visualStudyVersion.collectAsStateWithLifecycle()
    val didacticMemory by viewModel.didacticMemory.collectAsStateWithLifecycle()
    val combinedConceptMap by viewModel.combinedConceptMap.collectAsStateWithLifecycle()
    val combinedExercises by viewModel.combinedExercises.collectAsStateWithLifecycle()
    val handwrittenTestState by viewModel.handwrittenTestState.collectAsStateWithLifecycle()
    val altExplanation by viewModel.altExplanation.collectAsStateWithLifecycle()
    val arenaState by viewModel.arenaState.collectAsStateWithLifecycle()
    val interrogationState by viewModel.interrogationState.collectAsStateWithLifecycle()
    val professorContext by viewModel.professorContext.collectAsStateWithLifecycle()
    val professorMessages by viewModel.professorMessages.collectAsStateWithLifecycle()
    val professorSending by viewModel.professorSending.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val soundLevel by viewModel.soundLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val checkUpState by viewModel.checkUpState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(RootTab.MONDO) }
    var activeZone by rememberSaveable { mutableStateOf<WorldZone?>(null) }
    var sourceViewerInitialPage by rememberSaveable { mutableStateOf(1) }
    var showProfessorSheet by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(syncError) {
        syncError?.let { err ->
            snackbarHostState.showSnackbar("Sincronizzazione: $err")
            viewModel.clearSyncError()
        }
    }

    // Keep Professor context always synchronized with the active location and study world
    LaunchedEffect(currentTab, activeZone, activeWorld?.id) {
        val screenLabel = activeZone?.title ?: when (currentTab) {
            RootTab.MONDO -> "Mondo 3D Esplorabile"
            RootTab.PROGRESSI -> "Sala dei Risultati e Piano di Ripasso"
            RootTab.MISSIONI -> "Missioni e Trofei"
            RootTab.GENITORE -> "Area Genitore"
        }
        viewModel.updateProfessorContext(screenName = screenLabel)
    }

    val openZone: (WorldZone) -> Unit = { zone ->
        activeZone = zone
        viewModel.markZoneExplored(zone)
    }

    val bookPalette = remember(activeWorld?.id, activeWorld?.primaryHex, activeWorld?.accentHex) {
        BookThemePalette(
            primary = parseHexColor(activeWorld?.primaryHex, ElectricBlue),
            accent = parseHexColor(activeWorld?.accentHex, LuminousCyan)
        )
    }

    CompositionLocalProvider(LocalBookPalette provides bookPalette) {
    Scaffold(
        containerColor = MidnightVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (activeZone == null) {
                NavigationBar(
                    containerColor = DeepNightBlue.copy(alpha = 0.96f),
                    contentColor = StarlightWhite,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    RootTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag),
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MidnightVoid,
                                selectedTextColor = GoldReward,
                                indicatorColor = LuminousCyan,
                                unselectedIconColor = MistBlueText,
                                unselectedTextColor = MistBlueText
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeZone) {
                WorldZone.LABORATORIO -> {
                    UploadLabScreen(
                        stagedPages = stagedPages,
                        activeWorld = activeWorld,
                        analysisState = analysisState,
                        onAddImages = { uris -> viewModel.addImagesFromUris(context, uris) },
                        onAddPdfs = { uris -> viewModel.addPdfFromUris(context, uris) },
                        onRemovePage = viewModel::removeStagedPage,
                        onMovePage = viewModel::moveStagedPage,
                        onAnalyze = viewModel::analyzeStagedMaterial,
                        onCancelAnalysis = viewModel::cancelAnalysis,
                        onResetAnalysis = viewModel::resetAnalysisState,
                        onInstallRomeDemo = viewModel::installOptionalRomeDemoWorld,
                        onEnterWorld = {
                            viewModel.resetAnalysisState()
                            activeZone = null
                            currentTab = RootTab.MONDO
                        },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.VISIVO -> {
                    VisualStudyScreen(
                        world = activeWorld,
                        busyPage = visualStudyBusyPage,
                        visualStudyVersion = visualStudyVersion,
                        onAnalyzePageWithAi = { pageIdx, forceRecreate ->
                            viewModel.analyzeVisualStudyPage(context, pageIdx, forceRecreate)
                        },
                        onListenText = viewModel::speakText,
                        onOpenFullPageZoom = { pageNum ->
                            sourceViewerInitialPage = pageNum
                            activeZone = WorldZone.FONTI
                        },
                        onOpenUpload = { activeZone = WorldZone.LABORATORIO },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.FONTI -> {
                    SourceViewerScreen(
                        world = activeWorld,
                        initialPage1Based = sourceViewerInitialPage,
                        onOpenUpload = { activeZone = WorldZone.LABORATORIO },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.BIBLIOTECA -> {
                    BibliotecaScreen(
                        world = activeWorld,
                        altExplanation = altExplanation,
                        onSectionFocused = { sec ->
                            viewModel.updateProfessorContext(
                                screenName = "Biblioteca · ${sec.title}",
                                focusedDetail = sec.summary.ifBlank { sec.explanation.take(260) }
                            )
                        },
                        onMarkSectionStudied = viewModel::markSectionStudied,
                        onListenSection = viewModel::speakText,
                        onRequestSpiegamelo = { sec -> viewModel.requestAlternativeExplanation(sec, "SEMPLICISSIMO") },
                        onRequestLevelExplanation = viewModel::requestAlternativeExplanation,
                        onExplainWord = viewModel::explainDictionaryWord,
                        onDismissSpiegamelo = viewModel::dismissAlternativeExplanation,
                        onCheckUnderstanding = { sec ->
                            viewModel.triggerMiniCheckUp(
                                customContext = "${sec.title}: ${sec.summary}. ${sec.coreConcepts.joinToString("; ")}",
                                preferVoice = false
                            )
                        },
                        onOpenSourcePage = { pageNum ->
                            sourceViewerInitialPage = pageNum
                            activeZone = WorldZone.FONTI
                        },
                        onOpenUpload = { activeZone = WorldZone.LABORATORIO },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.MAPPA -> {
                    ConceptMapScreen(
                        world = activeWorld,
                        conceptNodes = combinedConceptMap.first,
                        conceptEdges = combinedConceptMap.second,
                        generatingExtra = generatingExtra,
                        onNodeFocused = { node ->
                            viewModel.updateProfessorContext(
                                screenName = "Mappa dei Concetti",
                                focusedDetail = "Nodo '${node.label}': ${node.explanation}"
                            )
                        },
                        onListenNode = viewModel::speakText,
                        onAskProfessorAboutNode = { node ->
                            viewModel.updateProfessorContext(
                                screenName = "Mappa dei Concetti",
                                focusedDetail = "Nodo '${node.label}': ${node.explanation}"
                            )
                            showProfessorSheet = true
                            viewModel.sendProfessorMessage("Spiegami meglio il concetto '${node.label}' attenendoti alle fonti.")
                        },
                        onQuizNode = { node ->
                            viewModel.triggerMiniCheckUp(
                                customContext = "${node.label}: ${node.explanation}. Esempio: ${node.example}",
                                preferVoice = false
                            )
                        },
                        onDeepenMap = viewModel::deepenConceptMap,
                        onOpenUpload = { activeZone = WorldZone.LABORATORIO },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.ARENA -> {
                    ArenaScreen(
                        world = activeWorld,
                        exercisesList = combinedExercises,
                        arenaState = arenaState,
                        handwrittenTestState = handwrittenTestState,
                        isListening = isListening,
                        generatingExtra = generatingExtra,
                        onFocusExercise = { ex ->
                            viewModel.updateProfessorContext(
                                screenName = "Quiz & Verifica",
                                focusedDetail = "Esercizio (${ex.type.labelIt}): ${ex.prompt}"
                            )
                        },
                        onSelectIndex = viewModel::selectExerciseIndex,
                        onEnsureCategoryCovered = viewModel::ensureCategoryCovered,
                        onToggleHint = viewModel::toggleExerciseHint,
                        onSubmitAnswer = viewModel::submitExerciseAnswer,
                        onRetry = viewModel::retryCurrentExercise,
                        onStartVoiceInput = viewModel::startVoiceRecognition,
                        onStopVoiceInput = viewModel::stopVoiceRecognition,
                        onSpeakText = viewModel::speakText,
                        onGenerateMoreExercises = { prefType, replace ->
                            viewModel.generateMoreExercises(preferredType = prefType, replaceType = replace)
                        },
                        onGeneratePrintableTest = { viewModel.generatePrintableTestPdf(context) },
                        onGradeHandwrittenPhotos = { uris -> viewModel.gradeHandwrittenTestPhotos(context, uris) },
                        onDismissTestReport = viewModel::dismissHandwrittenTestReport,
                        onOpenUpload = { activeZone = WorldZone.LABORATORIO },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.FLASHCARD -> {
                    FlashcardScreen(
                        world = activeWorld,
                        generatingExtra = generatingExtra,
                        onFocusCard = { card ->
                            viewModel.updateProfessorContext(
                                screenName = "Flashcard",
                                focusedDetail = "Flashcard: ${card.front} -> ${card.back}"
                            )
                        },
                        onRateCard = viewModel::rateFlashcard,
                        onSpeakText = viewModel::speakText,
                        onGenerateMoreFlashcards = { topic -> viewModel.generateMoreFlashcards(focusTopic = topic) },
                        onOpenUpload = { activeZone = WorldZone.LABORATORIO },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.TORRE -> {
                    InterrogationScreen(
                        world = activeWorld,
                        state = interrogationState,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        partialTranscript = partialTranscript,
                        onStartInterrogation = { diff -> viewModel.startInterrogation(diff) },
                        onSendAnswer = viewModel::sendInterrogationAnswer,
                        onConclude = viewModel::concludeInterrogation,
                        onReset = viewModel::resetInterrogation,
                        onStartVoiceInput = viewModel::startVoiceRecognition,
                        onStopVoiceInput = viewModel::stopVoiceRecognition,
                        onStopSpeaking = viewModel::stopProfessorAudio,
                        onOpenUpload = { activeZone = WorldZone.LABORATORIO },
                        onBack = { activeZone = null }
                    )
                }

                WorldZone.RISULTATI -> {
                    ResultsAndPlanScreen(
                        profile = profile,
                        worlds = worlds,
                        attempts = attempts,
                        reviews = reviews,
                        initialTab = 0,
                        showBackButton = true,
                        onToggleReview = viewModel::toggleReviewItem,
                        onLaunchZone = openZone,
                        onBack = { activeZone = null }
                    )
                }

                null -> {
                    when (currentTab) {
                        RootTab.MONDO -> {
                            HomeWorldScreen(
                                profile = profile,
                                worlds = worlds,
                                activeWorld = activeWorld,
                                worldCoverVersion = worldCoverVersion,
                                onSelectWorld = viewModel::selectActiveWorld,
                                onDeleteWorld = viewModel::deleteWorld,
                                onZoneSelected = openZone,
                                onProfessorTapped = { showProfessorSheet = true },
                                onOpenSettings = { currentTab = RootTab.GENITORE },
                                onOpenUpload = { openZone(WorldZone.LABORATORIO) }
                            )
                        }

                        RootTab.PROGRESSI -> {
                            ResultsAndPlanScreen(
                                profile = profile,
                                worlds = worlds,
                                attempts = attempts,
                                reviews = reviews,
                                initialTab = 0,
                                showBackButton = false,
                                onToggleReview = viewModel::toggleReviewItem,
                                onLaunchZone = openZone
                            )
                        }

                        RootTab.MISSIONI -> {
                            ResultsAndPlanScreen(
                                profile = profile,
                                worlds = worlds,
                                attempts = attempts,
                                reviews = reviews,
                                initialTab = 2,
                                showBackButton = false,
                                onToggleReview = viewModel::toggleReviewItem,
                                onLaunchZone = openZone
                            )
                        }

                        RootTab.GENITORE -> {
                            ParentAreaScreen(
                                profile = profile,
                                worlds = worlds,
                                attempts = attempts,
                                reviews = reviews,
                                didacticMemory = didacticMemory,
                                userEmail = userEmail,
                                onSaveSettings = viewModel::updateParentSettings,
                                onSelectWorld = { wId ->
                                    viewModel.selectActiveWorld(wId)
                                    currentTab = RootTab.MONDO
                                },
                                onDeleteWorld = viewModel::deleteWorld,
                                onOpenUpload = { openZone(WorldZone.LABORATORIO) },
                                onClearAllMemory = viewModel::clearAllMemory,
                                onSignOut = {
                                    signOut(credentialManager, uiScope)
                                }
                            )
                        }
                    }
                }
            }

            // Global Floating Professor Companion — reachable from EVERY screen (except during active oral exam composer overlap)
            val hideOrbForActiveExam = activeZone == WorldZone.TORRE && interrogationState.active && interrogationState.report == null
            if (!hideOrbForActiveExam) {
                ProfessorFloatingButton(
                    onClick = { showProfessorSheet = true },
                    isSpeaking = isSpeaking,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 16.dp,
                            bottom = if (activeZone == null && currentTab == RootTab.MONDO) 94.dp else 18.dp
                        )
                )
            }
        }
    }

    if (showProfessorSheet) {
        ProfessorOverlaySheet(
            contextInfo = professorContext,
            messages = professorMessages,
            isSending = professorSending,
            voiceStatus = voiceStatus,
            isListening = isListening,
            isSpeaking = isSpeaking,
            soundLevel = soundLevel,
            partialTranscript = partialTranscript,
            onSendMessage = { text -> viewModel.sendProfessorMessage(text, speakReply = true) },
            onStartVoiceInput = viewModel::startVoiceRecognition,
            onStopVoiceInput = viewModel::stopVoiceRecognition,
            onStopAudio = viewModel::stopProfessorAudio,
            onRepeatAudio = viewModel::repeatProfessorAudio,
            onDismiss = { showProfessorSheet = false }
        )
    }

    MiniCheckUpDialog(
        state = checkUpState,
        isListening = isListening,
        onSubmitAnswer = viewModel::submitMiniCheckUpAnswer,
        onStartVoiceInput = viewModel::startVoiceRecognition,
        onStopVoiceInput = viewModel::stopVoiceRecognition,
        onDismiss = viewModel::dismissMiniCheckUp
    )
    } // end CompositionLocalProvider(LocalBookPalette)
}
