package br.com.filtrooab.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FichaTest {
    private val r = TxtParser.parse(javaClass.classLoader!!.getResource("exemplo_ficticio.txt")!!.readText())

    @Test fun telefonesDesatualizadosEAdicionados() {
        val p0 = r.processos.first()
        val velho = p0.telefones.first()
        val p = p0.copy(telefonesExtras = listOf("5511977776666"), telefonesDesatualizados = listOf(velho))
        assertFalse(velho in p.telefones)
        assertTrue("5511977776666" in p.telefones)
        assertEquals(p0.telefones.size, p.telefones.size)
    }

    @Test fun normalizarTelefone() {
        assertEquals("5511988887777", Conv.normalizarTelefone("(11) 98888-7777"))
        assertEquals("5511988887777", Conv.normalizarTelefone("+55 11 98888 7777"))
        assertEquals("5511988887777", Conv.normalizarTelefone("011 98888-7777"))
        assertEquals("551133334444", Conv.normalizarTelefone("11 3333-4444"))
        assertEquals(null, Conv.normalizarTelefone("98888-7777"))
        assertEquals(null, Conv.normalizarTelefone("abc"))
    }

    @Test fun novosCodigosDaMensagem() {
        val p = r.processos.first()
        val cli = p.ativo.first()
        val d = DadosMensagem(
            nome = cli.nome, processo = p, fone = cli.telefones.first(),
            agora = java.time.LocalDateTime.of(2026, 12, 9, 15, 30),
        )
        assertEquals("Boa tarde", MensagemPronta.montar("{saudacao}", d))
        assertEquals("Bom dia", MensagemPronta.montar("{saudação}", d.copy(agora = d.agora!!.withHour(8))))
        assertEquals("Boa noite", MensagemPronta.montar("{Saudacao}", d.copy(agora = d.agora!!.withHour(21))))
        assertEquals("09/12/2026", MensagemPronta.montar("{hoje}", d))
        assertEquals(cli.doc, MensagemPronta.montar("{cpf}", d))
        assertEquals(cli.idade.toString(), MensagemPronta.montar("{idade}", d))
        assertEquals("(11) 98888-0001", MensagemPronta.montar("{telefone}", d))
        assertEquals("Empresa Ficticia S.a.", MensagemPronta.montar("{reu}", d))
        assertEquals("Conclusos para despacho", MensagemPronta.montar("{movimentacao}", d))
        assertEquals(Conv.dataTexto(p.dataUltMov), MensagemPronta.montar("{ultimadata}", d))
        assertEquals(p.link, MensagemPronta.montar("{link}", d))
        assertEquals("Dra. Exemplo Ficticia, Dr. Teste Ficticio", MensagemPronta.montar("{advcliente}", d))
        assertEquals(25, MensagemPronta.CODIGOS.size)
    }
}
