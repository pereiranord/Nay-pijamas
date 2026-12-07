package br.com.filtrooab.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import br.com.filtrooab.core.Processo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.AppVM
import br.com.filtrooab.OrdemArquivos
import br.com.filtrooab.Tela
import br.com.filtrooab.core.ArquivoTxt
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.Status
import br.com.filtrooab.core.contagem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaInicio(vm: AppVM, importar: () -> Unit) {
    val estadoLista = androidx.compose.foundation.lazy.rememberLazyListState()
    val fabAberto by remember { androidx.compose.runtime.derivedStateOf { estadoLista.firstVisibleItemIndex == 0 } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Filtro de Clientes", fontWeight = FontWeight.Bold)
                        Text("Consultas OAB", fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                },
                actions = {
                    IconButton(onClick = { vm.abrir(Tela.Arquivados) }) {
                        val n = vm.arquivados().size
                        BadgedBox(badge = { if (n > 0) Badge(containerColor = Dourado) { Text("$n") } }) {
                            Icon(Icons.Default.Archive, "Arquivados", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { vm.abrir(Tela.Lixeira) }) {
                        val n = vm.totalNaLixeira()
                        BadgedBox(badge = { if (n > 0) Badge(containerColor = Dourado) { Text("$n") } }) {
                            Icon(Icons.Default.Delete, "Lixeira", tint = Color.White)
                        }
                    }
                    if (vm.ativos().isNotEmpty()) {
                        TextButton(onClick = { vm.abrir(Tela.Lista(null)) }) {
                            Icon(Icons.Default.Groups, null, tint = Color.White)
                            Text("  Todos", color = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Marinho, titleContentColor = Color.White,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                expanded = fabAberto,
                onClick = importar,
                icon = { Icon(Icons.Default.UploadFile, null) },
                text = { Text("Importar TXT") },
                containerColor = Dourado, contentColor = Color(0xFF2A1E08),
            )
        },
    ) { pad ->
        when {
            vm.carregando -> Box(Modifier.fillMaxSize().padding(pad), Alignment.Center) { CircularProgressIndicator() }
            vm.arquivos.none { it.excluidoEm == null } -> Vazio(Modifier.padding(pad), importar)
            else -> ListaArquivos(vm, pad, estadoLista)
        }
    }
}

@Composable
private fun Vazio(modifier: Modifier, importar: () -> Unit) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val flutua = androidx.compose.animation.core.rememberInfiniteTransition(label = "flutua")
        val y by flutua.animateFloat(
            0f, -10f,
            androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1400), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "y",
        )
        Icon(Icons.Default.UploadFile, null, Modifier.size(80.dp).graphicsLayer { translationY = y.dp.toPx() }, tint = Marinho.copy(alpha = 0.6f))
        Spacer(Modifier.height(16.dp))
        Text("Nenhum TXT ainda", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Toque em \"Importar TXT\" e escolha o relatório da consulta OAB.\n" +
                "Você também pode abrir o .txt direto do WhatsApp com \"Abrir com → Filtro OAB\".",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = importar) { Text("Importar TXT") }
        Spacer(Modifier.height(28.dp))
        AvisoPrivacidade()
    }
}

@Composable
fun AvisoPrivacidade() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Lock, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
        Text(
            "  Tudo fica só neste aparelho. O app não usa internet.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ListaArquivos(vm: AppVM, pad: PaddingValues, estado: androidx.compose.foundation.lazy.LazyListState) {
    val lista = vm.arquivosOrdenados()
    LazyColumn(
        state = estado,
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = pad.calculateTopPadding() + 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            val ativos = vm.ativos()
            PainelResumo("${ativos.size}" to "TXTs", ativos.flatMap { it.clientes })
        }
        item {
            OutlinedTextField(
                value = vm.buscaArquivos, onValueChange = { vm.buscaArquivos = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Advogado, nome, OAB, #id ou telefone…") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (vm.buscaArquivos.isNotEmpty()) IconButton(onClick = { vm.buscaArquivos = "" }) { Icon(Icons.Default.Close, null) }
                },
                shape = RoundedCornerShape(14.dp),
            )
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrdemArquivos.entries.forEach { o ->
                    FilterChip(selected = vm.ordemArquivos == o, onClick = { vm.ordemArquivos = o }, label = { Text(o.rotulo) })
                }
            }
        }
        if (lista.isEmpty()) item {
            Text(
                if (vm.arquivados().isNotEmpty()) "Nenhum TXT ativo. Veja os arquivados no ícone de caixa lá em cima." else "Nenhum TXT ativo.",
                Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(lista, key = { it.id }) { a ->
            Box(Modifier.animateItem(fadeInSpec = androidx.compose.animation.core.tween(250), fadeOutSpec = androidx.compose.animation.core.tween(150))) { CartaoArquivo(a, vm) }
        }
        item { Box(Modifier.fillMaxWidth().padding(top = 8.dp), Alignment.Center) { AvisoPrivacidade() } }
    }
}

/**
 * Painel de números. Na tela inicial soma todos os TXT; dentro de um TXT mostra só aquele TXT.
 * [primeiro] = primeiro número (ex.: "2" to "TXTs" ou "5" to "com renda").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PainelResumo(primeiro: Pair<String, String>, clientes: List<Processo>, titulo: String? = null) {
    val feitos = clientes.count { it.status != Status.PENDENTE }
    val progresso by androidx.compose.animation.core.animateFloatAsState(
        if (clientes.isEmpty()) 0f else feitos.toFloat() / clientes.size,
        androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "progresso",
    )
    Card(colors = CardDefaults.cardColors(containerColor = Color.Transparent), shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(4.dp)) {
        Column(
            Modifier
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF16304F), Marinho, Color(0xFF2E5283))))
                .drawBehind {
                    drawCircle(Color.White.copy(alpha = 0.05f), radius = size.width * 0.45f, center = androidx.compose.ui.geometry.Offset(size.width * 1.02f, -size.height * 0.1f))
                    drawCircle(Dourado.copy(alpha = 0.10f), radius = size.width * 0.18f, center = androidx.compose.ui.geometry.Offset(size.width * 0.92f, size.height * 0.95f))
                }
                .padding(18.dp),
        ) {
            if (titulo != null) {
                Text(titulo, color = Dourado, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Numero(NumeroAnimado(primeiro.first.toDoubleOrNull() ?: 0.0) { "${it.roundToInt()}" }, primeiro.second)
                Numero(NumeroAnimado(clientes.size.toDouble()) { "${it.roundToInt()}" }, "clientes")
                Numero(NumeroAnimado(clientes.sumOf { it.telefones.size }.toDouble()) { "${it.roundToInt()}" }, "telefones")
                Numero(NumeroAnimado(clientes.sumOf { it.valor ?: 0.0 }) { Conv.reaisCurto(it) }, "em causas")
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progresso },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                drawStopIndicator = {}, gapSize = 0.dp,
                color = Dourado, trackColor = Color.White.copy(alpha = 0.2f),
            )
            Spacer(Modifier.height(6.dp))
            Text("$feitos de ${clientes.size} já trabalhados", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Status.entries.forEach { st ->
                    val n = clientes.count { it.status == st }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(st.color()))
                        Text(" ${st.rotulo} $n", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Numero(v: String, r: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(v, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        Text(r, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
    }
}

private val FMT_DATA = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

@Composable
internal fun CartaoArquivo(a: ArquivoTxt, vm: AppVM) {
    var menu by remember { mutableStateOf(false) }
    var renomear by remember { mutableStateOf(false) }
    var editarAdv by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    val total = a.clientes.size
    val pend = a.contagem(Status.PENDENTE)

    val (fonte, esc) = rememberPressao()
    Card(
        onClick = { vm.abrir(Tela.Lista(a.id)) },
        interactionSource = fonte,
        modifier = Modifier.escala(esc),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        a.codigo, Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (!a.salvo) {
                    Surface(color = Color(0xFFFFE0B2), shape = RoundedCornerShape(8.dp)) {
                        Row(Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, null, Modifier.size(12.dp), tint = Color(0xFF8A4B00))
                            Text(" não salvo", fontSize = 11.sp, color = Color(0xFF8A4B00))
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(FMT_DATA.format(Date(a.importadoEm)), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Opções") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (!a.salvo) DropdownMenuItem(
                            text = { Text("Salvar no aparelho") }, leadingIcon = { Icon(Icons.Default.Save, null) },
                            onClick = { menu = false; vm.salvarNoAparelho(a.id) },
                        )
                        DropdownMenuItem(
                            text = { Text("Nome do advogado") }, leadingIcon = { Icon(Icons.Default.Person, null) },
                            onClick = { menu = false; editarAdv = true },
                        )
                        DropdownMenuItem(
                            text = { Text("Renomear") }, leadingIcon = { Icon(Icons.Default.Edit, null) },
                            onClick = { menu = false; renomear = true },
                        )
                        DropdownMenuItem(
                            text = { Text(if (a.arquivado) "Desarquivar" else "Arquivar") },
                            leadingIcon = { Icon(if (a.arquivado) Icons.Default.Unarchive else Icons.Default.Archive, null) },
                            onClick = { menu = false; vm.arquivar(a.id, !a.arquivado) },
                        )
                        DropdownMenuItem(
                            text = { Text("Mandar para a lixeira") }, leadingIcon = { Icon(Icons.Default.Delete, null) },
                            onClick = { menu = false; excluir = true },
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                Text(
                    " " + a.advogado.ifBlank { "Advogado não informado" },
                    fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (a.advogado.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                listOf(a.titulo, a.oab.takeIf { it.isNotBlank() }?.let { "OAB $it" }).filterNotNull().joinToString("  ·  "),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Info(Icons.Default.Groups, "$total clientes")
                Info(Icons.Default.Phone, "${a.totalTelefones}")
                Spacer(Modifier.weight(1f))
                Text(Conv.reaisCurto(a.valorTotal), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(10.dp))
            val achados = vm.telefonesAchados(a)
            androidx.compose.animation.AnimatedVisibility(visible = achados.isNotEmpty()) {
                Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (achados.size == 1) "Telefone encontrado neste TXT:" else "${achados.size} clientes com esse telefone:",
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ClienteTexto,
                    )
                    achados.take(3).forEach { (p, fone) ->
                        Surface(
                            onClick = { vm.abrir(Tela.Detalhe(a.id, p.idx)) },
                            color = ClienteFundo, shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Phone, null, Modifier.size(16.dp), tint = ClienteTexto)
                                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                    Text(p.clienteNome, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ClienteTexto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(Conv.foneFormatado(fone) + "  ·  cliente #${p.idx + 1}", fontSize = 12.sp, color = ClienteTexto)
                                }
                                Text("abrir ›", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ClienteTexto)
                            }
                        }
                    }
                    if (achados.size > 3) Text("… e mais ${achados.size - 3}", fontSize = 12.sp, color = ClienteTexto)
                }
            }
            BarraStatus(a)
            Spacer(Modifier.height(4.dp))
            Text(
                "${total - pend} trabalhados  ·  $pend não foram",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (renomear) {
        var nome by remember { mutableStateOf(a.apelido.ifBlank { a.titulo }) }
        AlertDialog(
            onDismissRequest = { renomear = false },
            title = { Text("Renomear ${a.codigo}") },
            text = { OutlinedTextField(nome, { nome = it }, singleLine = true) },
            confirmButton = { Button(onClick = { vm.renomear(a.id, nome); renomear = false }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { renomear = false }) { Text("Cancelar") } },
        )
    }
    if (editarAdv) {
        var nome by remember { mutableStateOf(a.advogado) }
        AlertDialog(
            onDismissRequest = { editarAdv = false },
            title = { Text("Advogado do ${a.codigo}") },
            text = { OutlinedTextField(nome, { nome = it }, singleLine = true, label = { Text("Nome do advogado") }) },
            confirmButton = { Button(onClick = { vm.definirAdvogado(a.id, nome); editarAdv = false }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { editarAdv = false }) { Text("Cancelar") } },
        )
    }
    if (excluir) {
        AlertDialog(
            onDismissRequest = { excluir = false },
            title = { Text("Mandar ${a.codigo} para a lixeira?") },
            text = { Text("O TXT vai para a lixeira com os ${a.clientes.size} clientes, status e anotações. Fica lá por 30 dias e pode ser restaurado; depois disso é apagado de vez.") },
            confirmButton = {
                Button(onClick = { vm.excluir(a.id); excluir = false }) { Text("Mandar para a lixeira") }
            },
            dismissButton = { TextButton(onClick = { excluir = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Info(icon: androidx.compose.ui.graphics.vector.ImageVector, t: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(" $t", fontSize = 13.sp)
    }
}

/** Barra segmentada com a proporção de cada status. */
@Composable
fun BarraStatus(a: ArquivoTxt) {
    val total = a.clientes.size.coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(8.dp)
            .then(Modifier.padding(0.dp)),
    ) {
        Status.entries.forEach { s ->
            val n = a.contagem(s)
            if (n > 0) {
                Box(
                    Modifier.weight(n.toFloat() / total).height(8.dp)
                        .padding(end = 1.dp)
                        .then(Modifier),
                ) {
                    Surface(color = s.color(), shape = RoundedCornerShape(2.dp), modifier = Modifier.fillMaxSize()) {}
                }
            }
        }
    }
}
