package br.com.filtrooab.ui

import androidx.compose.material.icons.filled.FolderCopy

import androidx.compose.material.icons.filled.Close

import androidx.compose.material.icons.filled.PhoneDisabled

import androidx.compose.material.icons.filled.AddIcCall

import androidx.compose.animation.animateContentSize

import kotlinx.coroutines.launch

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.foundation.pager.rememberPagerState

import androidx.compose.foundation.pager.HorizontalPager

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.AppVM
import br.com.filtrooab.Aba
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.foundation.horizontalScroll
import br.com.filtrooab.Tela
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.Filtragem
import br.com.filtrooab.core.Parte
import br.com.filtrooab.core.Status
import br.com.filtrooab.core.TxtParser
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaDetalhe(vm: AppVM, t: Tela.Detalhe) {
    val arquivoId = t.arquivoId
    val idx = t.idx
    // Ordem fixa das fichas (congelada ao abrir): mudar a situação não tira a ficha das setas.
    val seq = vm.sequenciaPara(t)
    if (seq.isEmpty()) { LaunchedEffect(Unit) { vm.voltar() }; return }
    val escopo = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = seq.indexOf(arquivoId to idx).coerceAtLeast(0)) { seq.size }
    val pos = pager.currentPage.coerceIn(0, seq.lastIndex)
    val atual = seq[pos]
    val arq = vm.arquivo(atual.first)
    val p = arq?.processos?.firstOrNull { it.idx == atual.second }
    var confirmarLixeira by remember { mutableStateOf(false) }

    // a pilha acompanha a ficha que está na tela (para voltar e reabrir no lugar certo)
    LaunchedEffect(atual) {
        val ult = vm.pilha.lastOrNull()
        if (ult is Tela.Detalhe && (ult.arquivoId != atual.first || ult.idx != atual.second)) {
            vm.pilha[vm.pilha.lastIndex] = ult.copy(arquivoId = atual.first, idx = atual.second)
        }
    }
    fun ir(d: Int) { escopo.launch { pager.animateScrollToPage((pager.currentPage + d).coerceIn(0, seq.lastIndex)) } }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = { vm.voltar() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                title = {
                    Column {
                        Text("Cliente #${(p?.idx ?: 0) + 1}", fontWeight = FontWeight.Bold)
                        Text(
                            (arq?.codigo ?: "") + "  ·  ${pos + 1} de ${seq.size}",
                            fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { ir(-1) }, enabled = pos > 0) { Icon(Icons.Default.ChevronLeft, "Anterior", tint = Color.White) }
                    IconButton(onClick = { ir(1) }, enabled = pos < seq.size - 1) {
                        Icon(Icons.Default.ChevronRight, "Próximo", tint = Color.White)
                    }
                    IconButton(onClick = { confirmarLixeira = true }, enabled = p != null) {
                        Icon(Icons.Default.Delete, "Mandar para a lixeira", tint = Color.White)
                    }
                    IconButton(onClick = { vm.alterarProcesso(atual.first, atual.second) { it.copy(favorito = !it.favorito) } }) {
                        val fav = p?.favorito == true
                        Icon(if (fav) Icons.Default.Star else Icons.Default.StarBorder, "Favorito", tint = if (fav) Dourado else Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Marinho, titleContentColor = Color.White, navigationIconContentColor = Color.White,
                ),
            )
        },
    ) { pad ->
        // deslizar para o lado troca de ficha
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize().padding(pad),
            key = { i -> seq.getOrNull(i)?.let { "${it.first}-${it.second}" } ?: "x$i" },
            beyondViewportPageCount = 1,
            pageSpacing = 12.dp,
        ) { pg ->
            val k = seq.getOrNull(pg) ?: return@HorizontalPager
            FichaConteudo(vm, k.first, k.second, vm.filtroDaFicha(t))
        }
    }
    if (confirmarLixeira && p != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmarLixeira = false },
            title = { Text("Mandar para a lixeira?") },
            text = { Text("${p.clienteNome} fica na lixeira por 30 dias e pode ser restaurado.") },
            confirmButton = {
                Button(onClick = {
                    confirmarLixeira = false
                    val resto = seq - atual
                    vm.paraLixeira(listOf(atual))
                    if (resto.isEmpty()) vm.voltar()
                    else resto[pos.coerceAtMost(resto.lastIndex)].let { vm.pilha[vm.pilha.lastIndex] = Tela.Detalhe(it.first, it.second, resto) }
                }) { Text("Mandar") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmarLixeira = false }) { Text("Cancelar") } },
        )
    }
}

/** Uma ficha (uma página do deslize). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FichaConteudo(vm: AppVM, arquivoId: Int, idx: Int, filtro: br.com.filtrooab.core.Filtro?) {
    val arq = vm.arquivo(arquivoId) ?: return
    val p = arq.processos.firstOrNull { it.idx == idx } ?: return
    val ctx = LocalContext.current
    val grupo = vm.processosDoCliente(arquivoId, p, filtro)
    val doCliente = grupo.dentro
    var nota by remember(arquivoId, idx) { mutableStateOf(p.nota) }
    LaunchedEffect(nota) {
        if (nota != p.nota) {
            delay(700)
            vm.alterarProcesso(arquivoId, idx) { it.copy(nota = nota) }
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
            var n = 0
            // ---- status ----
            Bloco("Situação do cliente", n++) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Status.entries.forEach { s ->
                        FilterChip(
                            selected = p.status == s,
                            onClick = { vm.marcar(listOf(arquivoId to idx), s) },
                            label = { Text(s.rotulo, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Surface(color = s.color(), shape = RoundedCornerShape(50), modifier = Modifier.size(10.dp)) {} },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = s.color(), selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
                p.statusEm?.let {
                    Text(
                        "Alterado em " + java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale("pt", "BR")).format(java.util.Date(it)),
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ---- polo ativo (o cliente) ----
            p.ativo.forEachIndexed { i, parte ->
                androidx.compose.runtime.CompositionLocalProvider(LocalMsg provides br.com.filtrooab.core.DadosMensagem(processo = p, arquivo = arq, processosCliente = doCliente.map { it.p })) {
                    CartaoParte(
                        if (p.ativo.size > 1) "Polo ativo ${i + 1}/${p.ativo.size}" else "Polo ativo", parte, destaque = true, ordem = n++,
                        desatualizados = p.telefonesDesatualizados.toSet(),
                        onDesatualizar = { f, sim -> vm.marcarDesatualizado(arquivoId, idx, f, sim) },
                    )
                }
            }

            // ---- mesma pessoa (CPF) com outros processos ----
            if (doCliente.size > 1 || grupo.fora.isNotEmpty()) BlocoProcessosCliente(vm, grupo, filtro, n++)

            // ---- telefones colocados à mão ----
            androidx.compose.runtime.CompositionLocalProvider(LocalMsg provides br.com.filtrooab.core.DadosMensagem(processo = p, arquivo = arq, processosCliente = doCliente.map { it.p })) {
                BlocoTelefonesExtras(vm, arquivoId, idx, p, n++)
            }

            // ---- processo ----
            Bloco("Processo", n++) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.numero, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { copiar(ctx, "Número do processo", p.numero) }) { Icon(Icons.Default.ContentCopy, "Copiar") }
                }
                p.link?.takeIf { it.isNotBlank() }?.let { url ->
                    Button(onClick = { abrirLink(ctx, url) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp)); Text("  Abrir processo")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("Valor da causa", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Conv.reais(p.valor), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Linha("Tribunal", p.tribunal)
                Linha("Classe", p.classe)
                Linha("Assunto", p.assunto)
                Linha("Órgão julgador", p.orgao)
                Linha("Data de início", p.campos.firstOrNull { it.chave == "DATA INICIO" }?.texto.orEmpty())
                Linha("Último movimento", p.campos.firstOrNull { it.chave == "DATA ULTIMO MOVIMENTO" }?.texto.orEmpty())
            }

            // ---- última movimentação ----
            val umData = p.campos.firstOrNull { it.chave == "DATA" }?.texto.orEmpty()
            val umDesc = p.campos.firstOrNull { it.chave == "DESCRICAO" }?.texto.orEmpty()
            val umTxt = p.campos.firstOrNull { it.chave == "ULTIMA MOVIMENTACAO" }?.texto.orEmpty()
            if (umData.isNotBlank() || umDesc.isNotBlank() || umTxt.isNotBlank()) {
                Bloco("Última movimentação", n++) {
                    if (umData.isNotBlank()) Text(umData, fontWeight = FontWeight.Bold)
                    if (umTxt.isNotBlank()) Text(umTxt)
                    if (umDesc.isNotBlank()) Text(umDesc)
                }
            }

            // ---- polo passivo ----
            p.passivo.forEachIndexed { i, parte ->
                androidx.compose.runtime.CompositionLocalProvider(LocalMsg provides br.com.filtrooab.core.DadosMensagem(processo = p, arquivo = arq, processosCliente = doCliente.map { it.p })) {
                    CartaoParte(
                        if (p.passivo.size > 1) "Polo passivo ${i + 1}/${p.passivo.size}" else "Polo passivo", parte, destaque = false, ordem = n++,
                        desatualizados = p.telefonesDesatualizados.toSet(),
                        onDesatualizar = { f, sim -> vm.marcarDesatualizado(arquivoId, idx, f, sim) },
                    )
                }
            }

            // ---- outros campos desconhecidos ----
            val conhecidos = TxtParser.CHAVES_PROCESSO
            val outros = p.campos.filter { it.chave !in conhecidos && it.valores.isNotEmpty() }
            if (outros.isNotEmpty()) {
                Bloco("Outras informações", n++) { outros.forEach { Linha(rotulo(it.chave), it.texto) } }
            }

            // ---- repetido em outros TXT ----
            val rep = vm.repetidoEm(p.numero, arquivoId)
            if (rep.isNotEmpty()) {
                Bloco("Também aparece em", n++) {
                    rep.forEach { a ->
                        Text(
                            "${a.codigo} — ${a.titulo}",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { vm.abrir(Tela.Lista(a.id)) }.padding(vertical = 4.dp),
                        )
                    }
                }
            }

            // ---- anotações ----
            Bloco("Anotações (só neste aparelho)", n++) {
                OutlinedTextField(
                    value = nota, onValueChange = { nota = it },
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    placeholder = { Text("Ex.: ligou dia 05, pediu retorno sexta…") },
                )
            }

            // ---- mensagem pronta (a mesma do WhatsApp), para copiar se o WhatsApp não abrir ----
            BlocoMensagemPronta(vm, p, arq, doCliente.map { it.p }, n++)
            Spacer(Modifier.height(24.dp))
    }
}

/** Todos os processos da mesma pessoa (pelo CPF), em qualquer TXT. */
@Composable
private fun BlocoProcessosCliente(vm: AppVM, grupo: AppVM.ProcessosCliente, filtro: br.com.filtrooab.core.Filtro?, ordem: Int) {
    val itens = grupo.dentro
    var verFora by remember { mutableStateOf(false) }
    val atual = itens.first()
    val cpf = atual.p.cpfsCliente.firstOrNull()?.let { br.com.filtrooab.core.Cpf.formatado(it) }.orEmpty()
    val total = itens.mapNotNull { it.p.valor }.sum()
    var confirmar by remember { mutableStateOf(false) }
    Entrada(ordem) {
        Surface(
            color = Color(0xFFFFF6E5), shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Dourado.copy(alpha = 0.6f)),
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderCopy, null, Modifier.size(16.dp), tint = Color(0xFF8C6A3F))
                    Text(
                        "  ${itens.size} PROCESSOS DESTE CLIENTE",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8C6A3F), letterSpacing = 1.sp,
                    )
                }
                Text(
                    "Mesmo CPF $cpf · total ${Conv.reais(total)}" + if (filtro != null && !filtro.vazio) " · respeitando o filtro" else "",
                    fontSize = 12.sp, color = Color(0xFF5A4424),
                )
                Text("Lixeira e TXTs arquivados não entram.", fontSize = 11.sp, color = Color(0xFF5A4424).copy(alpha = 0.7f))
                itens.forEachIndexed { i, it ->
                    val esta = i == 0
                    val txt = vm.arquivo(it.arquivoId)
                    Surface(
                        onClick = {
                            if (!esta) vm.abrirFicha(
                                (itens + grupo.fora).map { x -> x.arquivoId to x.p.idx }, it.arquivoId to it.p.idx,
                                (vm.telaAtual as? Tela.Detalhe)?.origem,
                            )
                        },
                        enabled = !esta,
                        color = if (esta) Dourado.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    (if (i == 0) "Processo" else "Processo ${br.com.filtrooab.core.MensagemPronta.romano(i + 1)}") +
                                        if (esta) " · esta ficha" else "",
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8C6A3F),
                                )
                                Text(it.p.numero.ifBlank { "sem número" }, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    Conv.reais(it.p.valor) + "  ·  " + (txt?.codigo ?: "") + "  ·  " + it.p.status.rotulo,
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!esta) Icon(Icons.Default.ChevronRight, "Abrir", tint = Color(0xFF8C6A3F))
                        }
                    }
                }
                if (grupo.fora.isNotEmpty()) {
                    androidx.compose.material3.TextButton(onClick = { verFora = !verFora }) {
                        Text(
                            (if (verFora) "Esconder " else "Ver ") + "${grupo.fora.size} fora do filtro atual",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(verFora) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            grupo.fora.forEach { it ->
                                Surface(
                                    onClick = {
                                        vm.abrirFicha(
                                            (itens + grupo.fora).map { x -> x.arquivoId to x.p.idx }, it.arquivoId to it.p.idx,
                                            (vm.telaAtual as? Tela.Detalhe)?.origem,
                                        )
                                    },
                                    color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp),
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Fora do filtro · não vai na mensagem", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(it.p.numero.ifBlank { "sem número" }, fontFamily = FontFamily.Monospace, fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                Conv.reais(it.p.valor) + "  ·  " + (vm.arquivo(it.arquivoId)?.codigo ?: "") + "  ·  " + it.p.status.rotulo,
                                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(Icons.Default.ChevronRight, "Abrir", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                if (itens.size > 1) androidx.compose.material3.TextButton(onClick = { confirmar = true }) {
                    Text("Marcar todos como \"${atual.p.status.rotulo}\"", color = Color(0xFF8C6A3F))
                }
            }
        }
    }
    if (confirmar) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Marcar os ${itens.size} processos?") },
            text = { Text("Todos os processos deste CPF ficam como \"${atual.p.status.rotulo}\".") },
            confirmButton = {
                Button(onClick = { vm.marcar(itens.map { it.arquivoId to it.p.idx }, atual.p.status); confirmar = false }) { Text("Marcar") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }
}

/** Números colocados à mão: quando o TXT não tem telefone ou ele está desatualizado. */
@Composable
private fun BlocoTelefonesExtras(vm: AppVM, arquivoId: Int, idx: Int, p: br.com.filtrooab.core.Processo, ordem: Int) {
    val ctx = LocalContext.current
    var adicionar by remember { mutableStateOf(false) }
    val nomeCliente = p.ativo.firstOrNull()?.nome
    Bloco("Telefones adicionados", ordem) {
        if (p.telefonesExtras.isEmpty()) {
            Text(
                "Sem telefone ou número desatualizado? Coloque um número novo aqui. Ele vale para o WhatsApp, a busca e a ficha copiada.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        p.telefonesExtras.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoWhats(t, ctx, nome = nomeCliente)
                BotaoLigar(t, ctx)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { vm.removerTelefoneExtra(arquivoId, idx, t) }) {
                    Icon(Icons.Default.Close, "Remover número", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        androidx.compose.material3.OutlinedButton(onClick = { adicionar = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AddIcCall, null, Modifier.size(18.dp)); Text("  Adicionar número")
        }
    }
    if (adicionar) {
        var texto by remember { mutableStateOf("") }
        var erro by remember { mutableStateOf<String?>(null) }
        fun salvar() {
            erro = vm.adicionarTelefone(arquivoId, idx, texto)
            if (erro == null) adicionar = false
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { adicionar = false },
            icon = { Icon(Icons.Default.AddIcCall, null) },
            title = { Text("Adicionar número") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = texto, onValueChange = { texto = it; erro = null },
                        label = { Text("DDD + número") }, placeholder = { Text("(11) 98888-7777") },
                        singleLine = true, isError = erro != null,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { salvar() }),
                        supportingText = { Text(erro ?: Conv.normalizarTelefone(texto)?.let { "Fica: " + Conv.foneFormatado(it) } ?: " ") },
                    )
                }
            },
            confirmButton = { Button(onClick = ::salvar, enabled = texto.isNotBlank()) { Text("Adicionar") } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { adicionar = false }) { Text("Cancelar") } },
        )
    }
}

/**
 * A mensagem pronta dos Ajustes já preenchida com os dados desta ficha (e de todos os processos
 * do mesmo CPF, em {processos}). Serve para copiar e colar onde quiser, mesmo se o WhatsApp não abrir.
 */
@Composable
private fun BlocoMensagemPronta(
    vm: AppVM,
    p: br.com.filtrooab.core.Processo,
    arq: br.com.filtrooab.core.ArquivoTxt,
    processosCliente: List<br.com.filtrooab.core.Processo>,
    ordem: Int,
) {
    val ctx = LocalContext.current
    val modelo = vm.config.mensagem
    val nomes = p.ativo.mapNotNull { it.nome?.takeIf(String::isNotBlank) }.distinct()
    var escolhido by remember(p.numero) { mutableStateOf(0) }
    val nome = nomes.getOrNull(escolhido)
    val texto = remember(modelo, p, arq, processosCliente, nome) {
        br.com.filtrooab.core.MensagemPronta.montar(
            modelo,
            br.com.filtrooab.core.DadosMensagem(
                nome = nome, processo = p, arquivo = arq,
                fone = p.telefones.firstOrNull(), processosCliente = processosCliente,
            ),
        )
    }
    var copiado by remember { mutableStateOf(false) }
    LaunchedEffect(copiado) { if (copiado) { delay(1600); copiado = false } }
    Bloco("Mensagem pronta", ordem) {
        if (modelo.isBlank()) {
            Text(
                "Você ainda não escreveu uma mensagem pronta. Crie a sua em Ajustes → WhatsApp " +
                    "(dá para usar {primeiro}, {valor}, {processos} e outros códigos) e ela aparece aqui já preenchida.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { vm.irPara(Aba.AJUSTES) }, modifier = Modifier.fillMaxWidth()) {
                Text("Criar mensagem em Ajustes")
            }
            return@Bloco
        }
        Text(
            "A mesma mensagem que vai para o WhatsApp, já com os dados desta ficha. " +
                "Se o WhatsApp não abrir, copie e cole onde quiser.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (nomes.size > 1) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                nomes.forEachIndexed { i, nm ->
                    FilterChip(selected = i == escolhido, onClick = { escolhido = i }, label = { Text(nm.substringBefore(' ')) })
                }
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            androidx.compose.foundation.text.selection.SelectionContainer {
                Text(texto, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(12.dp))
            }
        }
        Button(
            onClick = { copiar(ctx, "Mensagem pronta", texto); copiado = true },
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = if (copiado) Color(0xFF2E7D32) else Marinho),
        ) {
            IconeCopiar(copiado, Color.White, 18)
            Text(if (copiado) "  Mensagem copiada!" else "  Copiar mensagem")
        }
        TextButton(onClick = { vm.irPara(Aba.AJUSTES) }, modifier = Modifier.fillMaxWidth()) {
            Text("Mudar o modelo em Ajustes", fontSize = 12.sp)
        }
    }
}

@Composable
private fun Bloco(titulo: String, ordem: Int = 0, conteudo: @Composable () -> Unit) = Entrada(ordem) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(1.dp), shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, letterSpacing = 1.sp)
            Spacer(Modifier.height(2.dp))
            conteudo()
        }
    }
}

@Composable
private fun Linha(r: String, v: String) {
    if (v.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(r, Modifier.width(120.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CartaoParte(
    titulo: String, parte: Parte, destaque: Boolean, ordem: Int = 0,
    desatualizados: Set<String> = emptySet(),
    onDesatualizar: ((String, Boolean) -> Unit)? = null,
) = Entrada(ordem) {
    val ctx = LocalContext.current
    val corTitulo = if (destaque) ClienteTexto else MaterialTheme.colorScheme.secondary
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (destaque) Color(0xFFF3FAF5) else MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = if (destaque) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBE8D3)) else null,
        elevation = CardDefaults.cardElevation(if (destaque) 2.dp else 1.dp), shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (destaque) Icons.Default.Person else Icons.Default.Business, null, Modifier.size(14.dp), tint = corTitulo)
                Text(
                    "  " + (if (destaque) "CLIENTE · " else "") + titulo.uppercase(),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = corTitulo, letterSpacing = 1.sp,
                )
            }
            Text(parte.nome ?: "Sem nome", fontWeight = FontWeight.ExtraBold, fontSize = if (destaque) 22.sp else 17.sp)
            parte.doc?.let { d ->
                if (destaque) ChipDocCliente(d)
                else ChipCopiar(if (Conv.soDigitos(d).length == 14) "CNPJ" else "DOC", d, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface)
            }
            if (parte.idade != null || parte.renda != null || destaque) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (parte.idade != null || destaque) Dado("Idade", parte.idade?.let { "$it anos" } ?: "—", Modifier.weight(1f))
                    if (parte.renda != null || destaque) Dado("Renda", parte.renda?.takeIf { it > 0 }?.let { Conv.reais(it) } ?: "sem renda", Modifier.weight(1f))
                }
            }

            if (parte.telefones.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    (if (destaque) "Telefones do cliente" else "Telefones") + " (${parte.telefones.size})",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ClienteTexto,
                )
                parte.telefones.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (t in desatualizados) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    Conv.foneFormatado(t), fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough,
                                )
                                Text("desatualizado", fontSize = 11.sp, color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                            }
                            if (onDesatualizar != null) androidx.compose.material3.TextButton(onClick = { onDesatualizar(t, false) }) { Text("Voltar a usar") }
                        } else {
                            BotaoWhats(t, ctx, nome = parte.nome)
                            BotaoLigar(t, ctx)
                            BotaoCopiarIcone("Telefone", Conv.foneFormatado(t), MaterialTheme.colorScheme.onSurfaceVariant)
                            if (onDesatualizar != null) {
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onDesatualizar(t, true) }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.PhoneDisabled, "Marcar como desatualizado", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            } else if (parte.campos.any { it.chave.contains("TELEF") }) {
                Text("Nenhum telefone informado", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (parte.advogadosDet.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = AdvFundo, shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AdvBorda),
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Gavel, null, Modifier.size(14.dp), tint = AdvTexto)
                            Text(
                                "  " + (if (destaque) "ADVOGADOS DO CLIENTE" else "ADVOGADOS") + " (${parte.advogadosDet.size})",
                                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdvTexto, letterSpacing = 1.sp,
                            )
                        }
                        parte.advogadosDet.forEachIndexed { i, adv ->
                            if (i > 0) HorizontalDivider(color = AdvBorda)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(adv.rotulo, fontWeight = FontWeight.Bold, color = AdvTexto, fontSize = 15.sp)
                                    adv.doc?.let { Text("CPF  $it", fontFamily = FontFamily.Monospace, color = AdvTexto, fontSize = 14.sp) }
                                    adv.oab?.let { Text("OAB  $it", color = AdvTexto.copy(alpha = 0.8f), fontSize = 12.sp) }
                                }
                                adv.doc?.let { BotaoCopiarIcone("CPF do advogado", it, AdvTexto) }
                                    ?: BotaoCopiarIcone("Nome do advogado", adv.nome, AdvTexto)
                            }
                        }
                    }
                }
            }

            val conhecidas = setOf("NOME", "DOC", "DOCUMENTO", "CPF", "CNPJ", "IDADE", "RENDA", "ADVOGADO", "ADVOGADOS")
            parte.campos.filter { it.chave !in conhecidas && !it.chave.contains("TELEF") && it.valores.isNotEmpty() }
                .forEach { Linha(rotulo(it.chave), it.texto) }
        }
    }
}

@Composable
private fun Dado(r: String, v: String, modifier: Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(r, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(v, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** Botão redondo de copiar com ✓ animado. */
@Composable
private fun BotaoCopiarIcone(nome: String, valor: String, cor: Color) {
    val ctx = LocalContext.current
    var ok by remember { mutableStateOf(false) }
    LaunchedEffect(ok) { if (ok) { delay(1400); ok = false } }
    IconButton(onClick = { copiar(ctx, nome, valor); ok = true }, modifier = Modifier.size(40.dp)) { IconeCopiar(ok, cor, 20) }
}
