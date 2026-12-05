package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.media.DidacticMemoryStore
import com.example.data.media.MasteryLevel
import com.example.data.media.TopicMemoryRecord
import com.example.data.model.ActivityAttempt
import com.example.data.model.ReviewScheduleItem
import com.example.data.model.StudyWorld
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline

@Composable
fun ParentAreaScreen(
    profile: UserProfile,
    worlds: List<StudyWorld>,
    attempts: List<ActivityAttempt>,
    reviews: List<ReviewScheduleItem>,
    didacticMemory: List<TopicMemoryRecord> = emptyList(),
    userEmail: String?,
    onSaveSettings: (explorerName: String, checkUpMinutes: Int, highQuality3d: Boolean, voiceEnabled: Boolean) -> Unit,
    onSelectWorld: (String) -> Unit,
    onDeleteWorld: (String) -> Unit,
    onOpenUpload: () -> Unit,
    onClearAllMemory: () -> Unit,
    onSignOut: () -> Unit
) {
    // Lightweight adult math gate so Riccardo doesn't accidentally wipe memory
    var unlocked by remember { mutableStateOf(false) }
    var gateAnswer by remember { mutableStateOf("") }
    var gateError by remember { mutableStateOf<String?>(null) }

    var explorerName by remember(profile.explorerName) { mutableStateOf(profile.explorerName) }
    var checkUpInterval by remember(profile.checkUpIntervalMinutes) { mutableIntStateOf(profile.checkUpIntervalMinutes) }
    var highQuality3d by remember(profile.highQuality3d) { mutableStateOf(profile.highQuality3d) }
    var voiceEnabled by remember(profile.voiceEnabled) { mutableStateOf(profile.voiceEnabled) }
    var showResetDialog by remember { mutableStateOf(false) }

    CosmicBackdrop(primaryGlow = ElectricBlue, accentGlow = MysticViolet) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Area Genitore", style = MaterialTheme.typography.headlineLarge, color = StarlightWhite)
                    Text(
                        text = userEmail ?: "Account Google sincronizzato",
                        style = MaterialTheme.typography.labelMedium,
                        color = MistBlueText
                    )
                }
            }

            if (!unlocked) {
                GameGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = GoldReward.copy(alpha = 0.65f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, null, tint = GoldReward)
                        Spacer(Modifier.width(8.dp))
                        Text("Accesso Genitore", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Per proteggere materiali e impostazioni, risolvi questo semplice calcolo: quanto fa 14 + 9?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistBlueText
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = gateAnswer,
                        onValueChange = {
                            gateAnswer = it
                            gateError = null
                        },
                        label = { Text("Risposta (es. 23)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parent_gate_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldReward,
                            unfocusedBorderColor = SubtleOutline,
                            focusedTextColor = StarlightWhite,
                            unfocusedTextColor = StarlightWhite
                        )
                    )
                    if (gateError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(gateError!!, color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(12.dp))
                    GlowActionButton(
                        text = "Sblocca Area Genitore",
                        startColor = ElectricBlue,
                        endColor = MysticViolet,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "parent_gate_unlock_btn",
                        onClick = {
                            if (gateAnswer.trim() == "23") {
                                unlocked = true
                            } else {
                                gateError = "Risposta non corretta. Riprova!"
                            }
                        }
                    )
                }
            } else {
                // 1. Summary Overview for Parents
                val avgGrade = if (attempts.isNotEmpty()) String.format("%.1f/10", attempts.map { it.gradeTen }.average()) else "—"
                val pendingReviews = reviews.count { !it.completed }

                GameGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = EmeraldSuccess.copy(alpha = 0.7f)
                ) {
                    Text("📊 Riepilogo Settimanale", style = MaterialTheme.typography.titleLarge, color = EmeraldSuccess)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "• Tempo totale di studio: ${profile.totalStudyMinutes} minuti (🔥 ${profile.streakDays.coerceAtLeast(1)} giorni di fila)\n" +
                            "• Argomenti caricati: ${worlds.size} · Attività valutate: ${attempts.size}\n" +
                            "• Media voti: $avgGrade · Ripassi consigliati: $pendingReviews",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StarlightWhite
                    )
                }

                // 1B. Didactic Memory Breakdown (5 Mastery Levels + Concrete Parent Tips!)
                val dueTopics = remember(didacticMemory) { DidacticMemoryStore.getDueForReview(didacticMemory) }
                GameGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = MysticViolet.copy(alpha = 0.7f)
                ) {
                    Text("🧠 Memoria Didattica del Professore", style = MaterialTheme.typography.titleLarge, color = MysticViolet)
                    Spacer(Modifier.height(6.dp))
                    if (didacticMemory.isEmpty()) {
                        Text(
                            text = "Appena ${profile.explorerName} completerà i primi quiz o interrogazioni, qui vedrai i 5 livelli di padronanza, gli errori ricorrenti e consigli pratici su cosa ripassare insieme.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistBlueText
                        )
                    } else {
                        val countsByLevel = MasteryLevel.entries.associateWith { lvl ->
                            didacticMemory.count { it.masteryLevel == lvl }
                        }
                        Text(
                            text = MasteryLevel.entries.joinToString("  ·  ") { lvl ->
                                "${lvl.emoji} ${lvl.labelIt}: ${countsByLevel[lvl] ?: 0}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StarlightWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(10.dp))
                        val focusRecords = dueTopics.take(4).ifEmpty { didacticMemory.take(4) }
                        Text(
                            text = "💡 Consigli pratici su cosa ripassare insieme (senza pressione):",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldReward,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        focusRecords.forEach { rec ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(RoyalIndigoSurface)
                                    .border(1.5.dp, SubtleOutline, RoundedCornerShape(14.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "${rec.masteryLevel.emoji} ${rec.topicTitle} (${rec.subject}) · ${rec.masteryLevel.labelIt}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StarlightWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ultimo voto: ${rec.lastGradeTen}/10 · Tentativi: ${rec.attemptsCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistBlueText
                                )
                                rec.recurringErrors.lastOrNull()?.let { err ->
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "Punto da rivedere insieme: $err",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberHint,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Materials & Worlds Manager
                GameGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = LuminousCyan.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Materiali e Mondi (${worlds.size})", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        TextButton(
                            onClick = onOpenUpload,
                            modifier = Modifier.testTag("parent_upload_btn")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, null, tint = LuminousCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Carica", color = LuminousCyan)
                        }
                    }

                    if (worlds.isEmpty()) {
                        Text("Nessun materiale caricato. Usa 'Carica' per fotografare o caricare un PDF.", style = MaterialTheme.typography.bodySmall, color = MistBlueText)
                    } else {
                        worlds.forEach { w ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MidnightVoid.copy(alpha = 0.65f))
                                    .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp))
                                    .clickable { onSelectWorld(w.id) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.title, style = MaterialTheme.typography.titleSmall, color = StarlightWhite)
                                    Text(
                                        text = "${w.subject} · ${w.sourcePageCount} pag. · Padronanza ${w.masteryPercent}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistBlueText
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteWorld(w.id) },
                                    modifier = Modifier.testTag("parent_delete_world_${w.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Elimina percorso", tint = CoralAlert)
                                }
                            }
                        }
                    }
                }

                // 3. Preferences & Controls
                GameGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = MysticViolet.copy(alpha = 0.55f)
                ) {
                    Text("Personalizzazione e Controlli", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = explorerName,
                        onValueChange = { explorerName = it },
                        label = { Text("Nome del bambino") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parent_explorer_name_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuminousCyan,
                            unfocusedBorderColor = SubtleOutline,
                            focusedTextColor = StarlightWhite,
                            unfocusedTextColor = StarlightWhite
                        )
                    )

                    Spacer(Modifier.height(14.dp))
                    Text("Frequenza Mini Check-Up automatici", style = MaterialTheme.typography.labelLarge, color = MistBlueText)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "Off", 5 to "5 min", 10 to "10 min", 20 to "20 min").forEach { (mins, label) ->
                            val selected = checkUpInterval == mins
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) ElectricBlue else RoyalIndigoSurface)
                                    .border(1.dp, if (selected) LuminousCyan else SubtleOutline, RoundedCornerShape(12.dp))
                                    .clickable { checkUpInterval = mins }
                                    .padding(vertical = 10.dp)
                                    .testTag("parent_checkup_$mins"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = StarlightWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Qualità Grafica 3D Alta", style = MaterialTheme.typography.titleSmall, color = StarlightWhite)
                            Text("Particelle e dettagli extra nel Mondo 3D", style = MaterialTheme.typography.bodySmall, color = MistBlueText)
                        }
                        Switch(
                            checked = highQuality3d,
                            onCheckedChange = { highQuality3d = it },
                            modifier = Modifier.testTag("parent_3d_quality_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightVoid, checkedTrackColor = LuminousCyan)
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voce del Professore automatica", style = MaterialTheme.typography.titleSmall, color = StarlightWhite)
                            Text("Legge ad alta voce risposte e feedback", style = MaterialTheme.typography.bodySmall, color = MistBlueText)
                        }
                        Switch(
                            checked = voiceEnabled,
                            onCheckedChange = { voiceEnabled = it },
                            modifier = Modifier.testTag("parent_voice_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightVoid, checkedTrackColor = EmeraldSuccess)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    GlowActionButton(
                        text = "Salva Impostazioni",
                        icon = Icons.Default.Save,
                        startColor = EmeraldSuccess,
                        endColor = ElectricBlue,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "parent_save_settings_btn",
                        onClick = {
                            onSaveSettings(
                                explorerName.trim().ifBlank { "Riccardo" },
                                checkUpInterval,
                                highQuality3d,
                                voiceEnabled
                            )
                        }
                    )
                }

                // 4. Danger Zone & Account
                GameGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = CoralAlert.copy(alpha = 0.5f)
                ) {
                    Text("Account e Memoria", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("parent_reset_memory_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert)
                    ) {
                        Icon(Icons.Default.DeleteForever, null, tint = CoralAlert)
                        Spacer(Modifier.width(8.dp))
                        Text("Azzera tutta la memoria e i progressi", color = CoralAlert)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("parent_sign_out_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, tint = AmberHint)
                        Spacer(Modifier.width(8.dp))
                        Text("Esci dall'Account Google", color = AmberHint)
                    }
                }
            }

            Spacer(Modifier.height(110.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = DeepNightBlue,
            titleContentColor = StarlightWhite,
            textContentColor = MistBlueText,
            title = { Text("Azzerare tutti i dati?") },
            text = {
                Text("Questa azione eliminerà tutti i mondi caricati, i risultati, le flashcard, il piano di ripasso e gli XP dal tuo account cloud. Continuare?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onClearAllMemory()
                    },
                    modifier = Modifier.testTag("parent_confirm_reset_btn")
                ) {
                    Text("Sì, azzera tutto", color = CoralAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Annulla", color = LuminousCyan)
                }
            }
        )
    }
}
