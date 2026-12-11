package com.pereira.music.core

/** Visao minima de faixa para as secoes da tela inicial. */
data class TrackStat(
    val id: Long,
    val artist: String,
    val album: String,
    val genre: String,
    val plays: Int,
    val lastPlayed: Long,
    val dateAdded: Long,
)

/**
 * Secoes da tela inicial a partir da biblioteca local. Sem streaming, "Mais
 * como X" e "o que voce tem de parecido com X": mesmo genero, outro artista,
 * priorizando o que voce tocou pouco (descoberta dentro do que ja e seu).
 */
object Recommender {
    fun mostPlayed(all: List<TrackStat>, n: Int = 9) =
        all.filter { it.plays > 0 }.sortedWith(compareByDescending<TrackStat> { it.plays }.thenByDescending { it.lastPlayed }).take(n)

    fun recent(all: List<TrackStat>, n: Int = 12) =
        all.filter { it.lastPlayed > 0 }.sortedByDescending { it.lastPlayed }.take(n)

    fun recentlyAdded(all: List<TrackStat>, n: Int = 12) = all.sortedByDescending { it.dateAdded }.take(n)

    /** Artistas semente: os mais ouvidos, um por secao. */
    fun seedArtists(all: List<TrackStat>, n: Int = 3): List<String> =
        all.filter { it.plays > 0 && it.artist.isNotBlank() }
            .groupBy { TextNorm.artist(it.artist) }
            .map { (_, list) -> list.first().artist to list.sumOf { it.plays } }
            .sortedByDescending { it.second }
            .take(n).map { it.first }

    fun similarTo(artist: String, all: List<TrackStat>, n: Int = 10, seed: Long = 0): List<TrackStat> {
        val key = TextNorm.artist(artist)
        val mine = all.filter { TextNorm.artist(it.artist) == key }
        val genres = mine.map { TextNorm.basic(it.genre) }.filter { it.isNotBlank() }.toSet()
        val others = all.filter { TextNorm.artist(it.artist) != key }
        val pool = if (genres.isNotEmpty()) others.filter { TextNorm.basic(it.genre) in genres } else emptyList()
        val rnd = java.util.Random(seed)
        // um por artista, para a secao nao virar "10 musicas do mesmo cara"
        return pool.groupBy { TextNorm.artist(it.artist) }.values
            .map { list -> list.minByOrNull { it.plays } ?: list.first() }
            .shuffled(rnd)
            .sortedBy { it.plays }
            .take(n)
    }

    fun shuffleAll(all: List<TrackStat>, seed: Long): List<TrackStat> = all.shuffled(java.util.Random(seed))
}
