package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

private val CREATURES = mapOf("any" to Passage.Creatures.Any, "larger" to Passage.Creatures.Larger)

/**
 * A `moveThrough` passive, of a species' trait or a stat block: the creatures whose spaces it passes, the walls it passes
 * besides, whether each costs as Difficult Terrain, and whether it squeezes through narrow gaps freely. Passing walls
 * without passing creatures is a burrower's, through earth and stone by a Burrow Speed the rules do not play, so it is
 * told; so are letting others into its space (`open`), crossing difficult terrain freely, and a passage held only while
 * something is so (`while`, `whileAspect`), which the rules would otherwise play always, each leaving the passive out
 * whole, and one that does none of these.
 */
internal fun Keys.passage(): Passage? {
    val creatures = optional("creatures", Values.oneOf(CREATURES))
    val walls = optional("walls", Values.trueOrFalse) == true
    val costly = optional("costly", Values.trueOrFalse) == true
    val squeeze = optional("squeeze", Values.trueOrFalse) == true
    notPlayedWhenTrue("open", "terrain")
    notPlayed("while", "whileAspect")
    if (walls && creatures == null) tellAt("walls", "walls")
    if (!allPlayed) return null
    if (creatures == null && !squeeze) return tellWhole("moveThrough")
    return Passage(creatures, walls, costly, squeeze)
}
