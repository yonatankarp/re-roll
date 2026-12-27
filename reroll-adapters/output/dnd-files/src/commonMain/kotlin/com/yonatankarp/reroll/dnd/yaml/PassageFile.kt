package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

private val CREATURES = mapOf("any" to Passage.Creatures.Any, "larger" to Passage.Creatures.Larger)

/**
 * A `moveThrough` passive, of a species' trait or a stat block: the creatures whose spaces it passes, the walls it passes
 * besides, and whether each costs as Difficult Terrain. Passing walls without passing creatures is a burrower's, through
 * earth and stone by a Burrow Speed the rules do not play, so it is told; so are narrow gaps, letting others into its
 * space (`open`) and crossing difficult terrain freely, each leaving the passive out whole, and one that passes no
 * creature.
 */
internal fun Keys.passage(): Passage? {
    val creatures = optional("creatures", Values.oneOf(CREATURES))
    val walls = optional("walls", Values.trueOrFalse) == true
    val costly = optional("costly", Values.trueOrFalse) == true
    notPlayedWhenTrue("squeeze", "open", "terrain")
    if (walls && creatures == null) tellAt("walls", "walls")
    if (!allPlayed) return null
    return creatures?.let { Passage(it, walls, costly) } ?: tellWhole("moveThrough")
}
