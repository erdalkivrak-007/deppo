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
data class WorkbenchExtendedColors(
    val surfaceElevated: Color,
    val hairlineBorder: Color,
    val blueprintGrid: Color,
    val cellBody: Color,
    val nickelStripFill: Color,
    val nickelStripBorder: Color,
    val spotWeldDot: Color,
    val positiveAccent: Color,
    val negativeAccent: Color,
    val cautionContainer: Color,
    val onCautionContainer: Color,
    val cautionAccent: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val successAccent: Color
)

val LocalWorkbenchColors = staticCompositionLocalOf {
    WorkbenchExtendedColors(
        surfaceElevated = LightSurfaceElevated,
        hairlineBorder = LightOutline,
        blueprintGrid = BlueprintGridLight,
        cellBody = CellBodyCobaltLight,
        nickelStripFill = NickelStripMetalLight,
        nickelStripBorder = NickelStripBorderLight,
        spotWeldDot = SpotWeldDotColor,
        positiveAccent = PositiveRedAccent,
        negativeAccent = NegativeSlateAccent,
        cautionContainer = LightSecondaryContainer,
        onCautionContainer = LightOnSecondaryContainer,
        cautionAccent = LightSecondary,
        successContainer = LightTertiaryContainer,
        onSuccessContainer = LightOnTertiaryContainer,
        successAccent = LightTertiary
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineStrong
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineStrong
)

private val WorkbenchShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BatteryArchitectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        WorkbenchExtendedColors(
            surfaceElevated = DarkSurfaceElevated,
            hairlineBorder = DarkOutline,
            blueprintGrid = BlueprintGridDark,
            cellBody = CellBodyCobaltDark,
            nickelStripFill = NickelStripMetalDark,
            nickelStripBorder = NickelStripBorderDark,
            spotWeldDot = SpotWeldDotColor,
            positiveAccent = PositiveRedAccent,
            negativeAccent = NegativeSlateAccent,
            cautionContainer = DarkSecondaryContainer,
            onCautionContainer = DarkOnSecondaryContainer,
            cautionAccent = DarkSecondary,
            successContainer = DarkTertiaryContainer,
            onSuccessContainer = DarkOnTertiaryContainer,
            successAccent = DarkTertiary
        )
    } else {
        WorkbenchExtendedColors(
            surfaceElevated = LightSurfaceElevated,
            hairlineBorder = LightOutline,
            blueprintGrid = BlueprintGridLight,
            cellBody = CellBodyCobaltLight,
            nickelStripFill = NickelStripMetalLight,
            nickelStripBorder = NickelStripBorderLight,
            spotWeldDot = SpotWeldDotColor,
            positiveAccent = PositiveRedAccent,
            negativeAccent = NegativeSlateAccent,
            cautionContainer = LightSecondaryContainer,
            onCautionContainer = LightOnSecondaryContainer,
            cautionAccent = LightSecondary,
            successContainer = LightTertiaryContainer,
            onSuccessContainer = LightOnTertiaryContainer,
            successAccent = LightTertiary
        )
    }

    CompositionLocalProvider(LocalWorkbenchColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WorkbenchTypography,
            shapes = WorkbenchShapes,
            content = content
        )
    }
}
