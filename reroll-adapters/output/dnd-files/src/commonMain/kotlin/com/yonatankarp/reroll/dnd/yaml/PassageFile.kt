package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

private val CREATURES = mapOf("any" to Passage.Creatures.Any, "larger" to Passage.Creatures.Larger)

/**
 * A `moveThrough` passive, of a species' trait or a stat block: the creatures whose spaces it passes. Passing walls, at a
 * cost, through narrow gaps, letting others into its space (`open`) or across difficult terrain freely are told, and the
 * passive left out whole; so is one that passes no creature.
 */
internal fun Keys.passage(): Passage? {
    val creatures = optional("creatures", Values.oneOf(CREATURES))
    notPlayedWhenTrue("walls", "costly", "squeeze", "open", "terrain")
    if (!allPlayed) return null
    return creatures?.let(::Passage) ?: tellWhole("moveThrough")
}
