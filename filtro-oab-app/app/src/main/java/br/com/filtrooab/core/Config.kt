package br.com.filtrooab.core

import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AppWhats(val rotulo: String, val pacote: String?) {
    AUTOMATICO("Automático", null),
    NORMAL("WhatsApp", "com.whatsapp"),
    BUSINESS("WhatsApp Business", "com.whatsapp.w4b"),
}

enum class Tema(val rotulo: String) { SISTEMA("Igual ao celular"), CLARO("Claro"), ESCURO("Escuro") }

/** Depois de quanto tempo fora do app ele pede a senha de novo. */
enum class Bloqueio(val rotulo: String, val segundos: Int) {
    NA_HORA("Na hora", 0), UM_MIN("Depois de 1 minuto", 60),
    CINCO_MIN("Depois de 5 minutos", 300), QUINZE_MIN("Depois de 15 minutos", 900),
}

/** Ajustes do app. Fica em config.json, só neste aparelho. */
@Serializable
data class Config(
    val senhaHash: String? = null,
    val senhaSal: String? = null,
    val senhaTam: Int = 0,
    val digital: Boolean = false,
    val bloqueio: Bloqueio = Bloqueio.UM_MIN,
    val ocultarTela: Boolean = false,
    val whatsApp: AppWhats = AppWhats.AUTOMATICO,
    val mensagem: String = "",
    val tema: Tema = Tema.SISTEMA,
    val tutorialVisto: Boolean = false,
) {
    val temSenha get() = senhaHash != null && senhaSal != null
}

/** Senha numérica guardada só como hash (PBKDF2) — o número em si nunca é salvo. */
object Senha {
    const val MIN = 4
    const val MAX = 6
    private const val ITERACOES = 20_000

    fun valida(pin: String) = pin.length in MIN..MAX && pin.all { it.isDigit() }

    fun criar(c: Config, pin: String): Config {
        require(valida(pin))
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return c.copy(senhaHash = hash(pin, sal), senhaSal = sal.hex(), senhaTam = pin.length)
    }

    fun confere(c: Config, pin: String): Boolean {
        val h = c.senhaHash ?: return false
        val sal = c.senhaSal?.unhex() ?: return false
        return MessageDigest.isEqual(hash(pin, sal).toByteArray(), h.toByteArray())
    }

    fun remover(c: Config) = c.copy(senhaHash = null, senhaSal = null, senhaTam = 0, digital = false)

    private fun hash(pin: String, sal: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), sal, ITERACOES, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.hex()
    }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private fun String.unhex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}

/** O que a mensagem pronta pode usar: o cliente, o processo e o TXT (advogado). */
data class DadosMensagem(
    val nome: String? = null,
    val processo: Processo? = null,
    val arquivo: ArquivoTxt? = null,
    /** Número que está sendo aberto no WhatsApp. */
    val fone: String? = null,
    /** Hora usada para {saudacao} e {hoje} (null = agora). */
    val agora: java.time.LocalDateTime? = null,
    /** Todos os processos da mesma pessoa (pelo CPF), começando pelo desta ficha. */
    val processosCliente: List<Processo> = emptyList(),
)

/**
 * Mensagem pronta do WhatsApp: troca os códigos entre chaves pelo dado do cliente.
 * Aceita {código} ou [código], com ou sem acento, maiúscula ou minúscula.
 */
object MensagemPronta {
    /** código -> explicação (aparece nos Ajustes como botões para inserir). */
    val CODIGOS: List<Pair<String, String>> = listOf(
        "processos" to "Processos múltiplos: todos os processos do cliente (número e valor)",
        "qtdprocessos" to "Quantos processos o cliente tem",
        "valortotal" to "Soma dos valores de todos os processos do cliente",
        "primeiro" to "Primeiro nome do cliente",
        "nome" to "Nome completo do cliente",
        "valor" to "Valor da causa",
        "processo" to "Número do processo",
        "advogado" to "Nome do advogado do TXT",
        "oab" to "OAB do TXT",
        "tribunal" to "Tribunal",
        "classe" to "Classe do processo",
        "assunto" to "Assunto",
        "orgao" to "Órgão julgador / vara",
        "data" to "Data de início do processo",
        "saudacao" to "Bom dia / Boa tarde / Boa noite (pela hora)",
        "hoje" to "Data de hoje",
        "cpf" to "CPF do cliente",
        "idade" to "Idade do cliente",
        "renda" to "Renda do cliente",
        "telefone" to "Telefone que está sendo chamado",
        "reu" to "Parte contrária (polo passivo)",
        "movimentacao" to "Última movimentação do processo",
        "ultimadata" to "Data do último movimento",
        "link" to "Link do processo",
        "advcliente" to "Advogado(s) que já atendem o cliente",
    )

    fun nomeBonito(nome: String): String =
        nome.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ") { p ->
            if (p in setOf("da", "de", "do", "das", "dos", "e")) p else p.replaceFirstChar { it.titlecase() }
        }

    private fun bonitoSeMaiusculo(t: String) = if (t.any { it.isLowerCase() }) t.trim() else nomeBonito(t)

    /** Outros jeitos de escrever o mesmo código. */
    private val APELIDOS = mapOf(
        "primeironome" to "primeiro", "cliente" to "nome", "nomecompleto" to "nome",
        "causa" to "valor", "valordacausa" to "valor", "valorcausa" to "valor",
        "numero" to "processo", "numerodoprocesso" to "processo", "numeroprocesso" to "processo", "n" to "processo",
        "adv" to "advogado", "advogada" to "advogado", "meunome" to "advogado",
        "vara" to "orgao", "orgaojulgador" to "orgao", "datainicio" to "data", "inicio" to "data",
        "saudação" to "saudacao", "cumprimento" to "saudacao", "bomdia" to "saudacao",
        "datahoje" to "hoje", "documento" to "cpf", "doc" to "cpf", "cnpj" to "cpf",
        "fone" to "telefone", "numerodotelefone" to "telefone", "celular" to "telefone",
        "parte" to "reu", "partecontraria" to "reu", "requerido" to "reu", "empresa" to "reu",
        "ultimamovimentacao" to "movimentacao", "andamento" to "movimentacao",
        "ultimomovimento" to "ultimadata", "dataultimomovimento" to "ultimadata",
        "advogadodocliente" to "advcliente", "advogadosdocliente" to "advcliente",
        "processosmultiplos" to "processos", "multiplos" to "processos", "todosprocessos" to "processos",
        "todososprocessos" to "processos", "processosabertos" to "processos", "lista" to "processos",
        "quantidade" to "qtdprocessos", "quantosprocessos" to "qtdprocessos", "numerodeprocessos" to "qtdprocessos",
        "total" to "valortotal", "somatotal" to "valortotal", "valordosprocessos" to "valortotal",
    )

    fun valorDe(codigoEscrito: String, d: DadosMensagem): String? {
        val codigo = APELIDOS[codigoEscrito] ?: codigoEscrito
        val completo = d.nome?.let { nomeBonito(it) }.orEmpty()
        val p = d.processo
        return when (codigo) {
            "primeiro" -> completo.substringBefore(' ')
            "nome" -> completo
            "valor" -> p?.valor?.let { Conv.reais(it) }.orEmpty()
            "processo" -> p?.numero.orEmpty()
            "advogado" -> d.arquivo?.advogado?.let { bonitoSeMaiusculo(it) }.orEmpty()
            "oab" -> d.arquivo?.oab?.trim().orEmpty()
            "tribunal" -> p?.tribunal.orEmpty()
            "classe" -> p?.classe?.let { bonitoSeMaiusculo(it) }.orEmpty()
            "assunto" -> p?.assunto?.let { bonitoSeMaiusculo(it) }.orEmpty()
            "orgao" -> p?.orgao?.let { bonitoSeMaiusculo(it) }.orEmpty()
            "data" -> p?.dataInicio?.let { Conv.dataTexto(it) }.orEmpty()
            "saudacao" -> when ((d.agora ?: java.time.LocalDateTime.now()).hour) {
                in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite"
            }
            "hoje" -> Conv.dataTexto((d.agora ?: java.time.LocalDateTime.now()).toLocalDate().toEpochDay())
            "cpf" -> cliente(d)?.doc?.trim().orEmpty()
            "idade" -> cliente(d)?.idade?.toString().orEmpty()
            "renda" -> cliente(d)?.renda?.let { Conv.reais(it) }.orEmpty()
            "telefone" -> d.fone?.let { Conv.foneFormatado(it) }.orEmpty()
            "reu" -> p?.passivo?.mapNotNull { it.nome }?.joinToString(", ") { bonitoSeMaiusculo(it) }.orEmpty()
            "movimentacao" -> p?.campos?.valor("DESCRICAO", "ULTIMA MOVIMENTACAO")?.trim().orEmpty()
            "ultimadata" -> p?.dataUltMov?.let { Conv.dataTexto(it) }.orEmpty()
            "link" -> p?.link.orEmpty()
            "advcliente" -> p?.advogadosCliente?.joinToString(", ") { bonitoSeMaiusculo(it.nome) }.orEmpty()
            "processos" -> listaProcessos(todos(d))
            "qtdprocessos" -> todos(d).size.takeIf { it > 0 }?.toString().orEmpty()
            "valortotal" -> todos(d).mapNotNull { it.valor }.takeIf { it.isNotEmpty() }?.sum()?.let { Conv.reais(it) }.orEmpty()
            else -> null // código desconhecido: deixa como foi escrito
        }
    }

    private fun todos(d: DadosMensagem): List<Processo> =
        d.processosCliente.ifEmpty { listOfNotNull(d.processo) }

    fun romano(n: Int): String {
        val v = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC",
            50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
        var r = n; val sb = StringBuilder()
        for ((k, s) in v) while (r >= k) { sb.append(s); r -= k }
        return sb.toString()
    }

    /**
     * Processos múltiplos:
     * -----
     * Processo: 0001234-56...
     * Valor: R$ 15.000,00
     * -----
     * Processo II: ...
     * Valor: ...
     */
    fun listaProcessos(ps: List<Processo>): String =
        ps.mapIndexed { i, p ->
            val nome = if (i == 0) "Processo" else "Processo ${romano(i + 1)}"
            "-----\n$nome: ${p.numero.ifBlank { "sem número" }}\nValor: ${p.valor?.let { Conv.reais(it) } ?: "não informado"}"
        }.joinToString("\n")

    /** A parte do polo ativo de quem é o nome/telefone (ou a primeira). */
    private fun cliente(d: DadosMensagem): Parte? {
        val ativos = d.processo?.ativo.orEmpty()
        return ativos.firstOrNull { d.fone != null && d.fone in it.telefones }
            ?: ativos.firstOrNull { d.nome != null && it.nome == d.nome }
            ?: ativos.firstOrNull()
    }

    private val CODIGO = Regex("""[{\[]\s*([^{}\[\]\n]{1,20}?)\s*[}\]]""")

    fun montar(modelo: String, d: DadosMensagem): String {
        if (modelo.isBlank()) return ""
        val trocado = CODIGO.replace(modelo) { m ->
            val chave = Conv.semAcento(m.groupValues[1]).lowercase().replace(" ", "")
            valorDe(chave, d) ?: m.value
        }
        // limpa espaços que sobram quando um dado está vazio (sem mexer nas quebras de linha)
        return trocado.lines().joinToString("\n") {
            it.replace(Regex("[ \t]+([,.!?])"), "$1").replace(Regex("[ \t]{2,}"), " ").trimEnd()
        }.trim()
    }

    /** Compatível com a versão anterior (só o nome). */
    fun montar(modelo: String, nome: String?): String = montar(modelo, DadosMensagem(nome = nome))
}
