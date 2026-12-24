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
import com.example.data.ClassColor

@Immutable
data class AcademicColors(
    val classesAccent: Color,
    val classesContainer: Color,
    val classesOnContainer: Color,
    val assignmentsAccent: Color,
    val assignmentsContainer: Color,
    val assignmentsOnContainer: Color,
    val examsAccent: Color,
    val examsContainer: Color,
    val examsOnContainer: Color,
    val successAccent: Color,
    val successContainer: Color,
    val successOnContainer: Color,
    val plumAccent: Color,
    val plumContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroHighlight: Color,
) {
    fun accentFor(colorKey: ClassColor): Color = when (colorKey) {
        ClassColor.TEAL -> heroStart
        ClassColor.COBALT -> classesAccent
        ClassColor.AMBER -> assignmentsAccent
        ClassColor.BERRY -> examsAccent
        ClassColor.SAGE -> successAccent
        ClassColor.PLUM -> plumAccent
    }

    fun containerFor(colorKey: ClassColor): Color = when (colorKey) {
        ClassColor.TEAL -> successContainer
        ClassColor.COBALT -> classesContainer
        ClassColor.AMBER -> assignmentsContainer
        ClassColor.BERRY -> examsContainer
        ClassColor.SAGE -> successContainer
        ClassColor.PLUM -> plumContainer
    }
}

private val LightAcademicColors = AcademicColors(
    classesAccent = ScholarSlate,
    classesContainer = ScholarSlateContainer,
    classesOnContainer = ScholarSlateOnContainer,
    assignmentsAccent = ScholarAmber,
    assignmentsContainer = ScholarAmberContainer,
    assignmentsOnContainer = ScholarAmberOnContainer,
    examsAccent = ScholarBerry,
    examsContainer = ScholarBerryContainer,
    examsOnContainer = ScholarBerryOnContainer,
    successAccent = ScholarSage,
    successContainer = ScholarSageContainer,
    successOnContainer = ScholarSageOnContainer,
    plumAccent = ScholarPlum,
    plumContainer = ScholarPlumContainer,
    heroStart = HeroTealTop,
    heroEnd = HeroTealBottom,
    heroHighlight = HeroWarmHighlight,
)

private val DarkAcademicColors = AcademicColors(
    classesAccent = DarkSlate,
    classesContainer = DarkSlateContainer,
    classesOnContainer = DarkSlateOnContainer,
    assignmentsAccent = DarkAmber,
    assignmentsContainer = DarkAmberContainer,
    assignmentsOnContainer = DarkAmberOnContainer,
    examsAccent = DarkBerry,
    examsContainer = DarkBerryContainer,
    examsOnContainer = DarkBerryOnContainer,
    successAccent = DarkSage,
    successContainer = DarkSageContainer,
    successOnContainer = DarkSageOnContainer,
    plumAccent = DarkPlum,
    plumContainer = DarkPlumContainer,
    heroStart = DarkHeroTealTop,
    heroEnd = DarkHeroTealBottom,
    heroHighlight = DarkAmber,
)

val LocalAcademicColors = staticCompositionLocalOf { LightAcademicColors }

private val LightColorScheme = lightColorScheme(
    primary = ScholarTeal,
    onPrimary = ScholarTealOnPrimary,
    primaryContainer = ScholarTealContainer,
    onPrimaryContainer = ScholarTealOnContainer,
    secondary = ScholarSlate,
    onSecondary = ScholarSlateOnSecondary,
    secondaryContainer = ScholarSlateContainer,
    onSecondaryContainer = ScholarSlateOnContainer,
    tertiary = ScholarAmber,
    onTertiary = ScholarAmberOnTertiary,
    tertiaryContainer = ScholarAmberContainer,
    onTertiaryContainer = ScholarAmberOnContainer,
    error = ScholarBerry,
    onError = Color.White,
    errorContainer = ScholarBerryContainer,
    onErrorContainer = ScholarBerryOnContainer,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = PaperSurface,
    surfaceContainer = PaperSurfaceVariant,
    surfaceContainerHigh = PaperSurfaceHigh,
    surfaceContainerHighest = PaperSurfaceHigh,
    outline = HairlineOutline,
    outlineVariant = HairlineOutlineVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTeal,
    onPrimary = DarkTealOnPrimary,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = DarkTealOnContainer,
    secondary = DarkSlate,
    onSecondary = DarkSlateOnSecondary,
    secondaryContainer = DarkSlateContainer,
    onSecondaryContainer = DarkSlateOnContainer,
    tertiary = DarkAmber,
    onTertiary = DarkAmberOnTertiary,
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = DarkAmberOnContainer,
    error = DarkBerry,
    onError = DarkBerryContainer,
    errorContainer = DarkBerryContainer,
    onErrorContainer = DarkBerryOnContainer,
    background = NightBackground,
    onBackground = NightInkPrimary,
    surface = NightSurface,
    onSurface = NightInkPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkSecondary,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceVariant,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = NightSurfaceHigh,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StudentReminderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val academicColors = if (darkTheme) DarkAcademicColors else LightAcademicColors

    CompositionLocalProvider(LocalAcademicColors provides academicColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
