package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The [lines] of prose as paragraphs: a line goes on the one before it unless it begins something of its own (a
 * run-in heading after a sentence ends, a list's item, a spell's or a stat block's labelled line, an ability row),
 * and a paragraph ends at a blank line after a sentence, at a short line that ends one, after an entry's kind line
 * (the chapter's [entry]) and after a spell's labelled line. In a [statBlock] each labelled line is its own.
 */
internal fun paragraphsOf(lines: List<String>, statBlock: Boolean, entry: Regex?): List<String> {
    val paragraphs = mutableListOf<String>()
    var current: String? = null
    for ((at, line) in lines.withIndex()) {
        val open = current
        if (line.isEmpty()) {
            if (open != null && ended(open)) {
                paragraphs += open
                current = null
            }
            continue
        }
        // A part's heading on a line of its own that the text also uses as a table's label, which no section starts at.
        if ((open == null || ended(open)) && line in PART_HEADINGS && lines.drop(at + 1).firstOrNull { it.isNotEmpty() }?.let(::upperStart) == true) {
            open?.let { paragraphs += it }
            paragraphs += "#### $line"
            current = null
            continue
        }
        if (open != null && beginsOwn(line) && (ended(open) || RUN_IN.find(line) == null || line.startsWith("•") || statBlock)) {
            paragraphs += open
            current = null
        }
        val joined = current?.let { join(it, line) } ?: line
        val next = lines.drop(at + 1).firstOrNull { it.isNotEmpty() }.orEmpty()
        val goesOn = next.isEmpty() || lowerStart(next) || next.first() in "(—"
        val ends = when {
            statBlock && (line in STAT_PARTS || ABILITY_ROW.matches(line)) -> true
            entry != null && entry.containsMatchIn(line) && joined == line && !line.endsWith(",") &&
                line.count { it == '(' } == line.count { it == ')' } -> true
            // A spell's labelled line wraps onto the next unless that begins its own line or a blank follows.
            LINE_LABELS.any { joined.startsWith(it) } && !goesOn && (lines.getOrNull(at + 1).isNullOrEmpty() || beginsOwn(next)) -> true
            line.length < SHORT && ended(line) && !goesOn -> true
            else -> false
        }
        if (ends) {
            paragraphs += joined
            current = null
        } else {
            current = joined
        }
    }
    current?.let { paragraphs += it }
    return paragraphs
}

/** The run-in heading [text] starts with, its words before the full stop, or null where it starts with none. */
internal fun runIn(text: String): String? = RUN_IN.find(text)?.groupValues?.get(1)?.takeIf { it !in NOT_RUN_IN }

/**
 * A run-in heading: up to eight capitalized words, numbers or short words, a full stop, and a sentence after it; a
 * use in brackets may close it, such as "(Recharge 5–6)", "(Cost: 1d6)" or "(3/Day, or 4/Day in Lair)".
 */
internal val RUN_IN: Regex = run {
    val word = """(?:[A-Z(“][\w’'/()”+–-]*|\d[\w/+–-]*)"""
    Regex("""(?U)^($word(?: (?:$word|of|the|and|a|an|to|in|or|with|for|on|by|at|from|vs\.|per)){0,7}(?: \([^()]{1,40}\))?)\. (?=[A-Z“"(0-9•])""")
}

// Abbreviations a full stop follows that head nothing.
private val NOT_RUN_IN = setOf("Str", "Dex", "Con", "Int", "Wis", "Cha", "St", "Mr", "Mrs", "Dr", "No", "E.g", "I.e")

// A line shorter than this that ends a sentence ends its paragraph.
private const val SHORT = 42

// Whether [line] begins a paragraph of its own.
private fun beginsOwn(line: String): Boolean =
    runIn(line) != null || LINE_LABELS.any { line.startsWith(it) } || line.startsWith("•") ||
        STAT_LABELS.any { line.startsWith("$it ") } || ABILITY_ROW.matches(line) || line in STAT_PARTS

// The headings of a rule's parts ("Ability Modifier", "Proficiency Bonus", "Difficulty Class" in a D20 Test's steps)
// that are also table labels, so they head no section of their own.
internal val PART_HEADINGS = setOf("Ability Scores", "Ability Modifier", "Proficiency Bonus", "Difficulty Class")
