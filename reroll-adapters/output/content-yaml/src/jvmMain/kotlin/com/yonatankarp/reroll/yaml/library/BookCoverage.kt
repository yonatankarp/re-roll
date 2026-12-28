package com.yonatankarp.reroll.yaml.library

private const val UNCLASSIFIED = "unclassified"
private val ALWAYS_STRUCTURAL = pattern("""^(?:chapter|appendix|part)\s+\w+\b|^credits$""")

/** A map key, such as "B12. Treasure Room" or "Area 3a: Gate". */
internal val KEYED = pattern("""^(?:Area\s+)?[A-Z]{0,2}\d{1,3}(?:[a-z](?:\s*[–-]\s*[a-z])?)?\s*[.:]\s*\S""", ignoreCase = false)
private val SITE_PART = Regex("(?:Features|Locations)$")

/** The kind a heading printing a table rolled on should link, whatever rule calls it structural. */
private const val TABLE = "table"

/** The kind a heading printing a stat block should link, whatever rule calls it structural. */
private const val MONSTER = "monster"

// The lines every stat block opens with, of either edition: its Armor Class, its Hit Points and its Speed, each a
// line's label, bold, quoted, in a table's cell or bare. A summoned creature's Hit Points may be no number.
private val STAT_LINES = listOf("""(?:AC|Armor Class)[\s*_:]*\d""", """(?:HP|Hit Points)\b""", """Speed[\s*_:]*\d""")
    .map { Regex("""^[ \t*_>|]*$it""", RegexOption.MULTILINE) }

// A Markdown table's heading row whose first cell is a die, as `d6`, `1d100` or `d%`.
private val DIE_FIRST = Regex("""^\|[\s*_`]*\d*d(?:\d+|%)[\s*_`]*\|""", RegexOption.IGNORE_CASE)

// Whether a heading's [body] prints a table rolled on: a Markdown table whose heading row starts with a die.
private fun printsRollTable(body: String): Boolean {
    var inTable = false
    for (line in body.lines().map(String::trim)) {
        val row = line.startsWith("|")
        if (row && !inTable && DIE_FIRST.containsMatchIn(line)) return true
        inTable = row
    }
    return false
}

/**
 * What each of a [book]'s [headings] is, in reading order across its files, the book of an [edition] read by its
 * [coverage] rules, or by none: linked to every entity naming it ([linkedBy]) and every one the coverage file links it
 * to, else structural by its wording, else as the book's first rule that applies decides, each matching an entity among
 * its own kinds and a structural one none, else, where no rule decides, linked to the entity [index] finds by its name,
 * else unclassified.
 * A heading called structural that prints a stat block is missing its monster, and one that prints a table rolled on,
 * its first column a die, its table.
 */
fun classifyBook(
    book: String,
    edition: String,
    coverage: CoverageFile?,
    headings: List<Heading>,
    index: EntityIndex,
    linkedBy: Map<String, List<String>>,
): List<Verdict> {
    val links = coverage?.links.orEmpty().toMap()
    fun scope(kinds: List<String>?, asked: Boolean = false) = EntityIndex.Scope(book, edition, kinds, asked, coverage?.adventure)
    val plain = headings.map { index.match(it.text, scope(null)) }
    fun below(at: Int): List<Int> {
        val level = headings[at].level
        return (at + 1 until headings.size).takeWhile { headings[it].level > level }
    }

    // A stat block or a roll table no entry links can't hide behind a rule that calls its heading structural
    // (re-roll#275, re-roll#276): a reprint's heading is linked to the entry that holds it.
    fun decide(heading: Heading, kind: String): Verdict = when {
        kind != STRUCTURAL -> Verdict.Missing(heading, kind)
        STAT_LINES.all { it.containsMatchIn(heading.body) } -> Verdict.Missing(heading, MONSTER)
        printsRollTable(heading.body) -> Verdict.Missing(heading, TABLE)
        else -> Verdict.Structural(heading)
    }

    return headings.mapIndexed { at, heading ->
        val explicit = (linkedBy[heading.id].orEmpty() + links[heading.id].orEmpty()).distinct().mapNotNull { index.byId[it] }
        if (explicit.isNotEmpty()) return@mapIndexed Verdict.Linked(heading, explicit.first(), explicit.drop(1))
        if (ALWAYS_STRUCTURAL.containsMatchIn(heading.text)) return@mapIndexed decide(heading, STRUCTURAL)
        for (rule in coverage?.rules.orEmpty()) {
            if (!rule.applies(heading)) continue
            // Its own edition's entity first, then the reprint the rule names.
            fun match(kinds: List<String>?, asked: Boolean = false) =
                index.match(heading.text, scope(kinds, asked))
                    ?: rule.reprints?.let { index.match(heading.text, scope(kinds, asked).copy(edition = it)) }
            if (rule.family != null) {
                val one = index.match(heading.text, scope(listOf(rule.family)))
                if (one != null && below(at).count { plain[it] != null } <= 1) return@mapIndexed Verdict.Linked(heading, one)
            }
            if (rule.site != null && below(at).any { SITE_PART.containsMatchIn(headings[it].text) || KEYED.containsMatchIn(headings[it].text) }) {
                return@mapIndexed decide(heading, rule.site)
            }
            val hit = when (val matched = rule.match) {
                null -> null
                CoverageFile.Match.AnyKind -> match(null, true)
                is CoverageFile.Match.Kinds -> match(matched.kinds, true)
            }
            if (hit != null) return@mapIndexed Verdict.Linked(heading, hit)
            val what = rule.`is` ?: continue
            // A heading the rule says names an entity of a kind links only to an entity of that kind, and one it calls
            // structural to none: a shared name alone ("Treasure", "Light") is no link (re-roll#276).
            val named = if (what == STRUCTURAL) null else match(listOf(what))
            return@mapIndexed if (named != null) Verdict.Linked(heading, named) else decide(heading, what)
        }
        plain[at]?.let { Verdict.Linked(heading, it) } ?: decide(heading, UNCLASSIFIED)
    }
}

// Whether the rule applies to the heading: its section in range, its level among the rule's, a map key where asked,
// and its text found by the rule's pattern.
private fun CoverageFile.Rule.applies(heading: Heading): Boolean {
    val section = heading.file.take(4)
    if (sections != null && (section < sections.first || section > sections.second)) return false
    if (levels != null && heading.level !in levels) return false
    if (keyed && !KEYED.containsMatchIn(heading.text)) return false
    return this.heading?.containsMatchIn(heading.text) ?: true
}
