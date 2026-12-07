package br.com.filtrooab.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.core.Advogado
import br.com.filtrooab.core.Conv
import kotlinx.coroutines.delay

// ---------- cores de "quem é quem" ----------
/** Cliente = verde (igual ao WhatsApp). */
val ClienteFundo = Color(0xFFE3F4E8)
val ClienteTexto = Color(0xFF0F6B34)
/** Advogado = roxo clarinho. */
val AdvFundo = Color(0xFFEFE8FB)
val AdvBorda = Color(0xFFD9CCF5)
val AdvTexto = Color(0xFF5B3BA8)

/** Efeito de "afundar" levemente ao tocar (cartões e botões). */
@Composable
fun rememberPressao(): Pair<MutableInteractionSource, Float> {
    val fonte = remember { MutableInteractionSource() }
    val apertado by fonte.collectIsPressedAsState()
    val escala by animateFloatAsState(
        if (apertado) 0.97f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressao",
    )
    return fonte to escala
}

fun Modifier.escala(e: Float) = graphicsLayer { scaleX = e; scaleY = e }

/** Número que "conta" até o valor ao aparecer ou mudar. */
@Composable
fun NumeroAnimado(alvo: Double, formatar: (Double) -> String): String {
    val a = remember { Animatable(0f) }
    LaunchedEffect(alvo) { a.animateTo(alvo.toFloat(), tween(700, easing = FastOutSlowInEasing)) }
    return formatar(a.value.toDouble())
}

/** Entrada em cascata: cada bloco aparece um pouco depois do anterior. */
@Composable
fun Entrada(ordem: Int, content: @Composable () -> Unit) {
    var visivel by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(40L * ordem); visivel = true }
    AnimatedVisibility(
        visible = visivel,
        enter = fadeIn(tween(320)) + slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 5 },
    ) { content() }
}

/** Ícone de copiar que vira um ✓ por um instante depois do toque. */
@Composable
fun IconeCopiar(copiado: Boolean, cor: Color, tamanho: Int = 14) {
    AnimatedContent(
        targetState = copiado,
        transitionSpec = { (scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
        label = "copiar",
    ) { ok ->
        Icon(if (ok) Icons.Default.Check else Icons.Default.ContentCopy, if (ok) "Copiado" else "Copiar", Modifier.size(tamanho.dp), tint = cor)
    }
}

/** Chip que copia um texto ao tocar, com ✓ animado. */
@Composable
fun ChipCopiar(
    rotulo: String,
    valor: String,
    fundo: Color,
    texto: Color,
    icone: androidx.compose.ui.graphics.vector.ImageVector? = null,
    nomeCopia: String = rotulo,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    var copiado by remember { mutableStateOf(false) }
    LaunchedEffect(copiado) { if (copiado) { delay(1400); copiado = false } }
    val (fonte, esc) = rememberPressao()
    Surface(
        onClick = { copiar(ctx, nomeCopia, valor); copiado = true },
        color = fundo, shape = RoundedCornerShape(50), interactionSource = fonte,
        modifier = modifier.escala(esc),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icone != null) { Icon(icone, null, Modifier.size(14.dp), tint = texto); Spacer(Modifier.width(5.dp)) }
            Text(rotulo, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = texto.copy(alpha = 0.8f))
            Spacer(Modifier.width(5.dp))
            Text(valor, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = texto, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            IconeCopiar(copiado, texto)
        }
    }
}

/** CPF do cliente (verde). */
@Composable
fun ChipDocCliente(doc: String) {
    val tipo = if (Conv.soDigitos(doc).length == 14) "CNPJ" else "CPF"
    ChipCopiar("CLIENTE · $tipo", doc, ClienteFundo, ClienteTexto, Icons.Default.Person, nomeCopia = "$tipo do cliente")
}

/** Advogado (roxo clarinho): nome e, se houver, CPF para copiar. */
@Composable
fun ChipAdvogado(a: Advogado) {
    val ctx = LocalContext.current
    var copiado by remember { mutableStateOf(false) }
    LaunchedEffect(copiado) { if (copiado) { delay(1400); copiado = false } }
    val (fonte, esc) = rememberPressao()
    Surface(
        onClick = { a.doc?.let { copiar(ctx, "CPF do advogado", it); copiado = true } ?: copiar(ctx, "Nome do advogado", a.nome) },
        color = AdvFundo, shape = RoundedCornerShape(14.dp), interactionSource = fonte,
        border = androidx.compose.foundation.BorderStroke(1.dp, AdvBorda),
        modifier = Modifier.escala(esc),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Gavel, null, Modifier.size(14.dp), tint = AdvTexto)
            Spacer(Modifier.width(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    "ADV · " + a.rotulo, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdvTexto,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (a.doc != null) Text("CPF ${a.doc}", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = AdvTexto)
                else if (a.oab != null) Text("OAB ${a.oab}", fontSize = 11.sp, color = AdvTexto.copy(alpha = 0.8f))
            }
            Spacer(Modifier.width(8.dp))
            IconeCopiar(copiado, AdvTexto)
        }
    }
}
