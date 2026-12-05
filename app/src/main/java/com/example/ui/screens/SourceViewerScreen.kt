package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.media.SourcePageStore
import com.example.data.model.StudyWorld
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline

/**
 * Clean swipe-left/swipe-right source book viewer with pinch-to-zoom and double-tap zoom.
 * No cluttered page-number pills at the bottom: swipe horizontally like a real book!
 */
@Composable
fun SourceViewerScreen(
    world: StudyWorld?,
    initialPage1Based: Int = 1,
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val pageFiles = remember(world?.id) {
        if (world == null) emptyList() else SourcePageStore.getPageFiles(context, world.id)
    }

    val initialIdx = (initialPage1Based - 1).coerceIn(0, (pageFiles.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = initialIdx,
        pageCount = { pageFiles.size.coerceAtLeast(1) }
    )
    var currentZoom by remember(pagerState.currentPage) { mutableFloatStateOf(1f) }

    CosmicBackdrop(primaryGlow = EmeraldSuccess, accentGlow = LuminousCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            GameTopBar(
                title = "Sfoglia Fonti",
                subtitle = if (pageFiles.isNotEmpty()) {
                    "Pagina ${pagerState.currentPage + 1} di ${pageFiles.size} · Scorri a destra o sinistra"
                } else {
                    world?.title ?: "Pagine originali"
                },
                accentColor = EmeraldSuccess,
                onBack = onBack
            )

            if (world == null || pageFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GameGlassPanel(accentBorder = EmeraldSuccess.copy(alpha = 0.55f)) {
                        Text("Pagine originali non salvate", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Ricarica il PDF o le foto del libro una volta per sfogliare tutte le pagine scorrendo col dito e vedere i ritagli nel Ripasso.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistBlueText
                        )
                        Spacer(Modifier.height(14.dp))
                        GlowActionButton(
                            text = "Carica PDF o Foto",
                            icon = Icons.Default.UploadFile,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenUpload
                        )
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = currentZoom <= 1.05f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) { pageIndex ->
                    val file = pageFiles.getOrNull(pageIndex)
                    var pageBitmap by remember(file?.absolutePath) { mutableStateOf<Bitmap?>(null) }
                    var loading by remember(file?.absolutePath) { mutableStateOf(true) }

                    LaunchedEffect(file?.absolutePath) {
                        if (file != null) {
                            loading = true
                            pageBitmap = SourcePageStore.loadRegionBitmap(file, region = "FULL", maxSampleWidth = 1400)
                            loading = false
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(DeepNightBlue)
                            .border(1.dp, SubtleOutline, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            loading -> CircularProgressIndicator(color = EmeraldSuccess)
                            pageBitmap != null -> {
                                ZoomableSourceImage(
                                    bitmap = pageBitmap!!,
                                    contentDescription = "Pagina ${pageIndex + 1}",
                                    onScaleChanged = { newScale ->
                                        if (pageIndex == pagerState.currentPage) {
                                            currentZoom = newScale
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> Text("Impossibile caricare la pagina.", color = MistBlueText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZoomableSourceImage(
    bitmap: Bitmap,
    contentDescription: String,
    onScaleChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(bitmap) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                        }
                        onScaleChanged(scale)
                    }
                )
            }
            .pointerInput(bitmap) {
                // Only consume gestures when pinching (2+ fingers) OR panning while zoomed in (> 1.05x).
                // Single-finger swipes at 1x zoom are NOT consumed, so HorizontalPager flips pages smoothly!
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()

                        if (pointerCount >= 2 || scale > 1.05f) {
                            val newScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                            scale = newScale
                            onScaleChanged(newScale)
                            offset = if (newScale > 1.05f) {
                                Offset(
                                    x = (offset.x + panChange.x).coerceIn(-1400f, 1400f),
                                    y = (offset.y + panChange.y).coerceIn(-1400f, 1400f)
                                )
                            } else {
                                Offset.Zero
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(DeepNightBlue.copy(alpha = 0.9f))
                .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    scale = (scale - 0.5f).coerceAtLeast(1f)
                    if (scale <= 1.05f) offset = Offset.Zero
                    onScaleChanged(scale)
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Default.ZoomOut, "Riduci zoom", tint = StarlightWhite, modifier = Modifier.size(18.dp))
            }
            Text(
                text = "${(scale * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = GoldReward,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = {
                    scale = (scale + 0.5f).coerceAtMost(4.5f)
                    onScaleChanged(scale)
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Default.ZoomIn, "Ingrandisci", tint = LuminousCyan, modifier = Modifier.size(18.dp))
            }
        }
    }
}
