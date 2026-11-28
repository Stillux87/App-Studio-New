package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline
import com.example.viewmodel.MiniCheckUpState

@Composable
fun MiniCheckUpDialog(
    state: MiniCheckUpState,
    isListening: Boolean,
    onSubmitAnswer: (String) -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!state.visible) return
    val context = LocalContext.current
    var answer by remember(state.question) { mutableStateOf("") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceInput { recognized ->
                answer = if (answer.isBlank()) recognized else "$answer $recognized"
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = DeepNightBlue,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, GoldReward.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_professor_avatar),
                        contentDescription = "Mini Check-Up del Professore",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(2.dp, GoldReward, CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mini Check-Up!", style = MaterialTheme.typography.titleMedium, color = GoldReward)
                        Text(
                            text = if (state.preferVoice) "Prova a rispondere a voce!" else "Verifica lampo (+25 XP)",
                            style = MaterialTheme.typography.labelSmall,
                            color = LuminousCyan
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("checkup_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = MistBlueText)
                    }
                }

                Spacer(Modifier.height(14.dp))

                when {
                    state.loading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = GoldReward, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Il Professore prepara una domandina...", color = MistBlueText)
                        }
                    }

                    state.error != null -> {
                        Text(state.error, color = CoralAlert, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(14.dp))
                        GlowActionButton(
                            text = "Chiudi",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDismiss
                        )
                    }

                    state.evaluation != null -> {
                        val eval = state.evaluation
                        val badgeColor = when (eval.outcome) {
                            "CORRECT" -> EmeraldSuccess
                            "PARTIAL" -> GoldReward
                            else -> AmberHint
                        }
                        Text(
                            text = when (eval.outcome) {
                                "CORRECT" -> "Fantastico! Hai capito benissimo!"
                                "PARTIAL" -> "Ci sei quasi! Ottimo ragionamento!"
                                else -> "Bravo che ci hai provato!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = badgeColor
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(eval.professorFeedback, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                        if (eval.modelAnswer.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MidnightVoid.copy(alpha = 0.8f))
                                    .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text("Da ricordare:", style = MaterialTheme.typography.labelSmall, color = LuminousCyan)
                                    Spacer(Modifier.height(3.dp))
                                    Text(eval.modelAnswer, style = MaterialTheme.typography.bodySmall, color = StarlightWhite)
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        GlowActionButton(
                            text = "Continua l'Avventura!",
                            startColor = EmeraldSuccess,
                            endColor = ElectricBlue,
                            modifier = Modifier.fillMaxWidth(),
                            testTagName = "checkup_done_btn",
                            onClick = onDismiss
                        )
                    }

                    else -> {
                        Text(state.question, style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = answer,
                                onValueChange = { answer = it },
                                placeholder = { Text("Scrivi o usa il microfono...", color = MistBlueText) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("checkup_answer_input"),
                                shape = RoundedCornerShape(16.dp),
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldReward,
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
                                    if (isListening) {
                                        onStopVoiceInput()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            onStartVoiceInput { recognized ->
                                                answer = if (answer.isBlank()) recognized else "$answer $recognized"
                                            }
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(if (isListening) CoralAlert else ElectricBlue)
                                    .testTag("checkup_mic_btn")
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = "Rispondi a voce",
                                    tint = StarlightWhite
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        GlowActionButton(
                            text = if (state.evaluating) "Controllo..." else "Invia al Professore",
                            icon = Icons.Default.AutoAwesome,
                            enabled = answer.isNotBlank() && !state.evaluating,
                            startColor = ElectricBlue,
                            endColor = MysticViolet,
                            modifier = Modifier.fillMaxWidth(),
                            testTagName = "checkup_submit_btn",
                            onClick = { onSubmitAnswer(answer) }
                        )
                    }
                }
            }
        }
    }
}
