package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.media.MaterialMediaLoader
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import com.example.data.model.StudyWorld
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CelebrationParticlesOverlay
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MagentaSpark
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline
import com.example.viewmodel.ArenaUiState
import com.example.viewmodel.HandwrittenTestUiState

private val ACTIVE_QUIZ_TYPES = listOf(
    ExerciseType.GUIDED_WRITING,
    ExerciseType.DEFINE_TERM,
    ExerciseType.EXPLAIN_OWN_WORDS,
    ExerciseType.COMPARE_CONCEPTS,
    ExerciseType.OPEN_ANSWER,
    ExerciseType.FILL_BLANK,
    ExerciseType.SEQUENCE_ORDER,
    ExerciseType.TRUE_FALSE,
    ExerciseType.MULTIPLE_CHOICE
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArenaScreen(
    world: StudyWorld?,
    exercisesList: List<ExerciseItem> = world?.exercises.orEmpty(),
    arenaState: ArenaUiState,
    handwrittenTestState: HandwrittenTestUiState = HandwrittenTestUiState(),
    isListening: Boolean,
    generatingExtra: Boolean = false,
    onFocusExercise: (ExerciseItem) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onEnsureCategoryCovered: (ExerciseType) -> Unit = {},
    onToggleHint: () -> Unit,
    onSubmitAnswer: (String) -> Unit,
    onRetry: () -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakText: (String) -> Unit = {},
    onGenerateMoreExercises: (ExerciseType?, Boolean) -> Unit = { _, _ -> },
    onGeneratePrintableTest: () -> Unit = {},
    onGradeHandwrittenPhotos: (List<Uri>) -> Unit = {},
    onDismissTestReport: () -> Unit = {},
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val exercises = exercisesList.ifEmpty { world?.exercises.orEmpty() }
    var selectedTypeFilter by remember(world?.id) { mutableStateOf<ExerciseType?>(null) }

    val filteredIndexed = remember(exercises, selectedTypeFilter) {
        exercises.mapIndexedNotNull { idx, ex ->
            if (selectedTypeFilter == null || ex.type == selectedTypeFilter) idx to ex else null
        }
    }

    val safeIndex = remember(arenaState.currentIndex, filteredIndexed, exercises) {
        if (filteredIndexed.any { it.first == arenaState.currentIndex }) {
            arenaState.currentIndex
        } else {
            filteredIndexed.firstOrNull()?.first ?: 0
        }
    }
    val current = exercises.getOrNull(safeIndex)
    val currentPosInFilter = filteredIndexed.indexOfFirst { it.first == safeIndex }.coerceAtLeast(0)

    var answerText by remember(current?.id) { mutableStateOf("") }
    var selectedChoice by remember(current?.id) { mutableStateOf<String?>(null) }
    var examModeNoHints by remember { mutableStateOf(false) }
    var examElapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(examModeNoHints) {
        if (examModeNoHints) {
            examElapsedSeconds = 0
            while (examModeNoHints) {
                kotlinx.coroutines.delay(1000L)
                examElapsedSeconds++
            }
        }
    }
    var selectedTf by remember(current?.id) { mutableStateOf<String?>(null) }
    val sequenceItems = remember(current?.id) {
        mutableStateListOf<String>().apply {
            if (current?.type == ExerciseType.SEQUENCE_ORDER) {
                addAll(current.options.shuffled())
            }
        }
    }

    var pendingTestCameraUri by remember { mutableStateOf<Uri?>(null) }
    val testCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingTestCameraUri
        if (success && uri != null) {
            onGradeHandwrittenPhotos(listOf(uri))
        }
    }
    val testCameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = MaterialMediaLoader.createCameraOutputUri(context)
            pendingTestCameraUri = uri
            testCameraLauncher.launch(uri)
        }
    }
    val testGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) onGradeHandwrittenPhotos(uris)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceInput { spoken ->
                answerText = if (answerText.isBlank()) spoken else "$answerText $spoken"
            }
        }
    }

    var celebrationTrigger by remember { mutableStateOf(0) }
    LaunchedEffect(arenaState.evaluation) {
        if (arenaState.evaluation?.outcome == "CORRECT") {
            celebrationTrigger++
        }
    }

    LaunchedEffect(current?.id) {
        current?.let(onFocusExercise)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    CosmicBackdrop(primaryGlow = AmberHint, accentGlow = ElectricBlue) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Quiz & Verifica (${exercises.size})",
                subtitle = world?.title ?: "Allenati a scrivere ed esporre bene",
                accentColor = AmberHint,
                onBack = onBack
            )

            if (world == null || exercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GameGlassPanel(accentBorder = AmberHint.copy(alpha = 0.5f)) {
                        Text("Nessun quiz ancora pronto", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                        Spacer(Modifier.height(6.dp))
                        Text("Carica un PDF o delle foto per creare fino a 12 tipologie diverse di sfide e verifiche!", color = MistBlueText)
                        Spacer(Modifier.height(14.dp))
                        GlowActionButton(
                            text = "Carica materiale",
                            icon = Icons.Default.UploadFile,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenUpload
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Printable Paper Test PDF + Handwritten Photo Grading Card!
                    item(key = "printable_test_panel") {
                        GameGlassPanel(accentBorder = ElectricBlue.copy(alpha = 0.6f)) {
                            Text(
                                text = "VERIFICA SU CARTA (STAMPA + CORREZIONE AI)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Genera una verifica PDF da stampare per Riccardo, poi fotografa il foglio svolto per farla correggere al Professore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistBlueText
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlowActionButton(
                                    text = if (handwrittenTestState.generatingPdf) "Creo PDF..." else "Genera Verifica",
                                    icon = Icons.Default.Print,
                                    enabled = !handwrittenTestState.generatingPdf,
                                    modifier = Modifier.weight(1f),
                                    onClick = onGeneratePrintableTest
                                )
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            val uri = MaterialMediaLoader.createCameraOutputUri(context)
                                            pendingTestCameraUri = uri
                                            testCameraLauncher.launch(uri)
                                        } else {
                                            testCameraPermLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    enabled = !handwrittenTestState.gradingPhotos,
                                    modifier = Modifier.weight(1f).height(52.dp),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (handwrittenTestState.gradingPhotos) "Correggo..." else "Fotografa",
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    testGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !handwrittenTestState.gradingPhotos,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Oppure carica foto della verifica dalla Galleria", color = LuminousCyan)
                            }

                            handwrittenTestState.error?.let { err ->
                                Spacer(Modifier.height(6.dp))
                                Text(err, color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                            }

                            handwrittenTestState.report?.let { report ->
                                Spacer(Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(RoyalIndigoSurface)
                                        .border(1.5.dp, EmeraldSuccess.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "CORREZIONE VERIFICA · VOTO ${report.gradeTen}/10",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = EmeraldSuccess,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(onClick = onDismissTestReport, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Close, "Chiudi", tint = MistBlueText, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(report.overallComment, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                        if (report.questionCorrections.isNotEmpty()) {
                                            Text("Dettaglio domande:", style = MaterialTheme.typography.labelMedium, color = ElectricBlue, fontWeight = FontWeight.Bold)
                                            report.questionCorrections.forEach { line ->
                                                Text("• $line", style = MaterialTheme.typography.bodySmall, color = StarlightWhite)
                                            }
                                        }
                                        if (report.topicsToReview.isNotEmpty()) {
                                            Text("ASPETTI DA RIPASSARE:", style = MaterialTheme.typography.labelMedium, color = CoralAlert, fontWeight = FontWeight.Bold)
                                            report.topicsToReview.forEach { gap ->
                                                Text("→ $gap", style = MaterialTheme.typography.bodySmall, color = CoralAlert, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. Beautiful 2-column Category Buttons Grid when no category is chosen,
                    //    or crisp active-category bar with "Cambia tipologia" when inside a category!
                    item(key = "type_categories") {
                        if (selectedTypeFilter == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "SCEGLI UNA TIPOLOGIA DI QUIZ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuminousCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                ACTIVE_QUIZ_TYPES.chunked(2).forEach { rowTypes ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowTypes.forEach { type ->
                                            val count = exercises.count { it.type == type }
                                            val accent = exerciseAccentColor(type)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(accent.copy(alpha = 0.12f))
                                                    .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                                    .clickable {
                                                        selectedTypeFilter = type
                                                        val firstMatch = exercises.indexOfFirst { it.type == type }
                                                        if (firstMatch >= 0) onSelectIndex(firstMatch)
                                                        onEnsureCategoryCovered(type)
                                                    }
                                                    .padding(14.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(accent),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = exerciseIcon(type),
                                                            contentDescription = type.labelIt,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color.White.copy(alpha = 0.85f))
                                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                                    ) {
                                                        Text(
                                                            text = if (count > 0) "$count" else "Nuovi",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = accent,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                Text(
                                                    text = type.labelIt,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = StarlightWhite,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = type.shortHintIt,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MistBlueText,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                        if (rowTypes.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            val activeType = selectedTypeFilter!!
                            val accent = exerciseAccentColor(activeType)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .border(1.5.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                    .clickable { selectedTypeFilter = null }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Tutte le categorie", tint = accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Icon(exerciseIcon(activeType), null, tint = accent, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = activeType.labelIt,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StarlightWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Cambia categoria",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Show quiz questions ONLY when a category is selected (clean, uncluttered layout!)
                    if (selectedTypeFilter != null) {

                    // Live banner when auto-filling a category to cover ALL paragraphs
                    if (generatingExtra && selectedTypeFilter != null) {
                        item(key = "auto_filling_banner") {
                            GameGlassPanel(accentBorder = GoldReward.copy(alpha = 0.7f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = GoldReward)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Preparo 1 quiz «${selectedTypeFilter!!.labelIt}» per ciascuno dei ${world.sections.size} paragrafi...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldReward,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // 2. Question number pills within the selected category
                    if (filteredIndexed.isNotEmpty()) {
                        item(key = "filtered_questions_strip") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(filteredIndexed) { pos, (realIdx, ex) ->
                                    val selected = realIdx == safeIndex
                                    val badgeColor = exerciseAccentColor(ex.type)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) badgeColor.copy(alpha = 0.28f) else MidnightVoid.copy(alpha = 0.8f))
                                            .border(if (selected) 1.5.dp else 1.dp, if (selected) badgeColor else SubtleOutline, RoundedCornerShape(12.dp))
                                            .clickable { onSelectIndex(realIdx) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Domanda ${pos + 1}/${filteredIndexed.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) StarlightWhite else MistBlueText,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // If selected category currently has 0 questions, offer 1-tap generation covering ALL topics!
                    if (filteredIndexed.isEmpty() || current == null) {
                        item(key = "empty_category_gen") {
                            val typeLabel = selectedTypeFilter?.labelIt ?: "questa tipologia"
                            GameGlassPanel(accentBorder = GoldReward.copy(alpha = 0.7f)) {
                                Text(
                                    text = "Nessun quiz di tipo «$typeLabel» ancora generato",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StarlightWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Posso creare subito una serie completa di quiz «$typeLabel» che copre tutti i paragrafi dall'inizio alla fine!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistBlueText
                                )
                                Spacer(Modifier.height(12.dp))
                                GlowActionButton(
                                    text = if (generatingExtra) "Genero quiz su tutti gli argomenti..." else "Genera quiz «$typeLabel»",
                                    icon = Icons.Default.AutoAwesome,
                                    enabled = !generatingExtra,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onGenerateMoreExercises(selectedTypeFilter, false) }
                                )
                            }
                        }
                    } else {

                    // Realistic Exam Mode toggle (optional live timer + no hints!)
                    item(key = "exam_mode_bar") {
                        val mins = examElapsedSeconds / 60
                        val secs = examElapsedSeconds % 60
                        val timeText = "%02d:%02d".format(mins, secs)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (examModeNoHints) CoralAlert.copy(alpha = 0.14f) else RoyalIndigoSurface)
                                .border(
                                    width = 2.dp,
                                    color = if (examModeNoHints) CoralAlert else SubtleOutline,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { examModeNoHints = !examModeNoHints }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (examModeNoHints) "⏱️ VERIFICA ATTIVA · $timeText (senza aiuti)" else "⏱️ Attiva Modalità Verifica (timer & no aiuti)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (examModeNoHints) CoralAlert else StarlightWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (examModeNoHints) "OFF" else "ON",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (examModeNoHints) CoralAlert else ElectricBlue,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Question Card
                    item {
                        val accent = exerciseAccentColor(current.type)
                        GameGlassPanel(accentBorder = accent.copy(alpha = 0.75f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.22f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = current.type.labelIt.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Liv. ${current.difficultyLevel}/5",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldReward
                                    )
                                    IconButton(onClick = { onSpeakText(current.prompt) }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Ascolta consegna",
                                            tint = LuminousCyan
                                        )
                                    }
                                }
                            }

                            if (current.topicTag.isNotBlank()) {
                                Text(
                                    text = "Paragrafo: ${current.topicTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistBlueText
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = current.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = current.type.shortHintIt,
                                style = MaterialTheme.typography.bodySmall,
                                color = LuminousCyan
                            )

                            // Interactive GUIDED_WRITING Keyword Chips (light up green as Riccardo uses them!)
                            if (current.type == ExerciseType.GUIDED_WRITING && current.options.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Parole chiave da usare nella tua risposta:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldReward,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    current.options.forEach { kw ->
                                        val used = answerText.contains(kw.trim(), ignoreCase = true)
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (used) EmeraldSuccess.copy(alpha = 0.25f)
                                                    else MidnightVoid.copy(alpha = 0.85f)
                                                )
                                                .border(
                                                    width = 1.2.dp,
                                                    color = if (used) EmeraldSuccess else GoldReward.copy(alpha = 0.7f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (used) {
                                                Icon(Icons.Default.Check, null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = kw,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (used) EmeraldSuccess else StarlightWhite,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Optional Hint toggle (hidden in Realistic Exam Mode!)
                            if (current.hint.isNotBlank() && !examModeNoHints) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onToggleHint)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Lightbulb, null, tint = GoldReward, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (arenaState.showHint) "Nascondi suggerimento" else "Serve un suggerimento?",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldReward
                                    )
                                }
                                if (arenaState.showHint) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = current.hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldReward.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }

                    // Answer Input Area (tailored to each ExerciseType!)
                    if (arenaState.evaluation == null) {
                        item {
                            GameGlassPanel(accentBorder = SubtleOutline) {
                                when (current.type) {
                                    ExerciseType.MULTIPLE_CHOICE -> {
                                        val opts = current.options.ifEmpty { listOf("Opzione A", "Opzione B") }
                                        Text(
                                            text = "Tocca la risposta corretta (verifica immediata):",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MistBlueText
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            opts.forEach { opt ->
                                                val isPicked = selectedChoice == opt
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            if (isPicked) ElectricBlue.copy(alpha = 0.22f)
                                                            else MidnightVoid
                                                        )
                                                        .border(
                                                            width = if (isPicked) 2.dp else 1.2.dp,
                                                            color = if (isPicked) ElectricBlue else SubtleOutline,
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable {
                                                            selectedChoice = opt
                                                            onSubmitAnswer(opt)
                                                        }
                                                        .padding(14.dp)
                                                ) {
                                                    Text(opt, color = StarlightWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                }
                                            }
                                        }
                                    }

                                    ExerciseType.SEQUENCE_ORDER -> {
                                        Text(
                                            text = "Usa le frecce per mettere i passaggi nell'ordine giusto:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MistBlueText
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            sequenceItems.forEachIndexed { idx, stepText ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(MidnightVoid.copy(alpha = 0.85f))
                                                        .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp))
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}.",
                                                        color = LuminousCyan,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = stepText,
                                                        color = StarlightWhite,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        enabled = idx > 0,
                                                        onClick = {
                                                            val item = sequenceItems.removeAt(idx)
                                                            sequenceItems.add(idx - 1, item)
                                                        }
                                                    ) {
                                                        Icon(Icons.Default.ArrowUpward, "Su", tint = if (idx > 0) StarlightWhite else MistBlueText.copy(alpha = 0.3f))
                                                    }
                                                    IconButton(
                                                        enabled = idx < sequenceItems.lastIndex,
                                                        onClick = {
                                                            val item = sequenceItems.removeAt(idx)
                                                            sequenceItems.add(idx + 1, item)
                                                        }
                                                    ) {
                                                        Icon(Icons.Default.ArrowDownward, "Giù", tint = if (idx < sequenceItems.lastIndex) StarlightWhite else MistBlueText.copy(alpha = 0.3f))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    ExerciseType.TRUE_FALSE -> {
                                        Text(
                                            text = "Tocca Vero o Falso (verifica immediata):",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MistBlueText
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            listOf("Vero", "Falso").forEach { tf ->
                                                val picked = selectedTf == tf
                                                val c = if (tf == "Vero") EmeraldSuccess else CoralAlert
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(if (picked) c else c.copy(alpha = 0.14f))
                                                        .border(2.dp, c, RoundedCornerShape(16.dp))
                                                        .clickable {
                                                            selectedTf = tf
                                                            onSubmitAnswer(tf)
                                                        }
                                                        .padding(vertical = 18.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = tf.uppercase(),
                                                        color = if (picked) Color.White else c,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    else -> {
                                        WritingAndVoiceBox(
                                            value = answerText,
                                            onValueChange = { answerText = it },
                                            placeholder = "Scrivi qui la tua risposta come in verifica, oppure usa il microfono per allenarti a voce...",
                                            isListening = isListening,
                                            onMicClick = {
                                                if (isListening) {
                                                    onStopVoiceInput()
                                                } else {
                                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                                    if (granted) {
                                                        onStartVoiceInput { spoken ->
                                                            answerText = if (answerText.isBlank()) spoken else "$answerText $spoken"
                                                        }
                                                    } else {
                                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }

                                arenaState.error?.let { err ->
                                    Spacer(Modifier.height(8.dp))
                                    Text(err, color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                                }

                                val isTapInstantType = current.type in setOf(
                                    ExerciseType.MULTIPLE_CHOICE,
                                    ExerciseType.TRUE_FALSE
                                )
                                if (!isTapInstantType) {
                                    Spacer(Modifier.height(12.dp))
                                    if (arenaState.evaluating) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = GoldReward, strokeWidth = 2.5.dp)
                                            Spacer(Modifier.width(10.dp))
                                            Text("Il Professore sta correggendo...", color = GoldReward)
                                        }
                                    } else {
                                        val isSequence = current.type == ExerciseType.SEQUENCE_ORDER
                                        GlowActionButton(
                                            text = if (isSequence) "Verifica subito" else "Invia al Professore",
                                            icon = if (isSequence) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.Send,
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                val finalAnswer = when (current.type) {
                                                    ExerciseType.SEQUENCE_ORDER -> sequenceItems.joinToString(" -> ")
                                                    else -> answerText.trim()
                                                }
                                                onSubmitAnswer(finalAnswer)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Rich AI Evaluation Feedback Card (Cartoon style + LARGE comfortable reading font!)
                    arenaState.evaluation?.let { eval ->
                        item {
                            val outcomeColor = when (eval.outcome) {
                                "CORRECT" -> EmeraldSuccess
                                "PARTIAL" -> AmberHint
                                else -> CoralAlert
                            }
                            val outcomeEmoji = when (eval.outcome) {
                                "CORRECT" -> "🎉"
                                "PARTIAL" -> "🌟"
                                else -> "💪"
                            }
                            GameGlassPanel(accentBorder = outcomeColor) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(outcomeEmoji, fontSize = 28.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = when (eval.outcome) {
                                                "CORRECT" -> "Ottimo lavoro!"
                                                "PARTIAL" -> "Quasi perfetto!"
                                                else -> "Ci siamo quasi, riproviamo!"
                                            },
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = outcomeColor,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(GoldReward.copy(alpha = 0.18f))
                                            .border(2.dp, GoldReward, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "⭐ ${eval.gradeTen}/10",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = GoldReward,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = eval.professorFeedback,
                                    fontSize = 19.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StarlightWhite
                                )

                                if (eval.whatWasRight.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(EmeraldSuccess.copy(alpha = 0.12f))
                                            .border(2.dp, EmeraldSuccess.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "✅ Cosa hai fatto bene:\n${eval.whatWasRight}",
                                            fontSize = 17.sp,
                                            lineHeight = 25.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = StarlightWhite
                                        )
                                    }
                                }
                                if (eval.whatIsMissing.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(AmberHint.copy(alpha = 0.12f))
                                            .border(2.dp, AmberHint.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "💡 Per la verifica/interrogazione:\n${eval.whatIsMissing}",
                                            fontSize = 17.sp,
                                            lineHeight = 25.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = StarlightWhite
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(ElectricBlue.copy(alpha = 0.12f))
                                        .border(2.2.dp, ElectricBlue.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "📘 RISPOSTA MODELLO PER LA SCUOLA",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ElectricBlue,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { onSpeakText(eval.modelAnswer) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, "Ascolta", tint = ElectricBlue, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = eval.modelAnswer,
                                            fontSize = 18.sp,
                                            lineHeight = 27.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = StarlightWhite
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onRetry,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Refresh, null, tint = AmberHint, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Riprova", color = AmberHint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    GlowActionButton(
                                        text = if (currentPosInFilter < filteredIndexed.lastIndex) "Prossima →" else "Ricomincia",
                                        icon = Icons.Default.AutoAwesome,
                                        modifier = Modifier.weight(1.2f),
                                        onClick = {
                                            val nextPos = if (currentPosInFilter < filteredIndexed.lastIndex) currentPosInFilter + 1 else 0
                                            filteredIndexed.getOrNull(nextPos)?.first?.let(onSelectIndex)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Regenerate quizzes (for selected type covering ALL topics from start to end, or full refresh!)
                    item(key = "regenerate_quizzes_panel") {
                        val activeType = selectedTypeFilter
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onGenerateMoreExercises(activeType, true) },
                                enabled = !generatingExtra,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (generatingExtra) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GoldReward)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Genero nuovi quiz su tutti gli argomenti...", color = GoldReward)
                                } else {
                                    Icon(Icons.Default.Refresh, null, tint = GoldReward, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (activeType != null) "Rigenera nuovi «${activeType.labelIt}» (tutti gli argomenti)" else "Rigenera nuovi quiz misti (tutti gli argomenti)",
                                        color = GoldReward
                                    )
                                }
                            }
                            if (activeType != null && exercises.size < 35) {
                                OutlinedButton(
                                    onClick = { onGenerateMoreExercises(activeType, false) },
                                    enabled = !generatingExtra,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AutoAwesome, null, tint = LuminousCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Aggiungi altri quiz «${activeType.labelIt}»", color = LuminousCyan)
                                }
                            }
                        }
                    }
                    } // end else (filteredIndexed.isNotEmpty())
                    } // end if (selectedTypeFilter != null)
                }
            }
        }
    }
    CelebrationParticlesOverlay(triggerKey = celebrationTrigger)
    }
}

@Composable
private fun WritingAndVoiceBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isListening: Boolean,
    onMicClick: () -> Unit
) {
    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 6,
            placeholder = { Text(placeholder, color = MistBlueText) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = StarlightWhite,
                unfocusedTextColor = StarlightWhite,
                focusedBorderColor = LuminousCyan,
                unfocusedBorderColor = SubtleOutline,
                cursorColor = LuminousCyan
            ),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isListening) CoralAlert.copy(alpha = 0.25f) else ElectricBlue.copy(alpha = 0.22f))
                    .border(1.dp, if (isListening) CoralAlert else LuminousCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onMicClick)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Microfono",
                    tint = if (isListening) CoralAlert else LuminousCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isListening) "Ferma dettatura" else "Detta a voce",
                    style = MaterialTheme.typography.labelMedium,
                    color = StarlightWhite
                )
            }
        }
    }
}

private fun exerciseIcon(type: ExerciseType): ImageVector = when (type) {
    ExerciseType.GUIDED_WRITING -> Icons.Default.EditNote
    ExerciseType.DEFINE_TERM -> Icons.AutoMirrored.Filled.MenuBook
    ExerciseType.EXPLAIN_OWN_WORDS -> Icons.Default.RecordVoiceOver
    ExerciseType.COMPARE_CONCEPTS -> Icons.AutoMirrored.Filled.CompareArrows
    ExerciseType.OPEN_ANSWER -> Icons.Default.Quiz
    ExerciseType.FILL_BLANK -> Icons.AutoMirrored.Filled.ShortText
    ExerciseType.SEQUENCE_ORDER -> Icons.Default.FormatListNumbered
    ExerciseType.TRUE_FALSE -> Icons.AutoMirrored.Filled.FactCheck
    ExerciseType.MULTIPLE_CHOICE -> Icons.Default.CheckCircle
    else -> Icons.Default.Quiz
}

private fun exerciseAccentColor(type: ExerciseType): Color = when (type) {
    ExerciseType.GUIDED_WRITING -> EmeraldSuccess
    ExerciseType.DEFINE_TERM -> LuminousCyan
    ExerciseType.EXPLAIN_OWN_WORDS -> ElectricBlue
    ExerciseType.CAUSE_EFFECT -> AmberHint
    ExerciseType.FIND_ERROR -> CoralAlert
    ExerciseType.COMPARE_CONCEPTS -> MysticViolet
    ExerciseType.GIVE_EXAMPLE -> GoldReward
    ExerciseType.OPEN_ANSWER -> LuminousCyan
    ExerciseType.FILL_BLANK -> MagentaSpark
    ExerciseType.SEQUENCE_ORDER -> ElectricBlue
    ExerciseType.TRUE_FALSE -> AmberHint
    ExerciseType.MULTIPLE_CHOICE -> MistBlueText
}
