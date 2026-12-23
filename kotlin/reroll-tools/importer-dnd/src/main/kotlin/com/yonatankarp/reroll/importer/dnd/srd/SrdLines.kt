package com.yonatankarp.reroll.importer.dnd.srd

/**
 * A chapter's [text] as its lines, trimmed: each page's marker a blank line, and its number, its footer, the letters
 * a table's cut heading leaves and a stat block's column labels left out; ability rows the text set on one line split,
 * and an ability's numbers the text set a few lines on put back beside it.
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
            s == FOOTER || s == page || s == COLUMN_LABELS -> Unit
            CLIPPED.matches(s) && s !in WORDS_ALONE -> Unit
            ABILITIES_ON_ONE_LINE.matches(s) -> out += ONE_ABILITY.findAll(s).map { it.value }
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
    return out
}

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

private const val FOOTER = "System Reference Document 5.2.1"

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
