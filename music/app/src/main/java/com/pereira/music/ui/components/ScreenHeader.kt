package com.pereira.music.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pereira.music.ui.IconButtonPlain
import com.pereira.music.ui.ui

@Composable
fun ScreenHeader(title: String, back: Boolean = false, actions: @Composable () -> Unit = {}) {
    val ui = ui()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Row(Modifier.fillMaxWidth().padding(top = top + 8.dp, start = if (back) 6.dp else 20.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back) { IconButtonPlain(Icons.AutoMirrored.Rounded.ArrowBack, 26) { ui.nav.popBackStack() }; Spacer(Modifier.width(4.dp)) }
        Text(
            title, style = if (back) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        actions()
    }
}
