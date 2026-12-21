package com.yonatankarp.reroll.yaml.library

private const val UNCLASSIFIED = "unclassified"
private val ALWAYS_STRUCTURAL = pattern("""^(?:chapter|appendix|part)\s+\w+\b|^credits$""")

/** A map key, such as "B12. Treasure Room" or "Area 3a: Gate". */
internal val KEYED = pattern("""^(?:Area\s+)?[A-Z]{0,2}\d{1,3}(?:[a-z](?:\s*[–-]\s*[a-z])?)?\s*[.:]\s*\S""", ignoreCase = false)
private val SITE_PART = Regex("(?:Features|Locations)$")

/**
 * What each of a [book]'s [headings] is, in reading order across its files, the book of an [edition] read by its
 * [coverage] rules, or by none: linked by an entity naming it ([linkedBy]) or by the coverage file, else structural by
 * its wording, else as the book's first rule that applies decides, each matching an entity among its own kinds, else
 * linked to the entity [index] finds by its name, else unclassified.
 */
fun classifyBook(
    book: String,
    edition: String,
    coverage: CoverageFile?,
    headings: List<Heading>,
    index: EntityIndex,
    linkedBy: Map<String, String>,
): List<Verdict> {
    val links = coverage?.links.orEmpty().toMap()
    fun scope(kinds: List<String>?, asked: Boolean = false) = EntityIndex.Scope(book, edition, kinds, asked, coverage?.adventure)
    val plain = headings.map { index.match(it.text, scope(null)) }
    fun below(at: Int): List<Int> {
        val level = headings[at].level
        return (at + 1 until headings.size).takeWhile { headings[it].level > level }
    }
    fun decide(heading: Heading, kind: String): Verdict =
        if (kind == STRUCTURAL) Verdict.Structural(heading) else Verdict.Missing(heading, kind)

    return headings.mapIndexed { at, heading ->
        val explicit = (listOfNotNull(linkedBy[heading.id]) + links[heading.id].orEmpty()).firstNotNullOfOrNull { index.byId[it] }
        if (explicit != null) return@mapIndexed Verdict.Linked(heading, explicit)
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
            // A heading the rule says names an entity of a kind links only to an entity of that kind.
            val named = if (what == STRUCTURAL) plain[at] else match(listOf(what))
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
