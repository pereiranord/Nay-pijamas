package br.com.filtrooab.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.AppVM

/** TXTs arquivados: fora da lista principal e dos totais, mas guardados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaArquivados(vm: AppVM) {
    val lista = vm.arquivados().sortedByDescending { it.importadoEm }
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { if (!vm.mostrarBarra) IconButton(onClick = { vm.voltar() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                title = {
                    Column {
                        Text("Arquivados", fontWeight = FontWeight.Bold)
                        Text("${lista.size} TXT · use ⋮ → Desarquivar para voltar", fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Marinho, titleContentColor = Color.White, navigationIconContentColor = Color.White,
                ),
            )
        },
    ) { pad ->
        if (lista.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(pad).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Archive, null, Modifier.size(64.dp), tint = Marinho.copy(alpha = 0.5f))
                Spacer(Modifier.height(12.dp))
                Text(
                    "Nenhum TXT arquivado.\nNo menu ⋮ de um TXT, toque em \"Arquivar\".",
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = pad.calculateTopPadding() + 10.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(lista, key = { it.id }) { a ->
                Box(Modifier.animateItem(fadeInSpec = tween(250), fadeOutSpec = tween(150))) { CartaoArquivo(a, vm) }
            }
        }
    }
}
