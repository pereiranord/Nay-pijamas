package br.com.filtrooab.core

/**
 * Lê o TXT "RELATORIO DETALHADO - CONSULTA OAB".
 *
 * Regras:
 *  - Tudo antes do primeiro "PROCESSO:" é o cabeçalho (OAB, NOME, PROCESSOS, DATA...).
 *  - Cada "PROCESSO:" começa um bloco novo; a linha de tracinhos "---" fecha o bloco.
 *  - "CHAVE: valor" -> categoria CHAVE. Linhas sem "CHAVE:" continuam o campo anterior
 *    (ex.: a lista numerada de telefones "1. 📞 (11) 99999-9999").
 *  - "POLO ATIVO:" / "POLO PASSIVO:" abrem a lista de partes; cada "· NOME:" é uma pessoa nova.
 *  - Categorias desconhecidas são guardadas também, para poder filtrar por elas.
 */
object TxtParser {

    data class Resultado(val cabecalho: List<Campo>, val processos: List<Processo>)

    private val SEPARADOR = Regex("""^\s*[-=_—–~*•]{3,}\s*$""")
    private val MARCADOR = Regex("""^\s*[·•▪●◦‣∙*\-–]\s*""")
    private val CHAVE_VALOR = Regex("""^([^:]{1,45}?)\s*:\s?(.*)$""")

    val CHAVES_PROCESSO = setOf(
        "PROCESSO", "LINK", "TRIBUNAL", "CLASSE", "ASSUNTO", "VALOR", "VALOR DA CAUSA",
        "DATA INICIO", "DATA ULTIMO MOVIMENTO", "ORGAO JULGADOR", "ULTIMA MOVIMENTACAO",
        "DATA", "DESCRICAO",
    )
    val CHAVES_PARTE = setOf(
        "NOME", "DOC", "DOCUMENTO", "CPF", "CNPJ", "RENDA", "IDADE", "TELEFONES", "TELEFONE",
        "CELULAR", "EMAIL", "E-MAIL", "EMAILS", "ADVOGADO", "ADVOGADOS", "ENDERECO", "NASCIMENTO",
    )

    private enum class Secao { NENHUMA, ATIVO, PASSIVO }

    private class CampoB(val chave: String) { val valores = mutableListOf<String>() }

    private class ListaB {
        val campos = mutableListOf<CampoB>()
        fun campo(chave: String): CampoB =
            campos.firstOrNull { it.chave == chave } ?: CampoB(chave).also { campos += it }
        fun tem(chave: String) = campos.any { it.chave == chave && it.valores.isNotEmpty() }
        fun build() = campos.map { Campo(it.chave, it.valores.toList()) }
    }

    private class ProcB {
        val campos = ListaB()
        val ativo = mutableListOf<ListaB>()
        val passivo = mutableListOf<ListaB>()
    }

    private fun ehTelefone(chave: String) =
        chave.contains("TELEF") || chave.contains("CELULAR") || chave.contains("FONE") || chave.contains("WHATS")

    private fun construirParte(l: ListaB): Parte {
        val campos = l.build()
        val fones = Conv.telefones(campos.filter { ehTelefone(it.chave) }.flatMap { it.valores })
        return Parte(campos, fones)
    }

    private data class Linha(val chave: String, val valor: String, val marcador: Boolean)

    private fun lerChave(linha: String): Linha? {
        val marcador = MARCADOR.containsMatchIn(linha) && !linha.trimStart().startsWith("--")
        val semMarc = if (marcador) MARCADOR.replaceFirst(linha, "") else linha.trimStart()
        val m = CHAVE_VALOR.matchEntire(semMarc) ?: return null
        val bruta = m.groupValues[1].trim()
        if (bruta.isEmpty() || !bruta.first().isLetter()) return null
        if (bruta.any { it.isLowerCase() }) return null       // chaves do TXT são MAIÚSCULAS
        if (bruta.count { it == ' ' } > 5) return null
        return Linha(Conv.normChave(bruta), m.groupValues[2].trim(), marcador)
    }

    fun parse(texto: String): Resultado {
        val cabecalho = ListaB()
        val processos = mutableListOf<Processo>()

        var atual: ProcB? = null
        var secao = Secao.NENHUMA
        var parte: ListaB? = null
        var ultimo: CampoB? = null

        fun fechar() {
            val p = atual ?: return
            processos += Processo(
                idx = processos.size,
                campos = p.campos.build(),
                ativo = p.ativo.map(::construirParte),
                passivo = p.passivo.map(::construirParte),
            )
            atual = null; secao = Secao.NENHUMA; parte = null; ultimo = null
        }

        fun guardar(c: CampoB, valor: String) {
            if (valor.isNotBlank()) c.valores += valor
            ultimo = c
        }

        val linhas = texto.removePrefix("﻿").replace("\r\n", "\n").replace('\r', '\n').split('\n')
        for (bruta in linhas) {
            val linha = bruta.trimEnd()
            if (linha.isBlank()) continue

            if (SEPARADOR.matches(linha)) {
                if (atual != null) fechar()
                ultimo = null
                continue
            }

            val kv = lerChave(linha)
            if (kv == null) {
                // continuação do campo anterior (telefones numerados, descrição longa, etc.)
                ultimo?.let { it.valores += linha.trim() }
                continue
            }
            val (chave, valor, marcador) = kv

            if (chave == "PROCESSO" && !marcador) {
                fechar()
                atual = ProcB()
                guardar(atual!!.campos.campo(chave), valor)
                continue
            }

            val proc = atual
            if (proc == null) {
                guardar(cabecalho.campo(chave), valor)
                continue
            }

            if (chave.startsWith("POLO ATIVO") || chave == "AUTOR" || chave == "AUTORES") {
                secao = Secao.ATIVO; parte = null; ultimo = null
                if (valor.isNotBlank()) {
                    parte = ListaB().also { proc.ativo += it; guardar(it.campo("NOME"), valor) }
                }
                continue
            }
            if (chave.startsWith("POLO PASSIVO") || chave == "REU" || chave == "REUS") {
                secao = Secao.PASSIVO; parte = null; ultimo = null
                if (valor.isNotBlank()) {
                    parte = ListaB().also { proc.passivo += it; guardar(it.campo("NOME"), valor) }
                }
                continue
            }

            val ehDaParte = secao != Secao.NENHUMA &&
                (marcador || chave in CHAVES_PARTE || chave !in CHAVES_PROCESSO)

            if (ehDaParte) {
                val lista = if (secao == Secao.ATIVO) proc.ativo else proc.passivo
                var p = parte
                if (p == null || (chave == "NOME" && p.tem("NOME"))) {
                    p = ListaB(); lista += p; parte = p
                }
                guardar(p.campo(chave), valor)
                continue
            }

            if (secao != Secao.NENHUMA) { secao = Secao.NENHUMA; parte = null }

            // Dentro da descrição, "ALGO: texto" desconhecido é continuação, não categoria nova.
            val u = ultimo
            if (u != null && u.chave == "DESCRICAO" && chave !in CHAVES_PROCESSO && !marcador) {
                u.valores += linha.trim()
                continue
            }
            guardar(proc.campos.campo(chave), valor)
        }
        fechar()
        return Resultado(cabecalho.build(), processos)
    }
}
