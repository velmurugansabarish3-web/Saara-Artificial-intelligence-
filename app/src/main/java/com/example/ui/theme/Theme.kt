package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SaaraDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = DeepVioletContainer,
    onPrimaryContainer = GlowLavender,
    secondary = SoftAmethyst,
    onSecondary = ObsidianBlack,
    secondaryContainer = PurpleElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanSpark,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DeepNight,
    onSurface = TextPrimary,
    surfaceVariant = PurpleCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepNight,
    surfaceContainer = DeepPurpleSurface,
    surfaceContainerHigh = PurpleCard,
    surfaceContainerHighest = PurpleElevated,
    outline = PurpleBorder,
    outlineVariant = Color(0xFF281C47),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseErrorContainer,
    onErrorContainer = Color(0xFFFFD9E0)
)

val SaaraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SaaraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SaaraDarkColorScheme,
        typography = SaaraTypography,
        shapes = SaaraShapes,
        content = content
    )
}
