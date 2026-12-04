package com.pereiranord.ilhadinamica.update

/** A published version of the app. */
data class UpdateInfo(
    val version: String,
    /** Release notes already in the app's language. */
    val notes: String,
    val apkUrl: String?,
    val apkSize: Long,
    val publishedAt: String,
)

object ReleaseNotes {
    /**
     * Release bodies hold one section per language, each starting with a marker line:
     * `<!-- lang:pt -->`, `<!-- lang:en -->`, `<!-- lang:es -->`. Returns the section of [lang], else English,
     * else the whole body.
     */
    fun localized(body: String, lang: String): String {
        val marker = Regex("<!--\\s*lang:([a-z]{2})\\s*-->")
        val parts = mutableMapOf<String, String>()
        val matches = marker.findAll(body).toList()
        if (matches.isEmpty()) return body.trim()
        matches.forEachIndexed { i, m ->
            val end = if (i + 1 < matches.size) matches[i + 1].range.first else body.length
            parts[m.groupValues[1]] = body.substring(m.range.last + 1, end).trim()
        }
        return parts[lang] ?: parts["en"] ?: parts.values.first()
    }

    /** Compares "1.2.10" with "1.2.9" number by number. */
    fun newer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val a = parts(candidate); val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
