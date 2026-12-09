package br.com.filtrooab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.Filtragem
import br.com.filtrooab.core.Filtro
import br.com.filtrooab.core.Item
import br.com.filtrooab.core.ModoOrdem
import br.com.filtrooab.core.Operador
import br.com.filtrooab.core.Ordem
import br.com.filtrooab.core.Regra
import br.com.filtrooab.core.Status
import br.com.filtrooab.core.Tri

private const val DIA_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PainelFiltros(
    todos: List<Item>,
    filtro: Filtro,
    resultado: Int,
    onMudar: (Filtro) -> Unit,
    onFechar: () -> Unit,
) {
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val f = filtro
    ModalBottomSheet(onDismissRequest = onFechar, sheetState = estado) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Filtro avançado", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { onMudar(Filtro(texto = f.texto)) }) { Text("Limpar tudo") }
            }

            CamposFiltro(todos, f, onMudar)
            Spacer(Modifier.height(20.dp))
            Button(onClick = onFechar, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text("Ver $resultado clientes", fontSize = 16.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun contar(todos: List<Item>, sel: (Item) -> String): List<Pair<String, Int>> =
    todos.map(sel).filter { it.isNotBlank() }.groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }.map { it.key to it.value }

@Composable
private fun Secao(t: String) {
    Spacer(Modifier.height(14.dp))
    HorizontalDivider()
    Spacer(Modifier.height(10.dp))
    Text(t, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun FaixaNumero(min: Double?, max: Double?, decimal: Boolean, onMudar: (Double?, Double?) -> Unit) {
    fun fmt(v: Double?) = when {
        v == null -> ""
        !decimal || v % 1.0 == 0.0 -> v.toLong().toString()
        else -> v.toString().replace('.', ',')
    }
    var a by remember { mutableStateOf(fmt(min)) }
    var b by remember { mutableStateOf(fmt(max)) }
    // acompanha atalhos / limpar
    LaunchedEffect(min) { if (Conv.dinheiro(a) != min) a = fmt(min) }
    LaunchedEffect(max) { if (Conv.dinheiro(b) != max) b = fmt(max) }
    val tipo = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            a, { a = it; onMudar(Conv.dinheiro(it), Conv.dinheiro(b)) },
            label = { Text("Mínimo") }, singleLine = true, keyboardOptions = tipo, modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            b, { b = it; onMudar(Conv.dinheiro(a), Conv.dinheiro(it)) },
            label = { Text("Máximo") }, singleLine = true, keyboardOptions = tipo, modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Atalhos(op: List<Pair<String, Pair<Double?, Double?>>>, onEscolher: (Pair<Double?, Double?>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        op.forEach { (r, v) -> AssistChip(onClick = { onEscolher(v) }, label = { Text(r, fontSize = 12.sp) }) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FaixaData(de: Long?, ate: Long?, onMudar: (Long?, Long?) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CampoData("De", de, Modifier.weight(1f)) { onMudar(it, ate) }
        CampoData("Até", ate, Modifier.weight(1f)) { onMudar(de, it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoData(rotulo: String, valor: Long?, modifier: Modifier, onMudar: (Long?) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { aberto = true }, modifier = modifier) {
        Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp))
        Text("  $rotulo: " + (valor?.let { Conv.dataTexto(it) } ?: "—"), fontSize = 13.sp, maxLines = 1)
    }
    if (aberto) {
        val st = rememberDatePickerState(initialSelectedDateMillis = valor?.let { it * DIA_MS })
        DatePickerDialog(
            onDismissRequest = { aberto = false },
            confirmButton = {
                TextButton(onClick = { onMudar(st.selectedDateMillis?.let { it / DIA_MS }); aberto = false }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { onMudar(null); aberto = false }) { Text("Limpar") }
            },
        ) { DatePicker(state = st) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinhaTri(rotulo: String, v: Tri, onMudar: (Tri) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, Modifier.weight(1f))
        SingleChoiceSegmentedButtonRow {
            Tri.entries.forEachIndexed { i, t ->
                SegmentedButton(
                    selected = v == t, onClick = { onMudar(t) },
                    shape = SegmentedButtonDefaults.itemShape(i, Tri.entries.size),
                    label = { Text(t.rotulo, fontSize = 12.sp) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Escolhas(op: List<Pair<String, Int>>, sel: Set<String>, onMudar: (Set<String>) -> Unit) {
    var todos by remember { mutableStateOf(false) }
    val mostrar = if (todos || op.size <= 12) op else op.take(12)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        mostrar.forEach { (v, n) ->
            FilterChip(
                selected = v in sel,
                onClick = { onMudar(if (v in sel) sel - v else sel + v) },
                label = { Text("$v ($n)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
        if (op.size > 12) AssistChip(onClick = { todos = !todos }, label = { Text(if (todos) "Mostrar menos" else "Ver todos (${op.size})") })
    }
}

@Composable
private fun CartaoRegra(r: Regra, categorias: List<String>, onMudar: (Regra) -> Unit, onRemover: () -> Unit) {
    var menuCampo by remember { mutableStateOf(false) }
    var menuOp by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { menuCampo = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(rotuloCategoria(r.campo), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = menuCampo, onDismissRequest = { menuCampo = false }) {
                        categorias.forEach { c ->
                            DropdownMenuItem(text = { Text(rotuloCategoria(c)) }, onClick = { onMudar(r.copy(campo = c)); menuCampo = false })
                        }
                    }
                }
                IconButton(onClick = onRemover) { Icon(Icons.Default.Delete, "Remover regra") }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { menuOp = true }) { Text(r.operador.rotulo) }
                    DropdownMenu(expanded = menuOp, onDismissRequest = { menuOp = false }) {
                        Operador.entries.forEach { o ->
                            DropdownMenuItem(text = { Text(o.rotulo) }, onClick = { onMudar(r.copy(operador = o)); menuOp = false })
                        }
                    }
                }
                if (r.operador != Operador.PREENCHIDO && r.operador != Operador.VAZIO) {
                    OutlinedTextField(
                        r.texto, { onMudar(r.copy(texto = it)) }, singleLine = true,
                        placeholder = { Text("texto") }, modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

fun rotuloCategoria(c: String): String {
    val (onde, chave) = c.split(" › ", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    val o = when (onde) { "ATIVO" -> "Polo ativo"; "PASSIVO" -> "Polo passivo"; else -> "Processo" }
    return "$o › ${rotulo(chave)}"
}

/** Critérios de ordenação empilháveis: cada um marcado ganha um número (1º, 2º…). */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SeletorOrdem(f: Filtro, onMudar: (Filtro) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = f.ordens.isEmpty(), onClick = { onMudar(f.copy(ordens = emptyList())) },
            label = { Text("Ordem do TXT") },
        )
        Ordem.entries.forEach { o ->
            val n = f.ordens.indexOf(o)
            FilterChip(
                selected = n >= 0,
                onClick = { onMudar(f.alternarOrdem(o)) },
                label = { Text(o.rotulo) },
                leadingIcon = if (n >= 0) {
                    {
                        androidx.compose.material3.Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = androidx.compose.foundation.shape.CircleShape,
                        ) {
                            Text(
                                "${n + 1}º", color = MaterialTheme.colorScheme.onPrimary, fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                } else null,
            )
        }
    }
    if (f.ordens.size >= 2) {
        Spacer(Modifier.height(8.dp))
        Text("Como juntar os critérios", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ModoOrdem.entries.forEachIndexed { i, m ->
                SegmentedButton(
                    selected = f.modoOrdem == m, onClick = { onMudar(f.copy(modoOrdem = m)) },
                    shape = SegmentedButtonDefaults.itemShape(i, ModoOrdem.entries.size),
                    label = { Text(m.rotulo, fontSize = 13.sp) },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(f.modoOrdem.explicacao, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Painel rápido só de ordenação (ícone de ordenar na barra de cima). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PainelOrdem(filtro: Filtro, onMudar: (Filtro) -> Unit, onFechar: () -> Unit) {
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onFechar, sheetState = estado) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            Text("Ordenar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Marque quantos quiser, um em cima do outro. Ex.: Maior valor + Mais velho + Maior renda.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            SeletorOrdem(filtro, onMudar)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onFechar, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Pronto") }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Todos os campos do filtro avançado. Usado no "Filtro avançado" e também no "Filtro de exclusão",
 * para que os dois tenham exatamente as mesmas opções.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CamposFiltro(
    todos: List<Item>,
    f: Filtro,
    onMudar: (Filtro) -> Unit,
    mostrarOrdem: Boolean = true,
    mostrarBusca: Boolean = false,
    textoAdvogado: String = "Toque para ver só os clientes desse advogado.",
) {
    val tribunais = remember(todos) { contar(todos) { it.p.tribunal } }
    val classes = remember(todos) { contar(todos) { it.p.classe } }
    val assuntos = remember(todos) { contar(todos) { it.p.assunto } }
    val orgaos = remember(todos) { contar(todos) { it.p.orgao } }
    val advogados = remember(todos) {
        todos.flatMap { it.p.advogadosCliente }.groupBy { it.chave }
            .map { (k, l) -> Triple(k, l.first(), l.size) }.sortedByDescending { it.third }
    }
    val categorias = remember(todos) { Filtragem.categorias(todos) }

    if (mostrarOrdem) {
        Secao("Ordenar por (pode marcar vários)")
        SeletorOrdem(f, onMudar)
    }
    if (mostrarBusca) {
        Secao("Texto")
        OutlinedTextField(
            f.texto, { onMudar(f.copy(texto = it)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Nome, CPF, telefone, processo, advogado…") },
        )
    }

    // No filtro normal a situação é uma só por vez; no de exclusão dá para marcar várias.
    val unico = mostrarOrdem
    Secao(if (unico) "Situação (uma por vez)" else "Status")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Status.entries.forEach { s ->
            FilterChip(
                selected = s in f.status && !(unico && f.favoritos),
                onClick = {
                    onMudar(
                        if (unico) f.copy(status = if (f.status == setOf(s)) emptySet() else setOf(s), favoritos = false)
                        else f.copy(status = if (s in f.status) f.status - s else f.status + s)
                    )
                },
                label = { Text(s.rotulo) },
            )
        }
        FilterChip(
            selected = f.favoritos,
            onClick = { onMudar(if (unico) f.copy(favoritos = !f.favoritos, status = emptySet()) else f.copy(favoritos = !f.favoritos)) },
            label = { Text("★ Favoritos") },
        )
    }

    Secao("Valor da causa (R$)")
    FaixaNumero(f.valorMin, f.valorMax, decimal = true) { a, b -> onMudar(f.copy(valorMin = a, valorMax = b)) }
    Atalhos(
        listOf("até 5 mil" to (null to 5_000.0), "5–50 mil" to (5_000.0 to 50_000.0), "50 mil+" to (50_000.0 to null), "1 mi+" to (1_000_000.0 to null)),
    ) { (a, b) -> onMudar(f.copy(valorMin = a, valorMax = b)) }

    Secao("Renda (R$)")
    FaixaNumero(f.rendaMin, f.rendaMax, decimal = true) { a, b -> onMudar(f.copy(rendaMin = a, rendaMax = b)) }

    Secao("Idade")
    FaixaNumero(f.idadeMin?.toDouble(), f.idadeMax?.toDouble(), decimal = false) { a, b ->
        onMudar(f.copy(idadeMin = a?.toInt(), idadeMax = b?.toInt()))
    }
    Atalhos(
        listOf("até 30" to (null to 30.0), "30–45" to (30.0 to 45.0), "45–60" to (45.0 to 60.0), "60+" to (60.0 to null)),
    ) { (a, b) -> onMudar(f.copy(idadeMin = a?.toInt(), idadeMax = b?.toInt())) }

    Secao("Data de início")
    FaixaData(f.inicioDe, f.inicioAte) { a, b -> onMudar(f.copy(inicioDe = a, inicioAte = b)) }

    Secao("Data do último movimento")
    FaixaData(f.ultMovDe, f.ultMovAte) { a, b -> onMudar(f.copy(ultMovDe = a, ultMovAte = b)) }

    Secao("Contato e dados")
    LinhaTri("Tem telefone", f.comTelefone) { onMudar(f.copy(comTelefone = it)) }
    LinhaTri("Tem renda", f.comRenda) { onMudar(f.copy(comRenda = it)) }
    LinhaTri("Tem idade", f.comIdade) { onMudar(f.copy(comIdade = it)) }
    LinhaTri("Tem advogado", f.comAdvogado) { onMudar(f.copy(comAdvogado = it)) }
    if (mostrarOrdem) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Juntar fichas do mesmo CPF", fontWeight = FontWeight.SemiBold)
                Text("Uma ficha por pessoa; os outros processos aparecem dentro dela", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(checked = f.juntarCpf, onCheckedChange = { onMudar(f.copy(juntarCpf = it)) })
        }
    }

    if (advogados.isNotEmpty()) {
        Secao("Advogado do cliente")
        Text(textoAdvogado, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            advogados.forEach { (chave, adv, n) ->
                FilterChip(
                    selected = chave in f.advogados,
                    onClick = { onMudar(f.copy(advogados = if (chave in f.advogados) f.advogados - chave else f.advogados + chave)) },
                    label = {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text("${adv.rotulo} ($n)", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            adv.doc?.let { Text("CPF $it", fontSize = 11.sp) }
                        }
                    },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        containerColor = AdvFundo, labelColor = AdvTexto,
                        selectedContainerColor = AdvTexto, selectedLabelColor = androidx.compose.ui.graphics.Color.White,
                    ),
                )
            }
        }
    }

    if (tribunais.isNotEmpty()) {
        Secao("Tribunal")
        Escolhas(tribunais, f.tribunais) { onMudar(f.copy(tribunais = it)) }
    }
    if (classes.isNotEmpty()) {
        Secao("Classe")
        Escolhas(classes, f.classes) { onMudar(f.copy(classes = it)) }
    }
    if (assuntos.isNotEmpty()) {
        Secao("Assunto")
        Escolhas(assuntos, f.assuntos) { onMudar(f.copy(assuntos = it)) }
    }
    if (orgaos.isNotEmpty()) {
        Secao("Órgão julgador")
        Escolhas(orgaos, f.orgaos) { onMudar(f.copy(orgaos = it)) }
    }

    Secao("Regras por qualquer categoria do TXT")
    Text(
        "Escolha qualquer campo que vem antes dos \":\" no TXT e diga o que procurar.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))
    f.regras.forEachIndexed { i, r ->
        CartaoRegra(r, categorias,
            onMudar = { nova -> onMudar(f.copy(regras = f.regras.toMutableList().also { it[i] = nova })) },
            onRemover = { onMudar(f.copy(regras = f.regras.toMutableList().also { it.removeAt(i) })) },
        )
        Spacer(Modifier.height(6.dp))
    }
    OutlinedButton(
        onClick = {
            val padrao = categorias.firstOrNull { it.endsWith("NOME") } ?: categorias.firstOrNull() ?: "PROCESSO › PROCESSO"
            onMudar(f.copy(regras = f.regras + Regra(padrao, Operador.CONTEM)))
        },
    ) { Icon(Icons.Default.Add, null); Text("  Adicionar regra") }

}
