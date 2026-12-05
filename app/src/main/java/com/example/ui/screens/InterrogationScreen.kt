package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.InterrogationMessage
import com.example.data.model.InterrogationReport
import com.example.data.model.StudyWorld
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.GradeCircleIndicator
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline
import com.example.viewmodel.InterrogationUiState

@Composable
fun InterrogationScreen(
    world: StudyWorld?,
    state: InterrogationUiState,
    isListening: Boolean,
    isSpeaking: Boolean,
    partialTranscript: String,
    onStartInterrogation: (difficulty: String) -> Unit,
    onSendAnswer: (String) -> Unit,
    onConclude: () -> Unit,
    onReset: () -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var draftAnswer by remember { mutableStateOf("") }
    var liveVoiceMode by remember { mutableStateOf(true) }
    var selectedDifficulty by remember { mutableStateOf("NORMALE") }
    var wasProfessorSpeaking by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceInput { recognized ->
                val clean = recognized.trim()
                if (clean.isNotBlank()) {
                    if (liveVoiceMode) {
                        draftAnswer = ""
                        onSendAnswer(clean)
                    } else {
                        draftAnswer = if (draftAnswer.isBlank()) clean else "$draftAnswer $clean"
                    }
                }
            }
        }
    }

    // Live-style reactivity: when Professor finishes speaking a question, auto-open mic so Riccardo can answer seamlessly!
    LaunchedEffect(isSpeaking, state.active, state.loading, state.report, liveVoiceMode) {
        if (isSpeaking) {
            wasProfessorSpeaking = true
        } else if (wasProfessorSpeaking && liveVoiceMode && state.active && !state.loading && state.report == null && !isListening) {
            wasProfessorSpeaking = false
            kotlinx.coroutines.delay(350L)
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onStartVoiceInput { recognized ->
                    val clean = recognized.trim()
                    if (clean.isNotBlank()) {
                        draftAnswer = ""
                        onSendAnswer(clean)
                    }
                }
            }
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    CosmicBackdrop(primaryGlow = GoldReward, accentGlow = MysticViolet) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Torre dell'Interrogazione",
                subtitle = world?.title ?: "Simulazione orale con il Professore",
                accentColor = GoldReward,
                onBack = onBack,
                trailing = {
                    if (state.active && state.report == null && state.messages.size >= 2) {
                        OutlinedButton(
                            onClick = onConclude,
                            enabled = !state.loading,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("interrogation_conclude_top_btn")
                        ) {
                            Icon(Icons.Default.Flag, null, tint = GoldReward, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pagella", color = GoldReward, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            )

            when {
                world == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GameGlassPanel(accentBorder = GoldReward.copy(alpha = 0.6f)) {
                            Text(
                                text = "Nessun argomento per l'interrogazione",
                                style = MaterialTheme.typography.headlineSmall,
                                color = StarlightWhite
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Carica prima le pagine del libro nel Laboratorio: il Professore ti interrogherà passo dopo passo su ciò che hai studiato!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistBlueText
                            )
                            Spacer(Modifier.height(16.dp))
                            GlowActionButton(
                                text = "Apri Laboratorio",
                                icon = Icons.Default.AddPhotoAlternate,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "interrogation_empty_upload_btn",
                                onClick = onOpenUpload
                            )
                        }
                    }
                }

                state.report != null -> {
                    InterrogationReportView(
                        worldTitle = world.title,
                        report = state.report,
                        onRetry = onReset,
                        onBack = onBack
                    )
                }

                !state.active -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(GoldReward.copy(alpha = 0.45f), MysticViolet)))
                                .border(3.dp, GoldReward, CircleShape)
                                .padding(5.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_professor_avatar),
                                contentDescription = "Il Professore nella Torre",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "Pronto per l'Interrogazione?",
                            style = MaterialTheme.typography.headlineLarge,
                            color = StarlightWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Argomento: ${world.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldReward,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        GameGlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = GoldReward.copy(alpha = 0.55f)
                        ) {
                            Text("Scegli il livello dell'interrogazione:", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("🌱 Facile", "FACILE", EmeraldSuccess),
                                    Triple("⭐ Normale", "NORMALE", ElectricBlue),
                                    Triple("🔥 Difficile", "DIFFICILE", AmberHint)
                                ).forEach { (label, code, col) ->
                                    val isSel = selectedDifficulty == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSel) col else col.copy(alpha = 0.14f))
                                            .border(2.dp, col, RoundedCornerShape(14.dp))
                                            .clickable { selectedDifficulty = code }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSel) Color.White else col,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "• Il Professore ti saluta e fa una domanda alla volta.\n" +
                                    "• Rispondi parlando col microfono oppure scrivendo.\n" +
                                    "• Valuta se hai capito i concetti, anche con parole tue!\n" +
                                    "• Alla fine ricevi voto, punti forti e consigli salvati nella memoria didattica.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StarlightWhite
                            )
                        }
                        if (state.error != null) {
                            Spacer(Modifier.height(12.dp))
                            Text(state.error, color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(22.dp))
                        GlowActionButton(
                            text = "Inizia Interrogazione",
                            icon = Icons.Default.RecordVoiceOver,
                            startColor = GoldReward,
                            endColor = AmberHint,
                            modifier = Modifier.fillMaxWidth(),
                            testTagName = "interrogation_start_button",
                            onClick = { onStartInterrogation(selectedDifficulty) }
                        )
                        Spacer(Modifier.height(110.dp))
                    }
                }

                else -> {
                    // ACTIVE ORAL EXAM SESSION
                    val infinite = rememberInfiniteTransition(label = "profTowerPulse")
                    val avatarScale by infinite.animateFloat(
                        initialValue = 1f,
                        targetValue = if (isSpeaking) 1.09f else 1.02f,
                        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "scale"
                    )

                    // Compact animated Professor header strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MidnightVoid.copy(alpha = 0.78f))
                            .border(1.2.dp, GoldReward.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_professor_avatar),
                            contentDescription = "Il Professore sta interrogando",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(avatarScale)
                                .clip(CircleShape)
                                .border(2.dp, if (isSpeaking) EmeraldSuccess else GoldReward, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Domanda ${state.questionCount} · Interrogazione attiva",
                                style = MaterialTheme.typography.titleSmall,
                                color = StarlightWhite
                            )
                            Text(
                                text = when {
                                    isListening -> "Ti sto ascoltando..."
                                    isSpeaking -> "Il Professore sta parlando..."
                                    state.loading -> "Il Professore valuta la risposta..."
                                    state.readyToConclude -> "Ottimo lavoro! Puoi chiedere la pagella finale."
                                    else -> "Rispondi a voce o scrivi con calma."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSpeaking) EmeraldSuccess else LuminousCyan
                            )
                        }
                        if (isSpeaking) {
                            IconButton(
                                onClick = onStopSpeaking,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CoralAlert.copy(alpha = 0.25f))
                                    .testTag("interrogation_stop_audio_btn")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = "Ferma voce", tint = CoralAlert)
                            }
                        }
                    }

                    // Conversation Transcript
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.messages, key = { it.id }) { msg ->
                            InterrogationBubble(msg)
                        }
                        if (state.loading) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = GoldReward,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Il Professore sta formulando la prossima domanda...", color = MistBlueText, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        if (state.error != null) {
                            item {
                                Text(state.error, color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    if (state.readyToConclude) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            GlowActionButton(
                                text = "Concludi e Ricevi la Pagella",
                                icon = Icons.Default.EmojiEvents,
                                startColor = EmeraldSuccess,
                                endColor = ElectricBlue,
                                enabled = !state.loading,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "interrogation_finish_cta",
                                onClick = onConclude
                            )
                        }
                    }

                    if (isListening && partialTranscript.isNotBlank()) {
                        Text(
                            text = "🎙 \"$partialTranscript\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = LuminousCyan,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                        )
                    }

                    // Bottom Answer Bar (Voice + Text)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 92.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isListening) {
                                    onStopVoiceInput()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onStartVoiceInput { recognized ->
                                            draftAnswer = if (draftAnswer.isBlank()) recognized else "$draftAnswer $recognized"
                                        }
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (isListening) CoralAlert else ElectricBlue)
                                .testTag("interrogation_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = if (isListening) "Ferma microfono" else "Rispondi a voce",
                                tint = StarlightWhite
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedTextField(
                            value = draftAnswer,
                            onValueChange = { draftAnswer = it },
                            placeholder = { Text("Rispondi al Professore...", color = MistBlueText) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("interrogation_answer_input"),
                            shape = RoundedCornerShape(18.dp),
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldReward,
                                unfocusedBorderColor = SubtleOutline,
                                focusedTextColor = StarlightWhite,
                                unfocusedTextColor = StarlightWhite,
                                focusedContainerColor = MidnightVoid.copy(alpha = 0.85f),
                                unfocusedContainerColor = MidnightVoid.copy(alpha = 0.72f)
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val text = draftAnswer.trim()
                                if (text.isNotBlank() && !state.loading) {
                                    draftAnswer = ""
                                    onSendAnswer(text)
                                }
                            },
                            enabled = draftAnswer.isNotBlank() && !state.loading,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (draftAnswer.isNotBlank() && !state.loading) GoldReward else RoyalIndigoSurface)
                                .testTag("interrogation_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Invia risposta",
                                tint = if (draftAnswer.isNotBlank() && !state.loading) MidnightVoid else MistBlueText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InterrogationBubble(msg: InterrogationMessage) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.isProfessor) Alignment.Start else Alignment.End
    ) {
        if (msg.isProfessor && msg.evaluationHint.isNotBlank()) {
            Text(
                text = "✦ ${msg.evaluationHint}",
                style = MaterialTheme.typography.labelSmall,
                color = GoldReward,
                modifier = Modifier.padding(start = 6.dp, bottom = 3.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (msg.isProfessor) 4.dp else 18.dp,
                        bottomEnd = if (msg.isProfessor) 18.dp else 4.dp
                    )
                )
                .background(
                    if (msg.isProfessor) RoyalIndigoSurface.copy(alpha = 0.92f)
                    else ElectricBlue.copy(alpha = 0.34f)
                )
                .border(
                    width = 1.dp,
                    color = if (msg.isProfessor) GoldReward.copy(alpha = 0.4f) else LuminousCyan.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (msg.isProfessor) 4.dp else 18.dp,
                        bottomEnd = if (msg.isProfessor) 18.dp else 4.dp
                    )
                )
                .padding(14.dp)
        ) {
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyLarge,
                color = StarlightWhite
            )
        }
    }
}

@Composable
private fun InterrogationReportView(
    worldTitle: String,
    report: InterrogationReport,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameGlassPanel(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = GoldReward.copy(alpha = 0.8f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PAGELLA DELL'INTERROGAZIONE",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldReward,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = worldTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = StarlightWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                GradeCircleIndicator(
                    grade = report.gradeTen.toFloat(),
                    label = "+${report.xpEarned} XP",
                    size = 126.dp
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = report.overallComment,
                    style = MaterialTheme.typography.bodyLarge,
                    color = StarlightWhite,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (report.strengths.isNotEmpty()) {
            GameGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = EmeraldSuccess.copy(alpha = 0.6f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Punti di forza", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess)
                }
                Spacer(Modifier.height(8.dp))
                report.strengths.forEach { s ->
                    Text("• $s", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (report.gapsToReview.isNotEmpty()) {
            GameGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = AmberHint.copy(alpha = 0.6f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, null, tint = AmberHint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Da rinforzare nel piano di ripasso", style = MaterialTheme.typography.titleMedium, color = AmberHint)
                }
                Spacer(Modifier.height(8.dp))
                report.gapsToReview.forEach { g ->
                    Text("➜ $g", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (report.expressionNote.isNotBlank()) {
            GameGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = LuminousCyan.copy(alpha = 0.5f)
            ) {
                Text("Consiglio sull'esposizione orale", style = MaterialTheme.typography.titleSmall, color = LuminousCyan)
                Spacer(Modifier.height(4.dp))
                Text(report.expressionNote, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("interrogation_new_session_btn"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Default.Replay, null, tint = GoldReward, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Nuova Prova", color = GoldReward)
            }
            GlowActionButton(
                text = "Torna al Mondo",
                startColor = ElectricBlue,
                endColor = MysticViolet,
                modifier = Modifier.weight(1f),
                testTagName = "interrogation_back_world_btn",
                onClick = onBack
            )
        }
        Spacer(Modifier.height(110.dp))
    }
}
