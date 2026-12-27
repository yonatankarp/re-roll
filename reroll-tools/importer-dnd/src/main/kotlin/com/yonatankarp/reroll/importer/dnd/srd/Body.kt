package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The Markdown blocks of a section's [lines] in [range]: its prose as paragraphs and each of the [tables] in it as a
 * table, a paragraph a table cut in two made whole; a [statBlock], or any section with ability rows, set as a stat
 * block, its abilities as one table.
 */
internal fun sectionBlocks(lines: List<String>, range: IntRange, tables: List<IntRange>, entry: Regex?, statBlock: Boolean): List<String> {
    val block = statBlock || lines.slice(range).any { ABILITY_ROW.matches(it) }
    val blocks = mutableListOf<String>()
    var at = range.first
    fun prose(until: Int) {
        val paragraphs = paragraphsOf(lines.subList(at, until), block, entry).map { styled(it, block, entry) }.toMutableList()
        carry(blocks, paragraphs)
        blocks += paragraphs
    }
    for (table in tables) {
        if (table.last < range.first || table.first > range.last) continue
        val from = maxOf(table.first, range.first)
        val to = minOf(table.last, range.last)
        prose(from)
        blocks += tableBlocks(lines.subList(from, to + 1))
        at = to + 1
    }
    prose(range.last + 1)
    return if (block) withAbilityTable(blocks) else blocks
}

// The first of [paragraphs] run on into the last paragraph of [blocks] before a table, where it goes on from it.
private fun carry(blocks: MutableList<String>, paragraphs: MutableList<String>) {
    if (paragraphs.isEmpty() || !lowerStart(paragraphs[0])) return
    val last = blocks.indices.lastOrNull { !blocks[it].startsWith("|") && !blocks[it].startsWith("#") } ?: return
    if (!ended(blocks[last])) blocks[last] = join(blocks[last], paragraphs.removeAt(0))
}
