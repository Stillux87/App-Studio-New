package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.media.MaterialMediaLoader
import com.example.data.media.StagedPage
import com.example.data.model.StudyWorld
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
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
import com.example.viewmodel.AnalysisUiState

@Composable
fun UploadLabScreen(
    stagedPages: List<StagedPage>,
    activeWorld: StudyWorld?,
    analysisState: AnalysisUiState,
    onAddImages: (List<Uri>) -> Unit,
    onAddPdfs: (List<Uri>) -> Unit,
    onRemovePage: (String) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onAnalyze: (Boolean) -> Unit,
    onCancelAnalysis: () -> Unit = {},
    onResetAnalysis: () -> Unit,
    onInstallRomeDemo: () -> Unit,
    onEnterWorld: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val view = LocalView.current
    val listState = rememberLazyListState()
    var appendToExisting by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    val isProcessing = analysisState is AnalysisUiState.Processing
    DisposableEffect(view, isProcessing) {
        view.keepScreenOn = isProcessing
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(analysisState) {
        if (analysisState !is AnalysisUiState.Idle) {
            listState.animateScrollToItem(1)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAddImages(listOf(uri))
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            val uri = MaterialMediaLoader.createCameraOutputUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionDenied = true
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) onAddImages(uris)
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onAddPdfs(uris)
    }

    CosmicBackdrop(primaryGlow = ElectricBlue, accentGlow = LuminousCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Carica Materiale",
                subtitle = "PDF (anche lunghi e pesanti) o foto del libro",
                accentColor = LuminousCyan,
                onBack = onBack
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Capture / Upload action tiles
                item {
                    GameGlassPanel(accentBorder = LuminousCyan.copy(alpha = 0.45f)) {
                        Text(
                            text = "1. Carica le pagine da studiare",
                            style = MaterialTheme.typography.titleLarge,
                            color = StarlightWhite
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Scatta foto del libro, scegli più immagini dalla galleria o carica uno o più PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistBlueText
                        )
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UploadSourceCard(
                                label = "Fotocamera",
                                icon = Icons.Default.CameraAlt,
                                color = ElectricBlue,
                                tag = "upload_camera_button",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val uri = MaterialMediaLoader.createCameraOutputUri(context)
                                        pendingCameraUri = uri
                                        takePictureLauncher.launch(uri)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            )
                            UploadSourceCard(
                                label = "Galleria",
                                icon = Icons.Default.AddPhotoAlternate,
                                color = MysticViolet,
                                tag = "upload_gallery_button",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            UploadSourceCard(
                                label = "PDF",
                                icon = Icons.Default.PictureAsPdf,
                                color = MagentaSpark,
                                tag = "upload_pdf_button",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pdfPickerLauncher.launch(arrayOf("application/pdf"))
                                }
                            )
                        }

                        if (cameraPermissionDenied) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Permesso fotocamera negato: puoi comunque caricare foto dalla Galleria o file PDF!",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberHint
                            )
                        }
                    }
                }

                // Append to existing world toggle if an active world exists
                if (activeWorld != null && stagedPages.isNotEmpty()) {
                    item {
                        GameGlassPanel(accentBorder = SubtleOutline) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Aggiungi al mondo attuale",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StarlightWhite
                                    )
                                    Text(
                                        text = "Integra queste pagine dentro «${activeWorld.title}» invece di creare un nuovo mondo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistBlueText
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Switch(
                                    checked = appendToExisting,
                                    onCheckedChange = { appendToExisting = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue)
                                )
                            }
                        }
                    }
                }

                // Analysis Progress / Completion / Error Status Card
                item {
                    AnimatedVisibility(visible = analysisState !is AnalysisUiState.Idle) {
                        when (analysisState) {
                            is AnalysisUiState.Processing -> {
                                GameGlassPanel(accentBorder = GoldReward.copy(alpha = 0.7f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = GoldReward,
                                            strokeWidth = 3.dp
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Preparazione del percorso di studio...",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = GoldReward
                                            )
                                            Text(
                                                text = analysisState.stepMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StarlightWhite
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        progress = { ((analysisState.stepIndex + 1) / 6f).coerceIn(0.12f, 0.96f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        color = LuminousCyan,
                                        trackColor = RoyalIndigoSurface
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onCancelAnalysis,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Annulla analisi", color = CoralAlert)
                                    }
                                }
                            }
                            is AnalysisUiState.Completed -> {
                                GameGlassPanel(accentBorder = EmeraldSuccess) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Mondo pronto: ${analysisState.worldTitle}!",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = EmeraldSuccess
                                            )
                                            Text(
                                                text = "Biblioteca, Mappa Concettuale, Arena, Flashcard e Torre sono stati generati!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StarlightWhite
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    GlowActionButton(
                                        text = "Entra nel Mondo 3D!",
                                        icon = Icons.Default.AutoAwesome,
                                        startColor = EmeraldSuccess,
                                        endColor = ElectricBlue,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTagName = "enter_generated_world_button",
                                        onClick = {
                                            onResetAnalysis()
                                            onEnterWorld()
                                        }
                                    )
                                }
                            }
                            is AnalysisUiState.Error -> {
                                GameGlassPanel(accentBorder = CoralAlert) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = CoralAlert,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = analysisState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = StarlightWhite
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { onAnalyze(appendToExisting) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Refresh, null, tint = LuminousCyan)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Riprova l'analisi", color = LuminousCyan)
                                    }
                                }
                            }
                            AnalysisUiState.Idle -> {}
                        }
                    }
                }

                // Staged pages preview queue (with reorder & remove!)
                if (stagedPages.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val totalPages = stagedPages.sumOf { it.pageCount }
                            Text(
                                text = "Materiale pronto ($totalPages pag.)",
                                style = MaterialTheme.typography.titleLarge,
                                color = StarlightWhite
                            )
                            Text(
                                text = "Puoi riordinare o rimuovere",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistBlueText
                            )
                        }
                    }

                    itemsIndexed(stagedPages, key = { _, item -> item.id }) { index, page ->
                        GameGlassPanel(
                            accentBorder = SubtleOutline,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    bitmap = page.bitmap.asImageBitmap(),
                                    contentDescription = page.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, LuminousCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pagina ${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LuminousCyan
                                    )
                                    Text(
                                        text = page.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StarlightWhite,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = when {
                                            page.pdfBytes != null -> "PDF nativo · ${page.pageCount} pagine (${page.pdfBytes.size / 1024} KB)"
                                            page.pageJpegs.isNotEmpty() -> "PDF ottimizzato · ${page.pageCount} pagine (${page.pageJpegs.sumOf { it.size } / 1024} KB)"
                                            page.isFromPdf -> "Estratta da PDF"
                                            else -> "Immagine"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistBlueText
                                    )
                                }
                                IconButton(
                                    onClick = { onMovePage(index, -1) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, "Sposta su", tint = if (index > 0) StarlightWhite else MistBlueText.copy(alpha = 0.3f))
                                }
                                IconButton(
                                    onClick = { onMovePage(index, 1) },
                                    enabled = index < stagedPages.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, "Sposta giù", tint = if (index < stagedPages.lastIndex) StarlightWhite else MistBlueText.copy(alpha = 0.3f))
                                }
                                IconButton(onClick = { onRemovePage(page.id) }) {
                                    Icon(Icons.Default.Delete, "Rimuovi pagina", tint = CoralAlert)
                                }
                            }
                        }
                    }

                    item {
                        GlowActionButton(
                            text = if (appendToExisting) "Arricchisci Mondo con Gemini" else "Analizza e Crea Mondo 3D",
                            icon = Icons.Default.AutoAwesome,
                            enabled = analysisState !is AnalysisUiState.Processing,
                            modifier = Modifier.fillMaxWidth(),
                            testTagName = "start_gemini_analysis_button",
                            onClick = { onAnalyze(appendToExisting) }
                        )
                    }
                }

                // Clearly separated optional Demo Sample card (Section 27 compliance)
                item {
                    GameGlassPanel(
                        accentBorder = GoldReward.copy(alpha = 0.45f),
                        containerColor = RoyalIndigoSurface.copy(alpha = 0.6f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "AVVENTURA DI PROVA OPZIONALE",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldReward
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Vuoi provare subito il Mondo 3D dell'Antica Roma?",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightWhite
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Contenuto dimostrativo separato dai tuoi libri reali: include Colosseo 3D, Biblioteca, Mappa, Arena, Flashcard e Interrogazione.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistBlueText
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onInstallRomeDemo,
                            enabled = analysisState !is AnalysisUiState.Processing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("install_rome_demo_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, tint = GoldReward, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Carica Demo: L'Antica Roma",
                                color = GoldReward,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadSourceCard(
    label: String,
    icon: ImageVector,
    color: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.28f), MidnightVoid.copy(alpha = 0.85f))
                )
            )
            .border(1.2.dp, color.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 8.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = StarlightWhite,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = StarlightWhite,
            maxLines = 1
        )
    }
}
