package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorContainerPrimary = androidx.compose.ui.graphics.Color(0xFF17357A)
private val ColorContainerSecondary = androidx.compose.ui.graphics.Color(0xFF33206B)
private val ColorContainerGold = androidx.compose.ui.graphics.Color(0xFF473409)

private val MondoProfessoreColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = StarlightWhite,
    primaryContainer = ColorContainerPrimary,
    onPrimaryContainer = LuminousCyan,
    secondary = MysticViolet,
    onSecondary = StarlightWhite,
    secondaryContainer = ColorContainerSecondary,
    onSecondaryContainer = StarlightWhite,
    tertiary = GoldReward,
    onTertiary = MidnightVoid,
    tertiaryContainer = ColorContainerGold,
    onTertiaryContainer = GoldReward,
    background = MidnightVoid,
    onBackground = StarlightWhite,
    surface = DeepNightBlue,
    onSurface = StarlightWhite,
    surfaceVariant = RoyalIndigoSurface,
    onSurfaceVariant = MistBlueText,
    outline = SubtleOutline,
    error = CoralAlert,
    onError = StarlightWhite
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
