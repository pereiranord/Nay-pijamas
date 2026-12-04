package com.pereiranord.ilhadinamica.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.pereiranord.ilhadinamica.ui.LocalNav
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha

/**
 * Page layout of the app: aurora wallpaper, content scrolling under a floating glass top bar, large title that
 * shrinks into the bar. Everything below the bar is the "backdrop" the glass refracts.
 */
@Composable
fun GlassScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showBack: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    bottomPadding: Dp = 24.dp,
    actions: @Composable () -> Unit = {},
    overlay: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val c = LocalIlha.current
    val nav = LocalNav.current
    val backdrop = rememberLayerBackdrop()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val scrolled by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / with(density) { 56.dp.toPx() }).coerceIn(0f, 1f)
        }
    }
    val barAlpha by animateFloatAsState(scrolled, label = "bar")

    val sheet = remember { SheetHost() }
    CompositionLocalProvider(LocalBackdrop provides backdrop, LocalSheet provides sheet) {
        Box(modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                AuroraBackground()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 64.dp, bottom = bottom + bottomPadding),
                ) {
                    item(key = "title") {
                        Column(Modifier.padding(start = 4.dp, bottom = 8.dp).alpha(1f - barAlpha * 0.9f)) {
                            Text(title, style = MaterialTheme.typography.displaySmall, color = c.fg)
                            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.fg2, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    content()
                }
            }
            // floating top bar
            Row(
                Modifier.fillMaxWidth().padding(top = top + 8.dp, start = 12.dp, end = 12.dp).height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack && nav.stack.size > 1) {
                    LiquidGlass(Modifier.size(46.dp), shape = CircleShape, refraction = 0.6f) {
                        Box(Modifier.fillMaxSize().clickable { nav.pop() }, contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = c.fg)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Box(Modifier.weight(1f).alpha(barAlpha)) {
                    if (barAlpha > 0.02f) LiquidGlass(Modifier.height(46.dp), shape = CircleShape, refraction = 0.5f) {
                        Text(
                            title, style = MaterialTheme.typography.titleMedium, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 20.dp),
                        )
                    }
                }
                actions()
            }
            overlay()
            SheetLayer(sheet)
        }
    }
}

/** A full page with the aurora wallpaper as backdrop, for screens that are not lists (tour, calibration). */
@Composable
fun GlassPage(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {},
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val sheet = remember { SheetHost() }
    CompositionLocalProvider(LocalBackdrop provides backdrop, LocalSheet provides sheet) {
        Box(modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                AuroraBackground(animate = animate)
                content()
            }
            overlay()
            SheetLayer(sheet)
        }
    }
}

/** Lets any row of a page open a glass sheet over the whole page. */
class SheetHost {
    var content by androidx.compose.runtime.mutableStateOf<(@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)?>(null)
    var last: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null
    fun show(c: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) { last = c; content = c }
    fun hide() { content = null }
}

val LocalSheet = androidx.compose.runtime.staticCompositionLocalOf { SheetHost() }

@Composable
private fun SheetLayer(host: SheetHost) {
    val visible = host.content != null
    GlassSheet(visible, onDismiss = { host.hide() }) {
        (host.content ?: host.last)?.invoke(this)
    }
}
