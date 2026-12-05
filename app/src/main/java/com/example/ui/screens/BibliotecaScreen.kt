package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.media.SourcePageStore
import com.example.data.model.StudySection
import com.example.data.model.StudyWorld
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.HighlightMint
import com.example.ui.theme.HighlightYellow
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
    onRequestLevelExplanation: (StudySection, String) -> Unit = { sec, _ -> onRequestSpiegamelo(sec) },
    onExplainWord: (word: String, sectionTitle: String) -> Unit = { _, _ -> },
    onDismissSpiegamelo: () -> Unit,
    onCheckUnderstanding: (StudySection) -> Unit,
    onOpenSourcePage: (Int) -> Unit = {},
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sections = world?.sections.orEmpty()
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { sections.size.coerceAtLeast(1) }
    )
    val safeIdx = pagerState.currentPage.coerceIn(0, (sections.size - 1).coerceAtLeast(0))
    val currentSection = sections.getOrNull(safeIdx)

    // Load cropped snippet of the original source page for the active paragraph!
    val primaryPageNum = remember(currentSection?.id, world?.sourcePageCount, safeIdx) {
        currentSection?.sourcePages?.firstOrNull()
            ?: if (world != null && sections.isNotEmpty()) {
                (((safeIdx.toFloat() / sections.size) * world.sourcePageCount.coerceAtLeast(1)).toInt() + 1)
                    .coerceIn(1, world.sourcePageCount.coerceAtLeast(1))
            } else 1
    }
    var pageCropBitmap by remember(world?.id, currentSection?.id) { mutableStateOf<Bitmap?>(null) }
    var activeKeyword by remember(world?.id, currentSection?.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(world?.id, currentSection?.id, primaryPageNum) {
        if (world != null && currentSection != null) {
            val file = SourcePageStore.getPageFile(context, world.id, primaryPageNum)
            pageCropBitmap = if (file != null) {
                SourcePageStore.loadRegionBitmap(file, region = currentSection.focusRegion, maxSampleWidth = 1200)
            } else null
        } else {
            pageCropBitmap = null
        }
    }

    LaunchedEffect(currentSection?.id) {
        if (currentSection != null) {
            onSectionFocused(currentSection)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackdrop(primaryGlow = LuminousCyan, accentGlow = ElectricBlue) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                GameTopBar(
                    title = "Ripasso & Fonti",
                    subtitle = world?.title ?: "Nessun argomento caricato",
                    accentColor = LuminousCyan,
                    onBack = onBack
                )

                if (world == null || sections.isEmpty() || currentSection == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.5f)) {
                            Text("Nessun paragrafo caricato", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                            Spacer(Modifier.height(6.dp))
                            Text("Carica un PDF o delle foto per creare il ripasso fedele al libro con i ritagli originali.", color = MistBlueText)
                            Spacer(Modifier.height(14.dp))
                            GlowActionButton(
                                text = "Carica materiale",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onOpenUpload
                            )
                        }
                    }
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
                            val active = idx == safeIdx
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
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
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
                                    color = if (active) androidx.compose.ui.graphics.Color.White else StarlightWhite,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    // Swipe left/right between paragraphs naturally with finger!
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { pageIdx ->
                        val pageSec = sections.getOrNull(pageIdx) ?: return@HorizontalPager
                        val secPageNum = pageSec.sourcePages.firstOrNull()
                            ?: (((pageIdx.toFloat() / sections.size.coerceAtLeast(1)) * world.sourcePageCount.coerceAtLeast(1)).toInt() + 1)
                                .coerceIn(1, world.sourcePageCount.coerceAtLeast(1))
                        var secCrop by remember(world.id, pageSec.id) { mutableStateOf<Bitmap?>(null) }
                        LaunchedEffect(world.id, pageSec.id, secPageNum) {
                            val f = SourcePageStore.getPageFile(context, world.id, secPageNum)
                            secCrop = if (f != null) {
                                SourcePageStore.loadRegionBitmap(f, region = pageSec.focusRegion, maxSampleWidth = 1200)
                            } else null
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Source Page Visual Crop Card (exact words from the book!)
                            secCrop?.let { crop ->
                                item(key = "source_crop_${pageSec.id}") {
                                    GameGlassPanel(
                                        accentBorder = EmeraldSuccess.copy(alpha = 0.65f),
                                        contentPadding = PaddingValues(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Description, null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "ESTRATTO ORIGINALE · PAG. $secPageNum",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldSuccess,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(EmeraldSuccess.copy(alpha = 0.18f))
                                                    .clickable { onOpenSourcePage(secPageNum) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.ZoomIn, null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Ingrandisci", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Image(
                                            bitmap = crop.asImageBitmap(),
                                            contentDescription = "Estratto pagina $secPageNum",
                                            contentScale = ContentScale.FillWidth,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(175.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(1.dp, SubtleOutline, RoundedCornerShape(12.dp))
                                                .clickable { onOpenSourcePage(secPageNum) }
                                        )
                                    }
                                }
                            }

                            // Definitions & Key Concepts Box
                            if (pageSec.definitions.isNotEmpty()) {
                                item(key = "defs_${pageSec.id}") {
                                    GameGlassPanel(accentBorder = GoldReward.copy(alpha = 0.7f)) {
                                        Text(
                                            text = "DEFINIZIONI CHIAVE DAL TESTO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldReward,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            pageSec.definitions.forEach { def ->
                                                val term = def.substringBefore(":").trim()
                                                val body = def.substringAfter(":", "").trim()
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(MidnightVoid)
                                                        .border(1.dp, GoldReward.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                                        .clickable { activeKeyword = term }
                                                        .padding(10.dp)
                                                ) {
                                                    Column {
                                                        Text(
                                                            text = if (body.isNotBlank()) term else def,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = GoldReward,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (body.isNotBlank()) {
                                                            Spacer(Modifier.height(2.dp))
                                                            Text(body, fontSize = 15.5.sp, lineHeight = 22.sp, color = StarlightWhite)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Main Source-Faithful Summary & Highlighted Explanation Card
                            item(key = "explanation_${pageSec.id}") {
                                GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.6f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${pageIdx + 1}/${sections.size} · ${pageSec.title}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = StarlightWhite,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = {
                                            onListenSection("${pageSec.title}. ${pageSec.explanation}")
                                        }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, "Ascolta paragrafo", tint = LuminousCyan)
                                        }
                                    }
                                    if (pageSec.summary.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ElectricBlue.copy(alpha = 0.12f))
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = "In sintesi: ${pageSec.summary}",
                                                fontSize = 15.sp,
                                                lineHeight = 22.sp,
                                                color = ElectricBlue,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    val highlightedBody = remember(pageSec.id) {
                                        buildHighlightedStudyText(
                                            text = pageSec.explanation,
                                            primaryTerms = pageSec.keywords + pageSec.definitions.map { it.substringBefore(":").trim() },
                                            secondaryTerms = pageSec.datesAndFigures
                                        )
                                    }
                                    Text(
                                        text = highlightedBody,
                                        fontSize = 16.5.sp,
                                        lineHeight = 25.sp,
                                        color = StarlightWhite
                                    )

                                    if (pageSec.coreConcepts.isNotEmpty()) {
                                        Spacer(Modifier.height(14.dp))
                                        Text("PUNTI FONDAMENTALI", style = MaterialTheme.typography.labelSmall, color = LuminousCyan, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(6.dp))
                                        pageSec.coreConcepts.forEach { concept ->
                                            Text(
                                                text = buildHighlightedStudyText(
                                                    text = "• $concept",
                                                    primaryTerms = pageSec.keywords,
                                                    secondaryTerms = pageSec.datesAndFigures
                                                ),
                                                fontSize = 15.5.sp,
                                                lineHeight = 23.sp,
                                                color = StarlightWhite
                                            )
                                            Spacer(Modifier.height(5.dp))
                                        }
                                    }

                                    if (pageSec.datesAndFigures.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text("DATE, NOMI E DATI", style = MaterialTheme.typography.labelSmall, color = GoldReward, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(4.dp))
                                        pageSec.datesAndFigures.forEach { d ->
                                            Text("• $d", fontSize = 15.sp, lineHeight = 22.sp, color = MistBlueText)
                                        }
                                    }
                                }
                            }

                            // Clickable Keywords
                            if (pageSec.keywords.isNotEmpty()) {
                                item(key = "keywords_${pageSec.id}") {
                                    GameGlassPanel(accentBorder = MysticViolet.copy(alpha = 0.6f)) {
                                        Text(
                                            text = "PAROLE CHIAVE (tocca per testo + ritaglio pagina ingrandito)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LuminousCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pageSec.keywords.forEach { kw ->
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(MysticViolet.copy(alpha = 0.14f))
                                                        .border(1.dp, MysticViolet.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                                        .clickable { activeKeyword = kw }
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.ZoomIn, null, tint = MysticViolet, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(kw, style = MaterialTheme.typography.labelMedium, color = StarlightWhite, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3-Level Explanations + Quick Actions
                            item(key = "actions_${pageSec.id}") {
                                GameGlassPanel(accentBorder = MysticViolet.copy(alpha = 0.65f)) {
                                    Text(
                                        text = "🎓 SPIEGAZIONE A 3 LIVELLI DEL PROFESSORE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MysticViolet,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            Triple("🌱 Semplice", "SEMPLICISSIMO", EmeraldSuccess),
                                            Triple("📘 Scuola", "SCOLASTICO", ElectricBlue),
                                            Triple("🔬 A fondo", "APPROFONDITO", MysticViolet)
                                        ).forEach { (label, levelCode, col) ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(col.copy(alpha = 0.14f))
                                                    .border(2.dp, col, RoundedCornerShape(14.dp))
                                                    .clickable { onRequestLevelExplanation(pageSec, levelCode) }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = col,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val firstWord = pageSec.keywords.firstOrNull() ?: pageSec.title
                                                onExplainWord(firstWord, pageSec.title)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, null, tint = GoldReward, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Dizionario", color = GoldReward, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onCheckUnderstanding(pageSec) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Quiz, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Domandina", color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                val isStudied = world.studiedSectionIds.contains(pageSec.id)
                                GlowActionButton(
                                    text = if (isStudied) "Paragrafo studiato ✓" else "Segna paragrafo come studiato",
                                    icon = Icons.Default.CheckCircle,
                                    startColor = if (isStudied) EmeraldSuccess else ElectricBlue,
                                    endColor = if (isStudied) LuminousCyan else MysticViolet,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onMarkSectionStudied(pageSec.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // FULL-SCREEN KEYWORD + ENLARGED PAGE CROP OVERLAY (with exact page + quick prev/next page switch!)
        val kw = activeKeyword
        if (kw != null && currentSection != null && world != null) {
            BackHandler { activeKeyword = null }
            val matchedSection = sections.firstOrNull { sec ->
                sec.id == currentSection.id && (sec.keywords.any { it.equals(kw, ignoreCase = true) } || sec.explanation.contains(kw, ignoreCase = true))
            } ?: sections.firstOrNull { sec ->
                sec.keywords.any { it.equals(kw, ignoreCase = true) } ||
                    sec.definitions.any { it.contains(kw, ignoreCase = true) } ||
                    sec.explanation.contains(kw, ignoreCase = true)
            } ?: currentSection

            val totalSavedPages = remember(world.id) { SourcePageStore.getPageFiles(context, world.id).size }
            val initialKwPage = matchedSection.sourcePages.firstOrNull() ?: primaryPageNum
            var kwPageNum by remember(kw, matchedSection.id) { mutableIntStateOf(initialKwPage) }
            var kwBitmap by remember(world.id, kwPageNum, matchedSection.focusRegion) { mutableStateOf<Bitmap?>(null) }

            LaunchedEffect(world.id, kwPageNum, matchedSection.focusRegion) {
                val f = SourcePageStore.getPageFile(context, world.id, kwPageNum)
                kwBitmap = if (f != null) {
                    val reg = if (kwPageNum == initialKwPage) matchedSection.focusRegion else "FULL"
                    SourcePageStore.loadRegionBitmap(f, region = reg, maxSampleWidth = 1400)
                } else null
            }

            val matchingDefs = matchedSection.definitions.filter { it.contains(kw, ignoreCase = true) }
            val matchingSentences = matchedSection.explanation
                .split(Regex("(?<=[.!?])\\s+"))
                .filter { it.contains(kw, ignoreCase = true) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepNightBlue)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PAROLA CHIAVE · PAG. $kwPageNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = LuminousCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = kw,
                                style = MaterialTheme.typography.headlineSmall,
                                color = GoldReward,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { activeKeyword = null }) {
                            Icon(Icons.Default.Close, "Chiudi", tint = StarlightWhite)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(RoyalIndigoSurface)
                            .border(1.dp, LuminousCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Paragrafo: ${matchedSection.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LuminousCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        if (matchingDefs.isNotEmpty()) {
                            matchingDefs.forEach { d ->
                                Text(d, fontSize = 15.5.sp, lineHeight = 22.sp, color = GoldReward, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                        val excerpt = if (matchingSentences.isNotEmpty()) {
                            matchingSentences.joinToString(" ")
                        } else {
                            matchedSection.explanation
                        }
                        Text(
                            text = buildHighlightedStudyText(excerpt, listOf(kw), matchedSection.datesAndFigures),
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            color = StarlightWhite
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (kwBitmap != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Estratto Pag. $kwPageNum (pizzica per zoom)",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                            if (totalSavedPages > 1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(
                                        enabled = kwPageNum > 1,
                                        onClick = { kwPageNum-- }
                                    ) { Text("← Prec.", color = LuminousCyan) }
                                    TextButton(
                                        enabled = kwPageNum < totalSavedPages,
                                        onClick = { kwPageNum++ }
                                    ) { Text("Succ. →", color = LuminousCyan) }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MidnightVoid)
                                .border(1.5.dp, EmeraldSuccess.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        ) {
                            ZoomableSourceImage(
                                bitmap = kwBitmap!!,
                                contentDescription = "Ritaglio pagina $kwPageNum per $kw",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        GlowActionButton(
                            text = "Apri pagina $kwPageNum intera nelle Fonti",
                            icon = Icons.Default.Description,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                activeKeyword = null
                                onOpenSourcePage(kwPageNum)
                            }
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Ricarica il PDF per visualizzare anche l'immagine ritagliata della pagina originale.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistBlueText
                        )
                    }
                }
            }
        }
    }

    // "Spiega più chiaro" Dialog (source-faithful, no playful metaphors)
    if (altExplanation.visible) {
        AlertDialog(
            onDismissRequest = onDismissSpiegamelo,
            containerColor = DeepNightBlue,
            title = { Text("Spiegazione chiara · ${altExplanation.sectionTitle}", color = GoldReward) },
            text = {
                when {
                    altExplanation.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = LuminousCyan)
                        Spacer(Modifier.width(12.dp))
                        Text("Preparo una spiegazione fedele al testo...", color = StarlightWhite)
                    }
                    altExplanation.error != null -> Text(altExplanation.error, color = MistBlueText)
                    else -> Text(altExplanation.text, fontSize = 15.5.sp, lineHeight = 23.sp, color = StarlightWhite)
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissSpiegamelo) {
                    Text("Ho capito", color = LuminousCyan)
                }
            }
        )
    }
}

private fun buildHighlightedStudyText(
    text: String,
    primaryTerms: List<String>,
    secondaryTerms: List<String>
): AnnotatedString = buildAnnotatedString {
    append(text)
    val cleanPrimary = primaryTerms
        .map { it.trim() }
        .filter { it.length >= 3 }
        .distinctBy { it.lowercase() }
        .sortedByDescending { it.length }

    val cleanSecondary = secondaryTerms
        .map { it.trim() }
        .filter { it.length >= 3 }
        .distinctBy { it.lowercase() }
        .sortedByDescending { it.length }

    for (term in cleanPrimary) {
        var idx = text.indexOf(term, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                style = SpanStyle(
                    background = HighlightYellow,
                    color = StarlightWhite,
                    fontWeight = FontWeight.Bold
                ),
                start = idx,
                end = (idx + term.length).coerceAtMost(text.length)
            )
            idx = text.indexOf(term, startIndex = idx + term.length, ignoreCase = true)
        }
    }

    for (term in cleanSecondary) {
        var idx = text.indexOf(term, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                style = SpanStyle(
                    background = HighlightMint,
                    color = StarlightWhite,
                    fontWeight = FontWeight.SemiBold
                ),
                start = idx,
                end = (idx + term.length).coerceAtMost(text.length)
            )
            idx = text.indexOf(term, startIndex = idx + term.length, ignoreCase = true)
        }
    }
}
