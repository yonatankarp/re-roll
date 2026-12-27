package com.yonatankarp.reroll.kernel.version

/**
 * Three whole numbers, none below zero: only [parse] and [of] build one. One version comes after another by its major
 * number, then its minor, then its patch, each as a number, so 1.10.0 is after 1.9.0.
 */
@ConsistentCopyVisibility
data class Version private constructor(val major: Int, val minor: Int, val patch: Int) : Comparable<Version> {
    override fun toString(): String = "$major.$minor.$patch"

    override fun compareTo(other: Version): Int = compareValuesBy(this, other, Version::major, Version::minor, Version::patch)

    companion object {
        fun parse(text: String): Version? {
            val parts = numbers(text) ?: return null
            return if (parts.size == 3) Version(parts[0], parts[1], parts[2]) else null
        }

        /** For a version written in code, where a bad one is a programming error. */
        fun of(text: String): Version = requireNotNull(parse(text)) { "Not a version: $text" }
    }
}

private val DIGITS = Regex("\\d+")

// Null for anything but dot-separated whole numbers that fit an Int.
internal fun numbers(text: String): List<Int>? =
    text.split(".").map { part -> part.takeIf(DIGITS::matches)?.toIntOrNull() ?: return null }
