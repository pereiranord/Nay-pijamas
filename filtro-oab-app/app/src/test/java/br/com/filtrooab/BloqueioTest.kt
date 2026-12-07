package br.com.filtrooab

import androidx.test.core.app.ApplicationProvider
import br.com.filtrooab.core.Bloqueio
import br.com.filtrooab.core.Senha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BloqueioTest {
    private fun vm() = AppVM(ApplicationProvider.getApplicationContext()).apply {
        mudarConfig { Senha.criar(it, "2580").copy(bloqueio = Bloqueio.UM_MIN) }
        bloqueado = false
    }

    @Test fun pedeSenhaSoDepoisDoTempo() {
        val vm = vm()
        vm.saiu(1_000); vm.voltou(30_000)
        assertFalse("30 s fora: ainda não trava", vm.bloqueado)
        vm.saiu(40_000); vm.voltou(101_000)
        assertTrue("mais de 1 min fora: trava", vm.bloqueado)
    }

    @Test fun seletorDeArquivoNaoTrava() {
        val vm = vm()
        vm.mudarConfig { it.copy(bloqueio = Bloqueio.NA_HORA) }
        vm.ignorarProximaSaida = true
        vm.saiu(0); vm.voltou(500_000)
        assertFalse(vm.bloqueado)
        vm.saiu(600_000); vm.voltou(600_001)
        assertTrue(vm.bloqueado)
    }

    @Test fun cincoErrosEspera() {
        val vm = vm()
        vm.bloqueado = true
        repeat(5) { assertFalse(vm.tentarSenha("0000", 1_000)) }
        assertFalse("bloqueado por 30 s, mesmo com a senha certa", vm.tentarSenha("2580", 20_000))
        assertTrue(vm.bloqueado)
        assertTrue(vm.tentarSenha("2580", 32_000))
        assertFalse(vm.bloqueado)
        assertEquals(0, vm.errosSenha)
    }

    @Test fun abas() {
        val vm = vm()
        vm.irPara(Aba.LIXEIRA)
        assertEquals(Aba.LIXEIRA, vm.abaAtual)
        vm.irPara(Aba.CLIENTES)
        assertEquals(listOf(Tela.Inicio, Tela.Lista(null)), vm.pilha.toList())
        vm.abrir(Tela.Detalhe(1, 0))
        assertFalse("tela de cliente não mostra a barra", vm.mostrarBarra)
        vm.irPara(Aba.INICIO)
        assertEquals(listOf<Tela>(Tela.Inicio), vm.pilha.toList())
        vm.abrir(Tela.Lista(5))
        assertFalse("dentro de um TXT não mostra a barra", vm.mostrarBarra)
    }
}
