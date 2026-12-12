package com.vivek.agriflow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Palette: leaf green (growth), harvest amber (money / market) and soil brown (land).
private val Leaf10 = Color(0xFF00210B)
private val Leaf30 = Color(0xFF0F5223)
private val Leaf40 = Color(0xFF1B6B33)
private val Leaf80 = Color(0xFF8FD99A)
private val Leaf90 = Color(0xFFB7F2BC)
private val Leaf95 = Color(0xFFDDF8DD)

private val Harvest30 = Color(0xFF5B4300)
private val Harvest40 = Color(0xFF795900)
private val Harvest80 = Color(0xFFF2C14E)
private val Harvest90 = Color(0xFFFFDF9C)

private val Soil30 = Color(0xFF5A3F2A)
private val Soil40 = Color(0xFF74563F)
private val Soil80 = Color(0xFFE3BFA2)
private val Soil90 = Color(0xFFFFDCC4)

private val LightColorScheme = lightColorScheme(
    primary = Leaf40,
    onPrimary = Color.White,
    primaryContainer = Leaf90,
    onPrimaryContainer = Leaf10,
    secondary = Harvest40,
    onSecondary = Color.White,
    secondaryContainer = Harvest90,
    onSecondaryContainer = Color(0xFF261A00),
    tertiary = Soil40,
    onTertiary = Color.White,
    tertiaryContainer = Soil90,
    onTertiaryContainer = Color(0xFF2B1605),
    background = Color(0xFFF7FBF2),
    onBackground = Color(0xFF181D17),
    surface = Color(0xFFF7FBF2),
    onSurface = Color(0xFF181D17),
    surfaceVariant = Color(0xFFDDE5D9),
    onSurfaceVariant = Color(0xFF414941),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F5EC),
    surfaceContainer = Color(0xFFEBEFE6),
    surfaceContainerHigh = Color(0xFFE6EAE1),
    surfaceContainerHighest = Color(0xFFE0E4DB),
    outline = Color(0xFF717970),
    outlineVariant = Color(0xFFC1C9BE),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColorScheme = darkColorScheme(
    primary = Leaf80,
    onPrimary = Color(0xFF003916),
    primaryContainer = Leaf30,
    onPrimaryContainer = Leaf90,
    secondary = Harvest80,
    onSecondary = Color(0xFF402D00),
    secondaryContainer = Harvest30,
    onSecondaryContainer = Harvest90,
    tertiary = Soil80,
    onTertiary = Color(0xFF422B17),
    tertiaryContainer = Soil30,
    onTertiaryContainer = Soil90,
    background = Color(0xFF101510),
    onBackground = Color(0xFFDFE4DA),
    surface = Color(0xFF101510),
    onSurface = Color(0xFFDFE4DA),
    surfaceVariant = Color(0xFF414941),
    onSurfaceVariant = Color(0xFFC1C9BE),
    surfaceContainerLowest = Color(0xFF0B0F0B),
    surfaceContainerLow = Color(0xFF181D18),
    surfaceContainer = Color(0xFF1C211C),
    surfaceContainerHigh = Color(0xFF262B26),
    surfaceContainerHighest = Color(0xFF313631),
    outline = Color(0xFF8B9389),
    outlineVariant = Color(0xFF414941),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/**
 * Semantic colours that Material's scheme doesn't cover: money in / money out and
 * "safe vs. risky" states that appear across weather, mandi and finance screens.
 */
@Immutable
data class AgriExtendedColors(
    val positive: Color,
    val positiveContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
)

private val LightExtended = AgriExtendedColors(
    positive = Color(0xFF1B7F3B),
    positiveContainer = Leaf95,
    negative = Color(0xFFC62828),
    negativeContainer = Color(0xFFFFE3E0),
    warning = Color(0xFFB26A00),
    warningContainer = Color(0xFFFFEBC7),
    heroStart = Color(0xFF145C2B),
    heroEnd = Color(0xFF2E8B47),
)

private val DarkExtended = AgriExtendedColors(
    positive = Color(0xFF7DDB92),
    positiveContainer = Color(0xFF123A1E),
    negative = Color(0xFFFF8A80),
    negativeContainer = Color(0xFF4A1512),
    warning = Color(0xFFFFC266),
    warningContainer = Color(0xFF3F2C00),
    heroStart = Color(0xFF0C3318),
    heroEnd = Color(0xFF1B5A2E),
)

val LocalAgriColors = staticCompositionLocalOf { LightExtended }

private val AgriTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.SemiBold),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
        // Slightly larger body text: many users read outdoors in bright sunlight.
        bodyLarge = bodyLarge.copy(fontSize = 17.sp, lineHeight = 24.sp),
    )
}

private val AgriShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AgriFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAgriColors provides if (darkTheme) DarkExtended else LightExtended) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AgriTypography,
            shapes = AgriShapes,
            content = content,
        )
    }
}

/** Shorthand: `AgriTheme.colors.positive`. */
object AgriTheme {
    val colors: AgriExtendedColors
        @Composable get() = LocalAgriColors.current
}
