package br.com.filtrooab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import br.com.filtrooab.core.Filtro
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.DIAS_LIXEIRA
import br.com.filtrooab.core.Exclusao
import br.com.filtrooab.core.Filtragem
import br.com.filtrooab.core.Item
import br.com.filtrooab.core.Status

private val Vermelho = Color(0xFFB3261E)

/**
 * Filtro de exclusão: marca as regras e manda de uma vez para a lixeira
 * todos os clientes que caem em QUALQUER regra marcada.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PainelExclusao(
    todos: List<Item>,
    listaAtual: List<Item>,
    onExcluir: (List<Item>) -> Unit,
    onFechar: () -> Unit,
) {
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var aba by remember { mutableStateOf(0) }
    var e by remember { mutableStateOf(Exclusao()) }
    var fx by remember { mutableStateOf(Filtro()) }
    var manterSo by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf<List<Item>?>(null) }
    val alvoRapido = remember(todos, e) { Filtragem.paraExcluir(todos, e) }
    val alvoFiltro = remember(todos, fx, manterSo) { Filtragem.paraExcluirPorFiltro(todos, fx, manterSo) }

    ModalBottomSheet(onDismissRequest = onFechar, sheetState = estado) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Delete, null, tint = Vermelho)
                Text("  Filtro de exclusão", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                val podeLimpar = if (aba == 0) !e.vazia else !fx.vazio
                if (podeLimpar) TextButton(onClick = { if (aba == 0) e = Exclusao() else fx = Filtro() }) { Text("Limpar") }
            }
            Text(
                "Quem for excluído vai para a lixeira, onde fica $DIAS_LIXEIRA dias e pode ser restaurado.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Regras rápidas", "Filtros completos").forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = aba == i, onClick = { aba = i },
                        shape = SegmentedButtonDefaults.itemShape(i, 2), label = { Text(t, fontSize = 13.sp) },
                    )
                }
            }

            AnimatedContent(targetState = aba, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }, label = "aba") { a ->
              Column {
                if (a == 0) {
            Text(
                "Quem cair em qualquer regra marcada é excluído. Renda vazia ou R$ 0 conta como \"sem renda\".",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
            )
            Titulo("Renda")
            Marcar("Excluir quem não tem renda (vazia ou 0)", e.semRenda) { e = e.copy(semRenda = it) }
            NumeroRegra("Excluir renda abaixo de R$", e.rendaAbaixo) { e = e.copy(rendaAbaixo = it) }
            NumeroRegra("Excluir renda acima de R$", e.rendaAcima) { e = e.copy(rendaAcima = it) }

            Titulo("Idade")
            Marcar("Excluir quem não tem idade", e.semIdade) { e = e.copy(semIdade = it) }
            NumeroRegra("Excluir idade abaixo de", e.idadeAbaixo?.toDouble(), decimal = false) { e = e.copy(idadeAbaixo = it?.toInt()) }
            NumeroRegra("Excluir idade acima de", e.idadeAcima?.toDouble(), decimal = false) { e = e.copy(idadeAcima = it?.toInt()) }

            Titulo("Outros")
            Marcar("Excluir quem não tem telefone", e.semTelefone) { e = e.copy(semTelefone = it) }
            Marcar("Excluir quem já tem advogado", e.comAdvogado) { e = e.copy(comAdvogado = it) }
            NumeroRegra("Excluir valor da causa abaixo de R$", e.valorAbaixo) { e = e.copy(valorAbaixo = it) }
            Spacer(Modifier.height(6.dp))
            Text("Excluir por status:", fontSize = 14.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Status.entries.forEach { s ->
                    FilterChip(
                        selected = s in e.status,
                        onClick = { e = e.copy(status = if (s in e.status) e.status - s else e.status + s) },
                        label = { Text(s.rotulo) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Previa(alvoRapido, todos.size, if (e.vazia) "Marque uma regra" else null) { confirmar = alvoRapido }
                } else {
            Spacer(Modifier.height(10.dp))
            Text("O que fazer com quem bate nos filtros abaixo:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Excluir esses", "Manter só esses").forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = manterSo == (i == 1), onClick = { manterSo = i == 1 },
                        shape = SegmentedButtonDefaults.itemShape(i, 2), label = { Text(t, fontSize = 13.sp) },
                    )
                }
            }
            Text(
                if (manterSo) "Fica só quem bater em TODOS os filtros marcados; o resto vai para a lixeira. " +
                    "Ex.: marque um advogado para deixar só os clientes dele (inclusive os processos que têm 2 advogados)."
                else "Vai para a lixeira quem bater em TODOS os filtros marcados.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
            )
            CamposFiltro(
                todos, fx, { fx = it }, mostrarOrdem = false, mostrarBusca = true,
                textoAdvogado = if (manterSo) "Toque nos advogados que vão FICAR." else "Toque nos advogados cujos clientes vão SAIR.",
            )
            Spacer(Modifier.height(16.dp))
            Previa(alvoFiltro, todos.size, if (fx.vazio) "Marque algum filtro" else null) { confirmar = alvoFiltro }
                }
              }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Text("Usar a lista filtrada", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(
                "Usa a busca e os filtros que estão ligados na tela de clientes agora.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            val fora = remember(todos, listaAtual) {
                val ids = listaAtual.map { it.arquivoId to it.p.idx }.toSet()
                todos.filter { (it.arquivoId to it.p.idx) !in ids }
            }
            OutlinedButton(
                onClick = { confirmar = listaAtual }, enabled = listaAtual.isNotEmpty() && listaAtual.size < todos.size,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Excluir os ${listaAtual.size} que aparecem na lista") }
            OutlinedButton(
                onClick = { confirmar = fora }, enabled = fora.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Manter só os ${listaAtual.size} da lista (excluir ${fora.size})") }
            Spacer(Modifier.height(20.dp))
        }
    }

    confirmar?.let { lista ->
        AlertDialog(
            onDismissRequest = { confirmar = null },
            title = { Text("Mandar ${lista.size} clientes para a lixeira?") },
            text = { Text("Eles somem da lista e dos totais. Na lixeira, dá para restaurar por $DIAS_LIXEIRA dias.") },
            confirmButton = {
                Button(
                    onClick = { onExcluir(lista); confirmar = null; onFechar() },
                    colors = ButtonDefaults.buttonColors(containerColor = Vermelho),
                ) { Text("Mandar para a lixeira") }
            },
            dismissButton = { TextButton(onClick = { confirmar = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Titulo(t: String) {
    Spacer(Modifier.height(12.dp))
    HorizontalDivider()
    Spacer(Modifier.height(8.dp))
    Text(t, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Marcar(t: String, v: Boolean, onMudar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = v, onCheckedChange = onMudar)
        Text(t, fontSize = 14.sp)
    }
}

@Composable
private fun NumeroRegra(t: String, v: Double?, decimal: Boolean = true, onMudar: (Double?) -> Unit) {
    var texto by remember { mutableStateOf(v?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "") }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Checkbox(checked = v != null, onCheckedChange = { if (!it) { texto = ""; onMudar(null) } else onMudar(Conv.dinheiro(texto)) })
        Text(t, fontSize = 14.sp, modifier = Modifier.weight(1f))
        OutlinedTextField(
            value = texto,
            onValueChange = { texto = it; onMudar(Conv.dinheiro(it)) },
            singleLine = true, modifier = Modifier.width(120.dp),
            keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
            placeholder = { Text(if (decimal) "1.000" else "60") },
        )
    }
}


/** Prévia de quem vai sair + botão vermelho. */
@Composable
private fun Previa(alvo: List<Item>, total: Int, rotuloVazio: String?, onConfirmar: () -> Unit) {
    if (alvo.isNotEmpty()) {
        Text("Vão para a lixeira (${alvo.size} de $total):", fontWeight = FontWeight.SemiBold)
        alvo.take(5).forEach {
            val adv = it.p.advogadosCliente.joinToString(", ") { a -> a.rotulo }.ifBlank { "sem advogado" }
            Text(
                "• ${it.p.clienteNome} — $adv",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        if (alvo.size > 5) Text("… e mais ${alvo.size - 5}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
    } else if (rotuloVazio == null) {
        Text("Ninguém bate nesses filtros.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
    }
    Button(
        onClick = onConfirmar,
        enabled = alvo.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().height(50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Vermelho),
    ) {
        Icon(Icons.Default.Delete, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(rotuloVazio ?: "Mandar ${alvo.size} de $total para a lixeira", fontSize = 15.sp)
    }
}
