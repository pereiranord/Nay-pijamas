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
import androidx.compose.material.icons.filled.School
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
                        CampoMensagem(cfg.mensagem) { m -> vm.mudarConfig { it.copy(mensagem = m) } }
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
                        Linha(Icons.Default.School, "Ver tutorial de novo", "Explica o TXT e cada parte do app, passo a passo") {
                            TextButton(onClick = { vm.mostrarTutorial = true }) { Text("Abrir") }
                        }
                        Divisor()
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

/** Rótulo curto de cada código, para os botões de inserir. */
private val ROTULO_CODIGO = mapOf(
    "processos" to "Processos múltiplos", "qtdprocessos" to "Qtd. de processos", "valortotal" to "Valor total",
    "primeiro" to "Primeiro nome", "nome" to "Nome completo", "valor" to "Valor da causa",
    "processo" to "Nº do processo", "advogado" to "Advogado(a)", "oab" to "OAB",
    "tribunal" to "Tribunal", "classe" to "Classe", "assunto" to "Assunto",
    "orgao" to "Vara / órgão", "data" to "Data de início",
    "saudacao" to "Bom dia/tarde/noite", "hoje" to "Data de hoje", "cpf" to "CPF do cliente",
    "idade" to "Idade", "renda" to "Renda", "telefone" to "Telefone chamado",
    "reu" to "Parte contrária", "movimentacao" to "Última movimentação", "ultimadata" to "Data último mov.",
    "link" to "Link do processo", "advcliente" to "Adv. do cliente",
)

/** Processo fictício só para mostrar o exemplo da mensagem. */
private val EXEMPLO_MSG: br.com.filtrooab.core.DadosMensagem by lazy {
    fun c(k: String, v: String) = br.com.filtrooab.core.Campo(k, listOf(v))
    val proc = br.com.filtrooab.core.Processo(
        idx = 0,
        campos = listOf(
            c("PROCESSO", "1234567-89.2024.8.26.0100"), c("TRIBUNAL", "TJSP"),
            c("CLASSE", "PROCEDIMENTO COMUM CIVEL"), c("ASSUNTO", "APOSENTADORIA POR IDADE"),
            c("VALOR", "R$ 85.000,00"), c("DATA INICIO", "10/03/2024"), c("ORGAO JULGADOR", "2ª VARA CIVEL"),
            c("DATA ULTIMO MOVIMENTO", "01/12/2026"), c("DESCRICAO", "Conclusos para despacho"),
            c("LINK", "https://exemplo.invalid/processo/1234567"),
        ),
        ativo = listOf(
            br.com.filtrooab.core.Parte(
                listOf(c("NOME", "MARIA DA SILVA SOUZA"), c("DOC", "000.000.000-00"), c("IDADE", "62 anos"), c("RENDA", "R$ 2.500,00"),
                    c("ADVOGADO", "DR. JOSE EXEMPLO (CPF: ***********)")),
                telefones = listOf("5511988887777"),
            ),
        ),
        passivo = listOf(br.com.filtrooab.core.Parte(listOf(c("NOME", "INSS")))),
    )
    val arq = br.com.filtrooab.core.ArquivoTxt(
        id = 0, nomeArquivo = "exemplo.txt", advogadoInformado = "Dra. Ana Exemplo", importadoEm = 0,
        cabecalho = listOf(c("OAB", "000000/SP")), processos = emptyList(),
    )
    val proc2 = proc.copy(idx = 1, campos = listOf(c("PROCESSO", "7654321-00.2023.8.26.0050"), c("VALOR", "R$ 32.400,00")))
    br.com.filtrooab.core.DadosMensagem(
        nome = "MARIA DA SILVA SOUZA", processo = proc, arquivo = arq, fone = "5511988887777",
        processosCliente = listOf(proc, proc2),
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CampoMensagem(inicial: String, onMudar: (String) -> Unit) {
    var campo by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(inicial)) }
    fun mudar(v: androidx.compose.ui.text.input.TextFieldValue) {
        val mudouTexto = v.text != campo.text
        campo = v
        if (mudouTexto) onMudar(v.text)
    }
    OutlinedTextField(
        value = campo,
        onValueChange = ::mudar,
        label = { Text("Mensagem pronta (opcional)") },
        placeholder = { Text("Olá, {primeiro}! Sou {advogado}, sobre o processo {processo}…") },
        minLines = 3, modifier = Modifier.fillMaxWidth(),
    )
    Text(
        "Toque num código para colocar onde está o cursor. Ao abrir o WhatsApp, ele vira o dado do cliente. " +
            "{processos} lista todos os processos do mesmo CPF (número e valor).",
        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
    )
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MensagemPronta.CODIGOS.forEach { (codigo, _) ->
            val (fonte, esc) = rememberPressao()
            Surface(
                onClick = {
                    val ins = "{$codigo}"
                    val sel = campo.selection
                    val antes = campo.text.substring(0, sel.min)
                    val depois = campo.text.substring(sel.max)
                    // espaço antes, se estiver colado numa palavra
                    val pre = if (antes.isNotEmpty() && !antes.last().isWhitespace() && antes.last() !in "([{") " " else ""
                    val novo = antes + pre + ins + depois
                    val cursor = (antes + pre + ins).length
                    mudar(androidx.compose.ui.text.input.TextFieldValue(novo, androidx.compose.ui.text.TextRange(cursor)))
                },
                shape = RoundedCornerShape(50), color = if (codigo == "processos") Color(0xFFFFF0D6) else ClienteFundo, interactionSource = fonte,
                border = if (codigo == "processos") androidx.compose.foundation.BorderStroke(1.dp, Dourado) else null,
                modifier = Modifier.escala(esc),
            ) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val cor = if (codigo == "processos") Color(0xFF8C6A3F) else ClienteTexto
                    if (codigo == "processos") { Icon(Icons.Default.Storage, null, Modifier.size(13.dp), tint = cor); Spacer(Modifier.width(4.dp)) }
                    Text("{$codigo}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cor,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Spacer(Modifier.width(5.dp))
                    Text(ROTULO_CODIGO[codigo].orEmpty(), fontSize = 11.sp, color = cor.copy(alpha = 0.8f))
                }
            }
        }
    }
    AnimatedVisibility(campo.text.isNotBlank(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Surface(color = Color(0xFFDCF8C6), shape = RoundedCornerShape(12.dp), modifier = Modifier.padding(top = 12.dp).fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Exemplo de como chega no WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ClienteTexto)
                Spacer(Modifier.height(4.dp))
                Text(MensagemPronta.montar(campo.text, EXEMPLO_MSG), fontSize = 14.sp, color = Color(0xFF1B1B1B))
            }
        }
    }
}
