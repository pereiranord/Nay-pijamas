package br.com.filtrooab.core

import java.text.Normalizer
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Conversões de texto do TXT para números, datas e telefones. */
object Conv {
    private val ACENTOS = Regex("\\p{Mn}+")
    private val ESPACOS = Regex("\\s+")

    fun semAcento(s: String): String =
        ACENTOS.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "")

    fun normChave(k: String): String =
        ESPACOS.replace(semAcento(k).uppercase(Locale.ROOT), " ").trim()

    fun busca(s: String): String = semAcento(s).lowercase(Locale.ROOT)

    private val NUM = Regex("""-?\d[\d.,]*""")
    private val DEC_PONTO = Regex("""^\d+\.\d{1,2}$""")

    /** "R$ 1.234,56" -> 1234.56 ; "1500" -> 1500.0 */
    fun dinheiro(s: String): Double? {
        val m = NUM.find(s) ?: return null
        var t = m.value.trimEnd('.', ',')
        t = when {
            t.contains(',') -> t.replace(".", "").replace(',', '.')
            DEC_PONTO.matches(t) -> t
            else -> t.replace(".", "")
        }
        return t.toDoubleOrNull()
    }

    private val DATA_BR = Regex("""(\d{1,2})/(\d{1,2})/(\d{2,4})""")
    private val DATA_ISO = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")

    /** Data em dias desde 1970-01-01 (epochDay). */
    fun data(s: String): Long? {
        try {
            DATA_BR.find(s)?.let { m ->
                var a = m.groupValues[3].toInt()
                if (a < 100) a += 2000
                return LocalDate.of(a, m.groupValues[2].toInt(), m.groupValues[1].toInt()).toEpochDay()
            }
            DATA_ISO.find(s)?.let { m ->
                return LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()).toEpochDay()
            }
        } catch (_: Exception) {
        }
        return null
    }

    private val INTEIRO = Regex("""\d{1,3}""")
    fun idade(s: String): Int? = INTEIRO.find(s)?.value?.toIntOrNull()?.takeIf { it in 0..130 }

    private val NUMERACAO = Regex("""^\s*\d{1,3}\s*[.)\-]\s+""")
    private val FONE = Regex("""(?:\+?55[\s.\-]*)?\(?\d{2}\)?[\s.\-]*9?[\s.\-]*\d{4}[\s.\-]*\d{4}""")

    /** Extrai todos os telefones (só dígitos, com 55 na frente) das linhas dadas. */
    fun telefones(linhas: List<String>): List<String> {
        val out = LinkedHashSet<String>()
        for (l in linhas) {
            val semNum = NUMERACAO.replace(l, "")
            for (m in FONE.findAll(semNum)) {
                val d = m.value.filter { it.isDigit() }
                val norm = when {
                    (d.length == 12 || d.length == 13) && d.startsWith("55") -> d
                    d.length == 10 || d.length == 11 -> "55$d"
                    else -> null
                }
                if (norm != null) out += norm
            }
        }
        return out.toList()
    }

    /** Um número digitado à mão -> só dígitos com 55 na frente, ou null se não parece telefone. */
    fun normalizarTelefone(s: String): String? {
        var d = s.filter { it.isDigit() }
        if (d.startsWith("0") && (d.length == 11 || d.length == 12)) d = d.drop(1) // 0 + DDD
        return when {
            (d.length == 12 || d.length == 13) && d.startsWith("55") -> d
            d.length == 10 || d.length == 11 -> "55$d"
            else -> null
        }
    }

    fun foneFormatado(d: String): String {
        val local = if (d.length >= 12 && d.startsWith("55")) d.drop(2) else d
        return when (local.length) {
            11 -> "(${local.take(2)}) ${local.substring(2, 7)}-${local.takeLast(4)}"
            10 -> "(${local.take(2)}) ${local.substring(2, 6)}-${local.takeLast(4)}"
            else -> local
        }
    }

    private val BRL = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    fun reais(v: Double?): String = if (v == null) "—" else BRL.format(v)

    fun reaisCurto(v: Double?): String {
        if (v == null) return "—"
        return when {
            v >= 1_000_000 -> "R$ " + String.format(Locale("pt", "BR"), "%.1f mi", v / 1_000_000)
            v >= 10_000 -> "R$ " + String.format(Locale("pt", "BR"), "%.0f mil", v / 1_000)
            else -> reais(v)
        }
    }

    private val FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    fun dataTexto(epochDay: Long?): String = if (epochDay == null) "—" else LocalDate.ofEpochDay(epochDay).format(FMT)

    fun soDigitos(s: String) = s.filter { it.isDigit() }
}
