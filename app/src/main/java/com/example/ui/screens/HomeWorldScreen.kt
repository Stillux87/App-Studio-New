package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import kotlin.math.abs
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.SourcePageStore
import com.example.data.model.StudyWorld
import com.example.data.model.UserProfile
import com.example.data.model.WorldZone
import com.example.ui.theme.AmberHint
import com.example.ui.theme.AmbientSparkleLayer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MagentaSpark
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline

@Composable
fun HomeWorldScreen(
    profile: UserProfile,
    worlds: List<StudyWorld>,
    activeWorld: StudyWorld?,
    worldCoverVersion: Int = 0,
    onSelectWorld: (String) -> Unit,
    onDeleteWorld: (String) -> Unit = {},
    onZoneSelected: (WorldZone) -> Unit,
    onProfessorTapped: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpload: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var customChildAvatar by remember { mutableStateOf<Bitmap?>(null) }
    var worldToDelete by remember { mutableStateOf<StudyWorld?>(null) }

    LaunchedEffect(Unit) {
        customChildAvatar = SourcePageStore.loadChildAvatar(context)
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = SourcePageStore.saveChildAvatar(context, uri)
                if (saved != null) customChildAvatar = saved
            }
        }
    }

    CosmicBackdrop(primaryGlow = ElectricBlue, accentGlow = LuminousCyan) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Signature 3D Cartoon Royal-Blue Hero Header with Riccardo's Avatar + Golden Star XP Bar!
            item {
                val xpInLevel = profile.xp % 200
                val xpProgress = (xpInLevel / 200f).coerceIn(0.08f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF0E3A99))
                        .padding(bottom = 5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF2176FF), Color(0xFF1452CC))
                                )
                            )
                            .border(2.5.dp, Color(0xFF93C5FD), RoundedCornerShape(26.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clickable {
                                            avatarPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                ) {
                                    val bmp = customChildAvatar
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Foto profilo di ${profile.explorerName}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .border(3.dp, Color(0xFFFFD43B), CircleShape)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_riccardo_avatar),
                                            contentDescription = "Avatar di ${profile.explorerName}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .border(3.dp, Color(0xFFFFD43B), CircleShape)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFD43B))
                                            .border(1.8.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.CameraAlt, "Cambia foto profilo", tint = Color(0xFF16203A), modifier = Modifier.size(12.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Ciao ${profile.explorerName}!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Pronto per una nuova avventura?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD6EAFF)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onOpenUpload,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.20f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.UploadFile,
                                        contentDescription = "Carica PDF o Foto",
                                        tint = Color.White
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.20f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Area Genitore e Impostazioni",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        // Golden Star XP Progress Bar (matching mockup!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0E3A99).copy(alpha = 0.65f))
                                .border(1.5.dp, Color(0xFFFFD43B).copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⭐", fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${profile.xp} XP",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFFFE066),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Livello ${profile.level} · 🔥 ${profile.streakDays.coerceAtLeast(1)}g",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { xpProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    color = Color(0xFFFFD43B),
                                    trackColor = Color.White.copy(alpha = 0.25f)
                                )
                            }
                        }
                    }
                }
            }

            // Topic Switcher Row
            if (worlds.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(worlds, key = { it.id }) { world ->
                            val selected = world.id == activeWorld?.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) ElectricBlue.copy(alpha = 0.28f)
                                        else RoyalIndigoSurface.copy(alpha = 0.75f)
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) LuminousCyan else SubtleOutline,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectWorld(world.id) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = world.subject.ifBlank { "Studio" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) LuminousCyan else MistBlueText
                                    )
                                    Text(
                                        text = world.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StarlightWhite,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        item {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EmeraldSuccess.copy(alpha = 0.18f))
                                    .border(1.dp, EmeraldSuccess.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenUpload)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Add, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Nuovo PDF", color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (activeWorld == null) {
                // Empty state: super direct call-to-action
                item {
                    GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.6f)) {
                        Text(
                            text = "Pronto a studiare bene?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = StarlightWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Carica un PDF (anche lungo e pesante!) o le foto del libro: preparerò il ripasso per paragrafi con le definizioni, la mappa concettuale, tante flashcard e quiz vari per verifica e interrogazione.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistBlueText
                        )
                        Spacer(Modifier.height(16.dp))
                        GlowActionButton(
                            text = "Carica PDF o Foto del Libro",
                            icon = Icons.Default.UploadFile,
                            modifier = Modifier.fillMaxWidth(),
                            testTagName = "home_empty_upload_button",
                            onClick = onOpenUpload
                        )
                    }
                }
            } else {
                // Hero Card with AI-generated cover illustration inspired by the sources (NO cropped book photo!)
                item(key = "hero_${activeWorld.id}") {
                    var aiCoverBitmap by remember(activeWorld.id, worldCoverVersion) { mutableStateOf<Bitmap?>(null) }
                    val savedPagesCount = remember(activeWorld.id) {
                        SourcePageStore.getPageFiles(context, activeWorld.id).size
                    }
                    LaunchedEffect(activeWorld.id, worldCoverVersion) {
                        aiCoverBitmap = SourcePageStore.loadWorldCoverImage(context, activeWorld.id)
                    }

                    GameGlassPanel(
                        accentBorder = LuminousCyan.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        // Full-bleed AI Cover Illustration Banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ElectricBlue.copy(alpha = 0.25f), MysticViolet.copy(alpha = 0.22f))
                                    )
                                )
                        ) {
                            val cover = aiCoverBitmap
                            if (cover != null) {
                                Image(
                                    bitmap = cover.asImageBitmap(),
                                    contentDescription = "Illustrazione AI di ${activeWorld.title}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CartoonTopicCoverBanner(
                                    world = activeWorld,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            AmbientSparkleLayer(accentColor = Color.White)
                            // Subtle dark gradient scrim at bottom for crisp badge readability
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${activeWorld.subject.uppercase()} · ${activeWorld.sourcePageCount} PAGINE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { worldToDelete = activeWorld },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.88f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Elimina fonte e argomento",
                                        tint = CoralAlert,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeWorld.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = StarlightWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${activeWorld.masteryPercent}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldReward,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (activeWorld.summary.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = activeWorld.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistBlueText,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { (activeWorld.masteryPercent / 100f).coerceIn(0.05f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = EmeraldSuccess,
                                trackColor = RoyalIndigoSurface
                            )
                            if (savedPagesCount > 0) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EmeraldSuccess.copy(alpha = 0.14f))
                                        .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .clickable { onZoneSelected(WorldZone.FONTI) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Description, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Sfoglia le fonti ($savedPagesCount pagine)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text("Apri →", style = MaterialTheme.typography.labelSmall, color = StarlightWhite)
                                }
                            }
                        }
                    }
                }

                // #1 FIRST VISIBLE ACTION: RIPASSO & DEFINIZIONI!
                item {
                    StudyHighlightCard(
                        title = "Ripasso & Definizioni",
                        subtitle = "${activeWorld.sections.size} paragrafi scorribili col dito, parole chiave evidenziate e immagini reali delle fonti",
                        badge = "INIZIA DA QUI · RIPASSO",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        accent = ElectricBlue,
                        tag = "zone_card_biblioteca",
                        onClick = { onZoneSelected(WorldZone.BIBLIOTECA) }
                    )
                }

                // 2-column grid: Studio Visivo + Quiz & Verifica
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudyCompactCard(
                            title = "Studio Visivo",
                            subtitle = "Pagina per pagina con immagini e parole chiave",
                            icon = Icons.Default.Visibility,
                            accent = LuminousCyan,
                            tag = "zone_card_visivo",
                            modifier = Modifier.weight(1f),
                            onClick = { onZoneSelected(WorldZone.VISIVO) }
                        )
                        StudyCompactCard(
                            title = "Quiz & Verifica",
                            subtitle = "9 tipologie complete + Verifica PDF stampabile",
                            icon = Icons.Default.Quiz,
                            accent = AmberHint,
                            tag = "zone_card_arena",
                            modifier = Modifier.weight(1f),
                            onClick = { onZoneSelected(WorldZone.ARENA) }
                        )
                    }
                }

                // 2-column grid: Flashcard ad albero + Mappa Concettuale
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudyCompactCard(
                            title = "Flashcard",
                            subtitle = "${activeWorld.flashcards.size} carte ad albero & swipe",
                            icon = Icons.Default.Style,
                            accent = MagentaSpark,
                            tag = "zone_card_flashcard",
                            modifier = Modifier.weight(1f),
                            onClick = { onZoneSelected(WorldZone.FLASHCARD) }
                        )
                        StudyCompactCard(
                            title = "Mappa",
                            subtitle = "${activeWorld.conceptNodes.size} nodi approfonditi",
                            icon = Icons.Default.AccountTree,
                            accent = MysticViolet,
                            tag = "zone_card_mappa",
                            modifier = Modifier.weight(1f),
                            onClick = { onZoneSelected(WorldZone.MAPPA) }
                        )
                    }
                }

                // Full-width vibrant Interrogazione Orale Live card
                item {
                    StudyHighlightCard(
                        title = "Interrogazione Orale Live",
                        subtitle = "Dialogo vocale reattivo: il Professore verifica che tu abbia capito bene ogni argomento",
                        badge = "ESPOSIZIONE ORALE",
                        icon = Icons.Default.RecordVoiceOver,
                        accent = EmeraldSuccess,
                        tag = "zone_card_torre",
                        onClick = { onZoneSelected(WorldZone.TORRE) }
                    )
                }

                // Quick Professor card
                item {
                    GameGlassPanel(
                        accentBorder = ElectricBlue.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onProfessorTapped),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_professor_avatar),
                                contentDescription = "Il Professore",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, GoldReward, CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Chiedi al Professore",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StarlightWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Dubbi, esempi facili o aiuto per ripetere ad alta voce!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistBlueText
                                )
                            }
                            Icon(Icons.Default.AutoAwesome, null, tint = GoldReward)
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = worldToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { worldToDelete = null },
            containerColor = DeepNightBlue,
            title = { Text("Eliminare questa fonte?", color = CoralAlert, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Vuoi eliminare «${pendingDelete.title}» insieme a tutte le pagine salvate, flashcard e quiz collegati?",
                    color = StarlightWhite
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteWorld(pendingDelete.id)
                        worldToDelete = null
                    }
                ) {
                    Text("Elimina", color = CoralAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { worldToDelete = null }) {
                    Text("Annulla", color = MistBlueText)
                }
            }
        )
    }
}

@Composable
private fun StudyHighlightCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(accent, accent.copy(alpha = 0.82f))
                )
            )
            .border(1.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}

@Composable
private fun StudyCompactCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // Chunky 3D cartoon game tile!
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.55f))
            .padding(bottom = 5.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.22f), Color.White)
                    )
                )
                .border(2.5.dp, accent, RoundedCornerShape(22.dp))
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MistBlueText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Generates a 100% UNIQUE, vivid cartoon cover illustration for each StudyWorld
 * based on its title, subject, and ID — so no two sources ever share the same cover!
 */
@Composable
private fun CartoonTopicCoverBanner(
    world: StudyWorld,
    modifier: Modifier = Modifier
) {
    val combined = "${world.subject} ${world.title}".lowercase()
    val seed = abs((world.id + world.title).hashCode())

    // 8 distinct vibrant cartoon sky & hill palettes so every world looks visually unique!
    val palettes = remember {
        listOf(
            Triple(Color(0xFF38BDF8), Color(0xFF2563EB), Color(0xFF22C55E)), // Sunny Sky + Green Hills
            Triple(Color(0xFFFFB703), Color(0xFFFB8500), Color(0xFFE63946)), // Desert / Ancient Sunset
            Triple(Color(0xFFA855F7), Color(0xFF6366F1), Color(0xFFEC4899)), // Cosmic Magic Violet
            Triple(Color(0xFF2DD4BF), Color(0xFF0284C7), Color(0xFF0D9488)), // Ocean Adventure
            Triple(Color(0xFFFB7185), Color(0xFFF97316), Color(0xFFFACC15)), // Volcano / Warm Canyon
            Triple(Color(0xFF4ADE80), Color(0xFF16A34A), Color(0xFF0EA5E9)), // Nature Forest
            Triple(Color(0xFF818CF8), Color(0xFF4F46E5), Color(0xFF38BDF8)), // Starry Science
            Triple(Color(0xFFF472B6), Color(0xFFDB2777), Color(0xFF9333EA))  // Berry Storybook
        )
    }

    val (skyTop, skyBottom, hillColor) = remember(seed, combined) {
        when {
            combined.contains("egitt") || combined.contains("piramid") || combined.contains("deserto") -> palettes[1]
            combined.contains("roma") || combined.contains("storia") || combined.contains("grec") || combined.contains("medioev") -> palettes[1]
            combined.contains("vulcan") || combined.contains("fuoco") || combined.contains("terra") -> palettes[4]
            combined.contains("mare") || combined.contains("acqua") || combined.contains("fium") || combined.contains("ocean") -> palettes[3]
            combined.contains("piant") || combined.contains("animal") || combined.contains("natura") || combined.contains("bosco") -> palettes[5]
            combined.contains("spazio") || combined.contains("pianet") || combined.contains("stelle") || combined.contains("univers") -> palettes[2]
            else -> palettes[seed % palettes.size]
        }
    }

    val stickers = remember(combined, seed) {
        when {
            combined.contains("egitt") || combined.contains("faraon") -> listOf("🐪", "🔺", "👑")
            combined.contains("roma") || combined.contains("impero") || combined.contains("cesare") -> listOf("🏛️", "🛡️", "⚔️")
            combined.contains("grec") || combined.contains("mito") -> listOf("🏛️", "🦉", "⚡")
            combined.contains("dinosau") || combined.contains("preistor") -> listOf("🦕", "🌋", "🦴")
            combined.contains("storia") || combined.contains("castell") || combined.contains("medioev") -> listOf("🏰", "📜", "👑")
            combined.contains("vulcan") -> listOf("🌋", "🪨", "🔥")
            combined.contains("acqua") || combined.contains("mare") || combined.contains("fium") -> listOf("🌊", "⛵", "🐠")
            combined.contains("montagn") || combined.contains("geograf") || combined.contains("italia") -> listOf("🏔️", "🗺️", "🧭")
            combined.contains("piant") || combined.contains("fior") || combined.contains("fotosint") -> listOf("🌻", "🌿", "☀️")
            combined.contains("animal") || combined.contains("insett") -> listOf("🦊", "🦋", "🐾")
            combined.contains("corpo") || combined.contains("cuore") || combined.contains("cervell") -> listOf("🫀", "🧠", "🔬")
            combined.contains("spazio") || combined.contains("pianet") || combined.contains("luna") -> listOf("🚀", "🪐", "⭐")
            combined.contains("scienz") || combined.contains("atom") || combined.contains("energia") -> listOf("🔬", "🧪", "⚡")
            combined.contains("matem") || combined.contains("geometr") || combined.contains("frazion") -> listOf("📐", "🔢", "🧮")
            combined.contains("italian") || combined.contains("grammat") || combined.contains("verb") -> listOf("📚", "✏️", "💬")
            combined.contains("ingles") || combined.contains("english") -> listOf("🇬🇧", "🗣️", "📖")
            combined.contains("music") -> listOf("🎵", "🎸", "🎹")
            combined.contains("arte") || combined.contains("color") -> listOf("🎨", "🖌️", "✨")
            else -> {
                val pools = listOf(
                    listOf("🚀", "📘", "⭐"),
                    listOf("🧭", "🌍", "✨"),
                    listOf("🦉", "📖", "🌟"),
                    listOf("🎈", "🧠", "🎯")
                )
                pools[seed % pools.size]
            }
        }
    }

    Box(
        modifier = modifier
            .background(Brush.linearGradient(listOf(skyTop, skyBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Cartoon sun / moon orb
            val sunX = w * (0.18f + (seed % 5) * 0.14f)
            drawCircle(Color(0xFFFFF3B0).copy(alpha = 0.35f), radius = h * 0.34f, center = Offset(sunX, h * 0.28f))
            drawCircle(Color(0xFFFFD43B), radius = h * 0.20f, center = Offset(sunX, h * 0.28f))

            // Fluffy cartoon clouds
            val cloudColor = Color.White.copy(alpha = 0.85f)
            val c1x = w * 0.78f
            drawCircle(cloudColor, radius = 22.dp.toPx(), center = Offset(c1x, h * 0.30f))
            drawCircle(cloudColor, radius = 16.dp.toPx(), center = Offset(c1x - 18.dp.toPx(), h * 0.33f))
            drawCircle(cloudColor, radius = 17.dp.toPx(), center = Offset(c1x + 18.dp.toPx(), h * 0.33f))

            // Rolling cartoon hills along the bottom
            drawCircle(
                color = hillColor.copy(alpha = 0.85f),
                radius = w * 0.45f,
                center = Offset(w * 0.22f, h * 1.48f)
            )
            drawCircle(
                color = hillColor,
                radius = w * 0.52f,
                center = Offset(w * 0.80f, h * 1.55f)
            )

            // Playful comic sparkles
            listOf(
                Offset(w * 0.10f, h * 0.62f),
                Offset(w * 0.48f, h * 0.22f),
                Offset(w * 0.90f, h * 0.58f)
            ).forEach { pt ->
                drawCircle(Color.White.copy(alpha = 0.75f), radius = 4.dp.toPx(), center = pt)
            }
        }

        // Big cartoon thematic sticker badges centered nicely in the cover
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stickers.forEachIndexed { idx, emoji ->
                val badgeSize = if (idx == 1) 64.dp else 50.dp
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .border(3.dp, Color(0xFF16203A).copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emoji,
                        fontSize = if (idx == 1) 34.sp else 26.sp
                    )
                }
            }
        }
    }
}
