package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StudySection
import com.example.data.model.StudyWorld
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.DeepNightBlue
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
import com.example.viewmodel.AlternativeExplanationState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BibliotecaScreen(
    world: StudyWorld?,
    altExplanation: AlternativeExplanationState,
    onSectionFocused: (StudySection) -> Unit,
    onMarkSectionStudied: (String) -> Unit,
    onListenSection: (String) -> Unit,
    onRequestSpiegamelo: (StudySection) -> Unit,
    onDismissSpiegamelo: () -> Unit,
    onCheckUnderstanding: (StudySection) -> Unit,
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedIdx by remember(world?.id) { mutableIntStateOf(0) }
    val sections = world?.sections.orEmpty()
    val currentSection = sections.getOrNull(selectedIdx)

    LaunchedEffect(currentSection?.id) {
        if (currentSection != null) {
            onSectionFocused(currentSection)
        }
    }

    CosmicBackdrop(primaryGlow = LuminousCyan, accentGlow = ElectricBlue) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Biblioteca del Sapere",
                subtitle = world?.title ?: "Nessun capitolo caricato",
                accentColor = LuminousCyan,
                onBack = onBack
            )

            if (world == null || sections.isEmpty()) {
                EmptyWorldCard(
                    title = "La Biblioteca aspetta i tuoi libri!",
                    message = "Carica le foto o il PDF del capitolo nel Laboratorio per creare un ripasso illustrato e interattivo.",
                    buttonLabel = "Vai al Laboratorio",
                    onClick = onOpenUpload
                )
            } else {
                // Chapter Selector Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEachIndexed { idx, sec ->
                        val active = idx == selectedIdx
                        val studied = world.studiedSectionIds.contains(sec.id)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(ElectricBlue, MysticViolet))
                                    else Brush.horizontalGradient(listOf(RoyalIndigoSurface, RoyalIndigoSurface))
                                )
                                .border(
                                    1.dp,
                                    if (active) LuminousCyan else if (studied) EmeraldSuccess else SubtleOutline,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { selectedIdx = idx }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("biblioteca_chapter_$idx"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (studied) {
                                Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = "${idx + 1}. ${sec.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StarlightWhite
                            )
                        }
                    }
                }

                if (currentSection != null) {
                    val isStudied = world.studiedSectionIds.contains(currentSection.id)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 115.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!world.illegibleNotes.isNullOrBlank()) {
                            item {
                                GameGlassPanel(accentBorder = AmberHint) {
                                    Text(
                                        text = "Nota di lettura pagine: ${world.illegibleNotes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberHint
                                    )
                                }
                            }
                        }

                        // Hero Chapter Explanation Card with Audio Read-Aloud
                        item {
                            GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.6f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.MenuBook, null, tint = LuminousCyan, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = currentSection.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = StarlightWhite
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onListenSection("${currentSection.title}. ${currentSection.explanation}. Ricorda: ${currentSection.summary}")
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(ElectricBlue)
                                            .testTag("biblioteca_listen_button")
                                    ) {
                                        Icon(Icons.Default.VolumeUp, "Ascolta il capitolo", tint = StarlightWhite)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = currentSection.explanation,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = StarlightWhite
                                )

                                if (currentSection.keywords.isNotEmpty()) {
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = "PAROLE CHIAVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldReward
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        currentSection.keywords.forEach { kw ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(ElectricBlue.copy(alpha = 0.25f))
                                                    .border(1.dp, LuminousCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(kw, style = MaterialTheme.typography.labelMedium, color = LuminousCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Action Bar: SPIEGAMELO & VERIFICA SE HO CAPITO
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlowActionButton(
                                    text = "SPIEGAMELO",
                                    icon = Icons.Default.Psychology,
                                    startColor = MysticViolet,
                                    endColor = ElectricBlue,
                                    modifier = Modifier.weight(1f),
                                    testTagName = "biblioteca_spiegamelo_button",
                                    onClick = { onRequestSpiegamelo(currentSection) }
                                )
                                GlowActionButton(
                                    text = "VERIFICA",
                                    icon = Icons.Default.Quiz,
                                    startColor = AmberHint,
                                    endColor = GoldReward,
                                    modifier = Modifier.weight(1f),
                                    testTagName = "biblioteca_verifica_button",
                                    onClick = { onCheckUnderstanding(currentSection) }
                                )
                            }
                        }

                        // Core Concepts & Definitions
                        if (currentSection.coreConcepts.isNotEmpty() || currentSection.definitions.isNotEmpty()) {
                            item {
                                GameGlassPanel(accentBorder = SubtleOutline) {
                                    if (currentSection.coreConcepts.isNotEmpty()) {
                                        Text("Concetti Fondamentali", style = MaterialTheme.typography.titleMedium, color = LuminousCyan)
                                        Spacer(Modifier.height(8.dp))
                                        currentSection.coreConcepts.forEach { concept ->
                                            Text("✦  $concept", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                            Spacer(Modifier.height(6.dp))
                                        }
                                    }
                                    if (currentSection.definitions.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text("Definizioni Chiare", style = MaterialTheme.typography.titleMedium, color = GoldReward)
                                        Spacer(Modifier.height(8.dp))
                                        currentSection.definitions.forEach { def ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(MidnightVoid.copy(alpha = 0.6f))
                                                    .padding(10.dp)
                                            ) {
                                                Text(def, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Dates, Figures, Cause-Effect & Examples
                        if (currentSection.datesAndFigures.isNotEmpty() || currentSection.causeEffect.isNotEmpty() || currentSection.examples.isNotEmpty()) {
                            item {
                                GameGlassPanel(accentBorder = MysticViolet.copy(alpha = 0.5f)) {
                                    if (currentSection.datesAndFigures.isNotEmpty()) {
                                        Text("Date e Personaggi", style = MaterialTheme.typography.titleMedium, color = GoldReward)
                                        Spacer(Modifier.height(6.dp))
                                        currentSection.datesAndFigures.forEach { df ->
                                            Text("⏳  $df", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                            Spacer(Modifier.height(4.dp))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    if (currentSection.causeEffect.isNotEmpty()) {
                                        Text("Causa → Effetto", style = MaterialTheme.typography.titleMedium, color = LuminousCyan)
                                        Spacer(Modifier.height(6.dp))
                                        currentSection.causeEffect.forEach { ce ->
                                            Text("⚡  $ce", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                            Spacer(Modifier.height(4.dp))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    if (currentSection.examples.isNotEmpty()) {
                                        Text("Esempi dal Libro", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess)
                                        Spacer(Modifier.height(6.dp))
                                        currentSection.examples.forEach { ex ->
                                            Text("💡  $ex", style = MaterialTheme.typography.bodyMedium, color = MistBlueText)
                                            Spacer(Modifier.height(4.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Curiosity & Summary
                        item {
                            GameGlassPanel(accentBorder = GoldReward.copy(alpha = 0.55f)) {
                                if (currentSection.curiosity.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Lightbulb, null, tint = GoldReward, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Lo sapevi che...", style = MaterialTheme.typography.titleMedium, color = GoldReward)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(currentSection.curiosity, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                    Spacer(Modifier.height(12.dp))
                                }
                                Text("Riepilogo Lampo", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess)
                                Spacer(Modifier.height(4.dp))
                                Text(currentSection.summary, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(14.dp))
                                GlowActionButton(
                                    text = if (isStudied) "Capitolo già completato (+XP)!" else "Segna Capitolo Studiato (+25 XP)",
                                    icon = if (isStudied) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                    startColor = if (isStudied) EmeraldSuccess else ElectricBlue,
                                    endColor = if (isStudied) ElectricBlue else EmeraldSuccess,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "mark_section_studied_button",
                                    onClick = { onMarkSectionStudied(currentSection.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // SPIEGAMELO Alternative Explanation Modal
    if (altExplanation.visible) {
        AlertDialog(
            onDismissRequest = onDismissSpiegamelo,
            containerColor = DeepNightBlue,
            titleContentColor = GoldReward,
            textContentColor = StarlightWhite,
            title = {
                Text("Il Professore ti spiega: ${altExplanation.sectionTitle}")
            },
            text = {
                when {
                    altExplanation.loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = LuminousCyan)
                            Spacer(Modifier.width(12.dp))
                            Text("Sto preparando un'analogia super chiara per te, Riccardo...")
                        }
                    }
                    altExplanation.error != null -> {
                        Text(altExplanation.error, color = CoralAlert)
                    }
                    else -> {
                        Text(altExplanation.text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissSpiegamelo) {
                    Text("Ho capito, grazie!", color = LuminousCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun EmptyWorldCard(
    title: String,
    message: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.5f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = StarlightWhite)
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MistBlueText)
            Spacer(Modifier.height(16.dp))
            GlowActionButton(
                text = buttonLabel,
                icon = Icons.Default.AutoAwesome,
                modifier = Modifier.fillMaxWidth(),
                onClick = onClick
            )
        }
    }
}
