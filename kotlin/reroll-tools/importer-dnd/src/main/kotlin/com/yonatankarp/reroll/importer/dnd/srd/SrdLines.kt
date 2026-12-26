package com.yonatankarp.reroll.importer.dnd.srd

/**
 * A chapter's [text] as its lines, trimmed: each page's marker a blank line, and its number, its footer, the letters
 * a table's cut heading leaves and a stat block's column labels left out; ability rows the text set on one line split,
 * an ability's numbers the text set a few lines on put back beside it, and bullets set on lines of their own put
 * before their items.
 */
internal fun linesOf(text: String): List<String> {
    val out = mutableListOf<String>()
    var page: String? = null
    for (line in text.split("\n")) {
        val s = line.trim()
        val marker = PAGE.matchEntire(s)
        when {
            marker != null -> {
                page = marker.groupValues[1]
                out += ""
            }
            s == FOOTER || s == COLUMN_LABELS -> Unit
            // The page's number, but for a roll's row that counts on from the one before: "26" after "25" on page 26.
            s == page && out.takeLast(COUNTED_WITHIN).none { it == (s.toInt() - 1).toString() } -> Unit
            CLIPPED.matches(s) && s !in WORDS_ALONE -> Unit
            ABILITIES_ON_ONE_LINE.matches(s) -> out += ONE_ABILITY.findAll(s).map { it.value }
            // A class's feature heading the text ran on from a table's last cell, with no blank line between.
            FEATURE_HEADING.matches(s) && out.lastOrNull()?.let { NUMERIC.matches(it) } == true -> out += listOf("", s)
            else -> out += s
        }
    }
    for (at in out.indices) {
        if (!BARE_ABILITY.matches(out[at]) || at + 1 >= out.size || !BARE_ABILITY.matches(out[at + 1])) continue
        val numbers = (at + 2 until minOf(at + 12, out.size)).filter { ABILITY_NUMBERS.matches(out[it]) }
        if (numbers.size < 2) continue
        out[at] += " " + out[numbers[0]]
        out[at + 1] += " " + out[numbers[1]]
        out[numbers[0]] = ""
        out[numbers[1]] = ""
    }
    bulletItems(out)
    return out
}

// Bullets the text set on lines of their own, a run of them before the items they mark, each put before its item.
private fun bulletItems(lines: MutableList<String>) {
    var at = 0
    while (at < lines.size) {
        val run = (at until lines.size).takeWhile { lines[it] == BULLET }.size
        val items = (at + run until lines.size).filter { lines[it].isNotEmpty() }.take(run)
        if (run >= 2 && items.size == run && items.none { lines[it].startsWith(BULLET) }) {
            items.forEach { lines[it] = "$BULLET ${lines[it]}" }
            repeat(run) { lines[at + it] = "" }
        }
        at += maxOf(run, 1)
    }
}

private const val BULLET = "•"

/** The runs of [lines] between blank lines, each as the range of its lines. */
internal fun runsOf(lines: List<String>): List<IntRange> {
    val found = mutableListOf<IntRange>()
    var start: Int? = null
    for (at in 0..lines.size) {
        val blank = at == lines.size || lines[at].isEmpty()
        val begun = start
        if (!blank && begun == null) start = at
        if (blank && begun != null) {
            found += begun until at
            start = null
        }
    }
    return found
}

/** A class's feature heading, "Level 1: Unarmored Defense". */
internal val FEATURE_HEADING = Regex("""Level \d+: \p{Lu}.*""")

private const val FOOTER = "System Reference Document 5.2.1"

// The most lines back a row's count stands from the next row's.
private const val COUNTED_WITHIN = 6

// The labels over a stat block's columns of modifiers and saves.
private const val COLUMN_LABELS = "MOD SAVE"

private val PAGE = Regex("""=== page (\d+) ===""")

// Letters clipped off a table's rotated or cut heading, on a line of their own.
private val CLIPPED = Regex("[a-z]{1,4}[,.:]?")
private val WORDS_ALONE = setOf("or", "and", "a", "the")
private const val ONE = """(?:Str|Dex|Con|Int|Wis|Cha) \d+ [+−-]\d+ [+−-]\d+"""
private val ONE_ABILITY = Regex(ONE)
private val ABILITIES_ON_ONE_LINE = Regex("$ONE(?: $ONE)+")
private val BARE_ABILITY = Regex("""(Str|Dex|Con|Int|Wis|Cha) \d+""")
private val ABILITY_NUMBERS = Regex("""[+−-]\d+ [+−-]\d+""")
