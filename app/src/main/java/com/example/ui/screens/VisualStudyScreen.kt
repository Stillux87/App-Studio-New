package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.media.SourcePageStore
import com.example.data.media.VisualHotspot
import com.example.data.media.VisualPageAnalysis
import com.example.data.media.VisualStudyStore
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
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * AI-Powered "Studio Visivo":
 * - AI automatically detects & crops ONLY the main illustration/diagram from each book page
 *   (or recreates a clean textbook illustration if the page has no figure, or on demand via "Ricrea AI").
 * - Overlays interactive numbered clickable hotspots directly on the image:
 *   tapping ANY part of the image highlights that zone and reveals the schematic concepts & keywords for that part.
 * - Builds a structured "Sunto Schematico" right below the image synchronized with the clickable parts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualStudyScreen(
    world: StudyWorld?,
    busyPage: Int?,
    visualStudyVersion: Int,
    onAnalyzePageWithAi: (pageIndex0Based: Int, forceRecreateImage: Boolean) -> Unit,
    onListenText: (String) -> Unit,
    onOpenFullPageZoom: (Int) -> Unit,
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageFiles = remember(world?.id) {
        if (world == null) emptyList() else SourcePageStore.getPageFiles(context, world.id)
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pageFiles.size.coerceAtLeast(1) }
    )
    var croppingPageNum by remember { mutableStateOf<Int?>(null) }
    var croppingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var manualCropVersion by remember { mutableIntStateOf(0) }

    val pinColors = remember {
        listOf(ElectricBlue, MysticViolet, EmeraldSuccess, CoralAlert, AmberHint)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackdrop(primaryGlow = ElectricBlue, accentGlow = LuminousCyan) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                GameTopBar(
                    title = "Studio Visivo AI",
                    subtitle = if (pageFiles.isNotEmpty()) {
                        "Pagina ${pagerState.currentPage + 1} di ${pageFiles.size} · Tocca l'immagine per esplorare"
                    } else {
                        "Immagini AI, punti cliccabili e sunto schematico"
                    },
                    accentColor = ElectricBlue,
                    onBack = onBack
                )

                if (world == null || pageFiles.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GameGlassPanel(accentBorder = ElectricBlue.copy(alpha = 0.6f)) {
                            Text("Nessuna pagina salvata", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Carica un PDF o delle foto del libro per attivare lo Studio Visivo AI con immagini ritagliate, punti cliccabili e sunto schematico.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistBlueText
                            )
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
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { pageIndex ->
                        val pageNum1Based = pageIndex + 1
                        val file = pageFiles.getOrNull(pageIndex)
                        var fullPageBmp by remember(file?.absolutePath) { mutableStateOf<Bitmap?>(null) }
                        var croppedBmp by remember(world.id, pageNum1Based, visualStudyVersion, manualCropVersion) {
                            mutableStateOf<Bitmap?>(null)
                        }
                        var analysis by remember(world.id, pageNum1Based, visualStudyVersion) {
                            mutableStateOf<VisualPageAnalysis?>(null)
                        }
                        var loadingLocal by remember(file?.absolutePath, visualStudyVersion, manualCropVersion) {
                            mutableStateOf(true)
                        }
                        var selectedHotspotId by remember(world.id, pageNum1Based, visualStudyVersion) {
                            mutableStateOf<String?>(null)
                        }

                        val isAiWorking = busyPage == pageNum1Based

                        LaunchedEffect(file?.absolutePath, visualStudyVersion, manualCropVersion) {
                            if (file != null) {
                                loadingLocal = true
                                val savedAnalysis = VisualStudyStore.loadAnalysis(context, world.id, pageNum1Based)
                                val savedCrop = SourcePageStore.loadVisualCrop(context, world.id, pageNum1Based)
                                analysis = savedAnalysis
                                croppedBmp = savedCrop
                                fullPageBmp = SourcePageStore.loadRegionBitmap(file, region = "FULL", maxSampleWidth = 1200)
                                if (selectedHotspotId == null && savedAnalysis?.hotspots?.isNotEmpty() == true) {
                                    selectedHotspotId = savedAnalysis.hotspots.first().id
                                }
                                loadingLocal = false
                            }
                        }

                        val displayBmp = croppedBmp ?: fullPageBmp
                        val hotspots = analysis?.hotspots.orEmpty()
                        val selectedHotspot: VisualHotspot? = hotspots.firstOrNull { it.id == selectedHotspotId }
                            ?: hotspots.firstOrNull()

                        val matchedSections = remember(world.id, pageNum1Based, pageFiles.size) {
                            val direct = world.sections.filter { it.sourcePages.contains(pageNum1Based) }
                            if (direct.isNotEmpty()) {
                                direct
                            } else if (world.sections.isNotEmpty()) {
                                val estIdx = (((pageIndex.toFloat() / pageFiles.size.coerceAtLeast(1)) * world.sections.size).toInt())
                                    .coerceIn(0, world.sections.lastIndex)
                                listOf(world.sections[estIdx])
                            } else {
                                emptyList()
                            }
                        }
                        val pageKeywords = remember(matchedSections) {
                            matchedSections.flatMap { it.keywords }.distinct()
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. INTERACTIVE AI-CROPPED / AI-RECREATED IMAGE WITH CLICKABLE HOTSPOTS
                            item(key = "visual_img_$pageIndex") {
                                GameGlassPanel(
                                    accentBorder = if (analysis?.isRecreatedByAi == true) MysticViolet else EmeraldSuccess,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when {
                                                    isAiWorking -> "AI AL LAVORO · PAG. $pageNum1Based"
                                                    analysis?.isRecreatedByAi == true -> "IMMAGINE RICREATA AI · PAG. $pageNum1Based"
                                                    croppedBmp != null -> "RITAGLIO AI · PAG. $pageNum1Based"
                                                    else -> "PAGINA $pageNum1Based DI ${pageFiles.size}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (analysis?.isRecreatedByAi == true) MysticViolet else EmeraldSuccess,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = analysis?.illustrationTitle?.takeIf { it.isNotBlank() }
                                                    ?: matchedSections.firstOrNull()?.title
                                                    ?: "Immagine Pagina $pageNum1Based",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = StarlightWhite,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onOpenFullPageZoom(pageNum1Based) }) {
                                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom pagina", tint = ElectricBlue)
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    // Interactive Image Canvas + Clickable Numbered Pins
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MidnightVoid)
                                            .border(1.5.dp, SubtleOutline, RoundedCornerShape(16.dp))
                                    ) {
                                        val bmp = displayBmp
                                        if (loadingLocal && bmp == null) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(230.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(color = ElectricBlue)
                                            }
                                        } else if (bmp != null) {
                                            val imgRatio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                                                .coerceIn(0.65f, 1.95f)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(imgRatio)
                                                    .pointerInput(hotspots) {
                                                        detectTapGestures { offset ->
                                                            if (hotspots.isEmpty() || size.width <= 0 || size.height <= 0) return@detectTapGestures
                                                            val tapX = offset.x / size.width.toFloat()
                                                            val tapY = offset.y / size.height.toFloat()
                                                            // Select the hotspot closest to where the child tapped on the image!
                                                            val nearest = hotspots.minByOrNull { hs ->
                                                                hypot(
                                                                    (hs.xFrac - tapX).toDouble(),
                                                                    (hs.yFrac - tapY).toDouble()
                                                                )
                                                            }
                                                            if (nearest != null) {
                                                                selectedHotspotId = nearest.id
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = analysis?.illustrationTitle ?: "Immagine pagina $pageNum1Based",
                                                    contentScale = ContentScale.FillBounds,
                                                    modifier = Modifier.fillMaxSize()
                                                )

                                                // Render clickable numbered hotspots directly over the image parts!
                                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                                    val boxW = constraints.maxWidth.toFloat()
                                                    val boxH = constraints.maxHeight.toFloat()
                                                    hotspots.forEachIndexed { idx, hs ->
                                                        val isSelected = selectedHotspot?.id == hs.id
                                                        val pinColor = pinColors[idx % pinColors.size]
                                                        val pinSizeDp = if (isSelected) 34.dp else 28.dp
                                                        val px = (hs.xFrac * boxW).roundToInt()
                                                        val py = (hs.yFrac * boxH).roundToInt()

                                                        Box(
                                                            modifier = Modifier
                                                                .offset {
                                                                    val half = (if (isSelected) 17.dp else 14.dp).roundToPx()
                                                                    IntOffset(
                                                                        (px - half).coerceIn(0, (boxW.toInt() - half * 2).coerceAtLeast(0)),
                                                                        (py - half).coerceIn(0, (boxH.toInt() - half * 2).coerceAtLeast(0))
                                                                    )
                                                                }
                                                                .size(pinSizeDp)
                                                                .shadow(if (isSelected) 8.dp else 4.dp, CircleShape)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) pinColor else pinColor.copy(alpha = 0.90f))
                                                                .border(
                                                                    width = if (isSelected) 3.dp else 2.dp,
                                                                    color = Color.White,
                                                                    shape = CircleShape
                                                                )
                                                                .clickable { selectedHotspotId = hs.id },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = "${hs.number}",
                                                                color = Color.White,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = if (isSelected) 15.sp else 13.sp
                                                            )
                                                        }
                                                    }
                                                }

                                                // Active AI processing overlay
                                                if (isAiWorking) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(Color(0xAA0F172A)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(16.dp))
                                                                .background(Color(0xEEFFFFFF))
                                                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                                        ) {
                                                            CircularProgressIndicator(
                                                                color = ElectricBlue,
                                                                strokeWidth = 3.dp,
                                                                modifier = Modifier.size(30.dp)
                                                            )
                                                            Spacer(Modifier.height(10.dp))
                                                            Text(
                                                                text = "L'AI sta ritagliando l'immagine e\ncreando i punti cliccabili...",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = StarlightWhite,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (hotspots.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.TouchApp,
                                                contentDescription = null,
                                                tint = ElectricBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = "Tocca i numeri o una parte dell'immagine per vedere i concetti collegati:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MistBlueText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            hotspots.forEachIndexed { idx, hs ->
                                                val isSel = selectedHotspot?.id == hs.id
                                                val pinColor = pinColors[idx % pinColors.size]
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isSel) pinColor else pinColor.copy(alpha = 0.13f))
                                                        .border(1.dp, pinColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                                        .clickable { selectedHotspotId = hs.id }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${hs.number}. ${hs.partName}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSel) Color.White else pinColor,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    // Action buttons: AI Auto-Crop | AI Recreate | Manual Crop
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        VisualActionPill(
                                            label = "AI Ritaglia",
                                            icon = Icons.Default.AutoAwesome,
                                            bg = ElectricBlue,
                                            enabled = !isAiWorking,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onAnalyzePageWithAi(pageIndex, false) }
                                        )
                                        VisualActionPill(
                                            label = "Ricrea AI",
                                            icon = Icons.Default.Image,
                                            bg = MysticViolet,
                                            enabled = !isAiWorking,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onAnalyzePageWithAi(pageIndex, true) }
                                        )
                                        VisualActionPill(
                                            label = "A mano",
                                            icon = Icons.Default.Crop,
                                            bg = AmberHint,
                                            enabled = !isAiWorking && fullPageBmp != null,
                                            modifier = Modifier.weight(0.85f),
                                            onClick = {
                                                fullPageBmp?.let { full ->
                                                    croppingBitmap = full
                                                    croppingPageNum = pageNum1Based
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // 2. SELECTED IMAGE PART — CONCEPTS TIED TO THAT CLICKED AREA!
                            selectedHotspot?.let { hs ->
                                val hsIdx = hotspots.indexOfFirst { it.id == hs.id }.coerceAtLeast(0)
                                val accent = pinColors[hsIdx % pinColors.size]
                                item(key = "selected_hs_${pageIndex}_${hs.id}") {
                                    GameGlassPanel(accentBorder = accent) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(accent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${hs.number}",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = "CONCETTI DI QUESTA PARTE",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = hs.partName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = StarlightWhite,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            IconButton(onClick = {
                                                val speech = buildString {
                                                    append(hs.partName).append(". ")
                                                    append(hs.conceptSummary).append(" ")
                                                    if (hs.bulletPoints.isNotEmpty()) {
                                                        append(hs.bulletPoints.joinToString(". "))
                                                    }
                                                }
                                                onListenText(speech)
                                            }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Ascolta parte",
                                                    tint = accent
                                                )
                                            }
                                        }

                                        if (hs.conceptSummary.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = hs.conceptSummary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = StarlightWhite
                                            )
                                        }

                                        if (hs.bulletPoints.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(accent.copy(alpha = 0.09f))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                hs.bulletPoints.forEach { bullet ->
                                                    Text(
                                                        text = "• $bullet",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = StarlightWhite,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }

                                        if (hs.keywords.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                hs.keywords.forEach { kw ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(accent.copy(alpha = 0.16f))
                                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = "# $kw",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = accent,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. SCHEMATIC SUMMARY ("SUNTO SCHEMATICO") OF THE PAGE
                            val schematicRows = analysis?.schematicSummary.orEmpty()
                            if (schematicRows.isNotEmpty()) {
                                item(key = "schematic_$pageIndex") {
                                    GameGlassPanel(accentBorder = GoldReward) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "📋 SUNTO SCHEMATICO · PAG. $pageNum1Based",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = GoldReward,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(onClick = {
                                                val allText = schematicRows.joinToString(". ") { "${it.label}: ${it.detail}" }
                                                onListenText(allText)
                                            }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Ascolta sunto",
                                                    tint = GoldReward
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            schematicRows.forEach { row ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(MidnightVoid.copy(alpha = 0.72f))
                                                        .border(1.dp, GoldReward.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                                        .padding(10.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(GoldReward.copy(alpha = 0.18f))
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = row.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = GoldReward,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = row.detail,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = StarlightWhite,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (matchedSections.isNotEmpty()) {
                                // Fallback summary while AI hasn't finished yet
                                item(key = "fallback_summary_$pageIndex") {
                                    val sec = matchedSections.first()
                                    GameGlassPanel(accentBorder = ElectricBlue.copy(alpha = 0.7f)) {
                                        Text(
                                            text = "📘 ${sec.title}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = StarlightWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = sec.summary.ifBlank { sec.explanation },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MistBlueText
                                        )
                                    }
                                }
                            }

                            // 4. ALL PAGE KEYWORDS
                            if (pageKeywords.isNotEmpty()) {
                                item(key = "visual_kw_$pageIndex") {
                                    GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.7f)) {
                                        Text(
                                            text = "🔑 PAROLE CHIAVE DELLA PAGINA",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LuminousCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pageKeywords.forEach { kw ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(ElectricBlue.copy(alpha = 0.14f))
                                                        .border(1.dp, ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                                        .clickable { onListenText(kw) }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = kw,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = ElectricBlue,
                                                        fontWeight = FontWeight.Bold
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
            }
        }

        // Optional Manual Crop Fine-Tuning Overlay
        val activeCropPage = croppingPageNum
        val activeCropBmp = croppingBitmap
        if (world != null && activeCropPage != null && activeCropBmp != null) {
            InteractivePageCropOverlay(
                pageNumber = activeCropPage,
                bitmap = activeCropBmp,
                onCancel = {
                    croppingPageNum = null
                    croppingBitmap = null
                },
                onConfirmCrop = { l, t, r, b ->
                    scope.launch {
                        SourcePageStore.saveVisualCrop(
                            context = context,
                            worldId = world.id,
                            pageNumber1Based = activeCropPage,
                            sourceBitmap = activeCropBmp,
                            leftFrac = l,
                            topFrac = t,
                            rightFrac = r,
                            bottomFrac = b
                        )
                        manualCropVersion++
                        croppingPageNum = null
                        croppingBitmap = null
                    }
                }
            )
        }
    }
}

@Composable
private fun VisualActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private enum class CropDragHandle {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, MOVE
}

@Composable
private fun InteractivePageCropOverlay(
    pageNumber: Int,
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onConfirmCrop: (leftFrac: Float, topFrac: Float, rightFrac: Float, bottomFrac: Float) -> Unit
) {
    BackHandler(onBack = onCancel)

    var left by remember { mutableFloatStateOf(0.08f) }
    var top by remember { mutableFloatStateOf(0.12f) }
    var right by remember { mutableFloatStateOf(0.92f) }
    var bottom by remember { mutableFloatStateOf(0.72f) }
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    var activeHandle by remember { mutableStateOf(CropDragHandle.NONE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNightBlue)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ritaglia a mano · Pagina $pageNumber",
                    style = MaterialTheme.typography.titleMedium,
                    color = StarlightWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Trascina gli angoli o il riquadro per scegliere la figura.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistBlueText
                )
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = "Annulla", tint = StarlightWhite)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { left = 0.05f; top = 0.04f; right = 0.95f; bottom = 0.48f },
                modifier = Modifier.weight(1f)
            ) { Text("Alto", fontSize = 12.sp, color = ElectricBlue) }
            OutlinedButton(
                onClick = { left = 0.05f; top = 0.24f; right = 0.95f; bottom = 0.76f },
                modifier = Modifier.weight(1f)
            ) { Text("Centro", fontSize = 12.sp, color = ElectricBlue) }
            OutlinedButton(
                onClick = { left = 0.05f; top = 0.50f; right = 0.95f; bottom = 0.96f },
                modifier = Modifier.weight(1f)
            ) { Text("Basso", fontSize = 12.sp, color = ElectricBlue) }
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val ratio = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 1.8f)
            Box(
                modifier = Modifier
                    .aspectRatio(ratio)
                    .clip(RoundedCornerShape(14.dp))
                    .onSizeChanged { boxSize = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val w = boxSize.width.coerceAtLeast(1).toFloat()
                                val h = boxSize.height.coerceAtLeast(1).toFloat()
                                val nx = offset.x / w
                                val ny = offset.y / h
                                val hitRadius = 0.12f
                                activeHandle = when {
                                    abs(nx - left) < hitRadius && abs(ny - top) < hitRadius -> CropDragHandle.TOP_LEFT
                                    abs(nx - right) < hitRadius && abs(ny - top) < hitRadius -> CropDragHandle.TOP_RIGHT
                                    abs(nx - left) < hitRadius && abs(ny - bottom) < hitRadius -> CropDragHandle.BOTTOM_LEFT
                                    abs(nx - right) < hitRadius && abs(ny - bottom) < hitRadius -> CropDragHandle.BOTTOM_RIGHT
                                    nx in left..right && ny in top..bottom -> CropDragHandle.MOVE
                                    else -> CropDragHandle.NONE
                                }
                            },
                            onDragEnd = { activeHandle = CropDragHandle.NONE },
                            onDragCancel = { activeHandle = CropDragHandle.NONE },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val w = boxSize.width.coerceAtLeast(1).toFloat()
                                val h = boxSize.height.coerceAtLeast(1).toFloat()
                                val dx = dragAmount.x / w
                                val dy = dragAmount.y / h
                                val minSpan = 0.14f
                                when (activeHandle) {
                                    CropDragHandle.TOP_LEFT -> {
                                        left = (left + dx).coerceIn(0f, right - minSpan)
                                        top = (top + dy).coerceIn(0f, bottom - minSpan)
                                    }
                                    CropDragHandle.TOP_RIGHT -> {
                                        right = (right + dx).coerceIn(left + minSpan, 1f)
                                        top = (top + dy).coerceIn(0f, bottom - minSpan)
                                    }
                                    CropDragHandle.BOTTOM_LEFT -> {
                                        left = (left + dx).coerceIn(0f, right - minSpan)
                                        bottom = (bottom + dy).coerceIn(top + minSpan, 1f)
                                    }
                                    CropDragHandle.BOTTOM_RIGHT -> {
                                        right = (right + dx).coerceIn(left + minSpan, 1f)
                                        bottom = (bottom + dy).coerceIn(top + minSpan, 1f)
                                    }
                                    CropDragHandle.MOVE -> {
                                        val spanX = right - left
                                        val spanY = bottom - top
                                        val newL = (left + dx).coerceIn(0f, 1f - spanX)
                                        val newT = (top + dy).coerceIn(0f, 1f - spanY)
                                        left = newL
                                        right = newL + spanX
                                        top = newT
                                        bottom = newT + spanY
                                    }
                                    CropDragHandle.NONE -> Unit
                                }
                            }
                        )
                    }
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Pagina da ritagliare",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val lPx = left * w
                    val tPx = top * h
                    val rPx = right * w
                    val bPx = bottom * h
                    val shade = Color(0x99000000)

                    drawRect(shade, Offset(0f, 0f), Size(w, tPx))
                    drawRect(shade, Offset(0f, bPx), Size(w, h - bPx))
                    drawRect(shade, Offset(0f, tPx), Size(lPx, bPx - tPx))
                    drawRect(shade, Offset(rPx, tPx), Size(w - rPx, bPx - tPx))

                    drawRect(
                        color = EmeraldSuccess,
                        topLeft = Offset(lPx, tPx),
                        size = Size(rPx - lPx, bPx - tPx),
                        style = Stroke(width = 6f)
                    )

                    val handleR = 16f
                    listOf(
                        Offset(lPx, tPx),
                        Offset(rPx, tPx),
                        Offset(lPx, bPx),
                        Offset(rPx, bPx)
                    ).forEach { corner ->
                        drawCircle(Color.White, radius = handleR + 3f, center = corner)
                        drawCircle(ElectricBlue, radius = handleR, center = corner)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Annulla", color = MistBlueText)
            }
            GlowActionButton(
                text = "Salva ritaglio",
                icon = Icons.Default.Check,
                modifier = Modifier.weight(1.4f),
                onClick = { onConfirmCrop(left, top, right, bottom) }
            )
        }
    }
}
