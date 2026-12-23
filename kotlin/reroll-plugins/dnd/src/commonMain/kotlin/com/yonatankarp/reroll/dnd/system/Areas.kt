package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.area.Area
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverBetween
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Where a spell's area can be aimed, and whom it catches there.

/** A [square] an area can be aimed at, the creatures it would have [caught] there, and what that [score]s for its caster. */
internal class AreaAim(val square: Square, caught: List<Actor>, val score: Int) {
    val caught: List<Actor> = caught.toList()
}

/**
 * Where [caster] can aim [spell]'s [area], with whom it would catch there among those its side knows of, the best for
 * the caster first and the first of equals first; none for a caster with no square. A sphere is aimed at any square
 * on the map within the spell's range (row by row), catching every creature in it, the caster too, scored as a cube
 * from the caster is; a sphere of the caster's choice catches foes alone (those the caster sees, for a spell of seen
 * creatures), each counting 1 (a foe caught is always one
 * still standing: a foe at 0 Hit Points is dead). A cube from the caster is aimed at one of the caster's neighbours on
 * the map, clockwise from north, catching every creature in it: each foe counts 1, and each of the caster's own side 2
 * against (the caster itself stands outside its own cube). A cube of rough ground is aimed at any square within the
 * spell's range (row by row), catching every creature in it but the caster, scored as a cube from the caster is.
 */
internal fun DndState.aimsFor(caster: Actor, spell: Spell, area: Spell.Resolution.Save.Area, rulebook: Rulebook): List<AreaAim> {
    val combat = combat ?: return emptyList()
    val origin = combat.placement.positions[caster.id] ?: return emptyList()
    val known = knownBy(caster.side, rulebook)
    val grid = combat.placement.grid
    val aims = when (area) {
        is Spell.Resolution.Save.Sphere -> if (area.chosen) {
            val foes = everyoneIn().filter { it.side != caster.side }.filter(known).filter(choosableBy(caster, spell, rulebook))
            squaresWithin(spell.range, origin).map { square -> foes.filter { covers(area, square, it) }.let { AreaAim(square, it, it.size) } }
        } else {
            val everyone = everyoneIn().filter(known)
            squaresWithin(spell.range, origin).map { square -> everyone.filter { covers(area, square, it) }.let { AreaAim(square, it, scoreOf(caster, it)) } }
        }
        is Spell.Resolution.Save.Cube -> {
            val everyone = everyoneIn().filter(known)
            Direction.entries.filter { origin.x + it.dx in 0 until grid.width && origin.y + it.dy in 0 until grid.height }
                .map { Square(origin.x + it.dx, origin.y + it.dy) }
                .map { square -> everyone.filter { covers(area, origin, square, it) }.let { AreaAim(square, it, scoreOf(caster, it)) } }
        }
        is Spell.Resolution.Save.RoughCube -> {
            val others = everyoneIn().filter { it.id != caster.id }.filter(known)
            squaresWithin(spell.range, origin)
                .map { square -> others.filter { covers(area, square, it) }.let { AreaAim(square, it, scoreOf(caster, it)) } }
        }
    }
    return aims.sortedByDescending { it.score }
}

/**
 * Whom [caster]'s [area] of [spell] aimed at [square] catches, in the Initiative order: the creatures alive within
 * it, not one behind Total Cover from the square it was aimed at; of either side (the caster too in a sphere, but a
 * cube of rough ground never its caster), but in a sphere of the caster's choice only its foes, seen or not unless the
 * spell chooses only those its caster sees ([choosableBy]).
 */
internal fun DndState.caughtBy(caster: Actor, spell: Spell, area: Spell.Resolution.Save.Area, square: Square, rulebook: Rulebook): List<Actor> =
    when (area) {
        is Spell.Resolution.Save.Sphere -> {
            val chosen = choosableBy(caster, spell, rulebook)
            everyoneIn().filter { creature -> covers(area, square, creature) && unwalled(caster, square, creature) }
                .filter { creature -> !area.chosen || creature.side != caster.side && chosen(creature) }
        }
        is Spell.Resolution.Save.Cube -> {
            val origin = checkNotNull(squareOf(caster)) { "${caster.id.value} aims from no square" }
            everyoneIn().filter { creature -> covers(area, origin, square, creature) && unwalled(caster, square, creature) }
        }
        is Spell.Resolution.Save.RoughCube ->
            everyoneIn().filter { creature -> creature.id != caster.id && covers(area, square, creature) && unwalled(caster, square, creature) }
    }

/** Whether [creature] is not behind Total Cover from [square], where [caster]'s area spreads from. */
internal fun DndState.unwalled(caster: Actor, square: Square, creature: Actor): Boolean =
    coverBetween(square, checkNotNull(squareOf(creature)), setOf(caster.id, creature.id)) != Cover.Total

/** The squares of the fight's map within [feet] of [origin], row by row. */
private fun DndState.squaresWithin(feet: Int, origin: Square): List<Square> {
    val grid = checkNotNull(combat).placement.grid
    return (0 until grid.height).flatMap { y -> (0 until grid.width).map { x -> Square(x, y) } }.filter { origin.feetTo(it) <= feet }
}

/** The squares of the fight's map a cube of [side] feet aimed at [at] spans. */
internal fun DndState.cubeSquares(side: Int, at: Square): Set<Square> {
    val grid = checkNotNull(combat).placement.grid
    val cube = Area.aimedAt(Area.Shape.Cube(side), at, at)
    return (0 until grid.height).flatMap { y -> (0 until grid.width).map { x -> Square(x, y) } }.filterTo(mutableSetOf()) { it in cube }
}

/** Who an area aimed at a square catches, in words: "catches g1 and g2", or "catches nobody". */
internal fun describeCaught(caught: List<ActorId>): String {
    val names = caught.map { it.value }
    return when (names.size) {
        0 -> "catches nobody"
        1 -> "catches ${names.single()}"
        else -> "catches ${names.dropLast(1).joinToString(", ")} and ${names.last()}"
    }
}

/** What catching [caught] scores for [caster]: each foe 1, each of its own side 2 against. */
private fun scoreOf(caster: Actor, caught: List<Actor>): Int = caught.sumOf { if (it.side == caster.side) OWN_SIDE else 1 }

/** Everyone in the fight an area could catch, in the Initiative order: the living, with a square. */
private fun DndState.everyoneIn(): List<Actor> = combat?.order.orEmpty().map(actors::getValue)
    .filter { !it.isDead && squareOf(it) != null }

/** Whether [creature] stands within [sphere] aimed at [square]. */
private fun DndState.covers(sphere: Spell.Resolution.Save.Sphere, square: Square, creature: Actor): Boolean {
    val at = squareOf(creature) ?: return false
    return square.feetTo(at) <= sphere.radius
}

/** Whether [creature] stands within [cube] aimed at [square]. */
private fun DndState.covers(cube: Spell.Resolution.Save.RoughCube, square: Square, creature: Actor): Boolean {
    val at = squareOf(creature) ?: return false
    return at in Area.aimedAt(Area.Shape.Cube(cube.side), square, square)
}

/** Whether [creature] stands within [cube] from [origin], aimed at its neighbour [square]. */
private fun DndState.covers(cube: Spell.Resolution.Save.Cube, origin: Square, square: Square, creature: Actor): Boolean {
    val at = squareOf(creature) ?: return false
    val toward = checkNotNull(Direction.between(origin, square)) { "A cube from its caster is aimed at a neighbour" }
    return at in Area.fromSelf(Area.Shape.Cube(cube.side), origin, toward)
}

private const val OWN_SIDE = -2
