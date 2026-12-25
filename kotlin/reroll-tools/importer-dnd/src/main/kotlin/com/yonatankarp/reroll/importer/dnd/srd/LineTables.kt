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
    val first = table.caption ?: lines[0].takeIf { captioned || CORE_TRAITS.matches(it) || SPELL_LEVEL.matches(it) }
    return (listOf(first to table.rows) + table.more.map { it.caption to it.rows }).flatMap { (caption, rows) ->
        listOfNotNull(caption?.let { "#### $it" }, markdownTable(rows))
    }
}

// A table's rows and the line it ends on; a caption the text set after it; marks for a spell's row the text set after
// it, apart from their row; and the tables after it that go on from it, as a class's spells by level do.
private class LineTable(
    val rows: List<List<String>>,
    val end: Int,
    val caption: String? = null,
    val stray: List<String> = emptyList(),
    val more: List<LineTable> = emptyList(),
)

private fun lineTableAt(lines: List<String>, at: Int): LineTable? = when {
    DIE.matches(lines[at]) -> rollsFrom(lines, at)
    CORE_TRAITS.matches(lines[at]) -> traitsFrom(lines, at)
    SPELL_LEVEL.matches(lines[at]) || lines[at] == SPELL_HEADER[0] -> spellListFrom(lines, at)
    else -> namedFrom(lines, at)
}

// A class's spells of one level from their caption on line [at], or from their header where the text set the caption
// after the rows: each spell's name, its school and its marks, a line each, under "Spell", "School" and "Special", which
// the text also sets among the first rows where the list goes on over a page, there left out; to the first name not
// followed by a school, or to the header said whole again, the next level's.
private fun spellsFrom(lines: List<String>, at: Int): LineTable? {
    val filled = (at until lines.size).filter { lines[it].isNotEmpty() }
    val headed = filled.take(SPELL_HEADER.size).map { lines[it] } == SPELL_HEADER
    if (!SPELL_LEVEL.matches(lines[at]) && !headed) return null
    val rows = mutableListOf(SPELL_HEADER)
    var end = at
    var next = if (headed) SPELL_HEADER.size else 1
    fun cell(): String? {
        while (next < filled.size && lines[filled[next]] in SPELL_HEADER) next++
        return filled.getOrNull(next)?.let { lines[it] }
    }
    while (next < filled.size) {
        if (rows.size > 1 && filled.drop(next).take(SPELL_HEADER.size).map { lines[it] } == SPELL_HEADER) break
        val start = next
        val name = cell() ?: break
        next++
        val school = cell()
        next++
        val special = cell()
        // A spell whose marks the text lost: an empty cell, the next line the next spell's name.
        val lost = special != null && !SPECIAL.matches(special) && lines.getOrNull(filled.getOrNull(next + 1) ?: -1) in SCHOOLS
        if (school !in SCHOOLS || special == null || (!SPECIAL.matches(special) && !lost) || SPELL_LEVEL.matches(name) ||
            filled[minOf(next, filled.lastIndex)] - filled[start] > SPELL_ROW_MOST_LINES
        ) {
            next = start
            break
        }
        rows += listOf(name, school.orEmpty(), if (lost) "" else special.replace('–', '—'))
        if (!lost) next++
        end = filled[next - 1]
    }
    if (rows.size == 1) return null
    // A header word the text set after the last row, before the next level's caption: left out.
    while (filled.getOrNull(next)?.let { lines[it] in SPELL_HEADER && filled.getOrNull(next + 1)?.let { after -> SPELL_LEVEL.matches(lines[after]) } == true } == true) {
        end = filled[next]
        next++
    }
    // Marks the text set after the rows, apart from the row that lost them, as on a page's other column.
    val stray = mutableListOf<String>()
    while (filled.getOrNull(next)?.let { SPECIAL.matches(lines[it]) } == true) {
        stray += lines[filled[next]].replace('–', '—')
        next++
    }
    // A caption set after its rows, alone: the rows' own.
    val after = filled.getOrNull(next)?.takeIf { headed && SPELL_LEVEL.matches(lines[it]) && spellsFrom(lines, it) == null }
    if (after == null && stray.isNotEmpty()) end = filled[next - 1]
    return LineTable(rows, after ?: end, lines[at].takeIf { SPELL_LEVEL.matches(it) } ?: after?.let { lines[it] }, stray)
}

// A class's spell list from line [at]: its spells of each level, one table after another, the marks the text set
// apart from their rows put back in the rows that lost them, in order, where there are as many of each.
private fun spellListFrom(lines: List<String>, at: Int): LineTable? {
    val levels = mutableListOf<LineTable>()
    var from = at
    while (from < lines.size) {
        val level = spellsFrom(lines, from) ?: break
        levels += level
        from = (level.end + 1 until lines.size).firstOrNull { lines[it].isNotEmpty() } ?: lines.size
    }
    if (levels.isEmpty()) return null
    val stray = levels.flatMap { it.stray }
    val lost = levels.flatMap { level -> level.rows.filter { it[2].isEmpty() && it != SPELL_HEADER } }
    val marks = if (stray.size == lost.size) lost.zip(stray).toMap() else emptyMap()
    // Rows under a header said again with no caption of their own go on from the level before, over a page.
    val joined = levels.fold(listOf<LineTable>()) { kept, level ->
        val before = kept.lastOrNull()
        if (level.caption == null && before != null) kept.dropLast(1) + LineTable(before.rows + level.rows.drop(1), level.end, before.caption) else kept + level
    }
    val mended = joined.map { level -> LineTable(level.rows.map { row -> marks[row]?.let { row.take(2) + it } ?: row }, level.end, level.caption) }
    return LineTable(mended[0].rows, mended.last().end, mended[0].caption, more = mended.drop(1))
}

// The most lines a spell's row runs over, the header and a page between its cells.
private const val SPELL_ROW_MOST_LINES = 16

// A class's spell list's caption for one level, its header, the schools of magic and the marks of its Special column.
private val SPELL_LEVEL = Regex("""(?:Cantrips \(Level 0 \w+ Spells\)|Level \d \w+ Spells)""")
private val SPELL_HEADER = listOf("Spell", "School", "Special")
private val SCHOOLS = setOf("Abjuration", "Conjuration", "Divination", "Enchantment", "Evocation", "Illusion", "Necromancy", "Transmutation")
private val SPECIAL = Regex("""[—–]|[CRM](?:, [CRM])*""")

// A table of names, each a line of its own over a sentence of what it does, under a header of two labels the text says again over a
// page ("Action", "Summary"): each name and the run under it a row, to the first run that isn't a name over its cell.
private fun namedFrom(lines: List<String>, at: Int): LineTable? {
    val runs = runsOf(lines.subList(at, minOf(lines.size, at + NAMED_WITHIN))).map { it.first + at..it.last + at }
    if (runs.size < 4 || runs[0].first != at || runs[0].count() != 1 || runs[1].count() != 1) return null
    val header = listOf(lines[runs[0].first], lines[runs[1].first])
    if (header.any { !titleCase(it) || wordsOf(it).size > 2 || ended(it) }) return null
    val again = (2 until runs.size - 1).firstOrNull { runs[it].count() == 1 && runs[it + 1].count() == 1 && listOf(lines[runs[it].first], lines[runs[it + 1].first]) == header }
        ?: return null
    val rows = mutableListOf(header)
    var end = runs[1].last
    var next = 2
    while (next + 1 < runs.size) {
        if (next == again) {
            next += 2
            continue
        }
        val name = lines[runs[next].first]
        val cell = lines.slice(runs[next + 1])
        if (runs[next].count() != 1 || !titleCase(name) || wordsOf(name).size > NAME_MOST_WORDS || ended(name) || cell.size > CELL_MOST_LINES) break
        // What a name does is said in a sentence.
        if (!ended(cell.last()) || wordsOf(cell.joinToString(" ")).size < NAME_MOST_WORDS) break
        rows += listOf(name, cell.drop(1).fold(cell[0], ::join))
        end = runs[next + 1].last
        next += 2
    }
    return if (rows.size > MIN_NAMED_ROWS && again < next) LineTable(rows, end) else null
}

// The most lines a named table and its header said again span, the most words of a name, the most lines of its cell,
// and the fewest rows.
private const val NAMED_WITHIN = 120
private const val NAME_MOST_WORDS = 3
private const val CELL_MOST_LINES = 8
private const val MIN_NAMED_ROWS = 4

// A caption on the line over a table's first, with no blank line between: a title that doesn't end as a sentence.
private fun captionOver(lines: List<String>, at: Int): Boolean =
    at > 0 && lines[at - 1].isNotEmpty() && titleCase(lines[at - 1]) && !ended(lines[at - 1]) && !CORE_TRAITS.matches(lines[at])

// A table of rolls from the die on line [at]: what the roll gives, said on the die's line or once before the first result, then each range
// counting up from 1 with its result, to the die's last face, a header said again over a page left out. Null where the
// ranges don't count up so, a bare number breaking the count, as a table set in halves side by side does.
private fun rollsFrom(lines: List<String>, at: Int): LineTable? {
    val read = DIE.matchEntire(lines[at]) ?: return null
    val die = read.groupValues[1]
    val faces = read.groupValues[2].toInt()
    var gives: String? = read.groupValues[3].ifEmpty { null }
    val rows = mutableListOf<MutableList<String>>()
    var next = 1
    for (line in (at + 1 until lines.size)) {
        val s = lines[line]
        val row = ROW.matchEntire(s)
        val done = next > faces
        when {
            s.isEmpty() -> if (done && rows.last()[1].isNotEmpty()) return LineTable(rolled(die, gives, rows), line - 1)
            s == lines[at] || s == die || s == gives -> Unit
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

// A die alone on a line, or with what it gives after it: "1d8 Ray".
private val DIE = Regex("""(1?d(\d+))(?: (\p{Lu}[\p{L}’' ]*))?""")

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
