package br.com.filtrooab.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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

        AnimatedContent(targetState = vm.telaAtual, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tela") { t ->
            when (t) {
                Tela.Inicio -> TelaInicio(vm, importar)
                is Tela.Lista -> TelaLista(vm, t.arquivoId)
                is Tela.Detalhe -> TelaDetalhe(vm, t.arquivoId, t.idx)
            }
        }

        vm.pendentes.firstOrNull()?.let { DialogoImportacao(it, vm) }
    }
}

@Composable
private fun DialogoImportacao(a: ArquivoTxt, vm: AppVM) {
    val clientes = a.processos.size
    val pessoas = a.processos.sumOf { it.ativo.size }
    AlertDialog(
        onDismissRequest = { },
        title = { Text("${a.codigo} lido") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(a.nomeArquivo, fontWeight = FontWeight.SemiBold)
                if (a.oab.isNotBlank() || a.advogado.isNotBlank())
                    Text("OAB ${a.oab}  ·  ${a.advogado}", style = MaterialTheme.typography.bodySmall)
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
            Button(onClick = { vm.confirmarImportacao(a, salvar = true) }) {
                Icon(Icons.Default.Save, null, Modifier.size(18.dp)); Text("  Salvar")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { vm.descartarImportacao(a) }) { Text("Cancelar") }
                OutlinedButton(onClick = { vm.confirmarImportacao(a, salvar = false) }) {
                    Icon(Icons.Default.Visibility, null, Modifier.size(18.dp)); Text("  Só visualizar")
                }
            }
        },
    )
}
