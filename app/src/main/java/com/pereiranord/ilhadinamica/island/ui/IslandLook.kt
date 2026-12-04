package com.pereiranord.ilhadinamica.island.ui

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.pereiranord.ilhadinamica.data.ButtonStyle
import com.pereiranord.ilhadinamica.data.CardDesign
import com.pereiranord.ilhadinamica.data.CollapsedMode
import com.pereiranord.ilhadinamica.data.IconShape
import com.pereiranord.ilhadinamica.data.IslandEffect
import com.pereiranord.ilhadinamica.data.IslandStyle
import com.pereiranord.ilhadinamica.data.MotionPreset
import com.pereiranord.ilhadinamica.data.PlayerBackground
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.TextSize

/** Everything the island needs to draw itself, read once from settings (and re-read when they change). */
@Immutable
data class IslandLook(
    val style: IslandStyle = IslandStyle.GLASS,
    val surface: Color = Color(0xFF1B1E23),
    val surfaceHigh: Color = Color(0xFF2A2E35),
    val onSurface: Color = Color(0xFFF4F6F8),
    val onSurfaceDim: Color = Color(0xFFAEB4BC),
    val accent: Color = Color(0xFF8FB8FF),
    val accent2: Color = Color(0xFFB79CFF),
    val glassTint: Float = 0.75f,
    val glassBlur: Float = 40f,
    val idleW: Float = 30f,
    val idleH: Float = 30f,
    val offsetX: Float = 0f,
    val offsetY: Float = 8f,
    val roundness: Float = 1f,
    val expandedCorner: Float = 30f,
    val expandedWidth: Float = 360f,
    val compactWidth: Float = 176f,
    val collapsedMode: CollapsedMode = CollapsedMode.CUTOUT,
    val border: Float = 0f,
    val collapsedAlpha: Float = 1f,
    val effect: IslandEffect = IslandEffect.GLOW,
    val entryFlash: Boolean = true,
    val motion: MotionPreset = MotionPreset.WIGGLY,
    val speed: Float = 1f,
    val reduceMotion: Boolean = false,
    val batteryRing: Boolean = false,
    val batteryRingWidth: Float = 2.5f,
    val privacyDot: Boolean = false,
    val sideBubbles: Boolean = true,
    val cardDesign: CardDesign = CardDesign.EXPRESSIVE,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val buttonStyle: ButtonStyle = ButtonStyle.TONAL,
    val textScale: Float = 1f,
    val showAppIcon: Boolean = true,
    val coverRotating: Boolean = false,
    val coverColors: Boolean = true,
    val playerBackground: PlayerBackground = PlayerBackground.GLOW,
    val equalizer: Boolean = true,
    val playerSlider: Boolean = true,
    val quickReply: Boolean = true,
) {
    companion object {
        fun read(context: Context): IslandLook {
            val style = Settings.style.get()
            val base = IslandLook(
                style = style,
                glassTint = Settings.glassTint.get(),
                glassBlur = Settings.glassBlur.get(),
                idleW = Settings.width.get(),
                idleH = Settings.height.get(),
                offsetX = Settings.offsetX.get(),
                offsetY = Settings.offsetY.get(),
                roundness = Settings.roundness.get(),
                expandedCorner = Settings.expandedCorner.get(),
                expandedWidth = Settings.expandedWidth.get(),
                compactWidth = Settings.compactWidth.get(),
                collapsedMode = Settings.collapsedMode.get(),
                border = Settings.borderWidth.get(),
                collapsedAlpha = Settings.collapsedAlpha.get(),
                effect = Settings.effect.get(),
                entryFlash = Settings.entryColorFlash.get(),
                motion = Settings.motion.get(),
                speed = Settings.animSpeed.get(),
                reduceMotion = Settings.reduceAnimations.get(),
                batteryRing = Settings.batteryRing.get(),
                batteryRingWidth = Settings.batteryRingWidth.get(),
                privacyDot = Settings.privacyIndicator.get(),
                sideBubbles = Settings.sideBubbles.get(),
                cardDesign = Settings.cardDesign.get(),
                iconShape = Settings.iconShape.get(),
                buttonStyle = Settings.buttonStyle.get(),
                textScale = Settings.textSize.get().scale,
                showAppIcon = Settings.showAppIcon.get(),
                coverRotating = Settings.playerCoverRotating.get(),
                coverColors = Settings.playerCoverColors.get(),
                playerBackground = Settings.playerBackground.get(),
                equalizer = Settings.playerEqualizer.get(),
                playerSlider = Settings.playerShowSlider.get(),
                quickReply = Settings.quickReply.get(),
            )
            return base.withStyle(context, style)
        }

        fun IslandLook.withStyle(context: Context?, style: IslandStyle): IslandLook = when (style) {
            IslandStyle.GLASS -> copy(
                style = style,
                surface = Color(0xFF1E2127), surfaceHigh = Color(0x33FFFFFF),
                onSurface = Color(0xFFF6F8FA), onSurfaceDim = Color(0xFFC2C8D0),
                accent = Color(0xFF8FC3FF), accent2 = Color(0xFFB79CFF),
            )
            IslandStyle.AMOLED -> copy(
                style = style,
                surface = Color.Black, surfaceHigh = Color(0xFF1C1C1E),
                onSurface = Color.White, onSurfaceDim = Color(0xFF9A9AA0),
                accent = Color(0xFF8FC3FF), accent2 = Color(0xFFB79CFF),
            )
            IslandStyle.MATERIAL -> {
                val scheme = if (context != null && Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(context) else null
                if (scheme != null) copy(
                    style = style,
                    surface = scheme.surfaceContainerHigh, surfaceHigh = scheme.surfaceContainerHighest,
                    onSurface = scheme.onSurface, onSurfaceDim = scheme.onSurfaceVariant,
                    accent = scheme.primary, accent2 = scheme.tertiary,
                ) else copy(
                    style = style,
                    surface = Color(0xFF2B2930), surfaceHigh = Color(0xFF36343B),
                    onSurface = Color(0xFFE6E0E9), onSurfaceDim = Color(0xFFCAC4D0),
                    accent = Color(0xFFD0BCFF), accent2 = Color(0xFFEFB8C8),
                )
            }
        }
    }
}
