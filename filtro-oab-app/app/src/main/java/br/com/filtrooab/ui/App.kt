package br.com.filtrooab.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import br.com.filtrooab.core.valor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import br.com.filtrooab.AppVM
import br.com.filtrooab.Tela
import br.com.filtrooab.core.ArquivoTxt
import br.com.filtrooab.core.Conv

@Composable
fun App(vm: AppVM) {
    TemaApp {
        val ctx = LocalContext.current
        val seletor = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            vm.importar(uris)
        }
        val importar = { seletor.launch(arrayOf("text/plain", "text/*", "application/octet-stream")) }

        BackHandler(enabled = vm.pilha.size > 1) { vm.voltar() }

        LaunchedEffect(vm.aviso) {
            vm.aviso?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); vm.aviso = null }
        }

        AnimatedContent(
            targetState = vm.telaAtual to vm.pilha.size,
            transitionSpec = {
                val ida = targetState.second > initialState.second
                val volta = targetState.second < initialState.second
                val curva = androidx.compose.animation.core.FastOutSlowInEasing
                when {
                    ida -> (slideInHorizontally(tween(320, easing = curva)) { it / 4 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(320, easing = curva)) { -it / 8 } + fadeOut(tween(200)))
                    volta -> (slideInHorizontally(tween(320, easing = curva)) { -it / 8 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(320, easing = curva)) { it / 4 } + fadeOut(tween(200)))
                    else -> (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.98f)) togetherWith fadeOut(tween(150))
                }
            },
            contentKey = { it.first },
            label = "tela",
        ) { (t, _) ->
            when (t) {
                Tela.Inicio -> TelaInicio(vm, importar)
                is Tela.Lista -> TelaLista(vm, t.arquivoId)
                is Tela.Detalhe -> TelaDetalhe(vm, t.arquivoId, t.idx)
                Tela.Lixeira -> TelaLixeira(vm)
                Tela.Arquivados -> TelaArquivados(vm)
            }
        }

        vm.pendentes.firstOrNull()?.let { DialogoImportacao(it, vm) }
    }
}

@Composable
internal fun DialogoImportacao(a: ArquivoTxt, vm: AppVM) {
    val clientes = a.clientes.size
    val pessoas = a.processos.sumOf { it.ativo.size }
    var advogado by remember(a.id) { mutableStateOf(a.cabecalho.valor("NOME").orEmpty()) }
    AlertDialog(
        onDismissRequest = { },
        title = { Text("${a.codigo} lido") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(a.nomeArquivo, fontWeight = FontWeight.SemiBold)
                if (a.oab.isNotBlank()) Text("OAB ${a.oab}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = advogado, onValueChange = { advogado = it },
                    label = { Text("Nome do advogado deste TXT") },
                    placeholder = { Text("Ex.: Dra. Maria") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                Spacer(Modifier.height(4.dp))
                Text("• $clientes processos/blocos")
                Text("• $pessoas pessoas no polo ativo")
                Text("• ${a.totalTelefones} telefones")
                Text("• Valor total: ${Conv.reais(a.valorTotal)}")
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        "  Salvar guarda só neste aparelho. \"Só visualizar\" some ao fechar o app.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { vm.confirmarImportacao(a, salvar = true, advogado = advogado) }) {
                Icon(Icons.Default.Save, null, Modifier.size(18.dp)); Text("  Salvar")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { vm.descartarImportacao(a) }) { Text("Cancelar") }
                OutlinedButton(onClick = { vm.confirmarImportacao(a, salvar = false, advogado = advogado) }) {
                    Icon(Icons.Default.Visibility, null, Modifier.size(18.dp)); Text("  Só visualizar")
                }
            }
        },
    )
}
