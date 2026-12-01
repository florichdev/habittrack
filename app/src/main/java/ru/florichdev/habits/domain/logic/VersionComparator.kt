package ru.florichdev.habits.domain.logic

/**
 * Pure SemVer comparator for GitHub Releases tags (e.g. "v1.2.0" vs "1.1.0").
 */
object VersionComparator {

    fun isNewer(remoteTag: String, currentVersion: String): Boolean {
        val r = parseParts(remoteTag)
        val c = parseParts(currentVersion)
        val len = maxOf(r.size, c.size)
        for (i in 0 until len) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    private fun parseParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return cleaned.split('.').mapNotNull { it.trim().toIntOrNull() }
    }
}

