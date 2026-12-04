package com.pereiranord.ilhadinamica.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.Accent
import com.pereiranord.ilhadinamica.data.AppTheme
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.state

/**
 * Colors of the app. Dark mode is graphite (never pure black); light mode is a cool pearl grey.
 * The accent defaults to "Aurora": an icy blue that fades into violet.
 */
@Immutable
data class IlhaColors(
    val dark: Boolean,
    val bg: Color,
    val bg2: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val glass: Color,
    val line: Color,
    val lineStrong: Color,
    val fg: Color,
    val fg2: Color,
    val fg3: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val ok: Color = Color(0xFF4FDFA0),
    val warn: Color = Color(0xFFFFC46B),
    val danger: Color = Color(0xFFFF6B7A),
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
)

@Immutable
data class IlhaShapes(val scale: Float) {
    fun r(base: Dp): Dp = base * scale
}

val LocalIlha = staticCompositionLocalOf { darkColors(Accent.AURORA, null) }
val LocalShapes = staticCompositionLocalOf { IlhaShapes(1f) }

private fun accentPair(accent: Accent, dynamic: Pair<Color, Color>?): Pair<Color, Color> = when (accent) {
    Accent.AURORA -> Color(0xFF8FC3FF) to Color(0xFFB79CFF)
    Accent.SKY -> Color(0xFF6CB8FF) to Color(0xFF6FE3FF)
    Accent.VIOLET -> Color(0xFFB79CFF) to Color(0xFFF0A6FF)
    Accent.MINT -> Color(0xFF5EE6A8) to Color(0xFF6FD3FF)
    Accent.AMBER -> Color(0xFFFFC857) to Color(0xFFFF9F6B)
    Accent.ROSE -> Color(0xFFFF8FB1) to Color(0xFFFFB38A)
    Accent.MONET -> dynamic ?: (Color(0xFF8FC3FF) to Color(0xFFB79CFF))
}

fun darkColors(accent: Accent, dynamic: Pair<Color, Color>?): IlhaColors {
    val (a, b) = accentPair(accent, dynamic)
    return IlhaColors(
        dark = true,
        bg = Color(0xFF121419), bg2 = Color(0xFF181B21),
        surface = Color(0xFF1E2128), surfaceHigh = Color(0xFF282C34),
        glass = Color(0xFF23262D),
        line = Color(0x14FFFFFF), lineStrong = Color(0x29FFFFFF),
        fg = Color(0xFFF3F5F8), fg2 = Color(0xFFB6BCC5), fg3 = Color(0xFF858B95),
        accent = a, accent2 = b, onAccent = Color(0xFF0E1015),
        blobA = a.copy(alpha = 0.30f), blobB = b.copy(alpha = 0.26f), blobC = Color(0xFF4FDFA0).copy(alpha = 0.10f),
    )
}

fun lightColors(accent: Accent, dynamic: Pair<Color, Color>?): IlhaColors {
    val (a0, b0) = accentPair(accent, dynamic)
    // darker accents so text and icons stay readable on light glass
    val a = Color(a0.red * 0.62f, a0.green * 0.62f, a0.blue * 0.72f)
    val b = Color(b0.red * 0.66f, b0.green * 0.6f, b0.blue * 0.75f)
    return IlhaColors(
        dark = false,
        bg = Color(0xFFE9ECF1), bg2 = Color(0xFFF2F4F7),
        surface = Color(0xFFFFFFFF), surfaceHigh = Color(0xFFF1F3F7),
        glass = Color(0xFFFFFFFF),
        line = Color(0x14000000), lineStrong = Color(0x24000000),
        fg = Color(0xFF14171C), fg2 = Color(0xFF4D545E), fg3 = Color(0xFF7D848F),
        accent = a, accent2 = b, onAccent = Color.White,
        blobA = a0.copy(alpha = 0.45f), blobB = b0.copy(alpha = 0.40f), blobC = Color(0xFF4FDFA0).copy(alpha = 0.18f),
    )
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun inter(weight: FontWeight) = Font(R.font.inter_variable, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

val Inter = FontFamily(
    inter(FontWeight.Normal), inter(FontWeight.Medium), inter(FontWeight.SemiBold), inter(FontWeight.Bold), inter(FontWeight.ExtraBold),
)

private val IlhaType = Typography(
    displaySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-1.1).sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.8).sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = (-0.15).sp),
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.6.sp),
)

@Composable
fun IlhaTheme(content: @Composable () -> Unit) {
    val theme by Settings.appTheme.state()
    val accent by Settings.accent.state()
    val corner by Settings.cornerScale.state()
    val dark = when (theme) {
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    val dynamic = if (Build.VERSION.SDK_INT >= 31) {
        val s = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        s.primary to s.tertiary
    } else null
    val colors = if (dark) darkColors(accent, dynamic) else lightColors(accent, dynamic)
    val scheme = if (dark) darkColorScheme(
        primary = colors.accent, onPrimary = colors.onAccent, secondary = colors.accent2, tertiary = colors.accent2,
        background = colors.bg, surface = colors.surface, onSurface = colors.fg, onBackground = colors.fg,
        surfaceVariant = colors.surfaceHigh, onSurfaceVariant = colors.fg2, outline = colors.lineStrong, error = colors.danger,
    ) else lightColorScheme(
        primary = colors.accent, onPrimary = colors.onAccent, secondary = colors.accent2, tertiary = colors.accent2,
        background = colors.bg, surface = colors.surface, onSurface = colors.fg, onBackground = colors.fg,
        surfaceVariant = colors.surfaceHigh, onSurfaceVariant = colors.fg2, outline = colors.lineStrong, error = colors.danger,
    )
    CompositionLocalProvider(LocalIlha provides colors, LocalShapes provides IlhaShapes(corner)) {
        MaterialTheme(colorScheme = scheme, typography = IlhaType, content = content)
    }
}

