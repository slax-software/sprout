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
data class SproutExtendedColors(
    val protein: Color,
    val proteinContainer: Color,
    val carbs: Color,
    val carbsContainer: Color,
    val fat: Color,
    val fatContainer: Color,
    val water: Color,
    val waterContainer: Color,
    val exercise: Color,
    val exerciseContainer: Color,
    val overBudget: Color,
    val overBudgetContainer: Color,
    val softMintSurface: Color,
)

private val LightExtendedColors = SproutExtendedColors(
    protein = ProteinCoral,
    proteinContainer = ProteinCoralContainer,
    carbs = CarbsAmber,
    carbsContainer = CarbsAmberContainer,
    fat = FatTeal,
    fatContainer = FatTealContainer,
    water = WaterAqua,
    waterContainer = WaterAquaContainer,
    exercise = ExerciseLime,
    exerciseContainer = ExerciseLimeContainer,
    overBudget = OverBudgetBrick,
    overBudgetContainer = OverBudgetContainer,
    softMintSurface = SoftMint,
)

private val DarkExtendedColors = SproutExtendedColors(
    protein = ProteinCoralDark,
    proteinContainer = Color(0xFF3A2019),
    carbs = CarbsAmberDark,
    carbsContainer = Color(0xFF352811),
    fat = FatTealDark,
    fatContainer = Color(0xFF162D33),
    water = WaterAquaDark,
    waterContainer = Color(0xFF15323B),
    exercise = ExerciseLimeDark,
    exerciseContainer = Color(0xFF1D3319),
    overBudget = OverBudgetDark,
    overBudgetContainer = Color(0xFF3B1B19),
    softMintSurface = Color(0xFF18281F),
)

val LocalSproutColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = DewySage,
    onPrimaryContainer = ForestGreenDeep,
    secondary = FatTeal,
    onSecondary = Color.White,
    secondaryContainer = FatTealContainer,
    onSecondaryContainer = Color(0xFF123F49),
    tertiary = ProteinCoral,
    onTertiary = Color.White,
    tertiaryContainer = ProteinCoralContainer,
    onTertiaryContainer = Color(0xFF5D2215),
    background = WarmAlabaster,
    onBackground = InkDark,
    surface = PureSurface,
    onSurface = InkDark,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = Color(0xFFF3F7EF),
    surfaceContainer = SoftSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE6EDE0),
    surfaceContainerHighest = Color(0xFFDFE7D8),
    outline = HairlineLight,
    outlineVariant = Color(0xFFE4ECE0),
    error = OverBudgetBrick,
    onError = Color.White,
    errorContainer = OverBudgetContainer,
    onErrorContainer = Color(0xFF6B1814),
)

private val DarkColorScheme = darkColorScheme(
    primary = MintBright,
    onPrimary = Color(0xFF0A2A1A),
    primaryContainer = DeepPineContainer,
    onPrimaryContainer = Color(0xFFB7EFCF),
    secondary = FatTealDark,
    onSecondary = Color(0xFF0B2E36),
    secondaryContainer = Color(0xFF19363D),
    onSecondaryContainer = Color(0xFFBFE7EF),
    tertiary = ProteinCoralDark,
    onTertiary = Color(0xFF3D140A),
    tertiaryContainer = Color(0xFF422219),
    onTertiaryContainer = Color(0xFFFBD5CB),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    surfaceContainerLowest = Color(0xFF0A100D),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = Color(0xFF233229),
    surfaceContainerHighest = Color(0xFF2B3C32),
    outline = HairlineDark,
    outlineVariant = Color(0xFF213027),
    error = OverBudgetDark,
    onError = Color(0xFF46100D),
    errorContainer = Color(0xFF481C19),
    onErrorContainer = Color(0xFFFFCFCB),
)

val SproutShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SproutTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSproutColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SproutShapes,
            content = content,
        )
    }
}

object SproutThemeExtras {
    val colors: SproutExtendedColors
        @Composable get() = LocalSproutColors.current
}
