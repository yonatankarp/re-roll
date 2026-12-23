package com.yonatankarp.reroll.importer.dnd.srd

/**
 * [blocks] with each paragraph that a heading or a box set inside it cut off, one starting in lower case after a
 * sentence ended or a table, run on into a paragraph left unended before it: the last paragraph of [blocks] before
 * it, or else of the [before] sections', the nearest first; where none is, into the block just before it, a table's
 * last cell.
 */
internal fun mendCuts(blocks: MutableList<String>, before: List<MutableList<String>>) {
    for (n in blocks.indices.reversed()) {
        if (n >= blocks.size || !lowerStart(blocks[n])) continue
        if (n > 0 && !ended(blocks[n - 1]) && !blocks[n - 1].startsWith("|") && !blocks[n - 1].startsWith("#")) continue
        val open = unended(listOf(blocks to n) + before.reversed().map { it to it.size })
        val cut = when {
            open != null -> blocks.removeAt(n)
            n > 0 -> blocks.removeAt(n)
            else -> continue
        }
        if (open != null) {
            val (holder, at) = open
            holder[at] = join(holder[at], cut)
        } else if (blocks[n - 1].startsWith("|")) {
            blocks[n - 1] = blocks[n - 1].trimEnd(' ', '|') + " " + cut + " |"
        } else {
            blocks[n - 1] = join(blocks[n - 1], cut)
        }
    }
}

// The list and place of the first last paragraph before its limit, place by place, that was left unended; or null.
private fun unended(places: List<Pair<MutableList<String>, Int>>): Pair<MutableList<String>, Int>? = places.firstNotNullOfOrNull { (blocks, limit) ->
    val at = (limit - 1 downTo 0).firstOrNull { !NOT_PARAGRAPH.any(blocks[it]::startsWith) }
    if (at == null || ended(blocks[at])) null else blocks to at
}

// What a block that is no paragraph starts with: a table, a heading, an emphasis or a list's item.
private val NOT_PARAGRAPH = listOf("|", "#", "*", "-")
