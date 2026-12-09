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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FichasTest {
    private fun vm(): AppVM {
        val vm = AppVM(ApplicationProvider.getApplicationContext())
        val txt = javaClass.classLoader!!.getResource("exemplo_ficticio.txt")!!.readText()
        val r = br.com.filtrooab.core.TxtParser.parse(txt)
        vm.arquivos.clear()
        vm.arquivos += br.com.filtrooab.core.ArquivoTxt(1, "a.txt", importadoEm = 0, cabecalho = r.cabecalho, processos = r.processos, salvo = false)
        return vm
    }

    @Test fun mudarSituacaoNaoTiraDaSequencia() {
        val vm = vm()
        // lista filtrada "Não foi" -> todos os 3
        val f = br.com.filtrooab.core.Filtro(status = setOf(br.com.filtrooab.core.Status.PENDENTE))
        vm.setFiltro(1, f)
        val lista = br.com.filtrooab.core.Filtragem.aplicar(vm.itens(1), vm.filtro(1)).map { it.arquivoId to it.p.idx }
        assertEquals(3, lista.size)
        vm.abrirFicha(lista, lista[0])
        // marca a 1ª como "Já foi": ela sai do filtro, mas não das setas
        vm.marcar(listOf(lista[0]), br.com.filtrooab.core.Status.CONTATADO)
        val seq = vm.sequenciaPara(vm.telaAtual as Tela.Detalhe)
        assertEquals(lista, seq)
        assertEquals(1, seq.indexOf(lista[1]))
        // e a lista do TXT (com o filtro) já não mostra ela
        assertEquals(2, br.com.filtrooab.core.Filtragem.aplicar(vm.itens(1), vm.filtro(1)).size)
    }

    @Test fun adicionarTelefone() {
        val vm = vm()
        assertEquals(null, vm.adicionarTelefone(1, 0, "(11) 97777-6666"))
        assertTrue("5511977776666" in vm.arquivo(1)!!.processos[0].telefones)
        assertEquals("Esse número já está na ficha", vm.adicionarTelefone(1, 0, "11977776666"))
        assertTrue(vm.adicionarTelefone(1, 0, "123")!!.startsWith("Número inválido"))
        val velho = vm.arquivo(1)!!.processos[0].ativo[0].telefones[0]
        vm.marcarDesatualizado(1, 0, velho, true)
        assertFalse(velho in vm.arquivo(1)!!.processos[0].telefones)
        vm.marcarDesatualizado(1, 0, velho, false)
        assertTrue(velho in vm.arquivo(1)!!.processos[0].telefones)
        vm.removerTelefoneExtra(1, 0, "5511977776666")
        assertFalse("5511977776666" in vm.arquivo(1)!!.processos[0].telefones)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MesmoCpfTest {
    // CPF de exemplo (válido no formato, usado em documentação), nas fichas da Maria e do João
    private val cpf = "529.982.247-25"

    private fun vm(): AppVM {
        val vm = AppVM(ApplicationProvider.getApplicationContext())
        val base = javaClass.classLoader!!.getResource("exemplo_ficticio.txt")!!.readText()
            .replace("000.000.000-00", cpf).replace("111.111.111-11", cpf)
        val r = br.com.filtrooab.core.TxtParser.parse(base)
        vm.arquivos.clear()
        vm.arquivos += br.com.filtrooab.core.ArquivoTxt(1, "a.txt", importadoEm = 0, cabecalho = r.cabecalho, processos = r.processos, salvo = false)
        // o mesmo TXT importado de novo: os mesmos processos não podem contar duas vezes
        vm.arquivos += br.com.filtrooab.core.ArquivoTxt(2, "b.txt", importadoEm = 1, cabecalho = r.cabecalho, processos = r.processos, salvo = false)
        return vm
    }

    @Test fun juntaProcessosDoMesmoCpf() {
        val vm = vm()
        val maria = vm.arquivo(1)!!.processos[0]
        val joao = vm.arquivo(1)!!.processos[1]
        assertEquals(listOf("52998224725"), maria.cpfsCliente)
        val doCliente = vm.processosDoCliente(1, maria)
        assertEquals("a ficha + o outro processo, sem repetir o do TXT 2", 2, doCliente.size)
        assertEquals(maria.numero, doCliente[0].p.numero)
        assertEquals(joao.numero, doCliente[1].p.numero)
        // ficha sem CPF completo: só ela mesma
        val terceiro = vm.arquivo(1)!!.processos[2]
        if (terceiro.cpfsCliente.isEmpty()) assertEquals(1, vm.processosDoCliente(1, terceiro).size)
    }

    @Test fun mensagemComProcessosMultiplos() {
        val vm = vm()
        val maria = vm.arquivo(1)!!.processos[0]
        val joao = vm.arquivo(1)!!.processos[1]
        val d = br.com.filtrooab.core.DadosMensagem(
            processo = maria, processosCliente = vm.processosDoCliente(1, maria).map { it.p },
        )
        val r = br.com.filtrooab.core.Conv::reais
        assertEquals(
            "Seus processos:\n" +
                "-----\nProcesso: ${maria.numero}\nValor: ${r(maria.valor)}\n" +
                "-----\nProcesso II: ${joao.numero}\nValor: ${r(joao.valor)}",
            br.com.filtrooab.core.MensagemPronta.montar("Seus processos:\n{processos}", d),
        )
        assertEquals("2", br.com.filtrooab.core.MensagemPronta.montar("{qtdprocessos}", d))
        assertEquals(r((maria.valor ?: 0.0) + (joao.valor ?: 0.0)), br.com.filtrooab.core.MensagemPronta.montar("{valortotal}", d))
        assertEquals("III", br.com.filtrooab.core.MensagemPronta.romano(3))
        assertEquals("IX", br.com.filtrooab.core.MensagemPronta.romano(9))
        // sem lista: usa só o processo da ficha
        assertEquals(
            "-----\nProcesso: ${maria.numero}\nValor: ${r(maria.valor)}",
            br.com.filtrooab.core.MensagemPronta.montar("{processos}", d.copy(processosCliente = emptyList())),
        )
    }

    @Test fun cpfMascaradoNaoJunta() {
        assertEquals(null, br.com.filtrooab.core.Cpf.chave("***.***.***-**"))
        assertEquals(null, br.com.filtrooab.core.Cpf.chave("000.000.000-00"))
        assertEquals(null, br.com.filtrooab.core.Cpf.chave("123.456"))
        assertEquals("52998224725", br.com.filtrooab.core.Cpf.chave(cpf))
        assertEquals(cpf, br.com.filtrooab.core.Cpf.formatado("52998224725"))
    }
}
