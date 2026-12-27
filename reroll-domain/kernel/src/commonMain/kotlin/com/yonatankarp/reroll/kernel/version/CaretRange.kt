package com.yonatankarp.reroll.kernel.version

// shortcut: only exact x.y.z versions and caret ranges, upgrade to a semver library if plugins need more.
// A range is what was written: ^1 and ^1.0 accept the same versions and are not equal.
@ConsistentCopyVisibility
data class CaretRange private constructor(private val parts: List<Int>) {
    fun accepts(version: Version): Boolean {
        val wantMinor = parts.getOrElse(1) { 0 }
        val wantPatch = parts.getOrElse(2) { 0 }
        if (version.major != parts[0]) return false
        if (version.major == 0 && parts.size > 1 && version.minor != wantMinor) return false
        // ^0.0.x allows only 0.0.x, like npm: below 0.1 every patch may break.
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

        /** For a range written in code, where a bad one is a programming error. */
        fun of(text: String): CaretRange = requireNotNull(parse(text)) { "Not a caret range: $text" }
    }
}
