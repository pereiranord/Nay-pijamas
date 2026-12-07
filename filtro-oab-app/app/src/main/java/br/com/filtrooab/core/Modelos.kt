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

@Serializable
data class Parte(val campos: List<Campo>, val telefones: List<String> = emptyList()) {
    @Transient val nome: String? = campos.valor("NOME")
    @Transient val doc: String? = campos.valor("DOC", "DOCUMENTO", "CPF", "CNPJ", "CPF/CNPJ")
    @Transient val renda: Double? = campos.valor("RENDA")?.let(Conv::dinheiro)
    @Transient val idade: Int? = campos.valor("IDADE")?.let(Conv::idade)
    @Transient val advogados: List<String> = campos.valores("ADVOGADO", "ADVOGADOS")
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
    @Transient val telefones: List<String> = (ativo + passivo).flatMap { it.telefones }.distinct()
    @Transient val clienteNome: String = ativo.mapNotNull { it.nome }.joinToString(", ").ifBlank { "Sem nome" }
    @Transient val renda: Double? = ativo.mapNotNull { it.renda }.maxOrNull()
    /** Renda vazia ou zero conta como "sem renda". */
    @Transient val temRenda: Boolean = (renda ?: 0.0) > 0.0
    @Transient val idade: Int? = ativo.firstNotNullOfOrNull { it.idade }
    @Transient val textoBusca: String = Conv.busca(
        buildString {
            (campos + ativo.flatMap { it.campos } + passivo.flatMap { it.campos }).forEach {
                append(it.texto); append(' ')
            }
            append(Conv.soDigitos(numero)); append(' ')
            telefones.forEach { append(it); append(' '); append(it.drop(2)); append(' ') }
            (ativo + passivo).mapNotNull { it.doc }.forEach { append(Conv.soDigitos(it)); append(' ') }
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
