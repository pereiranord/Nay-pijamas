package br.com.filtrooab.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import br.com.filtrooab.AppVM
import br.com.filtrooab.Tela
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.Filtragem
import br.com.filtrooab.core.Item
import br.com.filtrooab.core.Ordem
import br.com.filtrooab.core.Status

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaLista(vm: AppVM, arquivoId: Int?) {
    val arq = arquivoId?.let { vm.arquivo(it) }
    val todos = vm.itens(arquivoId)
    val f = vm.filtro(arquivoId)
    val semStatus = remember(todos, f) { Filtragem.semStatus(todos, f) }
    val lista = remember(semStatus, f.status, f.ordens, f.modoOrdem) {
        Filtragem.ordenar(if (f.status.isEmpty()) semStatus else semStatus.filter { it.p.status in f.status }, f.ordens, f.modoOrdem)
    }
    var abrirFiltros by remember { mutableStateOf(false) }
    var menuOrdem by remember { mutableStateOf(false) }
    var abrirExclusao by remember { mutableStateOf(false) }
    val selecao: SnapshotStateList<Pair<Int, Int>> = remember { mutableStateListOf() }
    val estadoLista = rememberLazyListState()

    BackHandler(enabled = selecao.isNotEmpty()) { selecao.clear() }

    Scaffold(
        topBar = {
            if (selecao.isNotEmpty()) {
                BarraSelecao(vm, selecao, lista)
            } else TopAppBar(
                navigationIcon = { IconButton(onClick = { vm.voltar() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                title = {
                    Column {
                        Text(arq?.codigo ?: "Todos os clientes", fontWeight = FontWeight.Bold)
                        Text(
                            arq?.let { it.advogado.ifBlank { it.titulo } } ?: "${vm.arquivos.size} TXTs",
                            fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { abrirExclusao = true }) {
                        Icon(Icons.Default.DeleteSweep, "Filtro de exclusão", tint = Color.White)
                    }
                    IconButton(onClick = { menuOrdem = true }) {
                        BadgedBox(badge = { if (f.ordens.isNotEmpty()) Badge(containerColor = Dourado) { Text("${f.ordens.size}") } }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, "Ordenar", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { abrirFiltros = true }) {
                        BadgedBox(badge = { if (f.quantos > 0) Badge(containerColor = Dourado) { Text("${f.quantos}") } }) {
                            Icon(Icons.Default.FilterList, "Filtros", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Marinho, titleContentColor = Color.White, navigationIconContentColor = Color.White,
                ),
            )
        },
    ) { pad ->
        LazyColumn(
            state = estadoLista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = pad.calculateTopPadding() + 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                if (arq != null) PainelResumo(
                    "${arq.clientes.count { it.temRenda }}" to "com renda", arq.clientes,
                    titulo = arq.advogado.ifBlank { arq.titulo },
                ) else {
                    val ativos = vm.ativos()
                    PainelResumo("${ativos.size}" to "TXTs", ativos.flatMap { it.clientes }, titulo = "Todos os TXT ativos")
                }
            }
            item {
                OutlinedTextField(
                    value = f.texto, onValueChange = { vm.setFiltro(arquivoId, f.copy(texto = it)) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Nome, CPF, telefone, processo, advogado…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (f.texto.isNotEmpty()) IconButton(onClick = { vm.setFiltro(arquivoId, f.copy(texto = "")) }) {
                            Icon(Icons.Default.Close, null)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = f.status.isEmpty(), onClick = { vm.setFiltro(arquivoId, f.copy(status = emptySet())) },
                        label = { Text("Todos ${semStatus.size}") },
                    )
                    Status.entries.forEach { s ->
                        val n = semStatus.count { it.p.status == s }
                        FilterChip(
                            selected = s in f.status,
                            onClick = {
                                vm.setFiltro(arquivoId, f.copy(status = if (s in f.status) f.status - s else f.status + s))
                            },
                            label = { Text("${s.rotulo} $n") },
                            leadingIcon = {
                                Surface(color = s.color(), shape = RoundedCornerShape(50), modifier = Modifier.size(8.dp)) {}
                            },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = s.color().copy(alpha = 0.18f)),
                        )
                    }
                    FilterChip(
                        selected = f.favoritos, onClick = { vm.setFiltro(arquivoId, f.copy(favoritos = !f.favoritos)) },
                        label = { Text("Favoritos") },
                        leadingIcon = { Icon(Icons.Default.Star, null, Modifier.size(16.dp), tint = Dourado) },
                    )
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${lista.size} de ${todos.size} clientes",
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        )
                        Text(
                            "Soma: ${Conv.reais(lista.sumOf { it.p.valor ?: 0.0 })}  ·  ${f.textoOrdem}",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!f.vazio) TextButton(onClick = { vm.setFiltro(arquivoId, br.com.filtrooab.core.Filtro(ordens = f.ordens, modoOrdem = f.modoOrdem)) }) {
                        Text("Limpar filtros")
                    }
                }
            }
            if (lista.isEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                    Text("Nenhum cliente com esses filtros.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(lista, key = { "${it.arquivoId}-${it.p.idx}" }) { item ->
                val chave = item.arquivoId to item.p.idx
                CartaoCliente(
                    item = item,
                    mostrarTxt = arquivoId == null,
                    codigoTxt = if (arquivoId == null) vm.arquivo(item.arquivoId)?.codigo else null,
                    selecionado = chave in selecao,
                    emSelecao = selecao.isNotEmpty(),
                    onClick = {
                        if (selecao.isNotEmpty()) { if (chave in selecao) selecao.remove(chave) else selecao.add(chave) }
                        else vm.abrir(Tela.Detalhe(item.arquivoId, item.p.idx))
                    },
                    onLongClick = { if (chave in selecao) selecao.remove(chave) else selecao.add(chave) },
                    onFavorito = { vm.alterarProcesso(item.arquivoId, item.p.idx) { it.copy(favorito = !it.favorito) } },
                )
            }
        }
    }

    if (abrirExclusao) {
        PainelExclusao(
            todos = todos,
            listaAtual = lista,
            onExcluir = { vm.paraLixeira(it.map { i -> i.arquivoId to i.p.idx }) },
            onFechar = { abrirExclusao = false },
        )
    }

    if (menuOrdem) {
        PainelOrdem(filtro = f, onMudar = { vm.setFiltro(arquivoId, it) }, onFechar = { menuOrdem = false })
    }

    if (abrirFiltros) {
        PainelFiltros(
            todos = todos,
            filtro = f,
            resultado = lista.size,
            onMudar = { vm.setFiltro(arquivoId, it) },
            onFechar = { abrirFiltros = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraSelecao(vm: AppVM, selecao: SnapshotStateList<Pair<Int, Int>>, lista: List<Item>) {
    var menu by remember { mutableStateOf(false) }
    TopAppBar(
        navigationIcon = { IconButton(onClick = { selecao.clear() }) { Icon(Icons.Default.Close, "Cancelar") } },
        title = { Text("${selecao.size} selecionados") },
        actions = {
            IconButton(onClick = {
                selecao.clear(); selecao.addAll(lista.map { it.arquivoId to it.p.idx })
            }) { Icon(Icons.Default.SelectAll, "Selecionar todos") }
            IconButton(onClick = { vm.paraLixeira(selecao.toList()); selecao.clear() }) {
                Icon(Icons.Default.Delete, "Mandar para a lixeira")
            }
            Box {
                TextButton(onClick = { menu = true }) {
                    Icon(Icons.Default.DoneAll, null); Text("  Marcar")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Status.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.rotulo) },
                            leadingIcon = { Surface(color = s.color(), shape = RoundedCornerShape(50), modifier = Modifier.size(12.dp)) {} },
                            onClick = { vm.marcar(selecao.toList(), s); selecao.clear(); menu = false },
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CartaoCliente(
    item: Item,
    mostrarTxt: Boolean,
    codigoTxt: String?,
    selecionado: Boolean,
    emSelecao: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavorito: () -> Unit,
) {
    val p = item.p
    val ctx = LocalContext.current
    val borda = if (selecionado) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier
    Card(
        modifier = borda.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (selecionado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        val corStatus = p.status.color()
        Row(
            Modifier
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .drawBehind { drawRect(corStatus, size = Size(5.dp.toPx(), size.height)) },
        ) {
            Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 12.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("#${p.idx + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
                    if (mostrarTxt && codigoTxt != null) {
                        Text("  $codigoTxt", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.width(8.dp))
                    PilulaStatus(p.status)
                    Spacer(Modifier.weight(1f))
                    if (!emSelecao) IconButton(onClick = onFavorito, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (p.favorito) Icons.Default.Star else Icons.Default.StarBorder, "Favorito",
                            tint = if (p.favorito) Dourado else MaterialTheme.colorScheme.outline,
                        )
                    }
                }
                Text(p.clienteNome, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val extras = listOfNotNull(
                    p.idade?.let { "$it anos" },
                    p.renda?.let { "renda ${Conv.reais(it)}" },
                )
                if (extras.isNotEmpty()) Text(extras.joinToString("  ·  "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val docs = p.ativo.mapNotNull { it.doc }.distinct()
                if (docs.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        docs.forEach { d ->
                            Surface(
                                onClick = { copiar(ctx, if (Conv.soDigitos(d).length == 14) "CNPJ" else "CPF", d) },
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50),
                            ) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        (if (Conv.soDigitos(d).length == 14) "CNPJ " else "CPF ") + d,
                                        fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.ContentCopy, "Copiar", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    p.numero, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                )
                Text(
                    listOf(p.tribunal, p.classe, p.assunto).filter { it.isNotBlank() }.joinToString(" · "),
                    fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Conv.reais(p.valor), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Text(
                            "Início ${Conv.dataTexto(p.dataInicio)}  ·  Mov. ${Conv.dataTexto(p.dataUltMov)}",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (p.telefones.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        p.telefones.forEach { BotaoWhats(it, ctx, compacto = true) }
                    }
                }
            }
        }
    }
}
