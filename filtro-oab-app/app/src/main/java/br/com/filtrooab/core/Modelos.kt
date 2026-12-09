package br.com.filtrooab.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** Uma categoria do TXT: o que vem antes dos dois pontos (chave) e o que vem depois (valores). */
@Serializable
data class Campo(val chave: String, val valores: List<String>) {
    val texto: String get() = valores.joinToString("\n")
}

fun List<Campo>.valor(vararg chaves: String): String? {
    for (c in chaves) {
        val v = filter { it.chave == c }.flatMap { it.valores }.filter { it.isNotBlank() }
        if (v.isNotEmpty()) return v.joinToString("\n")
    }
    return null
}

fun List<Campo>.valores(vararg chaves: String): List<String> =
    filter { it.chave in chaves }.flatMap { it.valores }.filter { it.isNotBlank() }

@Serializable
enum class Status(val rotulo: String, val cor: Long) {
    PENDENTE("Não foi", 0xFF6B7A90),
    CONTATADO("Já foi", 0xFF2E7D32),
    RETORNAR("Retornar", 0xFFB26A00),
    FECHADO("Fechado", 0xFF4527A0),
    DESCARTADO("Descartado", 0xFFB3261E),
}

/** Um advogado tirado do texto "ADVOGADO: Fulano (CPF: 000...); Advogado: Beltrana (CPF: ...)". */
data class Advogado(val nome: String, val doc: String?, val oab: String?) {
    /** Chave para filtrar: o documento (só dígitos/máscara) ou, sem documento, o nome. */
    val chave: String get() = doc?.takeIf { it.isNotBlank() } ?: Conv.busca(nome)
    val rotulo: String get() = nome.ifBlank { "Advogado" }
}

object Advogados {
    private val SEPARA_ROTULO = Regex("""(?i)\badvogad[oa]s?\s*:""")
    private val DOC = Regex("""(?i)\b(CPF|CNPJ|DOC(?:UMENTO)?)\s*[:nº°.]*\s*([0-9*xX][0-9*xX.\-/ ]{4,}[0-9*xX])""")
    private val OAB = Regex("""(?i)\bOAB\s*[:nº°.]*\s*([0-9A-Za-z./\- ]{2,}?)\s*(?=[)\],;]|$)""")
    private val PARENTESES = Regex("""[(\[][^)\]]*[)\]]""")

    fun ler(linhas: List<String>): List<Advogado> {
        val texto = linhas.joinToString(" ; ")
        val pedacos = SEPARA_ROTULO.split(texto).flatMap { it.split(';') }.map { it.trim() }.filter { it.isNotEmpty() }
        val out = mutableListOf<Advogado>()
        for (p in pedacos) {
            val doc = DOC.find(p)?.groupValues?.get(2)?.trim()
            val oab = OAB.find(p)?.groupValues?.get(1)?.trim()
            var nome = PARENTESES.replace(p, " ")
            DOC.find(nome)?.let { nome = nome.replace(it.value, " ") }
            OAB.find(nome)?.let { nome = nome.replace(it.value, " ") }
            nome = nome.replace(Regex("\\s+"), " ").trim().trim('-', ',', '–', ' ')
            if (nome.isEmpty() && doc == null && oab == null) continue
            out += Advogado(nome, doc, oab)
        }
        return out.distinctBy { it.chave }
    }
}

@Serializable
data class Parte(val campos: List<Campo>, val telefones: List<String> = emptyList()) {
    @Transient val nome: String? = campos.valor("NOME")
    @Transient val doc: String? = campos.valor("DOC", "DOCUMENTO", "CPF", "CNPJ", "CPF/CNPJ")
    @Transient val renda: Double? = campos.valor("RENDA")?.let(Conv::dinheiro)
    @Transient val idade: Int? = campos.valor("IDADE")?.let(Conv::idade)
    @Transient val advogados: List<String> = campos.valores("ADVOGADO", "ADVOGADOS")
    /** Advogados separados, cada um com nome, CPF e OAB. */
    @Transient val advogadosDet: List<Advogado> = Advogados.ler(advogados)
    /** CPF/CNPJ só com dígitos, se for um documento completo (identifica a pessoa entre TXTs). */
    @Transient val cpfChave: String? = Cpf.chave(doc)
}

object Cpf {
    /** 11 (CPF) ou 14 (CNPJ) dígitos e não mascarado nem repetido (000..., 111...). */
    fun chave(doc: String?): String? {
        val d = doc?.filter { it.isDigit() } ?: return null
        if (d.length != 11 && d.length != 14) return null
        if (d.all { it == d[0] }) return null
        return d
    }

    fun formatado(d: String): String = when (d.length) {
        11 -> "${d.substring(0, 3)}.${d.substring(3, 6)}.${d.substring(6, 9)}-${d.substring(9)}"
        14 -> "${d.substring(0, 2)}.${d.substring(2, 5)}.${d.substring(5, 8)}/${d.substring(8, 12)}-${d.substring(12)}"
        else -> d
    }
}

@Serializable
data class Processo(
    val idx: Int,
    val campos: List<Campo>,
    val ativo: List<Parte>,
    val passivo: List<Parte>,
    val status: Status = Status.PENDENTE,
    val nota: String = "",
    val favorito: Boolean = false,
    val statusEm: Long? = null,
    /** Quando foi para a lixeira (null = não está na lixeira). */
    val excluidoEm: Long? = null,
    /** Números colocados à mão na ficha (só dígitos, com 55). */
    val telefonesExtras: List<String> = emptyList(),
    /** Números do TXT marcados como desatualizados (não aparecem como botão nem contam). */
    val telefonesDesatualizados: List<String> = emptyList(),
) {
    @Transient val numero: String = campos.valor("PROCESSO")?.lines()?.first()?.trim().orEmpty()
    @Transient val link: String? = campos.valor("LINK")?.lines()?.first()?.trim()
    @Transient val tribunal: String = campos.valor("TRIBUNAL")?.trim().orEmpty()
    @Transient val classe: String = campos.valor("CLASSE")?.trim().orEmpty()
    @Transient val assunto: String = campos.valor("ASSUNTO")?.trim().orEmpty()
    @Transient val orgao: String = campos.valor("ORGAO JULGADOR")?.trim().orEmpty()
    @Transient val valor: Double? = campos.valor("VALOR", "VALOR DA CAUSA")?.let(Conv::dinheiro)
    @Transient val dataInicio: Long? = campos.valor("DATA INICIO")?.let(Conv::data)
    @Transient val dataUltMov: Long? = campos.valor("DATA ULTIMO MOVIMENTO")?.let(Conv::data)
    /** Telefones que valem: os do TXT (menos os desatualizados) + os adicionados à mão. */
    @Transient val telefones: List<String> =
        ((ativo + passivo).flatMap { it.telefones } + telefonesExtras).distinct() - telefonesDesatualizados.toSet()
    @Transient val clienteNome: String = ativo.mapNotNull { it.nome }.joinToString(", ").ifBlank { "Sem nome" }
    @Transient val renda: Double? = ativo.mapNotNull { it.renda }.maxOrNull()
    /** Renda vazia ou zero conta como "sem renda". */
    @Transient val temRenda: Boolean = (renda ?: 0.0) > 0.0
    @Transient val idade: Int? = ativo.firstNotNullOfOrNull { it.idade }
    /** CPFs (completos) das pessoas do polo ativo: junta processos da mesma pessoa. */
    @Transient val cpfsCliente: List<String> = ativo.mapNotNull { it.cpfChave }.distinct()
    /** Advogados do cliente (polo ativo). */
    @Transient val advogadosCliente: List<Advogado> = ativo.flatMap { it.advogadosDet }.distinctBy { it.chave }
    @Transient val textoBusca: String = Conv.busca(
        buildString {
            (campos + ativo.flatMap { it.campos } + passivo.flatMap { it.campos }).forEach {
                append(it.texto); append(' ')
            }
            append(Conv.soDigitos(numero)); append(' ')
            telefones.forEach { append(it); append(' '); append(it.drop(2)); append(' ') }
            (ativo + passivo).mapNotNull { it.doc }.forEach { append(Conv.soDigitos(it)); append(' ') }
            advogadosCliente.forEach { a -> a.doc?.let { append(Conv.soDigitos(it)); append(' ') } }
            append(nota)
        }
    )
}

@Serializable
data class ArquivoTxt(
    val id: Int,
    val nomeArquivo: String,
    val apelido: String = "",
    /** Nome do advogado digitado na importação (se vazio, usa o NOME do cabeçalho). */
    val advogadoInformado: String = "",
    val importadoEm: Long,
    val cabecalho: List<Campo>,
    val processos: List<Processo>,
    val salvo: Boolean = true,
    val arquivado: Boolean = false,
    /** Quando o TXT inteiro foi para a lixeira. */
    val excluidoEm: Long? = null,
) {
    /** Clientes visíveis (fora da lixeira). */
    @Transient val clientes: List<Processo> = processos.filter { it.excluidoEm == null }
    @Transient val naLixeira: List<Processo> = processos.filter { it.excluidoEm != null }
    @Transient val titulo: String = apelido.ifBlank { nomeArquivo.removeSuffix(".txt").removeSuffix(".TXT") }
    @Transient val codigo: String = "TXT #" + id.toString().padStart(3, '0')
    @Transient val oab: String = cabecalho.valor("OAB").orEmpty()
    @Transient val advogado: String = advogadoInformado.ifBlank { cabecalho.valor("NOME").orEmpty() }
    @Transient val dataRelatorio: String = cabecalho.valor("DATA").orEmpty()
    @Transient val totalTelefones: Int = clientes.sumOf { it.telefones.size }
    @Transient val valorTotal: Double = clientes.sumOf { it.valor ?: 0.0 }
}

fun ArquivoTxt.contagem(s: Status) = clientes.count { it.status == s }

const val DIAS_LIXEIRA = 30
const val MS_DIA = 86_400_000L

/** Dias que faltam para sumir da lixeira. */
fun diasRestantes(excluidoEm: Long, agora: Long = System.currentTimeMillis()): Int =
    (DIAS_LIXEIRA - ((agora - excluidoEm) / MS_DIA).toInt()).coerceAtLeast(0)

fun venceu(excluidoEm: Long, agora: Long = System.currentTimeMillis()) =
    agora - excluidoEm >= DIAS_LIXEIRA * MS_DIA
