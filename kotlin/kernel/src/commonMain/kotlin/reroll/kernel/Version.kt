package reroll.kernel

data class Version(val major: Int, val minor: Int, val patch: Int) {
    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        fun parse(text: String): Version? {
            val parts = numbers(text) ?: return null
            return if (parts.size == 3) Version(parts[0], parts[1], parts[2]) else null
        }
    }
}

// shortcut: only exact x.y.z versions and caret ranges, upgrade to a semver library if plugins need more.
class CaretRange private constructor(private val parts: List<Int>) {
    fun accepts(version: Version): Boolean {
        val wantMinor = parts.getOrElse(1) { 0 }
        val wantPatch = parts.getOrElse(2) { 0 }
        if (version.major != parts[0]) return false
        if (version.major == 0 && parts.size > 1 && version.minor != wantMinor) return false
        // ^0.0.x allows only 0.0.x, as in npm: below 0.1 every patch may break.
        if (version.major == 0 && version.minor == 0 && parts.size > 2) return version.patch == wantPatch
        if (version.minor != wantMinor) return version.minor > wantMinor
        return version.patch >= wantPatch
    }

    override fun toString(): String = "^" + parts.joinToString(".")

    companion object {
        fun parse(text: String): CaretRange? {
            if (!text.startsWith("^")) return null
            val parts = numbers(text.drop(1)) ?: return null
            return if (parts.size in 1..3) CaretRange(parts) else null
        }
    }
}

private val DIGITS = Regex("\\d+")

// Null for anything but dot-separated whole numbers that fit an Int.
private fun numbers(text: String): List<Int>? =
    text.split(".").map { part -> part.takeIf(DIGITS::matches)?.toIntOrNull() ?: return null }
