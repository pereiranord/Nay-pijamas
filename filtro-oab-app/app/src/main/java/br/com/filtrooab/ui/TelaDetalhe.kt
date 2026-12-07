package br.com.filtrooab.ui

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
import br.com.filtrooab.Tela
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.Filtragem
import br.com.filtrooab.core.Parte
import br.com.filtrooab.core.Status
import br.com.filtrooab.core.TxtParser
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TelaDetalhe(vm: AppVM, arquivoId: Int, idx: Int) {
    val arq = vm.arquivo(arquivoId)
    val p = arq?.processos?.firstOrNull { it.idx == idx }?.takeIf { it.excluidoEm == null }
    var confirmarLixeira by remember { mutableStateOf(false) }
    if (arq == null || p == null) { LaunchedEffect(Unit) { vm.voltar() }; return }
    val ctx = LocalContext.current

    // navegação anterior/próximo dentro da lista filtrada de onde veio
    val origem = vm.pilha.getOrNull(vm.pilha.size - 2) as? Tela.Lista
    val sequencia = remember(origem, vm.arquivos.toList()) {
        if (origem == null) emptyList()
        else Filtragem.aplicar(vm.itens(origem.arquivoId), vm.filtro(origem.arquivoId)).map { it.arquivoId to it.p.idx }
    }
    val pos = sequencia.indexOf(arquivoId to idx)
    fun ir(d: Int) {
        val alvo = sequencia.getOrNull(pos + d) ?: return
        vm.pilha[vm.pilha.lastIndex] = Tela.Detalhe(alvo.first, alvo.second)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = { vm.voltar() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                title = {
                    Column {
                        Text("Cliente #${p.idx + 1}", fontWeight = FontWeight.Bold)
                        Text(
                            arq.codigo + if (pos >= 0) "  ·  ${pos + 1} de ${sequencia.size}" else "",
                            fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { ir(-1) }, enabled = pos > 0) { Icon(Icons.Default.ChevronLeft, "Anterior", tint = Color.White) }
                    IconButton(onClick = { ir(1) }, enabled = pos >= 0 && pos < sequencia.size - 1) {
                        Icon(Icons.Default.ChevronRight, "Próximo", tint = Color.White)
                    }
                    IconButton(onClick = { confirmarLixeira = true }) {
                        Icon(Icons.Default.Delete, "Mandar para a lixeira", tint = Color.White)
                    }
                    IconButton(onClick = { vm.alterarProcesso(arquivoId, idx) { it.copy(favorito = !it.favorito) } }) {
                        Icon(if (p.favorito) Icons.Default.Star else Icons.Default.StarBorder, "Favorito", tint = if (p.favorito) Dourado else Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Marinho, titleContentColor = Color.White, navigationIconContentColor = Color.White,
                ),
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).imePadding().padding(12.dp),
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
                androidx.compose.runtime.CompositionLocalProvider(LocalMsg provides br.com.filtrooab.core.DadosMensagem(processo = p, arquivo = arq)) {
                    CartaoParte(if (p.ativo.size > 1) "Polo ativo ${i + 1}/${p.ativo.size}" else "Polo ativo", parte, destaque = true, ordem = n++)
                }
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
                androidx.compose.runtime.CompositionLocalProvider(LocalMsg provides br.com.filtrooab.core.DadosMensagem(processo = p, arquivo = arq)) {
                    CartaoParte(if (p.passivo.size > 1) "Polo passivo ${i + 1}/${p.passivo.size}" else "Polo passivo", parte, destaque = false, ordem = n++)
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
                var nota by remember(arquivoId, idx) { mutableStateOf(p.nota) }
                LaunchedEffect(nota) {
                    if (nota != p.nota) {
                        delay(700)
                        vm.alterarProcesso(arquivoId, idx) { it.copy(nota = nota) }
                    }
                }
                OutlinedTextField(
                    value = nota, onValueChange = { nota = it },
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    placeholder = { Text("Ex.: ligou dia 05, pediu retorno sexta…") },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmarLixeira) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmarLixeira = false },
            title = { Text("Mandar para a lixeira?") },
            text = { Text("${p.clienteNome} fica na lixeira por 30 dias e pode ser restaurado.") },
            confirmButton = {
                Button(onClick = { confirmarLixeira = false; vm.paraLixeira(listOf(arquivoId to idx)); vm.voltar() }) { Text("Mandar") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmarLixeira = false }) { Text("Cancelar") } },
        )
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
private fun CartaoParte(titulo: String, parte: Parte, destaque: Boolean, ordem: Int = 0) = Entrada(ordem) {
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
                        BotaoWhats(t, ctx, nome = parte.nome)
                        BotaoLigar(t, ctx)
                        BotaoCopiarIcone("Telefone", Conv.foneFormatado(t), MaterialTheme.colorScheme.onSurfaceVariant)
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
