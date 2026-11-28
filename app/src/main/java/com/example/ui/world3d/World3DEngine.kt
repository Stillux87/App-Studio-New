package com.example.ui.world3d

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.WorldArchetype
import com.example.data.model.WorldZone
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.parseHexColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class Face3D(
    val vertices: List<Vec3>,
    val color: Color,
    val strokeColor: Color? = null,
    val emissive: Boolean = false
)

private data class ProjectedZone(
    val zone: WorldZone,
    val screenPos: Offset,
    val depth: Float,
    val scale: Float
)

private data class ZoneAnchor3D(
    val zone: WorldZone,
    val pos: Vec3,
    val height: Float,
    val radius: Float
)

private val ISLAND_ZONE_ANCHORS: List<ZoneAnchor3D> = listOf(
    ZoneAnchor3D(WorldZone.BIBLIOTECA, Vec3(-2.45f, 0.35f, 1.35f), 1.05f, 0.56f),
    ZoneAnchor3D(WorldZone.MAPPA, Vec3(2.35f, 0.35f, 1.45f), 0.92f, 0.55f),
    ZoneAnchor3D(WorldZone.ARENA, Vec3(-2.65f, 0.35f, -1.25f), 0.85f, 0.62f),
    ZoneAnchor3D(WorldZone.FLASHCARD, Vec3(2.55f, 0.35f, -1.15f), 0.95f, 0.52f),
    ZoneAnchor3D(WorldZone.LABORATORIO, Vec3(0.0f, 0.35f, 2.75f), 1.0f, 0.58f),
    ZoneAnchor3D(WorldZone.TORRE, Vec3(-0.95f, 0.45f, -2.55f), 1.55f, 0.48f),
    ZoneAnchor3D(WorldZone.RISULTATI, Vec3(1.25f, 0.40f, -2.45f), 1.10f, 0.52f)
)

/**
 * Interactive 3D Floating World Engine built natively for Android Compose.
 * Features perspective projection, Z-sorted procedural 3D meshes, directional face shading,
 * dynamic topic-driven world themes, orbiting Professor avatar, pinch-to-zoom, and drag rotation.
 */
@Composable
fun Interactive3DWorldScene(
    archetype: WorldArchetype,
    primaryHex: String,
    accentHex: String,
    exploredZones: Set<String>,
    highQuality3d: Boolean,
    onZoneSelected: (WorldZone) -> Unit,
    onProfessorTapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    var yaw by remember { mutableFloatStateOf(0.32f) }
    var pitch by remember { mutableFloatStateOf(0.56f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }

    val primaryColor = remember(primaryHex) { parseHexColor(primaryHex, ElectricBlue) }
    val accentColor = remember(accentHex) { parseHexColor(accentHex, LuminousCyan) }

    val infinite = rememberInfiniteTransition(label = "world3dAnim")
    val animTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitalTime"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beaconPulse"
    )

    val terrainColors = remember(archetype, primaryColor) { paletteForArchetype(archetype, primaryColor) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    yaw = (yaw + pan.x * 0.0085f)
                    pitch = (pitch + pan.y * 0.0045f).coerceIn(0.28f, 1.05f)
                    zoom = (zoom * gestureZoom).coerceIn(0.75f, 1.48f)
                }
            }
            .testTag("world_3d_canvas")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val centerX = widthPx * 0.5f
        val centerY = heightPx * 0.50f
        val baseScale = minOf(widthPx, heightPx) * 0.135f * zoom
        val bobOffsetY = sin(animTime * 2f) * 0.14f

        fun project(v: Vec3): Pair<Offset, Float> {
            val cy = cos(yaw)
            val sy = sin(yaw)
            val cp = cos(pitch)
            val sp = sin(pitch)

            // Rotate around Y (yaw)
            val rx = v.x * cy - v.z * sy
            val rz1 = v.x * sy + v.z * cy
            val ry1 = v.y + bobOffsetY

            // Rotate around X (pitch)
            val ry = ry1 * cp - rz1 * sp
            val rz = ry1 * sp + rz1 * cp

            val cameraDist = 11.5f
            val perspective = cameraDist / (cameraDist + rz).coerceAtLeast(2.2f)
            val sx = centerX + rx * baseScale * perspective
            val syScreen = centerY - ry * baseScale * perspective
            return Offset(sx, syScreen) to rz
        }

        // Project interactive 3D zones for tap hit-testing and floating game plaques
        val projectedZones = ISLAND_ZONE_ANCHORS.map { anchor ->
            val topPos = Vec3(anchor.pos.x, anchor.pos.y + anchor.height + 0.55f, anchor.pos.z)
            val (screen, depth) = project(topPos)
            val perspectiveScale = (11.5f / (11.5f + depth).coerceAtLeast(3f)).coerceIn(0.75f, 1.18f)
            ProjectedZone(anchor.zone, screen, depth, perspectiveScale)
        }.sortedByDescending { it.depth }

        // Orbiting 3D Professor coordinates
        val profAngle = animTime * 1.0f
        val profPos3D = Vec3(
            x = cos(profAngle) * 1.45f,
            y = 1.85f + sin(animTime * 4f) * 0.18f,
            z = sin(profAngle) * 1.45f
        )
        val (profScreen, _) = project(profPos3D)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(projectedZones, profScreen) {
                    detectTapGestures { tap ->
                        if ((tap - profScreen).getDistance() < 95f) {
                            onProfessorTapped()
                            return@detectTapGestures
                        }
                        val closest = projectedZones
                            .map { it to (tap - it.screenPos).getDistance() }
                            .filter { it.second < 115f }
                            .minByOrNull { it.second }
                        if (closest != null) {
                            onZoneSelected(closest.first.zone)
                        }
                    }
                }
        ) {
            drawSkyAndAurora(primaryColor, accentColor, animTime, highQuality3d)

            // Build all 3D geometry faces for this frame
            val faces = mutableListOf<Face3D>()

            // 1. Floating Island base (octagonal top deck + beveled cliff + underside crystal stalactites)
            addFloatingIslandGeometry(faces, terrainColors, accentColor)

            // 2. Central Theme Monument (transforms dynamically per study topic!)
            addThemeCenterpieceGeometry(faces, archetype, primaryColor, accentColor, animTime)

            // 3. The 7 interactive World Zone 3D buildings
            ISLAND_ZONE_ANCHORS.forEach { anchor ->
                val isExplored = exploredZones.contains(anchor.zone.key)
                val zoneColor = parseHexColor(anchor.zone.accentHex, accentColor)
                addZoneLandmarkGeometry(faces, anchor, zoneColor, isExplored, animTime)
            }

            // Draw glowing connecting energy pathways on the island deck
            ISLAND_ZONE_ANCHORS.forEach { anchor ->
                val (p0, _) = project(Vec3(0f, 0.36f, 0f))
                val (p1, _) = project(Vec3(anchor.pos.x, 0.36f, anchor.pos.z))
                val zoneColor = parseHexColor(anchor.zone.accentHex, accentColor)
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(accentColor.copy(alpha = 0.25f), zoneColor.copy(alpha = 0.72f))
                    ),
                    start = p0,
                    end = p1,
                    strokeWidth = 3.5f * zoom,
                    cap = StrokeCap.Round
                )
            }

            // Z-sort faces (Painter's Algorithm) with directional sunlight shading
            val lightDir = normalize(Vec3(0.45f, 0.85f, -0.55f))
            val sortedFaces = faces.map { face ->
                val projected = face.vertices.map { project(it) }
                val avgDepth = projected.map { it.second }.average().toFloat()
                Triple(face, projected.map { it.first }, avgDepth)
            }.sortedByDescending { it.third }

            for ((face, pts, _) in sortedFaces) {
                if (pts.size < 3) continue
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x, pts[i].y)
                    }
                    close()
                }
                val shaded = if (face.emissive) {
                    face.color
                } else {
                    val normal = faceNormal(face.vertices)
                    val dot = (normal.x * lightDir.x + normal.y * lightDir.y + normal.z * lightDir.z)
                    val shadeFactor = (0.58f + dot * 0.42f).coerceIn(0.38f, 1.15f)
                    shadeColor(face.color, shadeFactor)
                }
                drawPath(path = path, color = shaded)
                if (face.strokeColor != null) {
                    drawPath(
                        path = path,
                        color = face.strokeColor,
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            // Glowing pulsing beacons above each zone
            ISLAND_ZONE_ANCHORS.forEach { anchor ->
                val isExplored = exploredZones.contains(anchor.zone.key)
                val zoneColor = if (isExplored) GoldReward else parseHexColor(anchor.zone.accentHex, accentColor)
                val (basePt, _) = project(Vec3(anchor.pos.x, anchor.pos.y + 0.05f, anchor.pos.z))
                val ringRadius = (18f + pulse * 10f) * zoom
                drawCircle(
                    color = zoneColor.copy(alpha = 0.25f * (1f - pulse * 0.5f)),
                    radius = ringRadius,
                    center = basePt,
                    style = Stroke(width = 2.5f)
                )
            }

            // Magical floating firefly / stardust particles
            val particleCount = if (highQuality3d) 38 else 14
            for (i in 0 until particleCount) {
                val angle = animTime * (0.4f + (i % 5) * 0.12f) + i * 1.15f
                val rad = 2.2f + (i % 4) * 0.9f
                val py = -0.6f + ((i * 0.37f + animTime * 0.5f) % 4.0f)
                val (pt, _) = project(Vec3(cos(angle) * rad, py, sin(angle) * rad))
                val pColor = when (i % 3) {
                    0 -> GoldReward
                    1 -> accentColor
                    else -> StarlightWhite
                }
                val r = (1.6f + (i % 3) * 1.1f) * zoom
                drawCircle(
                    color = pColor.copy(alpha = 0.45f + 0.35f * sin(animTime * 3f + i).coerceAtLeast(0f)),
                    radius = r,
                    center = pt
                )
            }
        }

        // Interactive Floating 3D-Projected Zone Plaques (Large accessible tap targets!)
        projectedZones.forEach { pz ->
            val explored = exploredZones.contains(pz.zone.key)
            val badgeColor = if (explored) GoldReward else parseHexColor(pz.zone.accentHex, accentColor)
            val plaqueOffsetX = (pz.screenPos.x - with(density) { 54.dp.toPx() }).roundToInt()
            val plaqueOffsetY = (pz.screenPos.y - with(density) { 20.dp.toPx() }).roundToInt()

            Row(
                modifier = Modifier
                    .offset { IntOffset(plaqueOffsetX, plaqueOffsetY) }
                    .clip(RoundedCornerShape(14.dp))
                    .background(MidnightVoid.copy(alpha = 0.84f))
                    .border(
                        width = if (explored) 1.5.dp else 1.dp,
                        color = badgeColor.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onZoneSelected(pz.zone) }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("world_zone_${pz.zone.key.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = pz.zone.shortTitle,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (11.5f * pz.scale).coerceIn(10f, 13f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = StarlightWhite,
                    maxLines = 1
                )
                if (explored) {
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Completato",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // Orbiting Professor Avatar inside the 3D World!
        val profPxRadius = with(density) { 25.dp.toPx() }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (profScreen.x - profPxRadius).roundToInt(),
                        (profScreen.y - profPxRadius).roundToInt()
                    )
                }
                .size(50.dp)
                .clip(CircleShape)
                .background(ElectricBlue)
                .border(2.dp, GoldReward, CircleShape)
                .clickable(onClick = onProfessorTapped)
                .testTag("world_3d_professor_node"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_professor_avatar),
                contentDescription = "Il Professore nel mondo 3D",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(CircleShape)
            )
        }

        // Subtle interactive orbit hint chip
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MidnightVoid.copy(alpha = 0.62f))
                .border(1.dp, LuminousCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = LuminousCyan,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Trascina per ruotare · Pizzica per zoomare · Tocca un luogo",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = StarlightWhite.copy(alpha = 0.88f)
            )
        }
    }
}

private data class TerrainPalette(
    val topColor: Color,
    val rimColor: Color,
    val rockColor: Color,
    val crystalColor: Color
)

private fun paletteForArchetype(archetype: WorldArchetype, primary: Color): TerrainPalette =
    when (archetype) {
        WorldArchetype.ANCIENT_HISTORY -> TerrainPalette(
            topColor = Color(0xFF4F7B46),
            rimColor = Color(0xFFC59B5F),
            rockColor = Color(0xFF6B4F3B),
            crystalColor = Color(0xFFF59E0B)
        )
        WorldArchetype.COSMOS -> TerrainPalette(
            topColor = Color(0xFF281D59),
            rimColor = Color(0xFF6D28D9),
            rockColor = Color(0xFF1A1438),
            crystalColor = Color(0xFF38E8FF)
        )
        WorldArchetype.BIOLOGY -> TerrainPalette(
            topColor = Color(0xFF1E7E5F),
            rimColor = Color(0xFF10B981),
            rockColor = Color(0xFF1B4332),
            crystalColor = Color(0xFF34D399)
        )
        WorldArchetype.GEOGRAPHY -> TerrainPalette(
            topColor = Color(0xFF2E8B57),
            rimColor = Color(0xFF0EA5E9),
            rockColor = Color(0xFF5C4B3B),
            crystalColor = Color(0xFF38BDF8)
        )
        WorldArchetype.MATHEMATICS -> TerrainPalette(
            topColor = Color(0xFF1D356B),
            rimColor = Color(0xFF2D7DFF),
            rockColor = Color(0xFF132043),
            crystalColor = Color(0xFFEC4899)
        )
        WorldArchetype.LITERATURE -> TerrainPalette(
            topColor = Color(0xFF43236B),
            rimColor = Color(0xFFA855F7),
            rockColor = Color(0xFF2A1845),
            crystalColor = Color(0xFFFFC83D)
        )
        else -> TerrainPalette(
            topColor = Color(0xFF23526B),
            rimColor = primary,
            rockColor = Color(0xFF1A2547),
            crystalColor = LuminousCyan
        )
    }

private fun DrawScope.drawSkyAndAurora(
    primary: Color,
    accent: Color,
    animTime: Float,
    highQuality: Boolean
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF050817),
                DeepNightBlue,
                Color(0xFF0E173B),
                MidnightVoid
            )
        )
    )
    // Aurora glow waves
    val auroraShift = sin(animTime) * size.width * 0.08f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(size.width * 0.25f + auroraShift, size.height * 0.26f),
            radius = size.width * 0.72f
        ),
        radius = size.width * 0.72f,
        center = Offset(size.width * 0.25f + auroraShift, size.height * 0.26f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.78f - auroraShift, size.height * 0.62f),
            radius = size.width * 0.68f
        ),
        radius = size.width * 0.68f,
        center = Offset(size.width * 0.78f - auroraShift, size.height * 0.62f)
    )

    // Twinkling starfield
    val starCount = if (highQuality) 56 else 22
    for (i in 0 until starCount) {
        val sx = ((i * 7919) % 997) / 997f * size.width
        val sy = ((i * 4211) % 991) / 991f * size.height * 0.72f
        val twinkle = 0.35f + 0.65f * ((sin(animTime * 2f + i * 0.7f) + 1f) * 0.5f)
        drawCircle(
            color = StarlightWhite.copy(alpha = twinkle * 0.75f),
            radius = if (i % 5 == 0) 2.4f else 1.4f,
            center = Offset(sx, sy)
        )
    }
}

private fun addFloatingIslandGeometry(
    faces: MutableList<Face3D>,
    palette: TerrainPalette,
    accent: Color
) {
    val sides = 10
    val topRadius = 3.85f
    val midRadius = 3.35f
    val topY = 0.35f
    val rimY = -0.18f
    val keelY = -2.35f

    val topPts = (0 until sides).map { i ->
        val a = (2.0 * PI * i / sides).toFloat()
        Vec3(cos(a) * topRadius, topY, sin(a) * topRadius)
    }
    val rimPts = (0 until sides).map { i ->
        val a = (2.0 * PI * i / sides).toFloat()
        Vec3(cos(a) * midRadius, rimY, sin(a) * midRadius)
    }
    val keelPt = Vec3(0f, keelY, 0f)

    // Top deck polygon
    faces += Face3D(topPts, palette.topColor, strokeColor = accent.copy(alpha = 0.25f))

    // Rim bevel & rocky underside cone
    for (i in 0 until sides) {
        val next = (i + 1) % sides
        faces += Face3D(
            listOf(topPts[i], topPts[next], rimPts[next], rimPts[i]),
            palette.rimColor
        )
        faces += Face3D(
            listOf(rimPts[i], rimPts[next], keelPt),
            if (i % 2 == 0) palette.rockColor else shadeColor(palette.rockColor, 0.85f)
        )
    }

    // Glowing floating underside crystal
    addPrism(faces, Vec3(0f, -2.85f, 0f), 0.35f, 0.9f, 5, palette.crystalColor, emissive = true)
}

private fun addThemeCenterpieceGeometry(
    faces: MutableList<Face3D>,
    archetype: WorldArchetype,
    primary: Color,
    accent: Color,
    animTime: Float
) {
    when (archetype) {
        WorldArchetype.ANCIENT_HISTORY -> {
            // Iconic 3D Roman Colosseum ring + Aqueduct arches!
            val segments = 12
            val outerR = 1.25f
            val innerR = 0.88f
            val h = 1.05f
            val travertine = Color(0xFFE7C896)
            val shadowStone = Color(0xFFB38A58)
            for (i in 0 until segments) {
                val a1 = (2.0 * PI * i / segments).toFloat()
                val a2 = (2.0 * PI * (i + 1) / segments).toFloat()
                val segH = if (i in 2..4) h * 0.65f else h // Authentic Colosseum silhouette
                val p1 = Vec3(cos(a1) * outerR, 0.35f, sin(a1) * outerR)
                val p2 = Vec3(cos(a2) * outerR, 0.35f, sin(a2) * outerR)
                val p3 = Vec3(cos(a2) * outerR, 0.35f + segH, sin(a2) * outerR)
                val p4 = Vec3(cos(a1) * outerR, 0.35f + segH, sin(a1) * outerR)
                faces += Face3D(listOf(p1, p2, p3, p4), if (i % 2 == 0) travertine else shadowStone, strokeColor = Color(0x665C4326))

                val i1 = Vec3(cos(a1) * innerR, 0.35f + segH, sin(a1) * innerR)
                val i2 = Vec3(cos(a2) * innerR, 0.35f + segH, sin(a2) * innerR)
                faces += Face3D(listOf(p4, p3, i2, i1), Color(0xFFF3DEC0))
            }
            // Roman golden brazier glow inside arena
            addPyramid(faces, Vec3(0f, 0.36f, 0f), 0.32f, 0.5f, GoldReward, emissive = true)
        }
        WorldArchetype.COSMOS -> {
            // Central 3D Sun + orbiting ringed planet!
            addOctahedron(faces, Vec3(0f, 1.35f, 0f), 0.72f, GoldReward, animTime * 0.6f, emissive = true)
            val orbitX = cos(animTime * 1.4f) * 1.45f
            val orbitZ = sin(animTime * 1.4f) * 1.45f
            addOctahedron(faces, Vec3(orbitX, 1.5f, orbitZ), 0.36f, accent, -animTime, emissive = false)
            addFlatRing(faces, Vec3(orbitX, 1.5f, orbitZ), 0.48f, 0.72f, GoldReward.copy(alpha = 0.85f))
        }
        WorldArchetype.BIOLOGY -> {
            // 3D Bio-Dome & twisting DNA crystal nodes
            addPrism(faces, Vec3(0f, 0.35f, 0f), 0.95f, 0.75f, 8, Color(0xFF10B981).copy(alpha = 0.82f))
            addPyramid(faces, Vec3(0f, 1.10f, 0f), 0.95f, 0.65f, accent.copy(alpha = 0.75f), emissive = true)
            for (k in 0 until 6) {
                val a = animTime + k * 0.95f
                val y = 0.65f + k * 0.24f
                addOctahedron(faces, Vec3(cos(a) * 0.6f, y, sin(a) * 0.6f), 0.14f, GoldReward, 0f, true)
                addOctahedron(faces, Vec3(-cos(a) * 0.6f, y, -sin(a) * 0.6f), 0.14f, LuminousCyan, 0f, true)
            }
        }
        WorldArchetype.GEOGRAPHY -> {
            // Layered snow-capped 3D mountains
            addPyramid(faces, Vec3(-0.35f, 0.35f, -0.15f), 1.05f, 1.65f, Color(0xFF475569))
            addPyramid(faces, Vec3(-0.35f, 1.42f, -0.15f), 0.38f, 0.58f, StarlightWhite)
            addPyramid(faces, Vec3(0.55f, 0.35f, 0.25f), 0.85f, 1.25f, Color(0xFF64748B))
            addPyramid(faces, Vec3(0.55f, 1.15f, 0.25f), 0.30f, 0.45f, StarlightWhite)
        }
        WorldArchetype.MATHEMATICS -> {
            // Floating rotating 3D geometric crystal monoliths
            addPrism(faces, Vec3(0f, 0.35f, 0f), 0.85f, 0.5f, 6, primary)
            addOctahedron(faces, Vec3(0f, 1.65f + sin(animTime * 2f) * 0.12f, 0f), 0.72f, accent, animTime, emissive = true)
            addFlatRing(faces, Vec3(0f, 1.65f, 0f), 0.92f, 1.12f, GoldReward)
        }
        else -> {
            // Grand Observatory Dome with golden celestial ring
            addPrism(faces, Vec3(0f, 0.35f, 0f), 1.05f, 0.82f, 8, Color(0xFF283B7A))
            addPyramid(faces, Vec3(0f, 1.17f, 0f), 1.05f, 0.72f, primary)
            addOctahedron(faces, Vec3(0f, 2.15f + sin(animTime * 2f) * 0.12f, 0f), 0.34f, GoldReward, animTime, emissive = true)
            addFlatRing(faces, Vec3(0f, 1.45f, 0f), 1.15f, 1.32f, accent.copy(alpha = 0.7f))
        }
    }
}

private fun addZoneLandmarkGeometry(
    faces: MutableList<Face3D>,
    anchor: ZoneAnchor3D,
    zoneColor: Color,
    isExplored: Boolean,
    animTime: Float
) {
    val base = anchor.pos
    val bodyColor = if (isExplored) Color(0xFF31448A) else Color(0xFF1F2B59)
    val roofColor = if (isExplored) GoldReward else zoneColor

    // Distinct silhouette per landmark
    val sides = when (anchor.zone) {
        WorldZone.BIBLIOTECA -> 6
        WorldZone.TORRE -> 5
        WorldZone.ARENA -> 8
        else -> 4
    }
    addPrism(faces, base, anchor.radius, anchor.height * 0.65f, sides, bodyColor, strokeColor = zoneColor.copy(alpha = 0.45f))
    addPyramid(
        faces,
        Vec3(base.x, base.y + anchor.height * 0.65f, base.z),
        anchor.radius * 1.08f,
        anchor.height * 0.45f,
        roofColor,
        emissive = isExplored
    )
    // Floating crystal indicator above landmark
    val crystalY = base.y + anchor.height + 0.28f + sin(animTime * 3f + base.x) * 0.08f
    addOctahedron(faces, Vec3(base.x, crystalY, base.z), 0.16f, roofColor, animTime * 2f, emissive = true)
}

private fun addPrism(
    faces: MutableList<Face3D>,
    baseCenter: Vec3,
    radius: Float,
    height: Float,
    sides: Int,
    color: Color,
    strokeColor: Color? = null,
    emissive: Boolean = false
) {
    val bottom = (0 until sides).map { i ->
        val a = (2.0 * PI * i / sides).toFloat()
        Vec3(baseCenter.x + cos(a) * radius, baseCenter.y, baseCenter.z + sin(a) * radius)
    }
    val top = bottom.map { Vec3(it.x, it.y + height, it.z) }
    for (i in 0 until sides) {
        val next = (i + 1) % sides
        faces += Face3D(listOf(bottom[i], bottom[next], top[next], top[i]), color, strokeColor, emissive)
    }
    faces += Face3D(top, shadeColor(color, 1.12f), strokeColor, emissive)
}

private fun addPyramid(
    faces: MutableList<Face3D>,
    baseCenter: Vec3,
    radius: Float,
    height: Float,
    color: Color,
    emissive: Boolean = false
) {
    val sides = 5
    val apex = Vec3(baseCenter.x, baseCenter.y + height, baseCenter.z)
    val base = (0 until sides).map { i ->
        val a = (2.0 * PI * i / sides).toFloat()
        Vec3(baseCenter.x + cos(a) * radius, baseCenter.y, baseCenter.z + sin(a) * radius)
    }
    for (i in 0 until sides) {
        val next = (i + 1) % sides
        faces += Face3D(listOf(base[i], base[next], apex), color, emissive = emissive)
    }
}

private fun addOctahedron(
    faces: MutableList<Face3D>,
    center: Vec3,
    radius: Float,
    color: Color,
    spin: Float,
    emissive: Boolean
) {
    val top = Vec3(center.x, center.y + radius * 1.25f, center.z)
    val bot = Vec3(center.x, center.y - radius * 1.25f, center.z)
    val eq = (0 until 4).map { i ->
        val a = spin + (PI * 0.5 * i).toFloat()
        Vec3(center.x + cos(a) * radius, center.y, center.z + sin(a) * radius)
    }
    for (i in 0 until 4) {
        val next = (i + 1) % 4
        faces += Face3D(listOf(eq[i], eq[next], top), shadeColor(color, 1.08f), emissive = emissive)
        faces += Face3D(listOf(eq[next], eq[i], bot), shadeColor(color, 0.82f), emissive = emissive)
    }
}

private fun addFlatRing(
    faces: MutableList<Face3D>,
    center: Vec3,
    innerR: Float,
    outerR: Float,
    color: Color
) {
    val segs = 12
    for (i in 0 until segs) {
        val a1 = (2.0 * PI * i / segs).toFloat()
        val a2 = (2.0 * PI * (i + 1) / segs).toFloat()
        val p1 = Vec3(center.x + cos(a1) * innerR, center.y, center.z + sin(a1) * innerR)
        val p2 = Vec3(center.x + cos(a2) * innerR, center.y, center.z + sin(a2) * innerR)
        val p3 = Vec3(center.x + cos(a2) * outerR, center.y, center.z + sin(a2) * outerR)
        val p4 = Vec3(center.x + cos(a1) * outerR, center.y, center.z + sin(a1) * outerR)
        faces += Face3D(listOf(p1, p2, p3, p4), color, emissive = true)
    }
}

private fun faceNormal(verts: List<Vec3>): Vec3 {
    if (verts.size < 3) return Vec3(0f, 1f, 0f)
    val u = Vec3(verts[1].x - verts[0].x, verts[1].y - verts[0].y, verts[1].z - verts[0].z)
    val v = Vec3(verts[2].x - verts[0].x, verts[2].y - verts[0].y, verts[2].z - verts[0].z)
    return normalize(
        Vec3(
            u.y * v.z - u.z * v.y,
            u.z * v.x - u.x * v.z,
            u.x * v.y - u.y * v.x
        )
    )
}

private fun normalize(v: Vec3): Vec3 {
    val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z).coerceAtLeast(0.0001f)
    return Vec3(v.x / len, v.y / len, v.z / len)
}

private fun shadeColor(color: Color, factor: Float): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha
)
