package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Replay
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import com.example.data.model.PedagogicalEvaluation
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
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline
import com.example.viewmodel.ArenaUiState

@Composable
fun ArenaScreen(
    world: StudyWorld?,
    arenaState: ArenaUiState,
    isListening: Boolean,
    onFocusExercise: (ExerciseItem) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onToggleHint: () -> Unit,
    onSubmitAnswer: (String) -> Unit,
    onRetry: () -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val exercises = world?.exercises.orEmpty()
    val safeIndex = arenaState.currentIndex.coerceIn(0, (exercises.size - 1).coerceAtLeast(0))
    val current = exercises.getOrNull(safeIndex)

    var answerText by remember(current?.id) { mutableStateOf("") }
    var selectedOption by remember(current?.id) { mutableStateOf("") }
    var sequenceOrder by remember(current?.id) {
        mutableStateOf(
            if (current?.type == ExerciseType.SEQUENCE_ORDER) current.options.shuffled()
            else emptyList()
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceInput { spoken -> answerText = if (answerText.isBlank()) spoken else "$answerText $spoken" }
        }
    }

    LaunchedEffect(current?.id) {
        current?.let(onFocusExercise)
    }

    CosmicBackdrop(primaryGlow = AmberHint, accentGlow = ElectricBlue) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Arena delle Sfide",
                subtitle = if (exercises.isNotEmpty()) "Sfida ${safeIndex + 1} di ${exercises.size}" else "Esercizi intelligenti",
                accentColor = AmberHint,
                onBack = onBack
            )

            if (world == null || current == null) {
                EmptyWorldCard(
                    title = "L'Arena è pronta per te!",
                    message = "Carica un capitolo nel Laboratorio per generare sfide ragionate, domande aperte, sequenze e correzioni pedagogiche con Gemini.",
                    buttonLabel = "Vai al Laboratorio",
                    onClick = onOpenUpload
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 115.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Progress & Difficulty Level Header
                    item {
                        val difficultyLabel = when (current.difficultyLevel) {
                            1 -> "Livello 1 · Riconoscimento"
                            2 -> "Livello 2 · Comprensione"
                            3 -> "Livello 3 · Recupero autonomo"
                            4 -> "Livello 4 · Spiegazione"
                            else -> "Livello 5 · Collegamenti"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AmberHint.copy(alpha = 0.22f))
                                    .border(1.dp, AmberHint, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(current.type.labelIt, style = MaterialTheme.typography.labelSmall, color = AmberHint)
                            }
                            Text(difficultyLabel, style = MaterialTheme.typography.labelSmall, color = LuminousCyan)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (safeIndex + 1).toFloat() / exercises.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = GoldReward,
                            trackColor = RoyalIndigoSurface
                        )
                    }

                    // Question Card
                    item {
                        GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.55f)) {
                            Text(
                                text = current.topicTag.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldReward
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = current.prompt,
                                style = MaterialTheme.typography.titleLarge,
                                color = StarlightWhite
                            )
                            if (arenaState.showHint && current.hint.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AmberHint.copy(alpha = 0.16f))
                                        .border(1.dp, AmberHint.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "💡 Suggerimento del Professore: ${current.hint}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldReward
                                    )
                                }
                            }
                        }
                    }

                    // Interactive Answer Area (adapts to ExerciseType!)
                    if (arenaState.evaluation == null) {
                        item {
                            GameGlassPanel(accentBorder = SubtleOutline) {
                                when (current.type) {
                                    ExerciseType.MULTIPLE_CHOICE, ExerciseType.TRUE_FALSE -> {
                                        val opts = if (current.options.isNotEmpty()) current.options
                                        else listOf("Vero", "Falso")
                                        opts.forEach { opt ->
                                            val chosen = selectedOption == opt
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        if (chosen) ElectricBlue.copy(alpha = 0.35f)
                                                        else MidnightVoid.copy(alpha = 0.65f)
                                                    )
                                                    .border(
                                                        1.5.dp,
                                                        if (chosen) LuminousCyan else SubtleOutline,
                                                        RoundedCornerShape(16.dp)
                                                    )
                                                    .clickable { selectedOption = opt }
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(opt, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                            }
                                        }
                                        if (current.type == ExerciseType.TRUE_FALSE) {
                                            Spacer(Modifier.height(6.dp))
                                            OutlinedTextField(
                                                value = answerText,
                                                onValueChange = { answerText = it },
                                                label = { Text("Spiega brevemente perché!", color = MistBlueText) },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = StarlightWhite,
                                                    unfocusedTextColor = StarlightWhite,
                                                    focusedBorderColor = LuminousCyan,
                                                    unfocusedBorderColor = SubtleOutline
                                                )
                                            )
                                        }
                                    }

                                    ExerciseType.SEQUENCE_ORDER -> {
                                        Text(
                                            text = "Usa le frecce per mettere gli elementi nel giusto ordine:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MistBlueText
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        sequenceOrder.forEachIndexed { idx, stepText ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(MidnightVoid.copy(alpha = 0.72f))
                                                    .border(1.dp, LuminousCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${idx + 1}.", color = GoldReward, fontWeight = FontWeight.Bold)
                                                Spacer(Modifier.width(8.dp))
                                                Text(stepText, color = StarlightWhite, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                                IconButton(
                                                    onClick = {
                                                        if (idx > 0) {
                                                            val mutable = sequenceOrder.toMutableList()
                                                            val item = mutable.removeAt(idx)
                                                            mutable.add(idx - 1, item)
                                                            sequenceOrder = mutable
                                                        }
                                                    },
                                                    enabled = idx > 0
                                                ) {
                                                    Icon(Icons.Default.ArrowUpward, "Su", tint = LuminousCyan)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (idx < sequenceOrder.lastIndex) {
                                                            val mutable = sequenceOrder.toMutableList()
                                                            val item = mutable.removeAt(idx)
                                                            mutable.add(idx + 1, item)
                                                            sequenceOrder = mutable
                                                        }
                                                    },
                                                    enabled = idx < sequenceOrder.lastIndex
                                                ) {
                                                    Icon(Icons.Default.ArrowDownward, "Giù", tint = LuminousCyan)
                                                }
                                            }
                                        }
                                    }

                                    else -> {
                                        OutlinedTextField(
                                            value = answerText,
                                            onValueChange = { answerText = it },
                                            label = { Text("Scrivi la tua risposta o tocca il microfono...", color = MistBlueText) },
                                            minLines = 3,
                                            maxLines = 6,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("arena_answer_input"),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = StarlightWhite,
                                                unfocusedTextColor = StarlightWhite,
                                                focusedBorderColor = LuminousCyan,
                                                unfocusedBorderColor = SubtleOutline
                                            )
                                        )
                                    }
                                }

                                if (arenaState.error != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(arenaState.error, color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Voice dictation button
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
                                                    onStartVoiceInput { spoken ->
                                                        answerText = if (answerText.isBlank()) spoken else "$answerText $spoken"
                                                    }
                                                } else {
                                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(if (isListening) CoralAlert else MysticViolet)
                                            .testTag("arena_voice_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                            contentDescription = "Rispondi a voce",
                                            tint = StarlightWhite
                                        )
                                    }

                                    // Hint button
                                    IconButton(
                                        onClick = onToggleHint,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(RoyalIndigoSurface)
                                            .border(1.dp, GoldReward.copy(alpha = 0.6f), CircleShape)
                                            .testTag("arena_hint_button")
                                    ) {
                                        Icon(Icons.Default.Lightbulb, "Suggerimento", tint = GoldReward)
                                    }

                                    // Submit button
                                    GlowActionButton(
                                        text = if (arenaState.evaluating) "Valutazione..." else "Invia Risposta",
                                        icon = Icons.AutoMirrored.Filled.Send,
                                        enabled = !arenaState.evaluating,
                                        modifier = Modifier.weight(1f),
                                        testTagName = "arena_submit_button",
                                        onClick = {
                                            val finalAnswer = when (current.type) {
                                                ExerciseType.MULTIPLE_CHOICE -> selectedOption
                                                ExerciseType.TRUE_FALSE -> "$selectedOption. $answerText".trim()
                                                ExerciseType.SEQUENCE_ORDER -> sequenceOrder.joinToString(" -> ")
                                                else -> answerText
                                            }
                                            onSubmitAnswer(finalAnswer)
                                        }
                                    )
                                }
                                if (arenaState.evaluating) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = LuminousCyan, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Text("Il Professore sta leggendo e valutando il tuo ragionamento...", style = MaterialTheme.typography.bodySmall, color = LuminousCyan)
                                    }
                                }
                            }
                        }
                    } else {
                        // 5-Level Pedagogical Feedback Card!
                        item {
                            PedagogicalFeedbackCard(
                                eval = arenaState.evaluation,
                                hasNext = safeIndex < exercises.lastIndex,
                                onRetry = {
                                    answerText = ""
                                    onRetry()
                                },
                                onNext = {
                                    answerText = ""
                                    selectedOption = ""
                                    onSelectIndex((safeIndex + 1) % exercises.size)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PedagogicalFeedbackCard(
    eval: PedagogicalEvaluation,
    hasNext: Boolean,
    onRetry: () -> Unit,
    onNext: () -> Unit
) {
    val accent = when (eval.outcome) {
        "CORRECT" -> EmeraldSuccess
        "PARTIAL" -> GoldReward
        else -> AmberHint
    }
    val headline = when (eval.outcome) {
        "CORRECT" -> "Fantastico, Riccardo! (${eval.gradeTen}/10)"
        "PARTIAL" -> "Ci sei quasi! (${eval.gradeTen}/10)"
        else -> "Ottimo tentativo, impariamo insieme! (${eval.gradeTen}/10)"
    }

    GameGlassPanel(accentBorder = accent) {
        Text(headline, style = MaterialTheme.typography.headlineMedium, color = accent)
        Spacer(Modifier.height(8.dp))
        Text(eval.professorFeedback, style = MaterialTheme.typography.bodyLarge, color = StarlightWhite)

        if (eval.whatWasRight.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text("✓ Cosa hai colto bene: ${eval.whatWasRight}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
        }
        if (eval.whatIsMissing.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("➜ Come renderla ancora più forte: ${eval.whatIsMissing}", style = MaterialTheme.typography.bodySmall, color = GoldReward)
        }

        Spacer(Modifier.height(12.dp))
        // 5 Pedagogical Rubric Bars
        RubricBar("Comprensione", eval.comprehensionScore, LuminousCyan)
        RubricBar("Correttezza", eval.correctnessScore, EmeraldSuccess)
        RubricBar("Completezza", eval.completenessScore, ElectricBlue)
        RubricBar("Precisione", eval.precisionScore, MysticViolet)
        RubricBar("Espressione", eval.expressionScore, GoldReward)

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MidnightVoid.copy(alpha = 0.72f))
                .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column {
                Text("Risposta modello per la scuola:", style = MaterialTheme.typography.labelSmall, color = LuminousCyan)
                Spacer(Modifier.height(4.dp))
                Text(eval.modelAnswer, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
            }
        }

        if (eval.outcome != "CORRECT" && eval.retryPrompt.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(eval.retryPrompt, style = MaterialTheme.typography.bodySmall, color = MistBlueText)
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (eval.outcome != "CORRECT") {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("arena_retry_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Replay, null, tint = GoldReward, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Riprova", color = GoldReward)
                }
            }
            GlowActionButton(
                text = if (hasNext) "Prossima Sfida" else "Ricomincia Sfide",
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                startColor = EmeraldSuccess,
                endColor = ElectricBlue,
                modifier = Modifier.weight(1f),
                testTagName = "arena_next_button",
                onClick = onNext
            )
        }
    }
}

@Composable
private fun RubricBar(label: String, score: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MistBlueText,
            modifier = Modifier.width(105.dp)
        )
        LinearProgressIndicator(
            progress = { (score / 5f).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = RoyalIndigoSurface
        )
        Spacer(Modifier.width(8.dp))
        Text("$score/5", style = MaterialTheme.typography.labelSmall, color = StarlightWhite)
    }
}
