package com.yonatankarp.reroll.importer.dnd.srd

/**
 * Tables read line by line rather than cell by cell, where a cell runs over many lines and blank lines: a table of rolls
 * (a die alone on a line, then each range and its result, the ranges counting up to the die's last face) and a class's
 * core traits (each row a label the SRD prints, then its value). Each is the range of [lines] it covers, its caption
 * taken in.
 */
internal fun lineTablesIn(lines: List<String>): List<IntRange> {
    val found = mutableListOf<IntRange>()
    var at = 0
    while (at < lines.size) {
        val table = lineTableAt(lines, at)
        if (table == null) {
            at++
            continue
        }
        found += (if (captionOver(lines, at)) at - 1 else at)..table.end
        at = table.end + 1
    }
    return found
}

/** The Markdown blocks of a table [lines] hold from its start, its caption a heading; or null where it isn't one. */
internal fun lineTableBlocks(lines: List<String>): List<String>? {
    val captioned = lines.size > 1 && lineTableAt(lines, 0) == null
    val table = lineTableAt(lines, if (captioned) 1 else 0) ?: return null
    val lined = table.rows.map { row -> "| " + row.joinToString(" | ") { it.replace("|", "\\|") } + " |" }
    val markdown = (listOf(lined.first(), "|" + "---|".repeat(table.rows.first().size)) + lined.drop(1)).joinToString("\n")
    val caption = lines[0].takeIf { captioned || CORE_TRAITS.matches(it) }
    return listOfNotNull(caption?.let { "#### $it" }, markdown)
}

private class LineTable(val rows: List<List<String>>, val end: Int)

private fun lineTableAt(lines: List<String>, at: Int): LineTable? = when {
    DIE.matches(lines[at]) -> rollsFrom(lines, at)
    CORE_TRAITS.matches(lines[at]) -> traitsFrom(lines, at)
    else -> null
}

// A caption on the line over a table's first, with no blank line between: a title that doesn't end as a sentence.
private fun captionOver(lines: List<String>, at: Int): Boolean =
    at > 0 && lines[at - 1].isNotEmpty() && titleCase(lines[at - 1]) && !ended(lines[at - 1]) && !CORE_TRAITS.matches(lines[at])

// A table of rolls from the die on line [at]: what the roll gives, said once before the first result, then each range
// counting up from 1 with its result, to the die's last face, a header said again over a page left out. Null where the
// ranges don't count up so, a bare number breaking the count, as a table set in halves side by side does.
private fun rollsFrom(lines: List<String>, at: Int): LineTable? {
    val die = lines[at]
    val faces = DIE.matchEntire(die)?.groupValues?.get(1)?.toInt() ?: return null
    var gives: String? = null
    val rows = mutableListOf<MutableList<String>>()
    var next = 1
    for (line in (at + 1 until lines.size)) {
        val s = lines[line]
        val row = ROW.matchEntire(s)
        val done = next > faces
        when {
            s.isEmpty() -> if (done && rows.last()[1].isNotEmpty()) return LineTable(rolled(die, gives, rows), line - 1)
            s == die || s == gives -> Unit
            // A row for none of the die's faces, before them all: "—" and what every character has.
            s == "—" && rows.isEmpty() && gives != null -> rows += mutableListOf(s, "")
            row != null && !done && lowest(row.groupValues[1]) == next -> {
                rows += mutableListOf(row.groupValues[1], row.groupValues[2])
                next = highest(row.groupValues[1]) + 1
            }
            row != null && row.groupValues[2].isEmpty() -> return null
            gives == null && (rows.isEmpty() || rows.last()[1].isEmpty()) && titleCase(s) && wordsOf(s).size <= 3 -> gives = s
            rows.isEmpty() -> return null
            else -> rows.last()[1] = if (rows.last()[1].isEmpty()) s else join(rows.last()[1], s)
        }
        if (rows.isNotEmpty() && rows.last()[1].length > LONGEST_RESULT) return null
    }
    return if (next > faces && rows.last()[1].isNotEmpty()) LineTable(rolled(die, gives, rows), lines.lastIndex) else null
}

private fun rolled(die: String, gives: String?, rows: List<List<String>>): List<List<String>> = listOf(listOf(die, gives.orEmpty())) + rows

private fun lowest(range: String): Int = face(range.substringBefore('–'))

private fun highest(range: String): Int = face(range.substringAfter('–'))

// A face of a die, `00` being a hundred.
private fun face(text: String): Int = text.toInt().let { if (it == 0) 100 else it }

// The longest result a row of rolls has; longer, the text has run on into prose.
private const val LONGEST_RESULT = 1500

private val DIE = Regex("""1?d(\d+)""")

// A range of rolls starting a line, alone or before its result.
private val ROW = Regex("""(\d{1,3}(?:–\d{1,3})?)(?: (.+))?""")

// A class's core traits from their caption on line [at]: each label the SRD prints starts a row, the rest of its line
// and the lines up to the next label its value, to the end of the starting equipment's run.
private fun traitsFrom(lines: List<String>, at: Int): LineTable? {
    val rows = mutableListOf<MutableList<String>>()
    var line = at + 1
    while (line < lines.size) {
        val s = lines[line]
        val label = TRAIT_LABELS.firstOrNull { s == it || s.startsWith("$it ") }
        val cut = TRAIT_LABELS.firstOrNull { it.contains(' ') && it.startsWith("$s ") && lines.getOrNull(line + 1) == it.substringAfter("$s ") }
        when {
            cut != null -> {
                rows += mutableListOf(cut, "")
                line++
            }
            label != null -> rows += mutableListOf(label, s.removePrefix(label).trim())
            s.isEmpty() -> if (rows.lastOrNull()?.get(0) == LAST_TRAIT && rows.last()[1].isNotEmpty()) break
            rows.isEmpty() -> return null
            else -> rows.last()[1] = if (rows.last()[1].isEmpty()) s else join(rows.last()[1], s)
        }
        line++
    }
    if (rows.lastOrNull()?.get(0) != LAST_TRAIT) return null
    return LineTable(rows, line - 1)
}

private val CORE_TRAITS = Regex("""Core \w+ Traits""")

private const val LAST_TRAIT = "Starting Equipment"

private val TRAIT_LABELS = listOf(
    "Primary Ability", "Hit Point Die", "Saving Throw Proficiencies", "Skill Proficiencies", "Weapon Proficiencies",
    "Tool Proficiencies", "Armor Training", LAST_TRAIT,
)
