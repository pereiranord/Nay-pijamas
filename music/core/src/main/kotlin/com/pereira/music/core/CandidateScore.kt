package com.pereira.music.core

/** Resultado de qualquer provedor (letra, metadado) antes de decidir. */
data class Candidate<T>(
    val title: String,
    val artist: String,
    val durationMs: Long,
    val payload: T,
    val album: String = "",
)

/**
 * Escolhe o melhor candidato para uma faixa. Retorna null quando nada passa
 * do minimo: letra errada na tela e pior que letra nenhuma.
 */
object CandidateScore {
    const val MIN_SCORE = 0.62

    fun score(title: String, artist: String, durationMs: Long, c: Candidate<*>): Double {
        val t = TextNorm.similarity(TextNorm.title(title), TextNorm.title(c.title))
        val a = if (artist.isBlank() || c.artist.isBlank()) 0.5
        else maxOf(
            TextNorm.similarity(TextNorm.artist(artist), TextNorm.artist(c.artist)),
            TextNorm.similarity(artist, c.artist),
        )
        var s = t * 0.6 + a * 0.4
        if (durationMs > 0 && c.durationMs > 0) {
            val diff = kotlin.math.abs(durationMs - c.durationMs)
            s += when {
                diff <= 2_000 -> 0.12
                diff <= 5_000 -> 0.05
                diff <= 15_000 -> -0.05
                diff >= 120_000 -> -0.6
                else -> -0.2
            }
        }
        // versao ao vivo de um lado so quase sempre tem letra/tempo diferente
        if (TextNorm.isLive(title) != TextNorm.isLive(c.title)) s -= 0.25
        return s
    }

    fun <T> best(title: String, artist: String, durationMs: Long, list: List<Candidate<T>>): Candidate<T>? =
        list.map { it to score(title, artist, durationMs, it) }
            .filter { it.second >= MIN_SCORE }
            .maxByOrNull { it.second }?.first
}
