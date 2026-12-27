package com.yonatankarp.reroll.importer.dnd.srd

/**
 * Whether line [at] of [lines] is a heading: a short title-case line outside a table, after a sentence ended
 * ([afterEnded]), that ends no sentence, before a line that begins one and runs long or makes a sentence.
 */
internal fun isHeading(lines: List<String>, at: Int, afterEnded: Boolean, inTable: Boolean): Boolean {
    val s = lines[at]
    if (inTable || s in NOT_HEADINGS || s in KIND_LINES || NEVER_HEADS.any { s.startsWith(it) }) return false
    if (s.isEmpty() || s.length >= 40 || !upperStart(s) || ended(s) || UNFINISHED.any { s.endsWith(it) }) return false
    if (!afterEnded || !titleCase(s)) return false
    val next = lines.drop(at + 1).firstOrNull { it.isNotEmpty() } ?: return false
    if (!upperStart(next) && next[0] !in "“\"•") return false
    return next.length >= 30 || (ended(next) && wordsOf(next).size >= 4)
}

// Table cells the text keeps on lines of their own, which read like headings.
private val NOT_HEADINGS = setOf(
    "Strength", "Dexterity", "Constitution", "Intelligence", "Wisdom", "Charisma", "Varies", "Yes", "No", "Meaning",
    "Degree", "Ability Scores", "Ability Modifier", "Proficiency Bonus", "Difficulty Class",
)

// What a line that heads nothing starts with: a choice, a price, a prerequisite, a species' creature type.
private val NEVER_HEADS = listOf("Creature Type:", "Choose A", "Cost: ", "Prerequisite")

private val UNFINISHED = listOf(",", ";", "—", "-")
