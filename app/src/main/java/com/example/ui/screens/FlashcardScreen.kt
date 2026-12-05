package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardItem
import com.example.data.model.StudyWorld
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MagentaSpark
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline
import kotlinx.coroutines.launch

/**
 * High-contrast, swipe-left/swipe-right Flashcards screen using HorizontalPager.
 * Rich royal-navy front & deep-emerald back pop vividly against the light paper canvas!
 */
@Composable
fun FlashcardScreen(
    world: StudyWorld?,
    generatingExtra: Boolean = false,
    onFocusCard: (FlashcardItem) -> Unit,
    onRateCard: (String, Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onGenerateMoreFlashcards: (String?) -> Unit = {},
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()

    val allCards = world?.flashcards.orEmpty()
    val topics = remember(allCards) {
        allCards.map { it.topicTag.ifBlank { "Generale" } }.distinct()
    }
    var selectedTopic by remember(world?.id) { mutableStateOf<String?>(null) }
    var treeMode by remember(world?.id) { mutableStateOf(true) }
    val expandedTopics = remember(world?.id) { mutableStateMapOf<String, Boolean>() }
    val filteredCards = remember(allCards, selectedTopic) {
        if (selectedTopic == null) allCards
        else allCards.filter { it.topicTag.equals(selectedTopic, ignoreCase = true) }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { filteredCards.size.coerceAtLeast(1) }
    )
    val flippedStates = remember(world?.id, selectedTopic) { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(selectedTopic) {
        pagerState.scrollToPage(0)
    }

    val safeIndex = pagerState.currentPage.coerceIn(0, (filteredCards.size - 1).coerceAtLeast(0))
    val currentCard = filteredCards.getOrNull(safeIndex)

    LaunchedEffect(currentCard?.id) {
        currentCard?.let(onFocusCard)
    }

    CosmicBackdrop(primaryGlow = MagentaSpark, accentGlow = LuminousCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Flashcard (${allCards.size})",
                subtitle = "Scorri a destra o sinistra · Tocca per girare",
                accentColor = MagentaSpark,
                onBack = onBack
            )

            if (world == null || allCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GameGlassPanel(accentBorder = MagentaSpark.copy(alpha = 0.5f)) {
                        Text("Nessuna flashcard pronta", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                        Spacer(Modifier.height(6.dp))
                        Text("Carica un PDF o le foto del libro per generare tante flashcard su tutti gli argomenti.", color = MistBlueText)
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mode Switcher: Albero Paragrafi (Tree Structure) <-> Scorri Carte (Swipe Deck)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (treeMode) MagentaSpark else RoyalIndigoSurface)
                                .border(1.5.dp, if (treeMode) MagentaSpark else SubtleOutline, RoundedCornerShape(14.dp))
                                .clickable { treeMode = true }
                                .padding(vertical = 10.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.AccountTree, null, tint = if (treeMode) Color.White else StarlightWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Albero Paragrafi", style = MaterialTheme.typography.labelMedium, color = if (treeMode) Color.White else StarlightWhite, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (!treeMode) MagentaSpark else RoyalIndigoSurface)
                                .border(1.5.dp, if (!treeMode) MagentaSpark else SubtleOutline, RoundedCornerShape(14.dp))
                                .clickable { treeMode = false }
                                .padding(vertical = 10.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Style, null, tint = if (!treeMode) Color.White else StarlightWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scorri Carte", style = MaterialTheme.typography.labelMedium, color = if (!treeMode) Color.White else StarlightWhite, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (treeMode) {
                        // TREE-STRUCTURED FLASHCARDS: Root -> Paragraph Branches -> Detailed Cards
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Root Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF6B21A8))))
                                    .padding(14.dp)
                            ) {
                                Column {
                                    Text("ALBERO DELLE FLASHCARD", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD), fontWeight = FontWeight.Bold)
                                    Text(world.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${topics.size} rami/paragrafi · ${allCards.size} flashcard approfondite", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                }
                            }

                            topics.forEachIndexed { branchIdx, topic ->
                                val branchCards = allCards.filter { it.topicTag.ifBlank { "Generale" }.equals(topic, ignoreCase = true) }
                                val isExpanded = expandedTopics[topic] ?: (branchIdx == 0)
                                val masteredInBranch = branchCards.count { it.masteryBox >= 3 }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White)
                                        .border(1.5.dp, MagentaSpark.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedTopics[topic] = !isExpanded },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(MagentaSpark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${branchIdx + 1}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(topic, style = MaterialTheme.typography.titleSmall, color = StarlightWhite, fontWeight = FontWeight.Bold)
                                            Text("${branchCards.size} flashcard · Imparate: $masteredInBranch/${branchCards.size}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "Espandi ramo",
                                            tint = MagentaSpark
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, top = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            branchCards.forEach { card ->
                                                val cardExpanded = flippedStates[card.id] == true
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (cardExpanded) Color(0xFF065F46) else Color(0xFF1E3A8A))
                                                        .clickable { flippedStates[card.id] = !cardExpanded }
                                                        .padding(12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = card.front,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        IconButton(
                                                            onClick = { onSpeakText("${card.front}. ${card.back}") },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, "Ascolta", tint = Color.White, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    AnimatedVisibility(visible = cardExpanded) {
                                                        Column(modifier = Modifier.padding(top = 8.dp)) {
                                                            Text(
                                                                text = card.back,
                                                                fontSize = 15.sp,
                                                                lineHeight = 22.sp,
                                                                color = Color(0xFFECFDF5)
                                                            )
                                                            if (card.memoryHook.isNotBlank()) {
                                                                Spacer(Modifier.height(6.dp))
                                                                Text(
                                                                    text = "Per ricordare: ${card.memoryHook}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = Color(0xFFFEF08A)
                                                                )
                                                            }
                                                            Spacer(Modifier.height(6.dp))
                                                            Text(
                                                                text = "Apri nel mazzo scorribile →",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color(0xFF7DD3FC),
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.clickable {
                                                                    selectedTopic = topic
                                                                    treeMode = false
                                                                    val idxInBranch = branchCards.indexOfFirst { it.id == card.id }.coerceAtLeast(0)
                                                                    scope.launch { pagerState.scrollToPage(idxInBranch) }
                                                                }
                                                            )
                                                        }
                                                    }
                                                    if (!cardExpanded) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Text("Tocca per aprire la risposta approfondita", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                    // Topic filter row
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            TopicChip(
                                label = "Tutte (${allCards.size})",
                                selected = selectedTopic == null,
                                onClick = { selectedTopic = null }
                            )
                        }
                        items(topics) { topic ->
                            val count = allCards.count { it.topicTag.equals(topic, ignoreCase = true) }
                            TopicChip(
                                label = "$topic ($count)",
                                selected = selectedTopic == topic,
                                onClick = { selectedTopic = topic }
                            )
                        }
                    }

                    // Progress bar
                    val masteredCount = filteredCards.count { it.masteryBox >= 3 }
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Carta ${safeIndex + 1} di ${filteredCards.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Imparate bene: $masteredCount/${filteredCards.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ((safeIndex + 1).toFloat() / filteredCards.size.coerceAtLeast(1)).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = MagentaSpark,
                            trackColor = RoyalIndigoSurface
                        )
                    }

                    // Swipeable High-Contrast HorizontalPager Flashcards!
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        pageSpacing = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { pageIdx ->
                        val card = filteredCards.getOrNull(pageIdx) ?: return@HorizontalPager
                        val flipped = flippedStates[card.id] == true

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 290.dp)
                                .clickable { flippedStates[card.id] = !flipped },
                            shape = RoundedCornerShape(26.dp),
                            shadowElevation = 8.dp,
                            color = Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            if (!flipped) {
                                                // Rich high-contrast deep royal indigo front
                                                listOf(Color(0xFF1E3A8A), Color(0xFF312E81))
                                            } else {
                                                // Rich high-contrast deep emerald back
                                                listOf(Color(0xFF065F46), Color(0xFF0F766E))
                                            }
                                        )
                                    )
                                    .border(
                                        width = 2.5.dp,
                                        color = if (!flipped) Color(0xFF60A5FA) else Color(0xFF34D399),
                                        shape = RoundedCornerShape(26.dp)
                                    )
                                    .padding(22.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.16f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (!flipped) "DOMANDA · ${card.topicTag}" else "RISPOSTA",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (!flipped) Color(0xFFBAE6FD) else Color(0xFFA7F3D0),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        IconButton(onClick = {
                                            onSpeakText(if (!flipped) card.front else "${card.back}. ${card.memoryHook}")
                                        }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Ascolta",
                                                tint = Color.White
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(18.dp))

                                    AnimatedContent(targetState = flipped, label = "flashcard_flip_${card.id}") { showBack ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = if (!showBack) card.front else card.back,
                                                fontSize = 20.sp,
                                                lineHeight = 28.sp,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (showBack && card.memoryHook.isNotBlank()) {
                                                Spacer(Modifier.height(16.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color(0x33FDE047))
                                                        .border(1.dp, Color(0x88FDE047), RoundedCornerShape(14.dp))
                                                        .padding(12.dp)
                                                ) {
                                                    Text(
                                                        text = "Per ricordare: ${card.memoryHook}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xFFFEF08A),
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(22.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Flip, null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (!flipped) "Tocca la carta per vedere la risposta · Scorri per cambiare" else "Tocca per tornare alla domanda",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.82f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Rating pills when the active card is flipped
                    currentCard?.let { card ->
                        if (flippedStates[card.id] == true) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = "Quanto la sapevi?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StarlightWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RatingPill(
                                        label = "Da rivedere",
                                        color = CoralAlert,
                                        icon = Icons.Default.Refresh,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            onRateCard(card.id, 0)
                                            if (safeIndex < filteredCards.lastIndex) {
                                                scope.launch { pagerState.animateScrollToPage(safeIndex + 1) }
                                            }
                                        }
                                    )
                                    RatingPill(
                                        label = "Quasi",
                                        color = AmberHint,
                                        icon = Icons.Default.ThumbUp,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            onRateCard(card.id, 1)
                                            if (safeIndex < filteredCards.lastIndex) {
                                                scope.launch { pagerState.animateScrollToPage(safeIndex + 1) }
                                            }
                                        }
                                    )
                                    RatingPill(
                                        label = "La so bene!",
                                        color = EmeraldSuccess,
                                        icon = Icons.Default.CheckCircle,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            onRateCard(card.id, 3)
                                            if (safeIndex < filteredCards.lastIndex) {
                                                scope.launch { pagerState.animateScrollToPage(safeIndex + 1) }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    } // end else (!treeMode)

                    // Generate more flashcards button
                    if (allCards.size < 40) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            OutlinedButton(
                                onClick = { onGenerateMoreFlashcards(selectedTopic) },
                                enabled = !generatingExtra,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (generatingExtra) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GoldReward)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Genero altre 10 flashcard...", color = GoldReward)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, null, tint = GoldReward, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedTopic != null) "Genera altre 10 flashcard su «$selectedTopic»" else "Genera altre 10 flashcard",
                                        color = GoldReward
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MagentaSpark else RoyalIndigoSurface)
            .border(1.dp, if (selected) MagentaSpark else SubtleOutline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else StarlightWhite,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun RatingPill(
    label: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.5.dp, color, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}
