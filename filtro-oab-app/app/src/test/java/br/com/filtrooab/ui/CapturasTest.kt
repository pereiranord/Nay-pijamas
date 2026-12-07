package br.com.filtrooab.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import br.com.filtrooab.AppVM
import br.com.filtrooab.Tela
import br.com.filtrooab.core.ArquivoTxt
import br.com.filtrooab.core.Status
import br.com.filtrooab.core.TxtParser
import com.github.takahirom.roborazzi.captureRoboImage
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
    @Test fun lista() = tela("2_lista", Tela.Lista(1))
    @Test fun detalhe() = tela("3_detalhe", Tela.Detalhe(1, 0))
}
