package com.example.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val color: Color,
    val startXFrac: Float
)

/**
 * Festive confetti & star burst overlay triggered on correct quiz answers,
 * completed paragraphs, or graded tests!
 */
@Composable
fun CelebrationParticlesOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val palette = listOf(
            ElectricBlue,
            EmeraldSuccess,
            AmberHint,
            MagentaSpark,
            MysticViolet,
            Color(0xFFFFCA28),
            LuminousCyan
        )
        val rng = Random(triggerKey * 31 + 7)
        List(44) {
            ConfettiParticle(
                angleRad = (rng.nextFloat() * 2f * PI).toFloat(),
                speed = 260f + rng.nextFloat() * 520f,
                radius = 5f + rng.nextFloat() * 8f,
                color = palette[rng.nextInt(palette.size)],
                startXFrac = 0.2f + rng.nextFloat() * 0.6f
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val originY = size.height * 0.34f
        val alpha = (1f - p).coerceIn(0f, 1f)
        particles.forEach { pt ->
            val originX = size.width * pt.startXFrac
            val dx = cos(pt.angleRad) * pt.speed * p
            val dy = sin(pt.angleRad) * pt.speed * p + (420f * p * p) // gentle gravity arc
            drawCircle(
                color = pt.color.copy(alpha = alpha),
                radius = pt.radius * (1f - p * 0.35f),
                center = Offset(originX + dx, originY + dy)
            )
        }
    }
}

/**
 * Subtle animated ambient sparkles for vibrant educational headers.
 */
@Composable
fun AmbientSparkleLayer(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ambientSparkles")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparklePhase"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val spots = listOf(
            Triple(0.12f, 0.22f, 0f),
            Triple(0.84f, 0.18f, 1.5f),
            Triple(0.72f, 0.72f, 3.1f),
            Triple(0.24f, 0.78f, 4.4f),
            Triple(0.52f, 0.30f, 2.2f)
        )
        spots.forEach { (xf, yf, offset) ->
            val pulse = (0.35f + 0.65f * ((sin(phase + offset) + 1f) / 2f))
            drawCircle(
                color = accentColor.copy(alpha = 0.22f * pulse),
                radius = 5f + 6f * pulse,
                center = Offset(size.width * xf, size.height * yf)
            )
        }
    }
}
