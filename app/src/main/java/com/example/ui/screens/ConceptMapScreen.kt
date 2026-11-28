package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConceptNode
import com.example.data.model.StudyWorld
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
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.parseHexColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ConceptMapScreen(
    world: StudyWorld?,
    onNodeFocused: (ConceptNode) -> Unit,
    onListenNode: (String) -> Unit,
    onAskProfessorAboutNode: (ConceptNode) -> Unit,
    onQuizNode: (ConceptNode) -> Unit,
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedNode by remember(world?.id) { mutableStateOf<ConceptNode?>(null) }
    var panOffset by remember(world?.id) { mutableStateOf(Offset.Zero) }
    var zoom by remember(world?.id) { mutableFloatStateOf(1.0f) }

    val infinite = rememberInfiniteTransition(label = "mapPulse")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    LaunchedEffect(selectedNode?.id) {
        selectedNode?.let(onNodeFocused)
    }

    val primaryColor = parseHexColor(world?.primaryHex, ElectricBlue)
    val accentColor = parseHexColor(world?.accentHex, LuminousCyan)

    CosmicBackdrop(primaryGlow = MysticViolet, accentGlow = accentColor) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Mappa dei Concetti",
                subtitle = world?.let { "${it.worldArchetype.displayName} · Tocca un nodo" } ?: "Esplora i collegamenti",
                accentColor = MysticViolet,
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = {
                            panOffset = Offset.Zero
                            zoom = 1.0f
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MidnightVoid.copy(alpha = 0.7f))
                            .testTag("map_reset_view_button")
                    ) {
                        Icon(Icons.Default.CenterFocusStrong, "Centra mappa", tint = LuminousCyan)
                    }
                }
            )

            if (world == null || world.conceptNodes.isEmpty()) {
                EmptyWorldCard(
                    title = "Nessuna Mappa Concettuale attiva",
                    message = "Carica un capitolo nel Laboratorio per generare automaticamente la costellazione dei concetti!",
                    buttonLabel = "Vai al Laboratorio",
                    onClick = onOpenUpload
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(0.65f, 1.9f)
                                panOffset += pan
                            }
                        }
                        .testTag("concept_map_canvas")
                ) {
                    val density = LocalDensity.current
                    val wPx = with(density) { maxWidth.toPx() }
                    val hPx = with(density) { maxHeight.toPx() }
                    val center = Offset(wPx * 0.5f, hPx * 0.44f) + panOffset

                    // Compute clean radial constellation positions for Tier 0, Tier 1, Tier 2 nodes
                    val nodePositions = remember(world.conceptNodes, wPx, hPx, zoom, panOffset) {
                        val map = mutableMapOf<String, Offset>()
                        val root = world.conceptNodes.firstOrNull { it.tier == 0 } ?: world.conceptNodes.first()
                        map[root.id] = center

                        val tier1 = world.conceptNodes.filter { it.id != root.id && it.tier <= 1 }
                        val r1 = minOf(wPx, hPx) * 0.27f * zoom
                        tier1.forEachIndexed { i, node ->
                            val angle = (-PI / 2.0) + (2.0 * PI * i / tier1.size.coerceAtLeast(1))
                            map[node.id] = Offset(
                                center.x + cos(angle).toFloat() * r1,
                                center.y + sin(angle).toFloat() * r1
                            )
                        }

                        val tier2 = world.conceptNodes.filter { it.id != root.id && it.tier >= 2 }
                        val r2 = minOf(wPx, hPx) * 0.44f * zoom
                        tier2.forEachIndexed { idx, node ->
                            val parentIdx = tier1.indexOfFirst { it.id == node.parentId }.takeIf { it >= 0 } ?: (idx % tier1.size.coerceAtLeast(1))
                            val siblings = tier2.filter { it.parentId == node.parentId }
                            val sibIdx = siblings.indexOfFirst { it.id == node.id }.coerceAtLeast(0)
                            val baseAngle = (-PI / 2.0) + (2.0 * PI * parentIdx / tier1.size.coerceAtLeast(1))
                            val spread = (sibIdx - (siblings.size - 1) / 2.0) * 0.42
                            val angle = baseAngle + spread
                            map[node.id] = Offset(
                                center.x + cos(angle).toFloat() * r2,
                                center.y + sin(angle).toFloat() * r2
                            )
                        }
                        map
                    }

                    // Draw orbital theme rings & glowing bezier concept links
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r1 = minOf(size.width, size.height) * 0.27f * zoom
                        val r2 = minOf(size.width, size.height) * 0.44f * zoom
                        drawCircle(
                            color = accentColor.copy(alpha = 0.14f),
                            radius = r1,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.12f),
                            radius = r2,
                            center = center,
                            style = Stroke(width = 1.2f)
                        )

                        world.conceptEdges.forEach { edge ->
                            val p1 = nodePositions[edge.fromId] ?: return@forEach
                            val p2 = nodePositions[edge.toId] ?: return@forEach
                            val highlighted = selectedNode?.id == edge.fromId || selectedNode?.id == edge.toId
                            val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f - 18f * zoom)
                            val path = Path().apply {
                                moveTo(p1.x, p1.y)
                                quadraticTo(mid.x, mid.y, p2.x, p2.y)
                            }
                            drawPath(
                                path = path,
                                brush = Brush.linearGradient(
                                    listOf(
                                        if (highlighted) GoldReward else accentColor.copy(alpha = 0.65f * glowPulse),
                                        if (highlighted) LuminousCyan else MysticViolet.copy(alpha = 0.7f)
                                    )
                                ),
                                style = Stroke(width = if (highlighted) 4.5f else 2.6f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Render interactive node pills
                    world.conceptNodes.forEach { node ->
                        val pos = nodePositions[node.id] ?: return@forEach
                        val isSelected = selectedNode?.id == node.id
                        val nodeColor = when (node.tier) {
                            0 -> GoldReward
                            1 -> accentColor
                            else -> MagentaSpark
                        }
                        val halfW = with(density) { (if (node.tier == 0) 76.dp else 64.dp).toPx() }
                        val halfH = with(density) { (if (node.tier == 0) 30.dp else 24.dp).toPx() }

                        Column(
                            modifier = Modifier
                                .offset { IntOffset((pos.x - halfW).roundToInt(), (pos.y - halfH).roundToInt()) }
                                .widthIn(min = if (node.tier == 0) 136.dp else 112.dp, max = 158.dp)
                                .clip(RoundedCornerShape(if (node.tier == 0) 22.dp else 16.dp))
                                .background(
                                    if (isSelected) nodeColor.copy(alpha = 0.92f)
                                    else MidnightVoid.copy(alpha = 0.88f)
                                )
                                .border(
                                    width = if (isSelected || node.tier == 0) 2.dp else 1.2.dp,
                                    color = if (isSelected) StarlightWhite else nodeColor,
                                    shape = RoundedCornerShape(if (node.tier == 0) 22.dp else 16.dp)
                                )
                                .clickable { selectedNode = node }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("concept_node_${node.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${node.emoji} ${node.label}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = if (node.tier == 0) 13.sp else 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) MidnightVoid else StarlightWhite,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Selected Node Visual Inspector Sheet
                    androidx.compose.animation.AnimatedVisibility(
                        visible = selectedNode != null,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 92.dp)
                    ) {
                        val node = selectedNode ?: return@AnimatedVisibility
                        GameGlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = GoldReward.copy(alpha = 0.75f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(node.emoji, fontSize = 24.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = node.label,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = GoldReward
                                    )
                                }
                                IconButton(onClick = { onListenNode("${node.label}. ${node.explanation}. Esempio: ${node.example}") }) {
                                    Icon(Icons.Default.VolumeUp, "Ascolta concetto", tint = LuminousCyan)
                                }
                                IconButton(onClick = { selectedNode = null }) {
                                    Icon(Icons.Default.Close, "Chiudi", tint = MistBlueText)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(node.explanation, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                            if (node.example.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Esempio: ${node.example}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlowActionButton(
                                    text = "Chiedi al Prof",
                                    icon = Icons.Default.Psychology,
                                    startColor = MysticViolet,
                                    endColor = ElectricBlue,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onAskProfessorAboutNode(node) }
                                )
                                GlowActionButton(
                                    text = "Esercitati",
                                    icon = Icons.Default.FitnessCenter,
                                    startColor = EmeraldSuccess,
                                    endColor = ElectricBlue,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onQuizNode(node) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
