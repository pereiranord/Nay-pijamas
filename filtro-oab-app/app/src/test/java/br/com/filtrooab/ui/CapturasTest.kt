package br.com.filtrooab.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import br.com.filtrooab.AppVM
import br.com.filtrooab.Tela
import br.com.filtrooab.core.ArquivoTxt
import br.com.filtrooab.core.Status
import br.com.filtrooab.core.TxtParser
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class CapturasTest {
    @get:Rule val regra = createAndroidComposeRule<ComponentActivity>()

    private fun vm(): AppVM {
        val vm = AppVM(ApplicationProvider.getApplicationContext())
        vm.mostrarTutorial = false
        val txt = javaClass.classLoader!!.getResource("exemplo_ficticio.txt")!!.readText()
        val r = TxtParser.parse(txt)
        val procs = r.processos.mapIndexed { i, p ->
            when (i) { 1 -> p.copy(status = Status.CONTATADO, favorito = true); else -> p }
        }
        vm.arquivos.clear()
        vm.arquivos += ArquivoTxt(1, "consulta_dezembro.txt", importadoEm = 1765000000000, cabecalho = r.cabecalho, processos = procs)
        vm.arquivos += ArquivoTxt(2, "consulta_novembro.txt", importadoEm = 1764000000000, cabecalho = r.cabecalho, processos = procs.take(2), salvo = false)
        vm.carregando = false
        return vm
    }

    private fun tela(nome: String, t: Tela?) {
        val vm = vm()
        t?.let { vm.abrir(it) }
        regra.setContent { App(vm) }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/$nome.png")
    }

    @Test fun inicio() = tela("1_inicio", null)
    @Test fun buscaTelefone() {
        val vm = vm()
        vm.buscaArquivos = "98888-0001"
        regra.setContent { App(vm) }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/7_busca_telefone.png")
    }
    @Test fun lista() = tela("2_lista", Tela.Lista(1))
    @Test fun ordem() {
        var f by androidx.compose.runtime.mutableStateOf(
            br.com.filtrooab.core.Filtro(ordens = listOf(br.com.filtrooab.core.Ordem.VALOR_DESC, br.com.filtrooab.core.Ordem.IDADE_DESC, br.com.filtrooab.core.Ordem.RENDA_DESC)),
        )
        regra.setContent { TemaApp { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { SeletorOrdem(f) { f = it } } } }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/5_ordenar.png")
    }
    @Test fun lixeira() {
        val vm = vm()
        val agora = System.currentTimeMillis()
        vm.arquivos[0] = vm.arquivos[0].let { a -> a.copy(processos = a.processos.map { if (it.idx == 2) it.copy(excluidoEm = agora - 27 * 86_400_000L) else it }) }
        vm.arquivos[1] = vm.arquivos[1].copy(excluidoEm = agora - 3 * 86_400_000L)
        vm.abrir(Tela.Lixeira)
        regra.setContent { App(vm) }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/6_lixeira.png")
    }
    @Test fun detalhe() = tela("3_detalhe", Tela.Detalhe(1, 0))
    @Test fun mesmoCpf() {
        val vm = AppVM(ApplicationProvider.getApplicationContext())
        vm.mostrarTutorial = false
        vm.mudarConfig { it.copy(mensagem = "{saudacao}, {primeiro}! Sou {advogado}.\nSeus processos:\n{processos}\nTotal: {valortotal}") }
        val txt = javaClass.classLoader!!.getResource("exemplo_ficticio.txt")!!.readText()
            .replace("000.000.000-00", "529.982.247-25").replace("111.111.111-11", "529.982.247-25")
        val r = TxtParser.parse(txt)
        vm.arquivos.clear()
        vm.arquivos += ArquivoTxt(1, "consulta.txt", importadoEm = 1765000000000, cabecalho = r.cabecalho, processos = r.processos)
        vm.carregando = false
        vm.abrirFicha(listOf(1 to 0, 1 to 2), 1 to 0)
        regra.setContent { App(vm) }
        regra.waitForIdle()
        regra.onAllNodes(androidx.compose.ui.test.hasText("Marcar todos", substring = true))[0].performScrollTo()
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/11_mesmo_cpf.png")
        regra.mainClock.advanceTimeBy(3000)   // blocos de baixo entram em cascata
        regra.waitForIdle()
        regra.onAllNodes(androidx.compose.ui.test.hasText("Copiar mensagem", substring = true))[0].performScrollTo()
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/12_mensagem_na_ficha.png")
    }
    @Test fun tutorial() {
        val vm = vm()
        vm.mostrarTutorial = true
        regra.setContent { App(vm) }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/13_tutorial.png")
        regra.onNodeWithText("Próximo").performClick()
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/14_tutorial_txt.png")
        regra.onNodeWithText("Pular").performClick()
        regra.waitForIdle()
        org.junit.Assert.assertTrue("fechou e não volta sozinho", vm.config.tutorialVisto && !vm.mostrarTutorial)
    }
    @Test fun ajustes() {
        val vm = vm()
        vm.mudarConfig { br.com.filtrooab.core.Senha.criar(it, "2580").copy(mensagem = "{saudacao}, {primeiro}! Sou {advogado}. Seus processos:\n{processos}") }
        vm.bloqueado = false
        vm.irPara(br.com.filtrooab.Aba.AJUSTES)
        regra.setContent { App(vm) }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/8_ajustes.png")
        regra.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasText("Exemplo de como chega no WhatsApp"))
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/10_mensagem.png")
    }
    @Test fun bloqueio() {
        val vm = vm()
        vm.mudarConfig { br.com.filtrooab.core.Senha.criar(it, "2580") }
        vm.bloqueado = true
        regra.setContent { App(vm) }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("capturas/9_bloqueio.png")
    }
}
