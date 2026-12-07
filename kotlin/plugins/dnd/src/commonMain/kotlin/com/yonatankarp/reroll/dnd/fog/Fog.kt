package com.yonatankarp.reroll.dnd.fog

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.sight.SensesOf
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.sees
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// The fog of war on a battle map cropped from a picture: what the party sees now and has seen of the picture, and
// which foes it knows of. The party's side knows only what it sees; the monsters, as the DM's side, know everything.

/** What the party sees right now: the [squares] in its sight, and the [foes] it sees. */
internal class PartySight(val squares: Set<Square>, val foes: Set<ActorId>)

/** Whether this fight hides from the party what it has not seen: one on a map cropped from a picture. */
internal val DndState.fogged: Boolean get() = combat?.picture != null

/**
 * The squares in line of sight from [from], walls and all, found outward from it: a square counts unless it has Total
 * Cover from there, and only open squares lead on.
 */
private fun Terrain.lineOfSight(from: Square): Set<Square> {
    val seen = mutableSetOf(from)
    val tried = mutableSetOf(from)
    val open = ArrayDeque(listOf(from))
    while (open.isNotEmpty()) {
        val at = open.removeLast()
        for (dy in -1..1) {
            for (dx in -1..1) {
                val x = at.x + dx
                val y = at.y + dy
                if (x < 0 || y < 0 || x >= grid.width || y >= grid.height) continue
                val next = Square(x, y)
                if (!tried.add(next) || cover(from, next, emptySet()) == Cover.Total) continue
                seen += next
                if (next !in walls.squares) open.addLast(next)
            }
        }
    }
    return seen
}

/** The squares [viewer] sees standing on [at]: those in line of sight, and of them only those it sees by the light. */
internal fun DndState.seenFrom(viewer: Actor, at: Square, senses: SensesOf): Set<Square> {
    val terrain = combat?.terrain ?: return emptySet()
    val sight = terrain.lineOfSight(at)
    return if (terrain.allBright) sight else sight.filterTo(mutableSetOf()) { sees(viewer, it, senses, from = at) }
}

/**
 * What the party sees now, fog or none: every square each party member standing on the map sees, and each foe on the
 * map it sees, on a square in that sight or along a line either way between it and a party member who sees its
 * square. A foe that hid is seen only by a party member whose Blindsight or Truesight reaches it.
 */
internal fun DndState.partySight(senses: SensesOf): PartySight {
    val combat = combat ?: return PartySight(emptySet(), emptySet())
    val positions = combat.placement.positions
    val viewers = actors.values.filter { it.side == Actor.Side.Party && !it.isDown }
        .mapNotNull { viewer -> positions[viewer.id]?.let { viewer to it } }
    val squares = viewers.flatMapTo(mutableSetOf()) { (viewer, at) -> seenFrom(viewer, at, senses) }
    fun inView(at: Square) = viewers.any { (viewer, from) ->
        (combat.terrain.cover(from, at, emptySet()) != Cover.Total ||
            combat.terrain.cover(at, from, emptySet()) != Cover.Total) && sees(viewer, at, senses)
    }
    val foes = mutableSetOf<ActorId>()
    for (foe in actors.values) {
        val at = positions[foe.id]
        if (foe.side == Actor.Side.Party || at == null) continue
        val found = viewers.any { (viewer, _) -> senses.sensesOf(viewer).seesInvisibleAt(feetBetween(viewer, foe)) }
        if (foe.hiddenAt != null && !found) continue
        if (at in squares || inView(at)) {
            foes += foe.id
            squares += at
        }
    }
    return PartySight(squares, foes)
}

/**
 * Who [side] knows of: the monsters know everyone, and so does the party in a fight with no fog; in fog the
 * party knows itself and the foes it sees now.
 */
internal fun DndState.knownBy(side: Actor.Side, senses: SensesOf): (Actor) -> Boolean {
    if (side != Actor.Side.Party || !fogged) return { true }
    val seen = partySight(senses).foes
    return { it.side == Actor.Side.Party || it.id in seen }
}
