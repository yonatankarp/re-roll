package com.yonatankarp.reroll.yaml.library

private val APOSTROPHE = Regex("['’]")
private val NOT_A_WORD = Regex("[^a-z0-9]+")
private val EDGE_DASH = Regex("^-|-$")
private val ELVES = Regex("""elves\b""")
private val DWARVES = Regex("""dwarves\b""")
private val PLURAL = Regex("[^s]s$")
private val LEVEL_LABEL = pattern("""^(?:(?:level|lvl)\s*\d+|\d+(?:st|nd|rd|th)[- ]level|cantrip|feature(?=:))\s*[:.\-–]\s*""")
private val TRAILING_GROUP = pattern("""\s*(?:\([^)]*\)|\[[^\]]*\])\s*$""", ignoreCase = false)
private val THE = pattern("""^the\s+""")
private val WRAPPER =
    pattern("""^(?:Variant\s+)?(.+?)\s+(?:Traits|Class Features|Features|Spell List|Expanded Spells|Spells|Feats?|Options)$""")

/** A name as a key: lower case, apostrophes dropped, every other run of non-letters a dash. */
fun slug(text: String): String = text.lowercase().replace(APOSTROPHE, "").replace(NOT_A_WORD, "-").replace(EDGE_DASH, "")

/** A key's singular: "elves" an elf, "dwarves" a dwarf, "-ies" a "-y", and a last "s" dropped after any other letter. */
fun singular(key: String): String {
    val t = key.replace(ELVES, "elf").replace(DWARVES, "dwarf")
    if (t.endsWith("ies")) return "${t.dropLast(3)}y"
    return if (PLURAL.containsMatchIn(t)) t.dropLast(1) else t
}

/**
 * The keys a heading is matched by: [named], the heading as printed first, then without its labels ("Level 3: Rage",
 * "Feature: Moss Haven", "Acid (25 GP)", "The Gilded Hand"), and [loose], the looser ones after those: the singular
 * ("High Elves") and the name inside a wrapper label ("Aasimar Traits", "Bard Spell List").
 */
class Variants(val named: List<String>, val loose: List<String>) {
    companion object {
        fun of(heading: String): Variants {
            val unlevelled = heading.replaceFirst(LEVEL_LABEL, "")
            var bare = unlevelled
            while (TRAILING_GROUP.containsMatchIn(bare)) bare = bare.replaceFirst(TRAILING_GROUP, "")
            val named = listOf(heading, unlevelled, bare, bare.replaceFirst(THE, "")).map(::slug).filter { it.isNotEmpty() }.distinct()
            val inner = slug(WRAPPER.find(bare)?.groupValues?.get(1).orEmpty())
            val loose = (named.map(::singular) + inner + singular(inner)).filter { it.isNotEmpty() }.distinct()
            return Variants(named, loose.filter { it !in named })
        }
    }
}
