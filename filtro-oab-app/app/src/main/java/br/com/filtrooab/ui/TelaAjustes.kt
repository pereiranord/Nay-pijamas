package br.com.filtrooab.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.NoEncryption
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.AppVM
import br.com.filtrooab.core.AppWhats
import br.com.filtrooab.core.Bloqueio
import br.com.filtrooab.core.MensagemPronta
import br.com.filtrooab.core.Tema

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaAjustes(vm: AppVM) {
    val ctx = LocalContext.current
    val cfg = vm.config
    var fluxo by remember { mutableStateOf<FluxoSenha?>(null) }
    var confirmarApagar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.calcularTamanho() }
    val motivoDigital = Biometria.motivoIndisponivel(ctx)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ajustes", fontWeight = FontWeight.Bold)
                        Text("Tudo fica só neste aparelho", fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Marinho, titleContentColor = Color.White),
            )
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = pad.calculateTopPadding() + 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---------- segurança ----------
            item {
                Entrada(0) {
                    Secao("Segurança", Icons.Default.Lock) {
                        if (!cfg.temSenha) {
                            Linha(Icons.Default.Password, "Colocar senha no app", "Pede uma senha de 4 a 6 números ao abrir") {
                                Button(onClick = { fluxo = FluxoSenha.CRIAR }, colors = ButtonDefaults.buttonColors(containerColor = Marinho)) { Text("Criar") }
                            }
                        } else {
                            Linha(Icons.Default.Password, "Senha ativada", "${cfg.senhaTam} números") {
                                Surface(color = ClienteFundo, shape = RoundedCornerShape(50)) {
                                    Text("Ligada", color = ClienteTexto, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                            Divisor()
                            Linha(
                                Icons.Default.Fingerprint, "Destravar com a digital",
                                motivoDigital ?: "Usa a digital (ou rosto) já cadastrada no celular",
                            ) {
                                Switch(
                                    checked = cfg.digital && motivoDigital == null, enabled = motivoDigital == null,
                                    colors = SwitchDefaults.colors(checkedTrackColor = Marinho),
                                    onCheckedChange = { ligar ->
                                        if (!ligar) vm.mudarConfig { it.copy(digital = false) }
                                        else Biometria.pedir(
                                            ctx, "Ativar digital", "Toque no leitor para confirmar",
                                            ok = { vm.mudarConfig { it.copy(digital = true) } },
                                            falhou = { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() },
                                        )
                                    },
                                )
                            }
                            Divisor()
                            Linha(Icons.Default.Timer, "Pedir senha de novo", "Quando sair do app e voltar") {
                                Escolha(cfg.bloqueio.rotulo, Bloqueio.entries.map { it.rotulo }) { i -> vm.mudarConfig { it.copy(bloqueio = Bloqueio.entries[i]) } }
                            }
                            Divisor()
                            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { fluxo = FluxoSenha.TROCAR }) {
                                    Icon(Icons.Default.LockReset, null, Modifier.size(18.dp)); Text("  Trocar senha")
                                }
                                TextButton(onClick = { fluxo = FluxoSenha.REMOVER }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                                    Icon(Icons.Default.NoEncryption, null, Modifier.size(18.dp)); Text("  Tirar senha")
                                }
                            }
                        }
                        Divisor()
                        Linha(Icons.Default.VisibilityOff, "Esconder a tela", "Fica preta nos apps recentes e bloqueia print") {
                            Switch(
                                checked = cfg.ocultarTela, colors = SwitchDefaults.colors(checkedTrackColor = Marinho),
                                onCheckedChange = { v -> vm.mudarConfig { it.copy(ocultarTela = v) } },
                            )
                        }
                    }
                }
            }

            // ---------- WhatsApp ----------
            item {
                Entrada(1) {
                    Secao("WhatsApp", Icons.AutoMirrored.Filled.Chat) {
                        Text("Abrir os números com", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            AppWhats.entries.forEachIndexed { i, a ->
                                SegmentedButton(
                                    selected = cfg.whatsApp == a, onClick = { vm.mudarConfig { it.copy(whatsApp = a) } },
                                    shape = SegmentedButtonDefaults.itemShape(i, AppWhats.entries.size),
                                    label = { Text(if (a == AppWhats.BUSINESS) "Business" else a.rotulo, fontSize = 12.sp, maxLines = 1) },
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        var texto by remember { mutableStateOf(cfg.mensagem) }
                        OutlinedTextField(
                            value = texto,
                            onValueChange = { texto = it; vm.mudarConfig { c -> c.copy(mensagem = it) } },
                            label = { Text("Mensagem pronta (opcional)") },
                            placeholder = { Text("Olá, {primeiro}! Tudo bem?") },
                            minLines = 2, modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Já vem escrita ao abrir a conversa. Use {primeiro} ou {nome} para o nome do cliente.",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                        )
                        AnimatedVisibility(texto.isNotBlank(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Surface(color = ClienteFundo, shape = RoundedCornerShape(12.dp), modifier = Modifier.padding(top = 10.dp).fillMaxWidth()) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("Exemplo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ClienteTexto)
                                    Text(MensagemPronta.montar(texto, "MARIA DA SILVA SOUZA"), fontSize = 13.sp, color = ClienteTexto)
                                }
                            }
                        }
                    }
                }
            }

            // ---------- aparência ----------
            item {
                Entrada(2) {
                    Secao("Aparência", Icons.Default.DarkMode) {
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            Tema.entries.forEachIndexed { i, t ->
                                SegmentedButton(
                                    selected = cfg.tema == t, onClick = { vm.mudarConfig { it.copy(tema = t) } },
                                    shape = SegmentedButtonDefaults.itemShape(i, Tema.entries.size),
                                    label = { Text(if (t == Tema.SISTEMA) "Automático" else t.rotulo, fontSize = 12.sp, maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }

            // ---------- dados ----------
            item {
                Entrada(3) {
                    Secao("Dados", Icons.Default.Storage) {
                        val txts = vm.arquivos.size
                        val clientes = vm.arquivos.sumOf { it.processos.size }
                        Linha(Icons.Default.Storage, "Guardado no aparelho", "$txts TXT · $clientes clientes · ${tamanhoTexto(vm.tamanhoDados)}") {}
                        Divisor()
                        Linha(Icons.Default.DeleteForever, "Apagar tudo", "Remove todos os TXT, marcações e filtros") {
                            TextButton(
                                onClick = { confirmarApagar = true }, enabled = txts > 0,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) { Text("Apagar") }
                        }
                    }
                }
            }

            // ---------- sobre ----------
            item {
                Entrada(4) {
                    Secao("Sobre", Icons.Default.Info) {
                        Linha(Icons.Default.WifiOff, "Sem internet", "O app não tem permissão de internet: nenhum dado sai do celular.") {}
                        Divisor()
                        val versao = remember {
                            try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (_: Exception) { null }
                        }
                        Linha(Icons.Default.Info, "Filtro OAB", "Versão ${versao ?: "-"}") {}
                    }
                }
            }
        }
    }

    fluxo?.let { f ->
        DialogoSenha(f, cfg, onFechar = { fluxo = null }) { nova ->
            vm.mudarConfig { nova }
            fluxo = null
            Toast.makeText(
                ctx,
                when (f) { FluxoSenha.CRIAR -> "Senha criada"; FluxoSenha.TROCAR -> "Senha trocada"; FluxoSenha.REMOVER -> "Senha removida" },
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    if (confirmarApagar) {
        var digitado by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmarApagar = false },
            icon = { Icon(Icons.Default.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Apagar tudo?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Todos os TXT, marcações, notas, lixeira e filtros serão apagados deste aparelho. Não dá para desfazer.")
                    OutlinedTextField(digitado, { digitado = it }, label = { Text("Digite APAGAR") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = digitado.trim().equals("APAGAR", ignoreCase = true),
                    onClick = { vm.apagarTudo(); confirmarApagar = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Apagar tudo") }
            },
            dismissButton = { TextButton(onClick = { confirmarApagar = false }) { Text("Cancelar") } },
        )
    }
}

private fun tamanhoTexto(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "%.0f KB".format(b / 1024.0)
    else -> "%.1f MB".format(b / (1024.0 * 1024.0))
}

@Composable
private fun Secao(titulo: String, icone: ImageVector, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, tonalElevation = 1.dp, shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icone, null, Modifier.size(18.dp), tint = Dourado)
                Spacer(Modifier.width(8.dp))
                Text(titulo.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun Linha(icone: ImageVector, titulo: String, sub: String, fim: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icone, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        fim()
    }
}

@Composable
private fun Divisor() = HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

@Composable
private fun Escolha(atual: String, opcoes: List<String>, onEscolher: (Int) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Column {
        TextButton(onClick = { aberto = true }) { Text(atual.replace("Depois de ", ""), fontWeight = FontWeight.SemiBold) }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEachIndexed { i, o -> DropdownMenuItem(text = { Text(o) }, onClick = { onEscolher(i); aberto = false }) }
        }
    }
}
