package com.pereiranord.ilhadinamica.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.pereiranord.ilhadinamica.data.state
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.ui.theme.LocalShapes
import kotlin.math.roundToInt

/** iOS-like switch whose thumb stretches while it travels (same jelly as the tab bar). */
@Composable
fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = LocalIlha.current
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val pos by animateFloatAsState(if (checked) 1f else 0f, spring(0.62f, 420f), label = "pos")
    val stretch by animateDpAsState(if (pressed) 30.dp else 24.dp, spring(0.6f, 500f), label = "stretch")
    val track by animateColorAsState(if (checked) c.accent else c.fg.copy(alpha = if (c.dark) 0.16f else 0.14f), label = "track")
    Box(
        Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .size(52.dp, 32.dp)
            .clip(CircleShape)
            .background(track)
            .clickable(press, null, enabled = enabled) { onChange(!checked) }
            .padding(4.dp),
    ) {
        val travel = with(LocalDensity.current) { (44.dp - stretch).toPx() }
        Box(
            Modifier
                .offset { IntOffset((travel * pos).roundToInt(), 0) }
                .size(stretch, 24.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.06f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Rounded.Check, null, Modifier.size(14.dp).alpha(pos), tint = c.accent.copy(alpha = 0.95f))
        }
    }
}

/** Rounded colored square holding an icon, at the start of setting rows. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 38.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(LocalShapes.current.r(size * 0.32f))).background(tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, Modifier.size(size * 0.55f), tint = tint) }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), modifier.padding(start = 6.dp, top = 22.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelSmall, color = LocalIlha.current.fg3,
    )
}

/** A group of setting rows on one glass panel, separated by hairlines. */
@Composable
fun SettingsGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    GlassPanel(modifier.fillMaxWidth(), radius = 24.dp) {
        Column(Modifier.padding(vertical = 4.dp), content = content)
    }
}

@Composable
fun RowDivider() {
    Box(Modifier.padding(start = 66.dp).fillMaxWidth().height(0.6.dp).background(LocalIlha.current.line))
}

@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    tint: Color = LocalIlha.current.accent,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = LocalIlha.current
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.98f else 1f, spring(0.6f, Spring.StiffnessMedium), label = "s")
    Row(
        modifier
            .fillMaxWidth()
            .scale(s)
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (onClick != null) Modifier.clickable(press, null, enabled = enabled, onClick = onClick) else Modifier)
            .heightIn(min = 60.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBadge(icon, tint)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.fg)
            if (!summary.isNullOrBlank()) Text(summary, style = MaterialTheme.typography.bodySmall, color = c.fg2)
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    summary: String? = null,
    icon: ImageVector? = null,
    tint: Color = LocalIlha.current.accent,
    enabled: Boolean = true,
) {
    SettingRow(title, summary = summary, icon = icon, tint = tint, enabled = enabled, onClick = { onChange(!checked) }) {
        GlassSwitch(checked, onChange, enabled)
    }
}

@Composable
fun NavRow(title: String, summary: String? = null, icon: ImageVector? = null, tint: Color = LocalIlha.current.accent, value: String? = null, onClick: () -> Unit) {
    val c = LocalIlha.current
    SettingRow(title, summary = summary, icon = icon, tint = tint, onClick = onClick) {
        if (value != null) Text(value, style = MaterialTheme.typography.bodyMedium, color = c.fg3, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 4.dp))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.fg3)
    }
}

/** A labeled slider with the value on the right. */
@Composable
fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    format: (Float) -> String,
    icon: ImageVector? = null,
    tint: Color = LocalIlha.current.accent,
    steps: Float = 0f,
) {
    val c = LocalIlha.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { IconBadge(icon, tint, 32.dp); Spacer(Modifier.width(12.dp)) }
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.fg, modifier = Modifier.weight(1f))
            Text(format(value), style = MaterialTheme.typography.labelLarge, color = c.accent)
        }
        Spacer(Modifier.height(8.dp))
        JellySlider(value, range, onChange, steps)
    }
}

/** Thin track, round glass thumb that grows while held. */
@Composable
fun JellySlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, step: Float = 0f) {
    val c = LocalIlha.current
    var held by remember { mutableFloatStateOf(0f) }
    val thumb by animateDpAsState(if (held > 0f) 28.dp else 22.dp, spring(0.55f, 600f), label = "thumb")
    val span = range.endInclusive - range.start
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)
    fun set(x: Float, w: Float) {
        var v = range.start + (x / w).coerceIn(0f, 1f) * span
        if (step > 0f) v = (Math.round((v - range.start) / step) * step + range.start)
        onChange(v.coerceIn(range.start, range.endInclusive))
    }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(range) {
                detectHorizontalDragGestures(
                    onDragStart = { held = 1f; set(it.x, size.width.toFloat()) },
                    onDragEnd = { held = 0f },
                    onDragCancel = { held = 0f },
                ) { ch, _ -> ch.consume(); set(ch.position.x, size.width.toFloat()) }
            }
            .pointerInput(range) { detectTapGestures { set(it.x, size.width.toFloat()) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        val w = maxWidth
        Box(
            Modifier.fillMaxWidth().height(6.dp).drawBehind {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(c.fg.copy(alpha = if (c.dark) 0.12f else 0.1f), cornerRadius = r)
                drawRoundRect(Brush.horizontalGradient(listOf(c.accent, c.accent2)), size = Size(size.width * frac, size.height), cornerRadius = r)
            }
        )
        Box(
            Modifier
                .offset(x = (w - thumb) * frac)
                .size(thumb)
                .clip(CircleShape)
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
        )
    }
}

/** Segmented choice (2-4 options) with a sliding glass pill under the selected one. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier, icons: List<ImageVector>? = null) {
    val c = LocalIlha.current
    val idx = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val pos by animateFloatAsState(idx.toFloat(), spring(0.7f, 420f), label = "seg")
    val r = LocalShapes.current.r(20.dp)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(if (icons != null) 64.dp else 46.dp)
            .clip(RoundedCornerShape(r))
            .background(c.fg.copy(alpha = if (c.dark) 0.06f else 0.05f))
            .padding(4.dp),
    ) {
        val cell = maxWidth / options.size
        Box(
            Modifier
                .offset(x = cell * pos)
                .width(cell)
                .fillMaxHeight()
                .clip(RoundedCornerShape(r - 4.dp))
                .background(if (c.dark) Color.White.copy(alpha = 0.12f) else Color.White)
                .border(0.8.dp, Color.White.copy(alpha = if (c.dark) 0.14f else 0.9f), RoundedCornerShape(r - 4.dp))
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, (value, label) ->
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { onSelect(value) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val sel = i == idx
                    if (icons != null) Icon(icons[i], null, Modifier.size(20.dp), tint = if (sel) c.accent else c.fg3)
                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) c.fg else c.fg3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Big glass call-to-action. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val c = LocalIlha.current
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, spring(0.5f, 600f), label = "s")
    Row(
        modifier
            .scale(s)
            .alpha(if (enabled) 1f else 0.45f)
            .height(54.dp)
            .clip(RoundedCornerShape(LocalShapes.current.r(27.dp)))
            .background(Brush.horizontalGradient(listOf(c.accent, c.accent2)))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(LocalShapes.current.r(27.dp)))
            .clickable(press, null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp), tint = c.onAccent); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.titleSmall, color = c.onAccent, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val c = LocalIlha.current
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, spring(0.5f, 600f), label = "s")
    Row(
        modifier
            .scale(s)
            .height(48.dp)
            .clip(RoundedCornerShape(LocalShapes.current.r(24.dp)))
            .background(c.fg.copy(alpha = if (c.dark) 0.08f else 0.06f))
            .border(1.dp, c.line, RoundedCornerShape(LocalShapes.current.r(24.dp)))
            .clickable(press, null, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = c.fg); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = c.fg)
    }
}

/** Little status pill: green when something is on, amber when it needs attention. */
@Composable
fun StatusPill(text: String, ok: Boolean) {
    val c = LocalIlha.current
    val col = if (ok) c.ok else c.warn
    Row(
        Modifier.clip(CircleShape).background(col.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(col))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = col)
    }
}


/** A row showing the current choice of an enum setting; tapping it opens a sheet with all choices. */
@Composable
fun <E : Enum<E>> ChoiceRow(
    title: String,
    pref: com.pereiranord.ilhadinamica.data.Pref<E>,
    values: List<E>,
    icon: ImageVector? = null,
    tint: Color = LocalIlha.current.accent,
    summary: String? = null,
    onChanged: (E) -> Unit = {},
) {
    val state = pref.state()
    val sheet = LocalSheet.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val c = LocalIlha.current
    NavRow(title, summary, icon, tint, value = ctx.enumLabelOf(state.value)) {
        sheet.show {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.fg, modifier = Modifier.padding(bottom = 8.dp))
            values.forEach { v ->
                val on = v == state.value
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { state.value = v; onChanged(v); sheet.hide() }.padding(vertical = 13.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(ctx.enumLabelOf(v), style = MaterialTheme.typography.bodyLarge, color = if (on) c.accent else c.fg, modifier = Modifier.weight(1f))
                    if (on) Icon(Icons.Rounded.Check, null, tint = c.accent)
                }
            }
        }
    }
}

private fun android.content.Context.enumLabelOf(e: Enum<*>) = with(com.pereiranord.ilhadinamica.ui.LabelsAccess) { label(e) }

/** Single-line text field on a frosted pill. */
@Composable
fun GlassField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "", singleLine: Boolean = true,
               keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default) {
    val c = LocalIlha.current
    androidx.compose.foundation.text.BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().clip(RoundedCornerShape(LocalShapes.current.r(18.dp))).background(c.fg.copy(alpha = 0.07f))
            .border(1.dp, c.line, RoundedCornerShape(LocalShapes.current.r(18.dp))).padding(horizontal = 16.dp, vertical = 14.dp),
        singleLine = singleLine,
        keyboardOptions = keyboard,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.fg),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.fg3)
                inner()
            }
        },
    )
}
