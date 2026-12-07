package br.com.filtrooab.ui

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.filtrooab.AppVM
import br.com.filtrooab.core.Config
import br.com.filtrooab.core.Senha
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FundoBloqueio = Brush.verticalGradient(listOf(Color(0xFF1F3A5F), Color(0xFF122440)))

/** Bolinhas que enchem conforme digita. */
@Composable
fun PontosSenha(digitados: Int, total: Int, erro: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(total) { i ->
            val cheio = i < digitados
            val esc by animateFloatAsState(if (cheio) 1.15f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "ponto")
            val cor by animateColorAsState(
                when { erro -> Color(0xFFFF8A80); cheio -> Dourado; else -> Color.Transparent }, tween(150), label = "corPonto",
            )
            Box(
                Modifier.size(16.dp).scale(esc).background(cor, CircleShape)
                    .border(2.dp, if (erro) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.7f), CircleShape),
            )
        }
    }
}

/** Teclado numérico grande. [esquerda] fica no canto de baixo à esquerda (digital ou OK). */
@Composable
fun TecladoPin(
    onDigito: (Char) -> Unit,
    onApagar: () -> Unit,
    esquerda: (@Composable () -> Unit)? = null,
) {
    val linhas = listOf("123", "456", "789")
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        linhas.forEach { l ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) { l.forEach { c -> TeclaNumero(c.toString()) { onDigito(c) } } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) { esquerda?.invoke() }
            TeclaNumero("0") { onDigito('0') }
            TeclaIcone(Icons.AutoMirrored.Outlined.Backspace, "Apagar", onApagar)
        }
    }
}

@Composable
private fun TeclaNumero(t: String, onClick: () -> Unit) {
    val (fonte, esc) = rememberPressao()
    Surface(
        onClick = onClick, shape = CircleShape, color = Color.White.copy(alpha = 0.10f),
        interactionSource = fonte, modifier = Modifier.size(74.dp).escala(esc),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(t, fontSize = 30.sp, color = Color.White, fontWeight = FontWeight.Light) }
    }
}

@Composable
fun TeclaIcone(icone: ImageVector, desc: String, onClick: () -> Unit, cor: Color = Color.White) {
    val (fonte, esc) = rememberPressao()
    Surface(
        onClick = onClick, shape = CircleShape, color = Color.Transparent,
        interactionSource = fonte, modifier = Modifier.size(74.dp).escala(esc),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icone, desc, Modifier.size(30.dp), tint = cor) }
    }
}

/** Tremidinha de "senha errada". */
private suspend fun Animatable<Float, *>.tremer() {
    for (x in listOf(-22f, 20f, -16f, 12f, -6f, 0f)) animateTo(x, tween(45))
}

/** Tela que cobre o app até digitar a senha ou usar a digital. */
@Composable
fun TelaBloqueio(vm: AppVM) {
    val ctx = LocalContext.current
    val cfg = vm.config
    val escopo = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf(false) }
    val tremor = remember { Animatable(0f) }
    var agora by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val podeDigital = cfg.digital && Biometria.atividade(ctx) != null && Biometria.motivoIndisponivel(ctx) == null

    fun pedirDigital() {
        if (podeDigital) Biometria.pedir(ctx, "Destravar Filtro OAB", "Use a digital cadastrada no celular", ok = { vm.desbloquearDigital() })
    }

    LaunchedEffect(Unit) { delay(250); pedirDigital() }
    val esperando = vm.esperarAte > agora
    LaunchedEffect(vm.esperarAte) {
        while (vm.esperarAte > SystemClock.elapsedRealtime()) { agora = SystemClock.elapsedRealtime(); delay(500) }
        agora = SystemClock.elapsedRealtime()
    }

    fun digito(c: Char) {
        if (esperando || pin.length >= cfg.senhaTam) return
        erro = false
        pin += c
        if (pin.length == cfg.senhaTam) {
            val tentativa = pin
            escopo.launch {
                delay(120)
                if (!vm.tentarSenha(tentativa, SystemClock.elapsedRealtime())) {
                    erro = true
                    tremor.tremer()
                    delay(250)
                    pin = ""
                    agora = SystemClock.elapsedRealtime()
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(FundoBloqueio).safeDrawingPadding(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Surface(shape = CircleShape, color = Dourado.copy(alpha = 0.18f), modifier = Modifier.size(76.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Lock, null, Modifier.size(36.dp), tint = Dourado) }
            }
            Spacer(Modifier.height(16.dp))
            Text("Filtro OAB", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            val msg = when {
                esperando -> "Muitas tentativas. Espere ${((vm.esperarAte - agora) / 1000) + 1}s"
                erro -> "Senha errada"
                else -> "Digite sua senha"
            }
            Text(msg, color = if (erro || esperando) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            Spacer(Modifier.height(26.dp))
            Box(Modifier.offset { IntOffset(tremor.value.dp.roundToPx(), 0) }) { PontosSenha(pin.length, cfg.senhaTam, erro) }
            Spacer(Modifier.height(40.dp))
            TecladoPin(
                onDigito = ::digito,
                onApagar = { if (pin.isNotEmpty()) pin = pin.dropLast(1); erro = false },
                esquerda = if (podeDigital) ({ TeclaIcone(Icons.Default.Fingerprint, "Usar digital", { pedirDigital() }, Dourado) }) else null,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "Esqueceu a senha? Só apagando os dados do app nas configurações do Android.",
                color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp, textAlign = TextAlign.Center,
            )
        }
    }
}

enum class FluxoSenha { CRIAR, TROCAR, REMOVER }

/**
 * Criar / trocar / remover a senha, em tela cheia.
 * Trocar e remover pedem a senha atual antes.
 */
@Composable
fun DialogoSenha(fluxo: FluxoSenha, cfg: Config, onFechar: () -> Unit, onPronto: (Config) -> Unit) {
    // passos: 0 = senha atual, 1 = nova, 2 = repetir
    var passo by remember { mutableStateOf(if (fluxo == FluxoSenha.CRIAR) 1 else 0) }
    var pin by remember { mutableStateOf("") }
    var nova by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    val tremor = remember { Animatable(0f) }
    val escopo = rememberCoroutineScope()

    fun falhar(msg: String) {
        erro = msg
        escopo.launch { tremor.tremer(); delay(200); pin = "" }
    }

    fun confirmar(p: String) {
        when (passo) {
            0 -> if (Senha.confere(cfg, p)) {
                if (fluxo == FluxoSenha.REMOVER) onPronto(Senha.remover(cfg)) else { passo = 1; pin = ""; erro = null }
            } else falhar("Senha atual errada")
            1 -> { nova = p; passo = 2; pin = ""; erro = null }
            2 -> if (p == nova) onPronto(Senha.criar(cfg, p)) else { passo = 1; nova = ""; falhar("As senhas não batem. Comece de novo") }
        }
    }

    val tamanho = if (passo == 0) cfg.senhaTam else Senha.MAX
    fun digito(c: Char) {
        if (pin.length >= tamanho) return
        erro = null
        pin += c
        // senha atual e a repetição já sabem o tamanho: conferem sozinhas
        val alvo = when (passo) { 0 -> cfg.senhaTam; 2 -> nova.length; else -> Senha.MAX }
        if (pin.length == alvo) { val t = pin; escopo.launch { delay(120); confirmar(t) } }
    }

    Dialog(onDismissRequest = onFechar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(FundoBloqueio).safeDrawingPadding()) {
            TeclaIcone(Icons.Default.Close, "Fechar", onFechar, Color.White.copy(alpha = 0.8f))
            Column(Modifier.fillMaxWidth().align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = passo,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                    },
                    label = "passoSenha",
                ) { p ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            when (p) { 0 -> "Digite a senha atual"; 1 -> "Crie uma senha"; else -> "Repita a nova senha" },
                            color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when (p) { 0 -> " "; 1 -> "De ${Senha.MIN} a ${Senha.MAX} números · toque em ✓ para continuar"; else -> "Para ter certeza" },
                            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(erro ?: " ", color = Color(0xFFFF8A80), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                val total = when (passo) { 0 -> cfg.senhaTam; 2 -> nova.length; else -> maxOf(Senha.MIN, pin.length) }
                Box(Modifier.offset { IntOffset(tremor.value.dp.roundToPx(), 0) }) { PontosSenha(pin.length, total, erro != null) }
                Spacer(Modifier.height(40.dp))
                TecladoPin(
                    onDigito = ::digito,
                    onApagar = { if (pin.isNotEmpty()) pin = pin.dropLast(1); erro = null },
                    esquerda = if (passo == 1 && pin.length >= Senha.MIN) ({
                        TeclaIcone(Icons.Default.Check, "Continuar", { confirmar(pin) }, Dourado)
                    }) else null,
                )
                if (passo == 1) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "Guarde bem: não tem como recuperar a senha.\nSe esquecer, só apagando os dados do app.",
                        color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
