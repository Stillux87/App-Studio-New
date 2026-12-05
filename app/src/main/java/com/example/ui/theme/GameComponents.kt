package com.example.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

fun parseHexColor(hex: String?, fallback: Color = ElectricBlue): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val normalized = if (hex.startsWith("#")) hex else "#$hex"
        Color(AndroidColor.parseColor(normalized))
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun CosmicBackdrop(
    primaryGlow: Color = ElectricBlue,
    accentGlow: Color = MysticViolet,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val bookPalette = LocalBookPalette.current
    val resolvedPrimary = if (primaryGlow == ElectricBlue) bookPalette.primary else primaryGlow
    val resolvedAccent = if (accentGlow == MysticViolet || accentGlow == LuminousCyan) bookPalette.accent else accentGlow

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFF8DF), // Sunny cartoon cream top
                        Color(0xFFEAF6FF), // Playful sky middle
                        Color(0xFFF3EBFF)  // Soft lavender bottom
                    )
                )
            )
            .drawBehind {
                // Soft pastel cartoon glow blobs
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE066).copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(size.width * 0.88f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(resolvedPrimary.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.18f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.12f, size.height * 0.18f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(resolvedAccent.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.78f),
                        radius = size.width * 0.68f
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width * 0.85f, size.height * 0.78f)
                )
                // Playful cartoon clouds & floating comic confetti dots
                val cloudWhite = Color.White.copy(alpha = 0.65f)
                drawCircle(cloudWhite, radius = 34.dp.toPx(), center = Offset(size.width * 0.14f, size.height * 0.12f))
                drawCircle(cloudWhite, radius = 26.dp.toPx(), center = Offset(size.width * 0.21f, size.height * 0.125f))
                drawCircle(cloudWhite, radius = 24.dp.toPx(), center = Offset(size.width * 0.08f, size.height * 0.128f))

                drawCircle(cloudWhite, radius = 30.dp.toPx(), center = Offset(size.width * 0.82f, size.height * 0.26f))
                drawCircle(cloudWhite, radius = 22.dp.toPx(), center = Offset(size.width * 0.88f, size.height * 0.265f))

                // Subtle floating cartoon bubbles/dots
                drawCircle(Color(0xFFFFD43B).copy(alpha = 0.35f), radius = 8.dp.toPx(), center = Offset(size.width * 0.72f, size.height * 0.14f))
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.28f), radius = 10.dp.toPx(), center = Offset(size.width * 0.10f, size.height * 0.54f))
                drawCircle(Color(0xFFA78BFA).copy(alpha = 0.28f), radius = 9.dp.toPx(), center = Offset(size.width * 0.90f, size.height * 0.62f))
                drawCircle(Color(0xFF34D399).copy(alpha = 0.28f), radius = 7.dp.toPx(), center = Offset(size.width * 0.24f, size.height * 0.86f))
            }
    ) {
        content()
    }
}

@Composable
fun GameGlassPanel(
    modifier: Modifier = Modifier,
    accentBorder: Color = SubtleOutline,
    containerColor: Color = GlassPanelSurface,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    // Chunky 3D cartoon/comic card with solid bottom extrusion lip + bold rounded border!
    val comicLipColor = accentBorder.copy(alpha = 0.55f)
    Box(
        modifier = modifier
            .background(
                color = comicLipColor,
                shape = RoundedCornerShape(cornerRadius)
            )
            .padding(bottom = 5.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(2.5.dp, accentBorder),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun GlowActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    startColor: Color = ElectricBlue,
    endColor: Color = MysticViolet,
    testTagName: String? = null
) {
    val bookPalette = LocalBookPalette.current
    val resolvedStart = if (startColor == ElectricBlue) bookPalette.primary else startColor
    val resolvedEnd = if (endColor == MysticViolet) bookPalette.accent else endColor
    val btnModifier = modifier
        .height(58.dp)
        .let { if (testTagName != null) it.testTag(testTagName) else it }
    // Chunky 3D cartoon push-button with dark bottom bevel lip & top glossy shine!
    Box(
        modifier = btnModifier
            .background(
                color = if (enabled) Color(0xFF172554).copy(alpha = 0.35f) else SubtleOutline,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(bottom = 4.dp)
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = RoyalIndigoSurface
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = if (enabled) {
                            Brush.horizontalGradient(listOf(resolvedStart, resolvedEnd))
                        } else {
                            Brush.horizontalGradient(listOf(RoyalIndigoSurface, RoyalIndigoSurface))
                        },
                        shape = RoundedCornerShape(20.dp)
                    )
                    .border(
                        width = 2.2.dp,
                        color = if (enabled) Color.White.copy(alpha = 0.55f) else SubtleOutline,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) Color.White else MistBlueText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) Color.White else MistBlueText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GameTopBar(
    title: String,
    subtitle: String? = null,
    accentColor: Color = ElectricBlue,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    // Signature 3D Cartoon Royal-Blue Rounded Top Banner (matching mockup!)
    val headerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E3A99), shape = headerShape)
            .padding(bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1D6BFF), Color(0xFF1452CC))
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0C3487))
                    .padding(bottom = 3.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, Color(0xFF93C5FD), CircleShape)
                        .testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Torna indietro",
                        tint = Color(0xFF1452CC)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD6EAFF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun ProfessorFloatingButton(
    onClick: () -> Unit,
    isSpeaking: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "profOrbPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isSpeaking) 1.12f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 650 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "profScale"
    )

    Box(
        modifier = modifier
            .size(66.dp)
            .scale(pulse)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        LuminousCyan.copy(alpha = 0.9f),
                        ElectricBlue,
                        MysticViolet
                    )
                )
            )
            .border(2.5.dp, GoldReward, CircleShape)
            .clickable(onClick = onClick)
            .testTag("professor_floating_button"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_professor_avatar),
            contentDescription = "Chiama il Professore AI",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isSpeaking) EmeraldSuccess else GoldReward)
                .border(1.5.dp, MidnightVoid, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MidnightVoid,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
fun GradeCircleIndicator(
    grade: Float,
    label: String,
    size: Dp = 112.dp
) {
    val sweep = ((grade.coerceIn(0f, 10f)) / 10f) * 360f
    val ringColor = when {
        grade >= 8f -> EmeraldSuccess
        grade >= 6f -> GoldReward
        else -> AmberHint
    }
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = RoyalIndigoSurface,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(ringColor, LuminousCyan, ringColor)),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format("%.1f", grade),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 26.sp
                ),
                color = StarlightWhite
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MistBlueText,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
