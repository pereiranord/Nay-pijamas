package br.com.filtrooab.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import br.com.filtrooab.Aba
import br.com.filtrooab.core.Tema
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
    val escuro = when (vm.config.tema) {
        Tema.CLARO -> false
        Tema.ESCURO -> true
        Tema.SISTEMA -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    CompositionLocalProvider(LocalConfig provides vm.config) {
        TemaApp(escuro) {
            val ctx = LocalContext.current
            val seletor = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                vm.importar(uris)
            }
            val importar = {
                vm.ignorarProximaSaida = true   // voltar do seletor de arquivo não pede senha
                seletor.launch(arrayOf("text/plain", "text/*", "application/octet-stream"))
            }

            LaunchedEffect(vm.aviso) {
                vm.aviso?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); vm.aviso = null }
            }

            // Travado: só a tela de senha existe (nada do app fica por baixo nem em diálogos).
            AnimatedContent(
                targetState = vm.bloqueado,
                transitionSpec = { fadeIn(tween(250)) togetherWith (fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 1.04f)) },
                label = "bloqueio",
            ) { travado ->
                if (travado) {
                    BackHandler { (ctx as? android.app.Activity)?.moveTaskToBack(true) }
                    TelaBloqueio(vm)
                } else {
                    Conteudo(vm, importar)
                }
            }
        }
    }
}

@Composable
private fun Conteudo(vm: AppVM, importar: () -> Unit) {
    BackHandler(enabled = vm.pilha.size > 1) { vm.voltar() }
    val barra = vm.mostrarBarra
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .then(if (barra) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
        ) {
            // abas da barra de baixo trocam com fade; entrar/voltar de telas desliza
            val profundidade = if (barra) 0 else vm.pilha.size
            AnimatedContent(
                targetState = vm.telaAtual to profundidade,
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
                // trocar de ficha (setas/deslize) não refaz a tela inteira
                contentKey = { if (it.first is Tela.Detalhe) "ficha-${it.second}" else it.first },
                label = "tela",
            ) { (t, _) ->
                when (t) {
                    Tela.Inicio -> TelaInicio(vm, importar)
                    is Tela.Lista -> TelaLista(vm, t.arquivoId)
                    is Tela.Detalhe -> TelaDetalhe(vm, t)
                    Tela.Lixeira -> TelaLixeira(vm)
                    Tela.Arquivados -> TelaArquivados(vm)
                    Tela.Ajustes -> TelaAjustes(vm)
                }
            }
        }
        AnimatedVisibility(
            visible = barra,
            enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
        ) { BarraDeBaixo(vm) }
    }

    vm.pendentes.firstOrNull()?.let { DialogoImportacao(it, vm) }

    // Tutorial por cima de tudo (a senha já foi digitada; espera a importação pendente terminar).
    AnimatedVisibility(
        visible = vm.mostrarTutorial && vm.pendentes.isEmpty(),
        enter = fadeIn(tween(250)) + scaleIn(tween(250), initialScale = 0.97f),
        exit = fadeOut(tween(200)),
    ) { Tutorial(onFechar = vm::fecharTutorial) }
    }
}

private data class ItemBarra(val aba: Aba, val rotulo: String, val icone: ImageVector, val iconeSel: ImageVector)

private val itensBarra = listOf(
    ItemBarra(Aba.INICIO, "Início", Icons.Outlined.Home, Icons.Filled.Home),
    ItemBarra(Aba.CLIENTES, "Clientes", Icons.Outlined.Groups, Icons.Filled.Groups),
    ItemBarra(Aba.ARQUIVADOS, "Arquivados", Icons.Outlined.Archive, Icons.Filled.Archive),
    ItemBarra(Aba.LIXEIRA, "Lixeira", Icons.Outlined.Delete, Icons.Filled.Delete),
    ItemBarra(Aba.AJUSTES, "Ajustes", Icons.Outlined.Settings, Icons.Filled.Settings),
)

/** Menu fixo embaixo: Início · Clientes · Arquivados · Lixeira · Ajustes. */
@Composable
fun BarraDeBaixo(vm: AppVM) {
    val atual = vm.abaAtual
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, tonalElevation = 3.dp) {
        itensBarra.forEach { item ->
            val sel = atual == item.aba
            val n = when (item.aba) {
                Aba.ARQUIVADOS -> vm.arquivados().size
                Aba.LIXEIRA -> vm.totalNaLixeira()
                else -> 0
            }
            val esc by animateFloatAsState(
                if (sel) 1.12f else 1f,
                androidx.compose.animation.core.spring(androidx.compose.animation.core.Spring.DampingRatioMediumBouncy),
                label = "iconeAba",
            )
            NavigationBarItem(
                selected = sel,
                onClick = { if (!sel) vm.irPara(item.aba) },
                icon = {
                    BadgedBox(badge = { if (n > 0) Badge(containerColor = Dourado, contentColor = Color(0xFF2A1E08)) { Text("$n") } }) {
                        Icon(if (sel) item.iconeSel else item.icone, item.rotulo, Modifier.escala(esc))
                    }
                },
                label = { Text(item.rotulo, fontSize = 11.sp, maxLines = 1, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Marinho, selectedTextColor = Marinho,
                    indicatorColor = Dourado.copy(alpha = 0.30f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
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
