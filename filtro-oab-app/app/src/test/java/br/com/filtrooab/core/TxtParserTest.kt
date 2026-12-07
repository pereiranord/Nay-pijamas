package br.com.filtrooab.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.serialization.builtins.serializer

class TxtParserTest {
    private fun recurso(nome: String) =
        javaClass.classLoader!!.getResource(nome)!!.readText()

    @Test
    fun exemplo() {
        val r = TxtParser.parse(recurso("exemplo_ficticio.txt"))
        assertEquals("000000/SP", r.cabecalho.valor("OAB"))
        assertEquals("DRA. EXEMPLO FICTICIA", r.cabecalho.valor("NOME"))
        assertEquals(3, r.processos.size)

        val p1 = r.processos[0]
        assertEquals("0001234-56.2025.8.26.0100", p1.numero)
        assertEquals("https://exemplo.invalid/processo/0001234", p1.link)
        assertEquals("TJSP", p1.tribunal)
        assertEquals(15000.0, p1.valor!!, 0.001)
        assertEquals(Conv.data("10/03/2025"), p1.dataInicio)
        assertEquals("Conclusos para despacho", p1.campos.valor("DESCRICAO"))
        assertEquals("20/11/2026", p1.campos.valor("DATA"))
        assertEquals(1, p1.ativo.size)
        assertEquals("MARIA FICTICIA DA SILVA", p1.ativo[0].nome)
        assertEquals(47, p1.ativo[0].idade)
        assertEquals(listOf("5511988880001", "551133330002", "5521977770003"), p1.ativo[0].telefones)
        assertEquals(1, p1.passivo.size)
        assertEquals("EMPRESA FICTICIA S.A.", p1.passivo[0].nome)
        assertEquals(listOf("ADVOGADO DA EMPRESA"), p1.passivo[0].advogados)

        val p2 = r.processos[1]
        assertEquals(1250000.50, p2.valor!!, 0.001)
        assertEquals(3500.0, p2.ativo[0].renda!!, 0.001)
        assertEquals(62, p2.idade)
        assertEquals("Juntada de petição: manifestação da parte", p2.campos.valor("DESCRICAO"))
        assertTrue(p2.ativo[0].advogados.isEmpty())

        val p3 = r.processos[2]
        assertEquals(2, p3.ativo.size)
        assertEquals("ANA FICTICIA, CARLOS FICTICIO", p3.clienteNome)
        assertEquals(1800.0, p3.renda!!, 0.001)
        assertTrue(p3.ativo[0].telefones.isEmpty())
        assertEquals(listOf("5531987654321"), p3.telefones)
        assertNull(p3.passivo[0].doc)
    }

    @Test
    fun modeloVazioNaoQuebra() {
        val r = TxtParser.parse(recurso("modelo_vazio.txt"))
        assertEquals(2, r.processos.size)
        assertTrue(r.processos.all { it.telefones.isEmpty() })
        assertEquals(1, r.processos[1].ativo.size)
        assertTrue(r.processos[1].ativo[0].campos.any { it.chave == "RENDA" })
    }

    @Test
    fun filtros() {
        val r = TxtParser.parse(recurso("exemplo_ficticio.txt"))
        val itens = r.processos.map { Item(1, it) }
        assertEquals(listOf(1, 0, 2), Filtragem.aplicar(itens, Filtro(ordens = listOf(Ordem.VALOR_DESC))).map { it.p.idx })
        assertEquals(1, Filtragem.aplicar(itens, Filtro(valorMin = 100000.0)).size)
        assertEquals(2, Filtragem.aplicar(itens, Filtro(texto = "fictícia")).size) // sem acento
        assertEquals(1, Filtragem.aplicar(itens, Filtro(texto = "98888")).size)  // telefone
        assertEquals(1, Filtragem.aplicar(itens, Filtro(texto = "11111111111")).size) // CPF sem pontos
        assertEquals(2, Filtragem.aplicar(itens, Filtro(rendaMin = 1000.0)).size)
        assertEquals(1, Filtragem.aplicar(itens, Filtro(idadeMin = 40, idadeMax = 50)).size)
        assertEquals(2, Filtragem.aplicar(itens, Filtro(tribunais = setOf("TJSP"))).size)
        assertEquals(1, Filtragem.aplicar(itens, Filtro(comRenda = Tri.NAO)).size)
        assertEquals(
            1,
            Filtragem.aplicar(itens, Filtro(regras = listOf(Regra("PASSIVO › NOME", Operador.CONTEM, "banco")))).size,
        )
        assertEquals(
            listOf(2),
            Filtragem.aplicar(itens, Filtro(inicioAte = Conv.data("31/12/2023"))).map { it.p.idx },
        )
    }

    @Test
    fun ordensEmpilhadas() {
        val r = TxtParser.parse(recurso("exemplo_ficticio.txt"))
        val itens = r.processos.map { Item(1, it) }
        // idades: #0=47, #1=62, #2=35 ; valores: #0=15 mil, #1=1,25 mi, #2=800
        assertEquals(listOf(1, 0, 2), Filtragem.ordenar(itens, listOf(Ordem.VALOR_DESC, Ordem.IDADE_DESC)).map { it.p.idx })
        // somar pontos: maior valor + mais novo -> #0 (meio nos dois) empata com os extremos; desempate pelo 1º critério
        val f = Filtro().alternarOrdem(Ordem.VALOR_DESC).alternarOrdem(Ordem.IDADE_ASC)
        assertEquals(listOf(Ordem.VALOR_DESC, Ordem.IDADE_ASC), f.ordens)
        assertEquals(listOf(1, 0, 2), Filtragem.aplicar(itens, f).map { it.p.idx })
        // ligar "Menor valor" substitui "Maior valor" mantendo o outro
        assertEquals(listOf(Ordem.IDADE_ASC, Ordem.VALOR_ASC), f.alternarOrdem(Ordem.VALOR_ASC).ordens)
        // prioridade
        val pr = Filtragem.ordenar(itens, listOf(Ordem.IDADE_ASC, Ordem.VALOR_DESC), br.com.filtrooab.core.ModoOrdem.PRIORIDADE)
        assertEquals(listOf(2, 0, 1), pr.map { it.p.idx })
    }

    @Test
    fun exclusao() {
        val r = TxtParser.parse(recurso("exemplo_ficticio.txt"))
        // rendas: #0 = sem renda, #1 = 3500, #2 = 1800 ; um com renda 0 conta como sem renda
        val zero = r.processos[1].let { p ->
            p.copy(idx = 9, ativo = listOf(p.ativo[0].copy(campos = p.ativo[0].campos.map { if (it.chave == "RENDA") Campo("RENDA", listOf("R$ 0,00")) else it })))
        }
        val itens = (r.processos + zero).map { Item(1, it) }
        assertEquals(listOf(0, 9), Filtragem.paraExcluir(itens, Exclusao(semRenda = true)).map { it.p.idx })
        assertEquals(listOf(2, 9), Filtragem.paraExcluir(itens, Exclusao(rendaAbaixo = 2000.0)).map { it.p.idx })
        assertEquals(listOf(1), Filtragem.paraExcluir(itens, Exclusao(rendaAcima = 2000.0)).map { it.p.idx })
        assertEquals(listOf(0, 2, 9), Filtragem.paraExcluir(itens, Exclusao(semRenda = true, rendaAbaixo = 2000.0)).map { it.p.idx })
        assertTrue(Filtragem.paraExcluir(itens, Exclusao()).isEmpty())
        assertEquals(listOf(0, 9), Filtragem.aplicar(itens, Filtro(comRenda = Tri.NAO)).map { it.p.idx }) // renda 0 = sem renda
    }

    @Test
    fun lixeira() {
        val dia = MS_DIA
        assertEquals(30, diasRestantes(1000L, 1000L))
        assertEquals(1, diasRestantes(0L, 29 * dia))
        assertTrue(venceu(0L, 30 * dia))
        assertTrue(!venceu(0L, 30 * dia - 1))
    }

    @Test
    fun advogados() {
        val l = Advogados.ler(listOf("fulano dr tal (CPF: 123.456.789-00); Advogado: beutrana teste (CPF: ***********)"))
        assertEquals(listOf("fulano dr tal", "beutrana teste"), l.map { it.nome })
        assertEquals(listOf("123.456.789-00", "***********"), l.map { it.doc })
        val o = Advogados.ler(listOf("DRA. EXEMPLO FICTICIA (OAB 000000/SP)"))
        assertEquals("DRA. EXEMPLO FICTICIA", o[0].nome)
        assertEquals("000000/SP", o[0].oab)
        assertNull(o[0].doc)
        assertTrue(Advogados.ler(listOf()).isEmpty())
        // via TXT, com o segundo advogado na linha de baixo
        val txt = "PROCESSO: 1\nPOLO ATIVO:\n· NOME: CLIENTE\n· ADVOGADO: ANA ADV (CPF: 111.111.111-11)\nAdvogado: BIA ADV (CPF: 222.222.222-22)\n---\n"
        val p = TxtParser.parse(txt).processos[0]
        assertEquals(listOf("ANA ADV", "BIA ADV"), p.advogadosCliente.map { it.nome })
        val itens = listOf(Item(1, p))
        assertEquals(1, Filtragem.aplicar(itens, Filtro(advogados = setOf("222.222.222-22"))).size)
        assertEquals(1, Filtragem.aplicar(itens, Filtro(texto = "22222222222")).size)
        assertEquals(0, Filtragem.aplicar(itens, Filtro(comAdvogado = Tri.NAO)).size)
        assertEquals(1, Filtragem.paraExcluir(itens, Exclusao(comAdvogado = true)).size)
    }

    @Test
    fun filtroSalvoEVoltaIgual() {
        val json = kotlinx.serialization.json.Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val f = Filtro(
            texto = "maria", status = setOf(Status.CONTATADO), valorMin = 1000.0, idadeMax = 60,
            inicioDe = 19000, tribunais = setOf("TJSP"), comRenda = Tri.SIM, advogados = setOf("111.111.111-11"),
            regras = listOf(Regra("ATIVO › NOME", Operador.CONTEM, "silva")),
            ordens = listOf(Ordem.VALOR_DESC, Ordem.IDADE_ASC), modoOrdem = ModoOrdem.PRIORIDADE,
        )
        val ser = kotlinx.serialization.builtins.MapSerializer(Int.serializer(), Filtro.serializer())
        val volta = json.decodeFromString(ser, json.encodeToString(ser, mapOf(1 to f, -1 to Filtro())))
        assertEquals(f, volta[1])
        assertEquals(Filtro(), volta[-1])
    }

    @Test
    fun exclusaoManterSoUmAdvogado() {
        fun proc(i: Int, adv: String) = TxtParser.parse(
            "PROCESSO: $i\nPOLO ATIVO:\n· NOME: CLIENTE $i\n· ADVOGADO: $adv\n---\n",
        ).processos[0].copy(idx = i)
        val itens = listOf(
            proc(0, "ANA (CPF: 111.111.111-11); Advogado: BIA (CPF: 222.222.222-22)"), // 2 advogados, um é a ANA
            proc(1, "ANA (CPF: 111.111.111-11)"),
            proc(2, "CAIO (CPF: 333.333.333-33)"),
            proc(3, ""),                                                                 // sem advogado
        ).map { Item(1, it) }
        val soAna = Filtro(advogados = setOf("111.111.111-11"))
        assertEquals(listOf(2, 3), Filtragem.paraExcluirPorFiltro(itens, soAna, manterSo = true).map { it.p.idx })
        assertEquals(listOf(0, 1), Filtragem.paraExcluirPorFiltro(itens, soAna, manterSo = false).map { it.p.idx })
        assertTrue(Filtragem.paraExcluirPorFiltro(itens, Filtro(), manterSo = true).isEmpty()) // sem filtro não exclui nada
        assertEquals(listOf(3), Filtragem.paraExcluirPorFiltro(itens, Filtro(comAdvogado = Tri.NAO), manterSo = false).map { it.p.idx })
    }

    @Test
    fun buscaPorTelefone() {
        val r = TxtParser.parse(recurso("exemplo_ficticio.txt"))
        // Maria: (11) 98888-0001 · João: (11) 99999-1111
        for (q in listOf("(11) 98888-0001", "11988880001", "+55 11 98888-0001", "98888-0001", "0001")) {
            val d = BuscaTelefone.digitos(q)!!
            assertEquals(q, listOf("MARIA FICTICIA DA SILVA"), BuscaTelefone.achar(r.processos, d).map { it.first.clienteNome }.take(1))
        }
        assertNull(BuscaTelefone.digitos("maria"))
        assertNull(BuscaTelefone.digitos("#001"))   // poucos dígitos: é ID, não telefone
        assertNull(BuscaTelefone.digitos("000000/SP"))
        assertTrue(BuscaTelefone.achar(r.processos, BuscaTelefone.digitos("(99) 90000-0000")!!).isEmpty())
    }

    @Test
    fun conversoes() {
        assertEquals(1500.0, Conv.dinheiro("R$ 1.500")!!, 0.0)
        assertEquals(12.5, Conv.dinheiro("12.50")!!, 0.0)
        assertEquals(listOf("5511987654321", "5521912345678"), Conv.telefones(listOf("1. 📞 (11) 98765-4321 / +55 21 91234-5678")))
        assertTrue(Conv.telefones(listOf("1. 📞 (**) *****-****")).isEmpty())
        assertEquals("(11) 98765-4321", Conv.foneFormatado("5511987654321"))
    }
}
