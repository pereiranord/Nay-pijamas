package br.com.filtrooab.ui

import androidx.compose.material.icons.filled.FolderCopy

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.LaunchedEffect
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
    val ordenada = remember(semStatus, f.status, f.ordens, f.modoOrdem) {
        Filtragem.ordenar(if (f.status.isEmpty()) semStatus else semStatus.filter { it.p.status in f.status }, f.ordens, f.modoOrdem)
    }
    // "Juntar mesmo CPF": uma ficha por pessoa (a primeira na ordem); os outros processos ficam dentro da ficha
    val lista = remember(ordenada, f.juntarCpf) {
        if (!f.juntarCpf) ordenada
        else ordenada.distinctBy { it.p.cpfsCliente.firstOrNull() ?: "s${it.arquivoId}-${it.p.idx}" }
    }
    var abrirFiltros by remember { mutableStateOf(false) }
    var menuOrdem by remember { mutableStateOf(false) }
    var abrirExclusao by remember { mutableStateOf(false) }
    val selecao: SnapshotStateList<Pair<Int, Int>> = remember { mutableStateListOf() }
    val estadoLista = rememberLazyListState()

    BackHandler(enabled = selecao.isNotEmpty()) { selecao.clear() }

    Scaffold(
        topBar = {
            androidx.compose.animation.AnimatedContent(
                targetState = selecao.isNotEmpty(),
                transitionSpec = { (fadeIn(tween(200)) + androidx.compose.animation.slideInVertically { -it / 3 }) togetherWith fadeOut(tween(120)) },
                label = "barra",
            ) { emSel -> if (emSel) {
                BarraSelecao(vm, selecao, lista)
            } else TopAppBar(
                navigationIcon = { if (!vm.mostrarBarra) IconButton(onClick = { vm.voltar() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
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
            ) }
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
                        selected = f.status.isEmpty() && !f.favoritos,
                        onClick = { vm.setFiltro(arquivoId, f.copy(status = emptySet(), favoritos = false)) },
                        label = { Text("Todos ${semStatus.size}") },
                    )
                    Status.entries.forEach { s ->
                        val n = semStatus.count { it.p.status == s }
                        FilterChip(
                            // Um de cada vez: tocar num status mostra só ele (não mistura).
                            selected = f.status == setOf(s) && !f.favoritos,
                            onClick = { vm.setFiltro(arquivoId, f.copy(status = setOf(s), favoritos = false)) },
                            label = { Text("${s.rotulo} $n") },
                            leadingIcon = {
                                Surface(color = s.color(), shape = RoundedCornerShape(50), modifier = Modifier.size(8.dp)) {}
                            },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = s.color().copy(alpha = 0.18f)),
                        )
                    }
                    FilterChip(
                        selected = f.favoritos && f.status.isEmpty(),
                        onClick = { vm.setFiltro(arquivoId, f.copy(status = emptySet(), favoritos = true)) },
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
                // só os processos que passam no filtro desta lista (lixeira e arquivados nunca entram)
                val doCliente = vm.processosDoCliente(item.arquivoId, item.p, f).dentro
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalMsg provides br.com.filtrooab.core.DadosMensagem(
                        processo = item.p, arquivo = vm.arquivo(item.arquivoId), processosCliente = doCliente.map { it.p },
                    ),
                ) {
                CartaoCliente(
                    qtdProcessos = doCliente.size,
                    valorTodos = doCliente.mapNotNull { it.p.valor }.sum(),
                    item = item,
                    mostrarTxt = arquivoId == null,
                    codigoTxt = if (arquivoId == null) vm.arquivo(item.arquivoId)?.codigo else null,
                    selecionado = chave in selecao,
                    emSelecao = selecao.isNotEmpty(),
                    onClick = {
                        if (selecao.isNotEmpty()) { if (chave in selecao) selecao.remove(chave) else selecao.add(chave) }
                        else vm.abrirFicha(lista.map { it.arquivoId to it.p.idx }, chave, Tela.Origem(arquivoId))
                    },
                    onLongClick = { if (chave in selecao) selecao.remove(chave) else selecao.add(chave) },
                    onFavorito = { vm.alterarProcesso(item.arquivoId, item.p.idx) { it.copy(favorito = !it.favorito) } },
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(250), placementSpec = spring(stiffness = Spring.StiffnessMediumLow), fadeOutSpec = tween(150),
                    ),
                )
                }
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun CartaoCliente(
    item: Item,
    qtdProcessos: Int,
    valorTodos: Double,
    mostrarTxt: Boolean,
    codigoTxt: String?,
    selecionado: Boolean,
    emSelecao: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavorito: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = item.p
    val ctx = LocalContext.current
    val (fonte, esc) = rememberPressao()
    val corStatus by animateColorAsState(p.status.color(), tween(400), label = "status")
    val fundo by animateColorAsState(
        if (selecionado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        tween(250), label = "fundo",
    )
    val bordaCor by animateColorAsState(if (selecionado) MaterialTheme.colorScheme.primary else Color.Transparent, label = "borda")
    Card(
        modifier = modifier.fillMaxWidth().escala(esc).border(2.dp, bordaCor, RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = fundo),
        elevation = CardDefaults.cardElevation(if (selecionado) 4.dp else 1.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            Modifier
                .combinedClickable(interactionSource = fonte, indication = androidx.compose.material3.ripple(), onClick = onClick, onLongClick = onLongClick)
                .drawBehind { drawRect(corStatus, size = Size(6.dp.toPx(), size.height)) },
        ) {
            Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 14.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "#${p.idx + 1}", Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 12.sp,
                        )
                    }
                    if (mostrarTxt && codigoTxt != null) {
                        Text("  $codigoTxt", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.animation.AnimatedContent(
                        targetState = p.status,
                        transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = 0.8f)) togetherWith fadeOut(tween(120)) },
                        label = "pilula",
                    ) { st -> PilulaStatus(st) }
                    Spacer(Modifier.weight(1f))
                    if (!emSelecao) Estrela(p.favorito, onFavorito)
                }
                Spacer(Modifier.height(4.dp))
                Text(p.clienteNome, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (qtdProcessos > 1) {
                    Spacer(Modifier.height(4.dp))
                    Surface(color = Color(0xFFFFF0D6), shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, Dourado.copy(alpha = 0.6f))) {
                        Row(Modifier.padding(horizontal = 9.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderCopy, null, Modifier.size(13.dp), tint = Color(0xFF8C6A3F))
                            Text(
                                "  $qtdProcessos processos deste CPF · ${Conv.reaisCurto(valorTodos)}",
                                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8C6A3F),
                            )
                        }
                    }
                }
                val extras = listOfNotNull(
                    p.idade?.let { "$it anos" },
                    p.renda?.let { "renda ${Conv.reais(it)}" } ?: "sem renda",
                )
                Text(extras.joinToString("  ·  "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // ---- cliente (verde) ----
                val docs = p.ativo.mapNotNull { it.doc }.distinct()
                if (docs.isNotEmpty() || p.telefones.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    docs.forEach { ChipDocCliente(it) }
                    if (p.telefones.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            p.telefones.forEach { f -> BotaoWhats(f, ctx, compacto = true, nome = p.ativo.firstOrNull { f in it.telefones }?.nome ?: p.ativo.firstOrNull()?.nome) }
                        }
                    }
                }
                // ---- advogados (roxo) ----
                if (p.advogadosCliente.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        p.advogadosCliente.forEach { ChipAdvogado(it) }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            p.numero, fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        )
                        Text(
                            listOf(p.tribunal, p.classe, p.assunto).filter { it.isNotBlank() }.joinToString(" · "),
                            fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Início ${Conv.dataTexto(p.dataInicio)}  ·  Mov. ${Conv.dataTexto(p.dataUltMov)}",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("valor", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Conv.reaisCurto(p.valor), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, fontSize = 17.sp)
                    }
                }
            }
        }
    }
}

/** Estrela de favorito com "pulo" ao marcar. */
@Composable
private fun Estrela(marcado: Boolean, onClick: () -> Unit) {
    val escala = remember { androidx.compose.animation.core.Animatable(1f) }
    var primeiro by remember { mutableStateOf(true) }
    LaunchedEffect(marcado) {
        if (primeiro) { primeiro = false; return@LaunchedEffect }
        escala.animateTo(1.35f, tween(110))
        escala.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
    }
    val cor by animateColorAsState(if (marcado) Dourado else MaterialTheme.colorScheme.outline, label = "estrela")
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(
            if (marcado) Icons.Default.Star else Icons.Default.StarBorder, "Favorito",
            tint = cor, modifier = Modifier.escala(escala.value),
        )
    }
}
