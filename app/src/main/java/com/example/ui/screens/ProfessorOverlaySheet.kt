package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.media.VoiceEngineStatus
import com.example.data.model.ChatMessage
import com.example.data.model.ProfessorContext
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline

@Composable
fun ProfessorOverlaySheet(
    contextInfo: ProfessorContext,
    messages: List<ChatMessage>,
    isSending: Boolean,
    voiceStatus: VoiceEngineStatus,
    isListening: Boolean,
    isSpeaking: Boolean,
    soundLevel: Float,
    partialTranscript: String,
    onSendMessage: (String) -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onStopAudio: () -> Unit,
    onRepeatAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceInput { recognized ->
                if (recognized.isNotBlank()) {
                    onSendMessage(recognized)
                }
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val infinite = rememberInfiniteTransition(label = "profOverlayPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isSpeaking || isListening) 1.12f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking || isListening) 500 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatarScale"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightVoid.copy(alpha = 0.72f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .navigationBarsPadding(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = DeepNightBlue,
                tonalElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.5.dp,
                            color = LuminousCyan.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        )
                ) {
                    // Header with Animated Professor Avatar & Audio Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(RoyalIndigoSurface, MysticViolet.copy(alpha = 0.45f))
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_professor_avatar),
                            contentDescription = "Il Professore",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .scale(pulse)
                                .clip(CircleShape)
                                .border(
                                    2.5.dp,
                                    when {
                                        isListening -> CoralAlert
                                        isSpeaking -> EmeraldSuccess
                                        else -> GoldReward
                                    },
                                    CircleShape
                                )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Il Professore", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                            Text(
                                text = voiceStatus.labelIt,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSpeaking) EmeraldSuccess else LuminousCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Contesto: ${contextInfo.screenName} · ${contextInfo.worldTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldReward,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSpeaking) {
                            IconButton(
                                onClick = onStopAudio,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CoralAlert.copy(alpha = 0.25f))
                                    .testTag("prof_stop_audio_btn")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = "Interrompi audio", tint = CoralAlert)
                            }
                        } else {
                            IconButton(
                                onClick = onRepeatAudio,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MidnightVoid.copy(alpha = 0.55f))
                                    .testTag("prof_repeat_audio_btn")
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = "Ripeti ultima risposta", tint = LuminousCyan)
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("prof_close_sheet_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi Professore", tint = StarlightWhite)
                        }
                    }

                    // Live Voice Waveform Bar when listening
                    if (isListening) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CoralAlert.copy(alpha = 0.16f))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (partialTranscript.isNotBlank()) "🎙 \"$partialTranscript\"" else "🎙 Parla pure, ti ascolto...",
                                style = MaterialTheme.typography.bodySmall,
                                color = StarlightWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(0.4f, 0.8f, 1.0f, 0.7f, 0.5f).forEach { mult ->
                                    val barH = (8 + (soundLevel.coerceIn(0.1f, 1f) * 20f * mult)).dp
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(barH)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(CoralAlert)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Contextual Prompts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val quickPrompts = listOf(
                            "Spiegamelo più semplice",
                            "Fammi un esempio divertente",
                            "Fammi una domanda veloce",
                            "Aiutami a ricordare le date"
                        )
                        quickPrompts.forEachIndexed { idx, prompt ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(RoyalIndigoSurface)
                                    .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isSending) { onSendMessage(prompt) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("prof_quick_prompt_$idx")
                            ) {
                                Text(prompt, style = MaterialTheme.typography.labelSmall, color = LuminousCyan)
                            }
                        }
                    }

                    // Streaming Chat Messages
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (msg.isProfessor) Alignment.Start else Alignment.End
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = if (msg.isProfessor) 4.dp else 18.dp,
                                                bottomEnd = if (msg.isProfessor) 18.dp else 4.dp
                                            )
                                        )
                                        .background(
                                            if (msg.isProfessor) RoyalIndigoSurface
                                            else ElectricBlue.copy(alpha = 0.42f)
                                        )
                                        .border(
                                            1.dp,
                                            if (msg.isProfessor) SubtleOutline else LuminousCyan.copy(alpha = 0.55f),
                                            RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = if (msg.isProfessor) 4.dp else 18.dp,
                                                bottomEnd = if (msg.isProfessor) 18.dp else 4.dp
                                            )
                                        )
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = msg.text.ifBlank { "Sto pensando..." },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StarlightWhite
                                    )
                                }
                            }
                        }
                    }

                    // Voice + Text Composer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isListening) {
                                    onStopVoiceInput()
                                } else {
                                    onStopAudio()
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onStartVoiceInput { recognized ->
                                            if (recognized.isNotBlank()) onSendMessage(recognized)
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
                                .testTag("prof_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Parla con il Professore",
                                tint = StarlightWhite
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Chiedi al Professore...", color = MistBlueText) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("prof_chat_input"),
                            shape = RoundedCornerShape(18.dp),
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LuminousCyan,
                                unfocusedBorderColor = SubtleOutline,
                                focusedTextColor = StarlightWhite,
                                unfocusedTextColor = StarlightWhite,
                                focusedContainerColor = MidnightVoid,
                                unfocusedContainerColor = MidnightVoid.copy(alpha = 0.75f)
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val text = inputText.trim()
                                if (text.isNotBlank() && !isSending) {
                                    inputText = ""
                                    onSendMessage(text)
                                }
                            },
                            enabled = inputText.isNotBlank() && !isSending,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (inputText.isNotBlank() && !isSending) GoldReward else RoyalIndigoSurface)
                                .testTag("prof_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Invia messaggio",
                                tint = if (inputText.isNotBlank() && !isSending) MidnightVoid else MistBlueText
                            )
                        }
                    }
                }
            }
        }
    }
}
