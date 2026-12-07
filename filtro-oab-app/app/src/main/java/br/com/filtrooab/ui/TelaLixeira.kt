package br.com.filtrooab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.AppVM
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.DIAS_LIXEIRA
import br.com.filtrooab.core.diasRestantes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaLixeira(vm: AppVM) {
    val txts = vm.txtsNaLixeira()
    val clientes = vm.clientesNaLixeira().sortedByDescending { it.p.excluidoEm }
    val porTxt = clientes.groupBy { it.arquivoId }
    var esvaziar by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { if (!vm.mostrarBarra) IconButton(onClick = { vm.voltar() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                title = {
                    Column {
                        Text("Lixeira", fontWeight = FontWeight.Bold)
                        Text("Itens somem depois de $DIAS_LIXEIRA dias", fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                },
                actions = {
                    if (txts.isNotEmpty() || clientes.isNotEmpty())
                        TextButton(onClick = { esvaziar = true }) { Text("Esvaziar", color = Color.White) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Marinho, titleContentColor = Color.White, navigationIconContentColor = Color.White,
                ),
            )
        },
    ) { pad ->
        if (txts.isEmpty() && clientes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad), Alignment.Center) {
                Text("A lixeira está vazia.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = pad.calculateTopPadding() + 10.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (txts.isNotEmpty()) {
                item { Cabecalho("TXTs inteiros (${txts.size})") }
                items(txts, key = { "t${it.id}" }) { a ->
                    Linha(
                        titulo = "${a.codigo} — ${a.advogado.ifBlank { a.titulo }}",
                        sub = "${a.clientes.size} clientes · ${Conv.reaisCurto(a.valorTotal)}",
                        dias = diasRestantes(a.excluidoEm!!),
                        onRestaurar = { vm.restaurarTxt(a.id) },
                        onApagar = { vm.apagarTxtDeVez(a.id) },
                    )
                }
            }
            porTxt.forEach { (arqId, lista) ->
                val a = vm.arquivo(arqId)
                item(key = "h$arqId") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Cabecalho("Clientes do ${a?.codigo ?: ""} (${lista.size})") }
                        TextButton(onClick = { vm.restaurarClientes(lista.map { it.arquivoId to it.p.idx }) }) { Text("Restaurar todos") }
                    }
                }
                items(lista, key = { "c${it.arquivoId}-${it.p.idx}" }) { i ->
                    Linha(
                        titulo = i.p.clienteNome,
                        sub = "Renda ${Conv.reais(i.p.renda)} · ${Conv.reais(i.p.valor)}",
                        dias = diasRestantes(i.p.excluidoEm!!),
                        onRestaurar = { vm.restaurarClientes(listOf(i.arquivoId to i.p.idx)) },
                        onApagar = { vm.apagarClientesDeVez(listOf(i.arquivoId to i.p.idx)) },
                    )
                }
            }
        }
    }

    if (esvaziar) {
        AlertDialog(
            onDismissRequest = { esvaziar = false },
            title = { Text("Esvaziar a lixeira?") },
            text = { Text("Tudo o que está na lixeira será apagado de vez. Não dá para desfazer.") },
            confirmButton = {
                Button(
                    onClick = { vm.esvaziarLixeira(); esvaziar = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E)),
                ) { Text("Apagar de vez") }
            },
            dismissButton = { TextButton(onClick = { esvaziar = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Cabecalho(t: String) {
    Text(t.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
}

@Composable
private fun Linha(titulo: String, sub: String, dias: Int, onRestaurar: () -> Unit, onApagar: () -> Unit) {
    var confirmar by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (dias <= 1) "Some amanhã" else "Some em $dias dias",
                    fontSize = 11.sp, color = if (dias <= 3) Color(0xFFB3261E) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRestaurar) { Icon(Icons.Default.Restore, "Restaurar", tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = { confirmar = true }) { Icon(Icons.Default.DeleteForever, "Apagar de vez", tint = Color(0xFFB3261E), modifier = Modifier.size(22.dp)) }
        }
    }
    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Apagar de vez?") },
            text = { Text("\"$titulo\" será apagado do aparelho. Não dá para desfazer.") },
            confirmButton = { Button(onClick = { onApagar(); confirmar = false }) { Text("Apagar") } },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }
}
