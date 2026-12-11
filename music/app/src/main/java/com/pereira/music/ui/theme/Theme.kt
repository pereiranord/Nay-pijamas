package com.pereira.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pereira.music.R
import com.pereira.music.data.Settings

val Montserrat = FontFamily(
    Font(R.font.montserrat_500, FontWeight.Medium),
    Font(R.font.montserrat_600, FontWeight.SemiBold),
    Font(R.font.montserrat_700, FontWeight.Bold),
    Font(R.font.montserrat_800, FontWeight.ExtraBold),
)

object Palette {
    val Background = Color(0xFF0A0A0C)
    val Surface = Color(0xFF16161A)
    val SurfaceHigh = Color(0xFF222228)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9A9AA2)
    val TextTertiary = Color(0xFF5E5E66)
    val Accent = Color(0xFFF08080)
    val Glass = Color(0x6624242A)
    val GlassBorder = Color(0x22FFFFFF)
}

private fun t(size: Int, weight: FontWeight, line: Int = (size * 1.25).toInt(), spacing: Float = 0f) =
    TextStyle(fontFamily = Montserrat, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

private val typography = Typography(
    displayLarge = t(40, FontWeight.ExtraBold, 44, -1f),
    displayMedium = t(34, FontWeight.ExtraBold, 40, -0.8f),
    headlineLarge = t(30, FontWeight.ExtraBold, 36, -0.6f),
    headlineMedium = t(26, FontWeight.Bold, 32, -0.4f),
    headlineSmall = t(22, FontWeight.Bold, 28, -0.3f),
    titleLarge = t(20, FontWeight.Bold, 26, -0.2f),
    titleMedium = t(17, FontWeight.Bold, 22),
    titleSmall = t(15, FontWeight.SemiBold, 20),
    bodyLarge = t(16, FontWeight.Medium, 22),
    bodyMedium = t(14, FontWeight.Medium, 20),
    bodySmall = t(12, FontWeight.Medium, 16),
    labelLarge = t(14, FontWeight.Bold, 18),
    labelMedium = t(12, FontWeight.SemiBold, 16),
    labelSmall = t(11, FontWeight.SemiBold, 14, 0.3f),
)

val LocalSettings = compositionLocalOf { Settings() }

@Composable
fun MusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Accent,
            onPrimary = Color.Black,
            background = Palette.Background,
            onBackground = Palette.TextPrimary,
            surface = Palette.Surface,
            onSurface = Palette.TextPrimary,
            surfaceVariant = Palette.SurfaceHigh,
            onSurfaceVariant = Palette.TextSecondary,
            secondaryContainer = Palette.SurfaceHigh,
            onSecondaryContainer = Palette.TextPrimary,
            surfaceContainer = Palette.Surface,
            surfaceContainerHigh = Palette.SurfaceHigh,
            surfaceContainerHighest = Color(0xFF2A2A31),
            outline = Color(0xFF3A3A42),
            outlineVariant = Color(0xFF2A2A31),
        ),
        typography = typography,
        content = content,
    )
}
