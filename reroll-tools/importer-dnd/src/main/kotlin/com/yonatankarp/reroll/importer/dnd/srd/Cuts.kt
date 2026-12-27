package com.yonatankarp.reroll.importer.dnd.srd

/**
 * [blocks] with each paragraph that a heading or a box set inside it cut off, one starting in lower case after a
 * sentence ended or a table, run on into a paragraph left unended before it: the last paragraph of [blocks] before
 * it, or else of the [before] sections', the nearest first; where none is, into the block just before it, a table's
 * last cell. A damage type a page set apart from its roll goes back after it.
 */
internal fun mendCuts(blocks: MutableList<String>, before: List<MutableList<String>>) {
    for (n in blocks.indices.reversed()) {
        if (n >= blocks.size) continue
        // A roll's damage type that a page break set apart goes back after its roll: "10 (3d6)" and "Thunder damage, …".
        if (n > 0 && DAMAGE_GOES_ON.containsMatchIn(blocks[n]) && ROLL_AT_END.containsMatchIn(blocks[n - 1])) {
            blocks[n - 1] = join(blocks[n - 1], blocks.removeAt(n))
            continue
        }
        if (!lowerStart(blocks[n])) continue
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

// A paragraph that goes on with a roll's damage type, and one that ends with a damage roll.
private val DAMAGE_GOES_ON = Regex("""^(Acid|Bludgeoning|Cold|Fire|Force|Lightning|Necrotic|Piercing|Poison|Psychic|Radiant|Slashing|Thunder) damage\b""")
private val ROLL_AT_END = Regex("""(\d+ \(\d+d\d+(?: [+−-] \d+)?\)|\d+d\d+(?: [+−-] \d+)?| plus)$""")
