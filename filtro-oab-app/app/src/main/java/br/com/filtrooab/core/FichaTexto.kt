package br.com.filtrooab.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Monta a ficha do cliente em texto, no mesmo formato do TXT da consulta
 * (PROCESSO:, LINK:, ..., POLO ATIVO: · NOME: ...), para copiar e colar.
 * Inclui os telefones adicionados, a situação e as anotações.
 */
object FichaTexto {
    private fun campo(c: Campo, prefixo: String = ""): String = when (c.valores.size) {
        0 -> "$prefixo${c.chave}:"
        1 -> "$prefixo${c.chave}: ${c.valores[0]}"
        else -> "$prefixo${c.chave}: ${c.valores[0]}\n" + c.valores.drop(1).joinToString("\n")
    }

    private fun ehTelefone(chave: String) = chave == "TELEFONES" || chave == "TELEFONE"

    private fun listaFones(fones: List<Pair<String, String>>): String =
        fones.mapIndexed { i, (f, marca) -> "${i + 1}. 📞 ${Conv.foneFormatado(f)}$marca" }.joinToString("\n")

    private fun parte(pt: Parte, extras: List<String>, ruins: Set<String>): String {
        val fones = pt.telefones.map { it to if (it in ruins) " (desatualizado)" else "" } +
            extras.filter { it !in pt.telefones }.map { it to " (adicionado)" }
        val linhas = mutableListOf<String>()
        var fonesEscritos = false
        for (c in pt.campos) {
            if (ehTelefone(c.chave)) {
                if (fonesEscritos) continue
                fonesEscritos = true
                if (fones.isNotEmpty()) linhas += "· TELEFONES:\n" + listaFones(fones)
            } else {
                // telefones novos entram antes do advogado, se a parte não tinha telefone
                if (!fonesEscritos && fones.isNotEmpty() && c.chave.startsWith("ADVOGADO")) {
                    linhas += "· TELEFONES:\n" + listaFones(fones); fonesEscritos = true
                }
                linhas += campo(c, "· ")
            }
        }
        if (!fonesEscritos && fones.isNotEmpty()) linhas += "· TELEFONES:\n" + listaFones(fones)
        return linhas.joinToString("\n")
    }

    fun montar(p: Processo, arq: ArquivoTxt? = null): String = buildString {
        p.campos.forEach { appendLine(campo(it)) }
        val ruins = p.telefonesDesatualizados.toSet()
        if (p.ativo.isNotEmpty() || p.telefonesExtras.isNotEmpty()) {
            appendLine("POLO ATIVO:")
            appendLine()
            if (p.ativo.isEmpty()) {
                appendLine("· TELEFONES:"); appendLine(listaFones(p.telefonesExtras.map { it to " (adicionado)" }))
            }
            p.ativo.forEachIndexed { i, pt ->
                // os números adicionados ficam com o primeiro cliente
                appendLine(parte(pt, if (i == 0) p.telefonesExtras else emptyList(), ruins))
                appendLine()
            }
        }
        if (p.passivo.isNotEmpty()) {
            appendLine("POLO PASSIVO:")
            appendLine()
            p.passivo.forEach { appendLine(parte(it, emptyList(), ruins)); appendLine() }
        }
        val quando = p.statusEm?.let { " (em " + SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(it)) + ")" }.orEmpty()
        appendLine("SITUACAO: ${p.status.rotulo}$quando")
        if (arq != null) appendLine("ORIGEM: ${arq.codigo}" + (arq.advogado.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""))
        if (p.nota.isNotBlank()) {
            appendLine("ANOTACOES:")
            appendLine(p.nota.trim())
        }
    }.trimEnd()
}
