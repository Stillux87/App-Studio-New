package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardItem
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MagentaSpark
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline

@Composable
fun FlashcardScreen(
    world: StudyWorld?,
    onFocusCard: (FlashcardItem) -> Unit,
    onRateCard: (String, Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    // Prioritize cards due soonest and lowest mastery box
    val orderedCards = remember(world?.id, world?.flashcards) {
        world?.flashcards
            ?.sortedWith(compareBy<FlashcardItem> { it.masteryBox }.thenBy { it.nextReviewEpochMs })
            .orEmpty()
    }

    var currentIndex by remember(world?.id) { mutableIntStateOf(0) }
    var flipped by remember(world?.id, currentIndex) { mutableStateOf(false) }
    var autoVoiceMode by remember { mutableStateOf(false) }
    var sessionReviewed by remember(world?.id) { mutableIntStateOf(0) }

    val safeIndex = if (orderedCards.isEmpty()) 0 else currentIndex.coerceIn(0, orderedCards.lastIndex)
    val currentCard = orderedCards.getOrNull(safeIndex)

    LaunchedEffect(currentCard?.id) {
        if (currentCard != null) {
            onFocusCard(currentCard)
            if (autoVoiceMode) {
                onSpeakText(currentCard.front)
            }
        }
    }

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "flashcardFlip"
    )
    val density = LocalDensity.current.density

    CosmicBackdrop(primaryGlow = MagentaSpark, accentGlow = ElectricBlue) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Sala delle Flashcard",
                subtitle = world?.title ?: "Ripetizione intelligente 3D",
                accentColor = MagentaSpark,
                onBack = onBack
            )

            if (world == null || orderedCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GameGlassPanel(accentBorder = MagentaSpark.copy(alpha = 0.6f)) {
                        Text(
                            text = "Nessuna flashcard pronta",
                            style = MaterialTheme.typography.headlineSmall,
                            color = StarlightWhite
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Carica le pagine nel Laboratorio: Gemini creerà carte 3D con trucchi di memoria per ricordare tutto senza fatica!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistBlueText
                        )
                        Spacer(Modifier.height(16.dp))
                        GlowActionButton(
                            text = "Vai al Laboratorio",
                            icon = Icons.Default.AddPhotoAlternate,
                            modifier = Modifier.fillMaxWidth(),
                            testTagName = "flashcard_empty_upload_btn",
                            onClick = onOpenUpload
                        )
                    }
                }
            } else {
                val masteredCount = orderedCards.count { it.masteryBox >= 2 }
                val progress = masteredCount.toFloat() / orderedCards.size.coerceAtLeast(1)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Mastery HUD + Voice Mode Toggle
                    GameGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = MagentaSpark.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Carta ${safeIndex + 1} di ${orderedCards.size} · Ripetute: $sessionReviewed",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = LuminousCyan
                                )
                                Text(
                                    text = "Padroneggiate: $masteredCount/${orderedCards.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistBlueText
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Voce", style = MaterialTheme.typography.labelSmall, color = MistBlueText)
                                Spacer(Modifier.width(6.dp))
                                Switch(
                                    checked = autoVoiceMode,
                                    onCheckedChange = { enabled ->
                                        autoVoiceMode = enabled
                                        if (enabled && currentCard != null) {
                                            onSpeakText(if (flipped) currentCard.back else currentCard.front)
                                        }
                                    },
                                    modifier = Modifier.testTag("flashcard_voice_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MidnightVoid,
                                        checkedTrackColor = LuminousCyan
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = EmeraldSuccess,
                            trackColor = RoyalIndigoSurface
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // 3D FLIPPABLE FLASHCARD
                    if (currentCard != null) {
                        val boxBadge = when (currentCard.masteryBox) {
                            0 -> "Nuova / Da rinforzare" to AmberHint
                            1 -> "Ci sei quasi!" to GoldReward
                            2 -> "Quasi padrona" to LuminousCyan
                            else -> "Super padroneggiata!" to EmeraldSuccess
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(315.dp)
                                .graphicsLayer {
                                    rotationY = rotation
                                    cameraDistance = 14f * density
                                }
                                .clip(RoundedCornerShape(28.dp))
                                .background(
                                    if (rotation <= 90f) {
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF1A245A),
                                                Color(0xFF10173B),
                                                Color(0xFF29184F)
                                            )
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF112D48),
                                                Color(0xFF10193C),
                                                Color(0xFF173A3B)
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = 1.8.dp,
                                    color = if (rotation <= 90f) MagentaSpark.copy(alpha = 0.75f) else EmeraldSuccess.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(28.dp)
                                )
                                .clickable {
                                    flipped = !flipped
                                    if (autoVoiceMode) {
                                        onSpeakText(if (flipped) currentCard.back else currentCard.front)
                                    }
                                }
                                .testTag("flashcard_3d_card")
                                .padding(22.dp)
                        ) {
                            if (rotation <= 90f) {
                                // FRONT SIDE
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(boxBadge.second.copy(alpha = 0.2f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = boxBadge.first,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = boxBadge.second
                                            )
                                        }
                                        IconButton(
                                            onClick = { onSpeakText(currentCard.front) },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(RoyalIndigoSurface)
                                                .testTag("flashcard_speak_front_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Ascolta la domanda",
                                                tint = LuminousCyan
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (currentCard.topicTag.isNotBlank()) {
                                            Text(
                                                text = currentCard.topicTag.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MagentaSpark,
                                                letterSpacing = 1.sp
                                            )
                                            Spacer(Modifier.height(8.dp))
                                        }
                                        Text(
                                            text = currentCard.front,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = StarlightWhite,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Flip,
                                            contentDescription = null,
                                            tint = MistBlueText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Tocca la carta per girarla",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MistBlueText
                                        )
                                    }
                                }
                            } else {
                                // BACK SIDE (mirrored 180f so text reads naturally)
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationY = 180f },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "RISPOSTA CHIARA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = { onSpeakText(currentCard.back) },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(RoyalIndigoSurface)
                                                .testTag("flashcard_speak_back_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Ascolta la risposta",
                                                tint = EmeraldSuccess
                                            )
                                        }
                                    }

                                    Text(
                                        text = currentCard.back,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StarlightWhite,
                                        textAlign = TextAlign.Center
                                    )

                                    if (currentCard.memoryHook.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(GoldReward.copy(alpha = 0.14f))
                                                .border(1.dp, GoldReward.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.TipsAndUpdates,
                                                contentDescription = null,
                                                tint = GoldReward,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = currentCard.memoryHook,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StarlightWhite
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.height(4.dp))
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        if (!flipped) {
                            GlowActionButton(
                                text = "Gira la Carta",
                                icon = Icons.Default.Flip,
                                startColor = MagentaSpark,
                                endColor = MysticViolet,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "flashcard_flip_button",
                                onClick = {
                                    flipped = true
                                    if (autoVoiceMode) onSpeakText(currentCard.back)
                                }
                            )
                        } else {
                            Text(
                                text = "Com'è andata? Scegli onestamente per allenare la memoria!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistBlueText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RatingPillButton(
                                    label = "Non lo\nricordavo",
                                    accent = CoralAlert,
                                    testTag = "flashcard_rate_forgot",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onRateCard(currentCard.id, 0)
                                        sessionReviewed++
                                        flipped = false
                                        currentIndex = (safeIndex + 1) % orderedCards.size
                                    }
                                )
                                RatingPillButton(
                                    label = "Ci sono\nquasi",
                                    accent = AmberHint,
                                    testTag = "flashcard_rate_almost",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onRateCard(currentCard.id, 1)
                                        sessionReviewed++
                                        flipped = false
                                        currentIndex = (safeIndex + 1) % orderedCards.size
                                    }
                                )
                                RatingPillButton(
                                    label = "Lo sapevo!\n+15 XP",
                                    accent = EmeraldSuccess,
                                    testTag = "flashcard_rate_knew",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onRateCard(currentCard.id, 2)
                                        sessionReviewed++
                                        flipped = false
                                        currentIndex = (safeIndex + 1) % orderedCards.size
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DeepNightBlue)
                                    .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp))
                                    .clickable {
                                        flipped = false
                                        currentIndex = (safeIndex + 1) % orderedCards.size
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("flashcard_skip_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Refresh, null, tint = LuminousCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Passa alla prossima carta", style = MaterialTheme.typography.labelMedium, color = StarlightWhite)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(110.dp))
                }
            }
        }
    }
}

@Composable
private fun RatingPillButton(
    label: String,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = 0.20f))
            .border(1.5.dp, accent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = StarlightWhite,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
