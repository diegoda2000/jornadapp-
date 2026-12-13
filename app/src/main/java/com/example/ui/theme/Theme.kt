package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class JornadappSemanticColors(
    val overtimeAccent: Color,
    val overtimeContainer: Color,
    val netPositive: Color,
    val deductionNegative: Color,
    val outOfContractSurface: Color,
    val subtleBorder: Color,
    val skyHighlight: Color
)

val LocalJornadappColors = staticCompositionLocalOf {
    JornadappSemanticColors(
        overtimeAccent = OvertimeAmberDark,
        overtimeContainer = OvertimeContainerDark,
        netPositive = PositiveCyanDark,
        deductionNegative = DeductionRoseDark,
        outOfContractSurface = OutOfContractDark,
        subtleBorder = SkyStrokeDark,
        skyHighlight = IceBlueHighlight
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = SkyBluePrimary,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepSkyContainer,
    onPrimaryContainer = IceBlueHighlight,
    secondary = IceBlueHighlight,
    onSecondary = ObsidianBlack,
    secondaryContainer = SlateElevated,
    onSecondaryContainer = TextSnow,
    tertiary = PositiveCyanDark,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextSnow,
    surface = CharcoalSurface,
    onSurface = TextSnow,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = TextMist,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = SlateElevated,
    outline = SkyStrokeDark,
    outlineVariant = Color(0xFF1F2A38),
    error = DeductionRoseDark,
    onError = ObsidianBlack
)

private val LightColorScheme = lightColorScheme(
    primary = SkyBlueLightPrimary,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueLightContainer,
    onPrimaryContainer = SkyBlueOnContainer,
    secondary = InkBlack,
    onSecondary = PureWhite,
    secondaryContainer = SoftIceCard,
    onSecondaryContainer = InkBlack,
    tertiary = PositiveCyanLight,
    onTertiary = PureWhite,
    background = CloudWhite,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = SoftIceCard,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = CloudWhite,
    surfaceContainer = SoftIceCard,
    surfaceContainerHigh = Color(0xFFE1ECF8),
    outline = CrispBorderLight,
    outlineVariant = Color(0xFFE3ECF5),
    error = DeductionRoseLight,
    onError = PureWhite
)

private val JornadappShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JornadappTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        JornadappSemanticColors(
            overtimeAccent = OvertimeAmberDark,
            overtimeContainer = OvertimeContainerDark,
            netPositive = PositiveCyanDark,
            deductionNegative = DeductionRoseDark,
            outOfContractSurface = OutOfContractDark,
            subtleBorder = SkyStrokeDark,
            skyHighlight = IceBlueHighlight
        )
    } else {
        JornadappSemanticColors(
            overtimeAccent = OvertimeAmberLight,
            overtimeContainer = OvertimeContainerLight,
            netPositive = PositiveCyanLight,
            deductionNegative = DeductionRoseLight,
            outOfContractSurface = OutOfContractLight,
            subtleBorder = CrispBorderLight,
            skyHighlight = SkyBlueLightPrimary
        )
    }

    CompositionLocalProvider(LocalJornadappColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JornadappTypography,
            shapes = JornadappShapes,
            content = content
        )
    }
}
