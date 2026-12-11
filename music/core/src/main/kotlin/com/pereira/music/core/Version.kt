package com.pereira.music.core

/** Versao das releases do app: tag `music-v1.2.3`. Outras tags do repo sao ignoradas. */
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int =
        compareValuesBy(this, other, AppVersion::major, AppVersion::minor, AppVersion::patch)

    override fun toString() = "$major.$minor.$patch"

    companion object {
        const val TAG_PREFIX = "music-v"
        private val re = Regex("""^(?:music-)?v?(\d+)(?:\.(\d+))?(?:\.(\d+))?""")

        fun parse(s: String): AppVersion? {
            val m = re.find(s.trim()) ?: return null
            return AppVersion(
                m.groupValues[1].toInt(),
                m.groupValues[2].ifEmpty { "0" }.toInt(),
                m.groupValues[3].ifEmpty { "0" }.toInt(),
            )
        }

        fun fromTag(tag: String): AppVersion? = if (tag.startsWith(TAG_PREFIX)) parse(tag) else null
    }
}

data class ReleaseInfo(val tag: String, val name: String, val notes: String, val apkUrl: String?, val apkSize: Long)

object UpdatePicker {
    /** A maior release do app acima de [current] que tenha APK anexado. */
    fun newest(current: AppVersion, releases: List<ReleaseInfo>): ReleaseInfo? =
        releases.mapNotNull { r -> AppVersion.fromTag(r.tag)?.let { it to r } }
            .filter { it.first > current && it.second.apkUrl != null }
            .maxByOrNull { it.first }?.second
}
