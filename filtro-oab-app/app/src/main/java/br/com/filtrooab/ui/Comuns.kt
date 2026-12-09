package br.com.filtrooab.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.filtrooab.core.Conv
import br.com.filtrooab.core.Status

val Marinho = Color(0xFF1F3A5F)
val Dourado = Color(0xFFC9A86A)
val VerdeWhats = Color(0xFF1FA855)

private val Claro = lightColorScheme(
    primary = Marinho, onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3F5), onPrimaryContainer = Color(0xFF0E2340),
    secondary = Color(0xFF8C6A3F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1E4CC), onSecondaryContainer = Color(0xFF3A2A10),
    tertiary = Color(0xFF7A2E3A),
    background = Color(0xFFF6F4EF), surface = Color(0xFFF6F4EF),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0EDE6), surfaceContainerHigh = Color(0xFFEAE6DE),
)
private val Escuro = darkColorScheme(
    primary = Color(0xFFA9C7F0), onPrimary = Color(0xFF0E2340),
    primaryContainer = Color(0xFF2B4A73), onPrimaryContainer = Color(0xFFD6E3F5),
    secondary = Dourado, secondaryContainer = Color(0xFF5A4424),
)

@Composable
fun TemaApp(escuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (escuro) Escuro else Claro, content = content)
}

/** Ajustes atuais, para os botões de WhatsApp saberem qual app e qual mensagem usar. */
val LocalConfig = androidx.compose.runtime.staticCompositionLocalOf { br.com.filtrooab.core.Config() }

/** Processo e TXT em volta de um botão de WhatsApp, para a mensagem pronta usar {valor}, {processo}, {advogado}... */
val LocalMsg = androidx.compose.runtime.compositionLocalOf { br.com.filtrooab.core.DadosMensagem() }

fun Status.color() = Color(cor)

@Composable
fun PilulaStatus(s: Status, modifier: Modifier = Modifier) {
    Surface(color = s.color().copy(alpha = 0.14f), shape = RoundedCornerShape(50), modifier = modifier) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(s.color()))
            Spacer(Modifier.width(5.dp))
            Text(s.rotulo, color = s.color(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun BotaoWhats(fone: String, ctx: Context, compacto: Boolean = false, nome: String? = null) {
    val cfg = LocalConfig.current
    val dados = LocalMsg.current.copy(nome = nome, fone = fone)
    Surface(
        onClick = { abrirWhatsApp(ctx, fone, cfg, dados) },
        color = VerdeWhats.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50),
    ) {
        Row(
            Modifier.padding(horizontal = if (compacto) 8.dp else 12.dp, vertical = if (compacto) 4.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.Chat, null, tint = VerdeWhats, modifier = Modifier.size(if (compacto) 14.dp else 18.dp))
            Text(Conv.foneFormatado(fone), color = Color(0xFF0F6B34), fontSize = if (compacto) 12.sp else 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun BotaoLigar(fone: String, ctx: Context) {
    Surface(onClick = { ligar(ctx, fone) }, color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
        Icon(Icons.Default.Call, "Ligar", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(8.dp).size(18.dp))
    }
}

fun abrirWhatsApp(
    ctx: Context, fone: String,
    cfg: br.com.filtrooab.core.Config = br.com.filtrooab.core.Config(),
    dados: br.com.filtrooab.core.DadosMensagem = br.com.filtrooab.core.DadosMensagem(),
) {
    val d = if (fone.startsWith("55")) fone else "55$fone"
    val msg = br.com.filtrooab.core.MensagemPronta.montar(cfg.mensagem, dados)
    val url = "https://wa.me/$d" + if (msg.isNotEmpty()) "?text=" + Uri.encode(msg) else ""
    val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    // tenta o app escolhido nos Ajustes; se não tiver instalado, abre o que houver
    cfg.whatsApp.pacote?.let { pkg ->
        try { ctx.startActivity(Intent(i).setPackage(pkg)); return } catch (_: Exception) {
            Toast.makeText(ctx, "${cfg.whatsApp.rotulo} não instalado — abrindo o outro", Toast.LENGTH_SHORT).show()
        }
    }
    try { ctx.startActivity(i) } catch (_: Exception) {
        Toast.makeText(ctx, "WhatsApp não encontrado", Toast.LENGTH_SHORT).show()
    }
}

fun ligar(ctx: Context, fone: String) {
    val local = if (fone.length >= 12 && fone.startsWith("55")) fone.drop(2) else fone
    try { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$local"))) } catch (_: Exception) {}
}

fun abrirLink(ctx: Context, url: String) {
    val u = if (url.startsWith("http")) url else "https://$url"
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } catch (_: Exception) {
        Toast.makeText(ctx, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show()
    }
}

fun copiar(ctx: Context, rotulo: String, texto: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(rotulo, texto))
    Toast.makeText(ctx, "$rotulo copiado", Toast.LENGTH_SHORT).show()
}

/** Rótulos amigáveis para as categorias do TXT. */
fun rotulo(chave: String): String = when (chave) {
    "PROCESSO" -> "Processo"
    "LINK" -> "Link"
    "TRIBUNAL" -> "Tribunal"
    "CLASSE" -> "Classe"
    "ASSUNTO" -> "Assunto"
    "VALOR" -> "Valor da causa"
    "DATA INICIO" -> "Data de início"
    "DATA ULTIMO MOVIMENTO" -> "Último movimento"
    "ORGAO JULGADOR" -> "Órgão julgador"
    "ULTIMA MOVIMENTACAO" -> "Última movimentação"
    "DATA" -> "Data"
    "DESCRICAO" -> "Descrição"
    "NOME" -> "Nome"
    "DOC" -> "Documento"
    "RENDA" -> "Renda"
    "IDADE" -> "Idade"
    "TELEFONES" -> "Telefones"
    "ADVOGADO" -> "Advogado"
    else -> chave.lowercase().replaceFirstChar { it.uppercase() }
}
