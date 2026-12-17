package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SimsSemanticColors(
    val physicsCyan: Color,
    val kinematicCoral: Color,
    val validEmerald: Color,
    val styleAmber: Color,
    val ragViolet: Color,
    val gridLine: Color
)

val LocalSimsColors = staticCompositionLocalOf {
    SimsSemanticColors(
        physicsCyan = ElectricCyan,
        kinematicCoral = CoralAccent,
        validEmerald = EmeraldValid,
        styleAmber = AmberStyle,
        ragViolet = VioletRag,
        gridLine = SlateOutline
    )
}

private val SimsDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = TextPrimaryDark,
    secondary = CoralAccent,
    onSecondary = Color(0xFF2C030F),
    secondaryContainer = CoralContainer,
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = EmeraldValid,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = SlateOutline,
    outlineVariant = Color(0xFF1E293B),
    error = CoralAccent
)

private val SimsLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = Color(0xFF082F49),
    secondary = CrimsonAccent,
    onSecondary = Color.White,
    secondaryContainer = CrimsonContainer,
    onSecondaryContainer = Color(0xFF4C0519),
    tertiary = EmeraldLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = PaperBgLight,
    onBackground = TextPrimaryLight,
    surface = CardSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = CardElevatedLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = CrimsonAccent
)

private val SimsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SimsLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SimsDarkColorScheme else SimsLightColorScheme
    val semanticColors = if (darkTheme) {
        SimsSemanticColors(
            physicsCyan = ElectricCyan,
            kinematicCoral = CoralAccent,
            validEmerald = EmeraldValid,
            styleAmber = AmberStyle,
            ragViolet = VioletRag,
            gridLine = SlateOutline
        )
    } else {
        SimsSemanticColors(
            physicsCyan = CobaltPrimary,
            kinematicCoral = CrimsonAccent,
            validEmerald = EmeraldLight,
            styleAmber = Color(0xFFD97706),
            ragViolet = Color(0xFF7C3AED),
            gridLine = OutlineLight
        )
    }

    CompositionLocalProvider(LocalSimsColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SimsTypography,
            shapes = SimsShapes,
            content = content
        )
    }
}
