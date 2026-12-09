package br.com.filtrooab.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private class Passo(
    val icone: ImageVector,
    val cor: Color,
    val titulo: String,
    val texto: String,
    val topicos: List<String> = emptyList(),
    val exemplo: String? = null,
)

private val Verde = Color(0xFF2E7D32)
private val Vinho = Color(0xFF8E2A3B)

private val PASSOS = listOf(
    Passo(
        Icons.Default.Lock, Marinho, "Boas-vindas ao Filtro OAB",
        "Este app organiza os clientes que vêm no relatório de consulta da OAB, para você filtrar, " +
            "anotar e chamar no WhatsApp sem se perder.",
        listOf(
            "Tudo fica só neste celular: o app não usa internet e nada é enviado para lugar nenhum.",
            "Vou mostrar cada parte em poucos passos. Dá para pular agora e rever depois em Ajustes.",
        ),
    ),
    Passo(
        Icons.Default.Description, Marinho, "O que é o TXT",
        "É o arquivo de texto \"RELATORIO DETALHADO - CONSULTA OAB\". Ele começa com os dados do advogado " +
            "e depois traz um bloco para cada processo, separados por ---.",
        listOf(
            "PROCESSO, TRIBUNAL, CLASSE, VALOR… viram os dados da ficha.",
            "POLO ATIVO é o cliente: nome, CPF, idade e telefones.",
            "POLO PASSIVO é a outra parte (o réu).",
            "Não precisa mexer no arquivo: é só abrir no app do jeito que ele chegou.",
        ),
        exemplo = """
            RELATORIO DETALHADO - CONSULTA OAB
            OAB: 000000/SP
            NOME: DRA. EXEMPLO
            ==========================
            PROCESSO: 0001234-56.2025.8.26.0100
            TRIBUNAL: TJSP
            VALOR: R$ 15.000,00
            POLO ATIVO:
            · NOME: MARIA EXEMPLO
            · DOC: 000.000.000-00
            · TELEFONES:
            1. 📞 (11) 98888-0001
            POLO PASSIVO:
            · NOME: EMPRESA EXEMPLO S.A.
            ---
            PROCESSO: …
        """.trimIndent(),
    ),
    Passo(
        Icons.Default.UploadFile, Marinho, "Colocando um TXT no app",
        "Em Início, toque em \"Importar TXT\" e escolha o arquivo. Também dá para mandar direto do " +
            "WhatsApp: segure o arquivo, toque em compartilhar e escolha o Filtro OAB.",
        listOf(
            "Pode escolher vários TXTs de uma vez.",
            "O app pergunta o nome do advogado daquela consulta (ajuda a saber de quem é cada lista).",
            "Salvar no aparelho: fica guardado para os próximos dias.",
            "Só visualizar: abre agora e some quando fechar o app.",
            "Cada TXT ganha um número, como #001, #002…",
        ),
    ),
    Passo(
        Icons.Default.FolderCopy, Dourado, "Cada TXT é separado",
        "Cada TXT é uma lista própria, com os seus clientes, os seus filtros e o seu resumo. " +
            "Filtrar o #001 não muda nada no #002.",
        listOf(
            "Ao abrir um TXT você vê o resumo dele: quantos clientes, quantos já foram, valores.",
            "Se o mesmo processo aparece em dois TXTs, a ficha avisa em \"Também aparece em\".",
            "Quer ver todos juntos? Use a aba Clientes.",
        ),
    ),
    Passo(
        Icons.Default.Home, Marinho, "Início",
        "É a lista de todos os TXTs guardados.",
        listOf(
            "A busca encontra TXT pelo nome, advogado, OAB ou número (#001), e também cliente pelo telefone.",
            "Toque num TXT para abrir os clientes dele.",
            "No ⋮ de cada TXT: renomear, mudar o advogado, salvar um TXT que estava só visualizando, arquivar ou mandar para a lixeira.",
            "Dá para ordenar os TXTs por data, advogado, valor, quantidade de clientes ou pendentes.",
        ),
    ),
    Passo(
        Icons.Default.FilterAlt, Marinho, "A lista de clientes",
        "Dentro de um TXT aparecem os clientes, um cartão para cada processo.",
        listOf(
            "Pesquise por nome, CPF, telefone, processo ou advogado.",
            "Os botões Todos, Não foi, Já foi, Retornar, Fechado, Descartado e Favoritos mostram um grupo de cada vez: tocou em um, vê só ele.",
            "Filtro avançado: valor da causa, idade, tribunal, classe, assunto e mais.",
            "Ordenar: por valor, nome, idade, data…",
            "Filtro de exclusão: esconde quem você não quer ver (ex.: um tribunal).",
            "Segure um cartão para selecionar vários e marcar ou apagar de uma vez.",
        ),
    ),
    Passo(
        Icons.Default.Badge, Verde, "A ficha do cliente",
        "Toque num cliente para abrir a ficha completa.",
        listOf(
            "Arraste para o lado (ou use as setas lá em cima) para passar para o próximo cliente.",
            "Situação: marque Não foi, Já foi, Retornar, Fechado ou Descartado. A ficha não some da sequência.",
            "Telefone: abre o WhatsApp já com a sua mensagem pronta, ou liga.",
            "Toque no CPF para copiar. Dá para adicionar número novo e marcar número desatualizado.",
            "Se a mesma pessoa (mesmo CPF) tem outros processos, eles aparecem juntos na ficha.",
            "No final: anotações e a mensagem pronta preenchida, para copiar se o WhatsApp não abrir.",
        ),
    ),
    Passo(
        Icons.Default.Groups, Marinho, "Clientes",
        "Junta os clientes de todos os TXTs numa lista só, com os mesmos filtros e a mesma busca.",
        listOf(
            "Em Filtros, \"Juntar fichas do mesmo CPF\" mostra cada pessoa uma vez só.",
            "TXTs arquivados e itens da lixeira não entram aqui.",
        ),
    ),
    Passo(
        Icons.Default.Archive, Marinho, "Arquivados",
        "TXTs que você já terminou, mas quer guardar. Saem do Início e da lista Clientes, sem apagar nada.",
        listOf("Toque para abrir ou desarquivar quando quiser."),
    ),
    Passo(
        Icons.Default.Delete, Vinho, "Lixeira",
        "O que você apaga (TXT inteiro ou só um cliente) vem para cá antes de sumir.",
        listOf(
            "Dá para restaurar com um toque.",
            "Depois de 30 dias na lixeira, é apagado de vez.",
        ),
    ),
    Passo(
        Icons.Default.Settings, Marinho, "Ajustes",
        "Deixe o app do seu jeito.",
        listOf(
            "Senha e digital para abrir o app, e em quanto tempo ele trava.",
            "Esconder o conteúdo na tela de apps recentes.",
            "WhatsApp normal ou Business.",
            "Mensagem pronta com códigos: {primeiro} vira o primeiro nome, {valor} o valor da causa, {processos} a lista de processos da pessoa, e muitos outros.",
            "Tema claro ou escuro, e apagar todos os dados.",
            "\"Ver tutorial de novo\" abre este guia quando quiser.",
        ),
    ),
    Passo(
        Icons.Default.Celebration, Dourado, "Pronto!",
        "Para começar, importe um TXT em Início. Bom trabalho!",
    ),
)

/** Guia passo a passo. Aparece sozinho só no primeiro uso; em Ajustes dá para abrir de novo. */
@Composable
fun Tutorial(onFechar: () -> Unit) {
    val pager = rememberPagerState { PASSOS.size }
    val escopo = rememberCoroutineScope()
    val ultimo = pager.currentPage == PASSOS.lastIndex
    BackHandler {
        if (pager.currentPage > 0) escopo.launch { pager.animateScrollToPage(pager.currentPage - 1) } else onFechar()
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${pager.currentPage + 1} de ${PASSOS.size}",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp).weight(1f),
                )
                if (!ultimo) TextButton(onClick = onFechar) { Text("Pular") }
            }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i -> PaginaPasso(PASSOS[i]) }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                PASSOS.indices.forEach { i ->
                    val sel = i == pager.currentPage
                    val larg by animateDpAsState(if (sel) 22.dp else 8.dp, label = "ponto")
                    val cor by animateColorAsState(
                        if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "corPonto",
                    )
                    Box(Modifier.padding(3.dp).height(8.dp).width(larg).background(cor, CircleShape))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pager.currentPage > 0) {
                    TextButton(onClick = { escopo.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) { Text("Voltar") }
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    if (ultimo) onFechar() else escopo.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                }) { Text(if (ultimo) "Começar" else "Próximo") }
            }
        }
    }
}

@Composable
private fun PaginaPasso(p: Passo) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Surface(color = p.cor.copy(alpha = 0.14f), shape = CircleShape, modifier = Modifier.size(88.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(p.icone, null, tint = p.cor, modifier = Modifier.size(44.dp)) }
        }
        Spacer(Modifier.height(18.dp))
        Text(p.titulo, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            p.texto, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        p.exemplo?.let {
            Spacer(Modifier.height(14.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(it, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(12.dp))
            }
        }
        if (p.topicos.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                p.topicos.forEach { t ->
                    Row {
                        Box(Modifier.padding(top = 8.dp, end = 10.dp).size(6.dp).background(p.cor, CircleShape))
                        Text(t, fontSize = 15.sp, lineHeight = 21.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
