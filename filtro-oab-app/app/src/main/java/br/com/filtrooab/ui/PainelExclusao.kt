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
    var e by remember { mutableStateOf(Exclusao()) }
    var confirmar by remember { mutableStateOf<List<Item>?>(null) }
    val alvo = remember(todos, e) { Filtragem.paraExcluir(todos, e) }

    ModalBottomSheet(onDismissRequest = onFechar, sheetState = estado) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Delete, null, tint = Vermelho)
                Text("  Filtro de exclusão", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (!e.vazia) TextButton(onClick = { e = Exclusao() }) { Text("Limpar") }
            }
            Text(
                "Marque as regras. Quem cair em qualquer uma vai para a lixeira, onde fica $DIAS_LIXEIRA dias e pode ser restaurado. " +
                    "Renda vazia ou R$ 0 conta como \"sem renda\".",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            if (alvo.isNotEmpty()) {
                Text("Serão excluídos:", fontWeight = FontWeight.SemiBold)
                alvo.take(5).forEach {
                    Text(
                        "• ${it.p.clienteNome} — renda ${Conv.reais(it.p.renda)}",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    )
                }
                if (alvo.size > 5) Text("… e mais ${alvo.size - 5}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = { confirmar = alvo },
                enabled = alvo.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Vermelho),
            ) {
                Icon(Icons.Default.Delete, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (e.vazia) "Marque uma regra" else "Mandar ${alvo.size} de ${todos.size} para a lixeira", fontSize = 15.sp)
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
