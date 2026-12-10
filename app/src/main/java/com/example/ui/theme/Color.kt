package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianBlack = Color(0xFF07040D)
val DeepNight = Color(0xFF0D0817)
val DeepPurpleSurface = Color(0xFF140C24)
val PurpleCard = Color(0xFF1C1233)
val PurpleElevated = Color(0xFF261945)
val PurpleBorder = Color(0xFF392766)

val ElectricViolet = Color(0xFF8B5CF6)
val VividViolet = Color(0xFFA855F7)
val SoftAmethyst = Color(0xFFC084FC)
val GlowLavender = Color(0xFFE9D5FF)
val DeepVioletContainer = Color(0xFF3B1E6D)

val CyanSpark = Color(0xFF38BDF8)
val EmeraldSuccess = Color(0xFF34D399)
val AmberWarning = Color(0xFFFBBF24)
val RoseError = Color(0xFFF43F5E)
val RoseErrorContainer = Color(0xFF4C1124)

val TextPrimary = Color(0xFFF5F3FF)
val TextSecondary = Color(0xFFC4B5FD)
val TextMuted = Color(0xFF9488B5)

val VioletGlowBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF7C3AED),
        Color(0xFFA855F7),
        Color(0xFFEC4899).copy(alpha = 0.85f)
    )
)

val ObsidianGradientBrush = Brush.verticalGradient(
    colors = listOf(
        ObsidianBlack,
        DeepNight,
        Color(0xFF120924),
        ObsidianBlack
    )
)

val CardGradientBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF1E1338),
        Color(0xFF130B24)
    )
)
