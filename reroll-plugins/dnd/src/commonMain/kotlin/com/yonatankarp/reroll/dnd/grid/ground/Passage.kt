package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.creature.size.Size

/**
 * The other creatures' spaces a creature may move through besides those every creature may, as a trait of its stat
 * block or its species prints it: any creature's ([Creatures.Any], as an air elemental's Air Form), or one of a larger
 * size than its own ([Creatures.Larger], as Halfling Nimbleness); and through [walls], as a ghost's Incorporeal
 * Movement, or no creature's at all (null). Where it is [costly], every creature's space and every wall it passes is
 * Difficult Terrain to it; otherwise a foe's space it passes is, as for any creature. It still can't end a move where
 * another stands. With [squeeze] it slips through a gap as narrow as 1 inch at no extra cost, as an ooze's Amorphous,
 * cutting the corner where two walls meet.
 */
data class Passage(
    val creatures: Creatures?,
    val walls: Boolean = false,
    val costly: Boolean = false,
    val squeeze: Boolean = false,
) {
    /** Whose spaces it may move through. */
    enum class Creatures {
        Any,
        Larger,
    }

    /**
     * Whether a creature of [own] size may move through the space of one of [other] size by this passage: never where
     * it passes no creature, nor where either size is unknown for one of a larger size only, so a size never lets it pass
     * where it might not.
     */
    fun passes(own: Size?, other: Size?): Boolean = when (creatures) {
        null -> false
        Creatures.Any -> true
        Creatures.Larger -> own != null && other != null && other > own
    }
}
