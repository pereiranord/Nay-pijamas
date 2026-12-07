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

/** Mensagem pronta do WhatsApp: troca {nome} e {primeiro} pelo nome do cliente. */
object MensagemPronta {
    fun nomeBonito(nome: String): String =
        nome.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ") { p ->
            if (p in setOf("da", "de", "do", "das", "dos", "e")) p else p.replaceFirstChar { it.titlecase() }
        }

    fun montar(modelo: String, nome: String?): String {
        if (modelo.isBlank()) return ""
        val completo = nome?.let { nomeBonito(it) }.orEmpty()
        val primeiro = completo.substringBefore(' ')
        return modelo.replace("{nome}", completo).replace("{primeiro}", primeiro)
            .replace(Regex("[ \\t]+([,.!?])"), "$1").replace(Regex("[ \\t]{2,}"), " ").trim()
    }
}
