package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Where a spell's area can be aimed, and whom it catches there.

/** A [square] an area can be aimed at, the foes it would have [caught] there, and what that is worth to its caster. */
internal class AreaAim(val square: Square, caught: List<Actor>) {
    val caught: List<Actor> = caught.toList()

    /** Each foe caught counts 1 (a foe caught is always one still standing: a foe at 0 Hit Points is dead). */
    val score: Int get() = caught.size
}

/**
 * Every square on the map within [spell]'s range of [caster] (row by row), with the foes its [sphere] would catch there
 * among those its side knows of, the squares catching the most standing foes first and the first of equals first. None
 * for a caster with no square.
 */
internal fun DndState.aimsFor(caster: Actor, spell: Spell, sphere: Spell.Resolution.Save.Sphere, rulebook: Rulebook): List<AreaAim> {
    val combat = combat ?: return emptyList()
    val origin = combat.placement.positions[caster.id] ?: return emptyList()
    val known = knownBy(caster.side, rulebook)
    val foes = areaPool(caster).filter(known)
    val grid = combat.placement.grid
    val squares = (0 until grid.height).flatMap { y -> (0 until grid.width).map { x -> Square(x, y) } }
        .filter { origin.feetTo(it) <= spell.range }
    return squares.map { square -> AreaAim(square, foes.filter { covers(sphere, square, it) }) }
        .sortedByDescending { it.score }
}

/**
 * The foes of [caster] a [sphere] aimed at [square] catches, in the Initiative order, seen or not, whatever cover they
 * have from the caster: alive and within it.
 */
internal fun DndState.caughtBy(caster: Actor, sphere: Spell.Resolution.Save.Sphere, square: Square): List<Actor> =
    areaPool(caster).filter { covers(sphere, square, it) }

/** Who an area aimed at a square catches, in words: "catches g1 and g2", or "catches nobody". */
internal fun describeCaught(caught: List<ActorId>): String {
    val names = caught.map { it.value }
    return when (names.size) {
        0 -> "catches nobody"
        1 -> "catches ${names.single()}"
        else -> "catches ${names.dropLast(1).joinToString(", ")} and ${names.last()}"
    }
}

/** The foes of [caster] in the fight an area could catch, in the Initiative order: the living, with a square. */
private fun DndState.areaPool(caster: Actor): List<Actor> = combat?.order.orEmpty().map(actors::getValue)
    .filter { it.side != caster.side && !it.isDead && combat?.placement?.positions?.get(it.id) != null }

/** Whether [creature] stands within [sphere] aimed at [square]. */
private fun DndState.covers(sphere: Spell.Resolution.Save.Sphere, square: Square, creature: Actor): Boolean {
    val at = combat?.placement?.positions?.get(creature.id) ?: return false
    return square.feetTo(at) <= sphere.radius
}
