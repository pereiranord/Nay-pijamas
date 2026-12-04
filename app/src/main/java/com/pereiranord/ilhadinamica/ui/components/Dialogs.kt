package com.pereiranord.ilhadinamica.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Check
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha

/**
 * A glass sheet over the page (drawn in the page itself, so the glass refracts the page behind it).
 * Put it in the `overlay` slot of [GlassScaffold] or [GlassPage].
 */
@Composable
fun GlassSheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (visible) BackHandler { onDismiss() }
    AnimatedVisibility(visible, enter = fadeIn(tween(160)), exit = fadeOut(tween(160))) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                .clickable(remember { MutableInteractionSource() }, null) { onDismiss() },
        )
    }
    AnimatedVisibility(
        visible,
        enter = fadeIn(tween(140)) + scaleIn(spring(0.62f, 420f), 0.85f),
        exit = fadeOut(tween(120)) + scaleOut(tween(140), 0.92f),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.Center) {
            LiquidGlass(Modifier.widthIn(max = 460.dp).fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) {}, refraction = 0.7f,
                tint = LocalIlha.current.surface.copy(alpha = 0.82f)) {
                Column(Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(22.dp), content = content)
            }
        }
    }
}

@Composable
fun GlassAlert(
    visible: Boolean,
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismiss: String? = null,
    icon: ImageVector? = null,
) {
    val c = LocalIlha.current
    GlassSheet(visible, onDismiss) {
        if (icon != null) { IconBadge(icon, c.accent, 48.dp); Spacer(Modifier.height(14.dp)) }
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.fg)
        Spacer(Modifier.height(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = c.fg2)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (dismiss != null) GhostButton(dismiss, Modifier.weight(1f), onClick = onDismiss)
            PrimaryButton(confirm, Modifier.weight(1f), onClick = onConfirm)
        }
    }
}

/** A list of choices in a sheet; the selected one has a check. */
@Composable
fun <T> ChoiceSheet(visible: Boolean, title: String, options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit, onDismiss: () -> Unit) {
    val c = LocalIlha.current
    GlassSheet(visible, onDismiss) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.fg, modifier = Modifier.padding(bottom = 10.dp))
        options.forEach { (v, label) ->
            val on = v == selected
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(v); onDismiss() }.padding(vertical = 12.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = if (on) c.accent else c.fg, modifier = Modifier.weight(1f))
                if (on) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Check, null, tint = c.accent)
            }
        }
    }
}
