package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActivityAttempt
import com.example.data.model.BadgeCatalog
import com.example.data.model.ReviewScheduleItem
import com.example.data.model.StudyWorld
import com.example.data.model.UserProfile
import com.example.data.model.WorldZone
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.GradeCircleIndicator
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
fun ResultsAndPlanScreen(
    profile: UserProfile,
    worlds: List<StudyWorld>,
    attempts: List<ActivityAttempt>,
    reviews: List<ReviewScheduleItem>,
    initialTab: Int = 0, // 0 = Progressi & Voto, 1 = Piano Ripasso, 2 = Missioni & Badge
    showBackButton: Boolean = false,
    onToggleReview: (ReviewScheduleItem) -> Unit,
    onLaunchZone: (WorldZone) -> Unit,
    onBack: () -> Unit = {}
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    CosmicBackdrop(primaryGlow = EmeraldSuccess, accentGlow = GoldReward) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            if (showBackButton) {
                GameTopBar(
                    title = "Sala dei Risultati",
                    subtitle = "Voto, progressi, piano adattivo e trofei",
                    accentColor = EmeraldSuccess,
                    onBack = onBack
                )
            } else {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Text(
                        text = if (selectedTab == 2) "Missioni & Trofei" else "Sala dei Risultati",
                        style = MaterialTheme.typography.headlineLarge,
                        color = StarlightWhite
                    )
                    Text(
                        text = "${profile.explorerName} · Livello ${profile.level} (${profile.levelTitle})",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldReward
                    )
                }
            }

            // 3-Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightVoid.copy(alpha = 0.78f))
                    .border(1.dp, SubtleOutline, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf("Progressi", "Piano Ripasso", "Missioni")
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(ElectricBlue, MysticViolet))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp)
                            .testTag("results_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) StarlightWhite else MistBlueText,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> ProgressAndGradeTab(profile, worlds, attempts, onLaunchZone)
                    1 -> AdaptivePlanTab(reviews, onToggleReview, onLaunchZone)
                    else -> MissionsAndBadgesTab(profile, worlds, attempts, reviews, onLaunchZone)
                }
                Spacer(Modifier.height(110.dp))
            }
        }
    }
}

@Composable
private fun ProgressAndGradeTab(
    profile: UserProfile,
    worlds: List<StudyWorld>,
    attempts: List<ActivityAttempt>,
    onLaunchZone: (WorldZone) -> Unit
) {
    val hasAttempts = attempts.isNotEmpty()
    val avgGrade = if (hasAttempts) attempts.map { it.gradeTen }.average().toFloat() else 0f
    val isProvisional = attempts.size < 5

    // Overall Grade Hero Card
    GameGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = EmeraldSuccess.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasAttempts) {
                GradeCircleIndicator(
                    grade = avgGrade,
                    label = if (isProvisional) "PROVVISORIO" else "VOTO /10",
                    size = 112.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .clip(CircleShape)
                        .background(RoyalIndigoSurface)
                        .border(2.dp, SubtleOutline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("—", style = MaterialTheme.typography.displayMedium, color = MistBlueText)
                }
            }

            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!hasAttempts) "Inizia le tue sfide!" else if (isProvisional) "Valutazione Provvisoria" else "Valutazione Consolidata",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isProvisional) GoldReward else EmeraldSuccess
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (!hasAttempts) {
                        "Completa esercizi nell'Arena o un'interrogazione nella Torre per calcolare il tuo voto reale su 10."
                    } else {
                        "Calcolato su ${attempts.size} attività valutate da Gemini. " +
                            if (isProvisional) "Ancora ${5 - attempts.size} attività per il voto completo." else "Ottima costanza!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MistBlueText
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniStatPill("Minuti", "${profile.totalStudyMinutes}m", Icons.Default.Timer, LuminousCyan, Modifier.weight(1f))
            MiniStatPill("Serie", "${profile.streakDays}g", Icons.Default.LocalFireDepartment, AmberHint, Modifier.weight(1f))
            MiniStatPill("Mondi", "${worlds.size}", Icons.Default.Star, GoldReward, Modifier.weight(1f))
        }
    }

    // 5-Criteria Pedagogical Radar Breakdown (real averages!)
    if (hasAttempts) {
        val avgComp = attempts.map { it.comprehensionScore }.average().toFloat()
        val avgCorr = attempts.map { it.correctnessScore }.average().toFloat()
        val avgCompl = attempts.map { it.completenessScore }.average().toFloat()
        val avgPrec = attempts.map { it.precisionScore }.average().toFloat()
        val avgExpr = attempts.map { it.expressionScore }.average().toFloat()

        GameGlassPanel(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = LuminousCyan.copy(alpha = 0.5f)
        ) {
            Text("Le 5 abilità del tuo studio", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
            Spacer(Modifier.height(10.dp))
            SkillProgressRow("Comprensione", avgComp, LuminousCyan)
            SkillProgressRow("Correttezza", avgCorr, EmeraldSuccess)
            SkillProgressRow("Completezza", avgCompl, ElectricBlue)
            SkillProgressRow("Precisione", avgPrec, MysticViolet)
            SkillProgressRow("Espressione", avgExpr, GoldReward)
        }
    }

    // Weak Topics / Recurring Errors
    val weakTopics = remember(attempts) {
        attempts
            .mapNotNull { it.weakTopic?.takeIf { t -> t.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
    }

    if (weakTopics.isNotEmpty()) {
        GameGlassPanel(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = AmberHint.copy(alpha = 0.65f)
        ) {
            Text("Concetti da rinforzare", style = MaterialTheme.typography.titleMedium, color = AmberHint)
            Spacer(Modifier.height(6.dp))
            weakTopics.forEach { (topic, count) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("• $topic", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, modifier = Modifier.weight(1f))
                    Text("${count}x", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = AmberHint)
                }
            }
            Spacer(Modifier.height(10.dp))
            GlowActionButton(
                text = "Allenati nell'Arena",
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                startColor = AmberHint,
                endColor = MagentaSpark,
                modifier = Modifier.fillMaxWidth(),
                testTagName = "results_go_arena_btn",
                onClick = { onLaunchZone(WorldZone.ARENA) }
            )
        }
    }

    // Recent Graded Activities
    if (attempts.isNotEmpty()) {
        Text("Attività recenti valutate", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
        attempts.take(6).forEach { att ->
            val color = when (att.outcome) {
                "CORRECT" -> EmeraldSuccess
                "PARTIAL" -> GoldReward
                else -> AmberHint
            }
            GameGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = color.copy(alpha = 0.45f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${att.activityType} · ${att.worldTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${att.gradeTen}/10 · +${att.xpEarned} XP",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = StarlightWhite
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(att.questionText, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (att.feedback.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(att.feedback, style = MaterialTheme.typography.bodySmall, color = MistBlueText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun AdaptivePlanTab(
    reviews: List<ReviewScheduleItem>,
    onToggleReview: (ReviewScheduleItem) -> Unit,
    onLaunchZone: (WorldZone) -> Unit
) {
    GameGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = LuminousCyan.copy(alpha = 0.6f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CalendarToday, null, tint = LuminousCyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Piano di Ripasso Intelligente", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Ogni volta che scopri un concetto difficile, il Professore lo inserisce qui a intervalli ottimali (Oggi, Domani, +3 giorni, +7 giorni).",
            style = MaterialTheme.typography.bodySmall,
            color = MistBlueText
        )
    }

    if (reviews.isEmpty()) {
        GameGlassPanel(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Nessun ripasso in programma ancora!",
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Carica il tuo materiale o fai qualche esercizio nell'Arena: il piano si popolerà automaticamente.",
                style = MaterialTheme.typography.bodySmall,
                color = MistBlueText
            )
        }
    } else {
        val pending = reviews.filter { !it.completed }
        val completed = reviews.filter { it.completed }

        if (pending.isNotEmpty()) {
            Text("Da fare (${pending.size})", style = MaterialTheme.typography.titleMedium, color = GoldReward)
            pending.forEach { item ->
                ReviewTaskCard(item = item, onToggle = { onToggleReview(item) }, onLaunchZone = onLaunchZone)
            }
        }
        if (completed.isNotEmpty()) {
            Text("Completati (${completed.size})", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess)
            completed.take(6).forEach { item ->
                ReviewTaskCard(item = item, onToggle = { onToggleReview(item) }, onLaunchZone = onLaunchZone)
            }
        }
    }
}

@Composable
private fun ReviewTaskCard(
    item: ReviewScheduleItem,
    onToggle: () -> Unit,
    onLaunchZone: (WorldZone) -> Unit
) {
    val targetZone = when (item.recommendedActivity.uppercase()) {
        "BIBLIOTECA" -> WorldZone.BIBLIOTECA
        "ARENA" -> WorldZone.ARENA
        "INTERROGATION", "TORRE" -> WorldZone.TORRE
        else -> WorldZone.FLASHCARD
    }
    GameGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = if (item.completed) EmeraldSuccess.copy(alpha = 0.5f) else GoldReward.copy(alpha = 0.55f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (item.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = "Segna completato",
                tint = if (item.completed) EmeraldSuccess else GoldReward,
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onToggle)
                    .testTag("review_toggle_${item.id}")
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.intervalLabel.uppercase() + " · " + item.worldTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.completed) EmeraldSuccess else LuminousCyan
                )
                Text(
                    text = item.topicTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = StarlightWhite,
                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                )
            }
            if (!item.completed) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElectricBlue.copy(alpha = 0.35f))
                        .border(1.dp, LuminousCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable { onLaunchZone(targetZone) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("review_launch_${item.id}")
                ) {
                    Text(targetZone.shortTitle, style = MaterialTheme.typography.labelSmall, color = StarlightWhite)
                }
            }
        }
    }
}

@Composable
private fun MissionsAndBadgesTab(
    profile: UserProfile,
    worlds: List<StudyWorld>,
    attempts: List<ActivityAttempt>,
    reviews: List<ReviewScheduleItem>,
    onLaunchZone: (WorldZone) -> Unit
) {
    // Explorer Rank Card
    GameGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = GoldReward.copy(alpha = 0.8f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(GoldReward, AmberHint))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.EmojiEvents, null, tint = MidnightVoid, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Livello ${profile.level} · ${profile.levelTitle}", style = MaterialTheme.typography.titleMedium, color = GoldReward)
                Text("${profile.xp} XP totali · Mancano ${200 - profile.xpInCurrentLevel} XP al prossimo livello", style = MaterialTheme.typography.bodySmall, color = MistBlueText)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (profile.xpInCurrentLevel / 200f).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = GoldReward,
                    trackColor = RoyalIndigoSurface
                )
            }
        }
    }

    // Active Daily Missions (computed honestly from real user data)
    Text("Missioni dell'Esploratore", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
    val studiedSectionsCount = worlds.sumOf { it.studiedSectionIds.size }
    val reviewedCardsCount = worlds.sumOf { w -> w.flashcards.count { it.reviewCount > 0 } }
    val doneReviewsCount = reviews.count { it.completed }

    MissionRowCard(
        title = "Crea o arricchisci un Mondo 3D",
        progressText = "${worlds.size.coerceAtMost(1)}/1",
        completed = worlds.isNotEmpty(),
        reward = "+80 XP",
        onGo = { onLaunchZone(WorldZone.LABORATORIO) }
    )
    MissionRowCard(
        title = "Studia un capitolo nella Biblioteca",
        progressText = "${studiedSectionsCount.coerceAtMost(1)}/1",
        completed = studiedSectionsCount >= 1,
        reward = "+25 XP",
        onGo = { onLaunchZone(WorldZone.BIBLIOTECA) }
    )
    MissionRowCard(
        title = "Completa 3 sfide ragionate nell'Arena",
        progressText = "${attempts.count { it.activityType == "EXERCISE" }.coerceAtMost(3)}/3",
        completed = attempts.count { it.activityType == "EXERCISE" } >= 3,
        reward = "+120 XP",
        onGo = { onLaunchZone(WorldZone.ARENA) }
    )
    MissionRowCard(
        title = "Ripeti 3 Flashcard 3D",
        progressText = "${reviewedCardsCount.coerceAtMost(3)}/3",
        completed = reviewedCardsCount >= 3,
        reward = "+45 XP",
        onGo = { onLaunchZone(WorldZone.FLASHCARD) }
    )
    MissionRowCard(
        title = "Completa un ripasso del piano adattivo",
        progressText = "${doneReviewsCount.coerceAtMost(1)}/1",
        completed = doneReviewsCount >= 1,
        reward = "+20 XP",
        onGo = { onLaunchZone(WorldZone.TORRE) }
    )

    Spacer(Modifier.height(4.dp))
    Text(
        text = "Badge Sbloccati (${profile.unlockedBadges.size}/${BadgeCatalog.all.size})",
        style = MaterialTheme.typography.titleMedium,
        color = StarlightWhite
    )

    BadgeCatalog.all.forEach { badge ->
        val unlocked = profile.unlockedBadges.contains(badge.id)
        GameGlassPanel(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = if (unlocked) GoldReward.copy(alpha = 0.75f) else SubtleOutline,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (unlocked) GoldReward.copy(alpha = 0.22f) else RoyalIndigoSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(badge.emoji, fontSize = 22.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (unlocked) GoldReward else MistBlueText
                    )
                    Text(
                        text = badge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unlocked) StarlightWhite else MistBlueText.copy(alpha = 0.65f)
                    )
                }
                if (unlocked) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Sbloccato", tint = EmeraldSuccess)
                }
            }
        }
    }
}

@Composable
private fun MissionRowCard(
    title: String,
    progressText: String,
    completed: Boolean,
    reward: String,
    onGo: () -> Unit
) {
    GameGlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onGo),
        accentBorder = if (completed) EmeraldSuccess.copy(alpha = 0.7f) else ElectricBlue.copy(alpha = 0.5f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = if (completed) EmeraldSuccess else GoldReward,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = StarlightWhite)
                Text("Avanzamento: $progressText · Premio $reward", style = MaterialTheme.typography.bodySmall, color = MistBlueText)
            }
            if (!completed) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = LuminousCyan, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightVoid.copy(alpha = 0.72f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Column {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = StarlightWhite)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistBlueText)
        }
    }
}

@Composable
private fun SkillProgressRow(label: String, avgFive: Float, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MistBlueText, modifier = Modifier.width(110.dp))
        LinearProgressIndicator(
            progress = { (avgFive / 5f).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = RoyalIndigoSurface
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = String.format("%.1f/5", avgFive),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = StarlightWhite
        )
    }
}
