package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BookThemePalette(
    val primary: Color = ElectricBlue,
    val accent: Color = LuminousCyan
)

val LocalBookPalette = staticCompositionLocalOf { BookThemePalette() }

private val ColorContainerPrimary = Color(0xFFDFEAFE)
private val ColorContainerSecondary = Color(0xFFECE4FF)
private val ColorContainerGold = Color(0xFFFFF3D6)

private val MondoProfessoreColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ColorContainerPrimary,
    onPrimaryContainer = Color(0xFF10347A),
    secondary = MysticViolet,
    onSecondary = Color.White,
    secondaryContainer = ColorContainerSecondary,
    onSecondaryContainer = Color(0xFF33187A),
    tertiary = GoldReward,
    onTertiary = Color.White,
    tertiaryContainer = ColorContainerGold,
    onTertiaryContainer = Color(0xFF5A3700),
    background = MidnightVoid,
    onBackground = StarlightWhite,
    surface = DeepNightBlue,
    onSurface = StarlightWhite,
    surfaceVariant = RoyalIndigoSurface,
    onSurfaceVariant = MistBlueText,
    outline = SubtleOutline,
    error = CoralAlert,
    onError = Color.White
)

val GameShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MondoProfessoreTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MondoProfessoreColorScheme,
        typography = Typography,
        shapes = GameShapes,
        content = content
    )
}
