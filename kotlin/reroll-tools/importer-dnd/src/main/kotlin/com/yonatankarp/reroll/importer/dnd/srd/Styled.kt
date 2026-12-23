package com.yonatankarp.reroll.importer.dnd.srd

/**
 * A [paragraph] in Markdown: an entry's kind line (the chapter's [entry]) in italics; in a [statBlock] a creature's
 * name and kind as a heading and its kind line, a stat block's part as a heading and its labelled lines with the
 * label in bold; a list's item as one; a spell's labelled line with the label in bold; a run-in heading in bold
 * italics.
 */
internal fun styled(paragraph: String, statBlock: Boolean, entry: Regex?): String {
    val p = paragraph
    if (p in KIND_LINES || p.startsWith("Creature Type: ")) return "*$p*"
    if (entry != null && entry.containsMatchIn(p) && p.length < 120 && !p.endsWith(".")) return "*$p*"
    if (statBlock) {
        val named = NAMED_CREATURE.matchEntire(p)
        if (named != null && CREATURE.containsMatchIn(named.groupValues[2])) return "#### ${named.groupValues[1].trim()}\n\n*${named.groupValues[2]}*"
        if (CREATURE.containsMatchIn(p) && p.length < 90) return "*$p*"
        if (p in STAT_PARTS) return "#### $p"
    }
    if (p.startsWith("•")) return "- " + p.drop(1).trim()
    SPELL_LABELS.firstOrNull { p.startsWith("$it ") }?.let { return "**$it** ${p.drop(it.length + 1)}" }
    if (statBlock) STAT_LABELS.firstOrNull { p.startsWith("$it ") }?.let { return "**$it** ${p.drop(it.length + 1)}" }
    val heading = runIn(p) ?: return p
    return "***$heading.*** ${p.drop(heading.length + 2)}"
}

/** The line under an entry's name that says what kind of thing it is, which reads like a heading. */
internal val KIND_LINES = setOf("Inhaled Poison", "Contact Poison", "Ingested Poison", "Injury Poison", "Magical Contagion")

// A stat block's creature named on the line of its size, type and alignment, as a spell's summoned creature is.
private val NAMED_CREATURE = Regex("""(?U)^((?:[A-Z][\w’'-]* ?){1,5}) ((?:Tiny|Small|Medium|Large|Huge|Gargantuan)\b[^.]*, [A-Z][\w ]+)$""")
