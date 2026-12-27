package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.sight.coverBetween
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState

// Where a creature the rules play steps to: nearer the foes it can hurt.

/**
 * Where [actor] should step to: within its farthest attack's reach (of one with a use left) of the nearest foe still
 * standing that its side knows of, by the shortest walk; null when no square it can move to gets it any closer than it
 * is. With no such foe on the map, a party member in fog steps to look for one ([searchStep]). [toward] a foe it means
 * to attack, only that foe counts, at the reach of the attack it means to make.
 *
 * How far a square is from a foe: nothing when the foe is in reach with a line to it, else the walk still to go, round
 * the walls and through difficult terrain (the ground a spell roughened too), less the reach; a foe in reach but behind Total Cover counts the whole walk,
 * so the creature goes round the wall until it has a line. Of the squares that get it closest, it takes the one off
 * difficult terrain (shallow water among it) and nearest, in the order the squares are found; one that fights from farther than 10 feet first
 * wants the most cover from its foes.
 */
internal fun DndState.stepToward(actor: Actor, rulebook: Rulebook, toward: Toward? = null): Square? {
    val combat = combat ?: return null
    val positions = combat.placement.positions
    val here = positions[actor.id] ?: return null
    val reach = toward?.reach ?: actor.knownActions(rulebook).filter { actor.hasUseOf(it.id, rulebook) }
        .maxOfOrNull { reachOf(actor, it, rulebook) } ?: return null
    val meant = toward?.let { listOf(it.foe) } ?: knownFoes(actor.side, rulebook)
    val foes = meant.mapNotNull { foe -> positions[foe.id]?.let { foe to it } }
    // With no foe in sight, a party member goes looking for one.
    if (foes.isEmpty()) return if (toward == null) searchStep(actor, rulebook) else null
    val terrain = ground
    val swims = actor.swimSpeed(rulebook) != null
    val walks = foes.associate { (foe, at) -> foe.id to lazy { terrain.walksFrom(at, swims) } }
    fun walk(from: Square, foe: Actor, at: Square): Int =
        if (terrain.walls.squares.isEmpty()) from.feetTo(at) else walks.getValue(foe.id).value[from] ?: UNREACHABLE
    fun gap(from: Square): Int = foes.minOf { (foe, at) ->
        when {
            from.feetTo(at) > reach -> maxOf(0, walk(from, foe, at) - reach)
            coverBetween(from, at, setOf(actor.id, foe.id)) == Cover.Total -> walk(from, foe, at)
            else -> 0
        }
    }
    val now = gap(here)
    val gaps = actor.squaresToMove(this, rulebook).map { it.reach to gap(it.reach.square) }
    val closest = gaps.minOfOrNull { (_, gap) -> gap } ?: return null
    if (closest >= now) return null
    val ranged = reach > MELEE_REACH
    fun coverFromFoes(square: Square) =
        foes.sumOf { (foe, at) -> coverBetween(at, square, setOf(actor.id, foe.id)).acBonus }
    return gaps.filter { (_, gap) -> gap == closest }.map { (reached, _) -> reached }
        .sortedWith(
            compareByDescending<Terrain.Reach> { if (ranged) coverFromFoes(it.square) else 0 }
                .thenBy { if (terrain.isDifficult(it.square)) 1 else 0 }
                .thenBy { it.feet },
        )
        .first().square
}

/** The foe a creature means to attack, and how far the attack it means to make reaches. */
internal data class Toward(val foe: Actor, val reach: Int)

/** Whether, standing on [square], [actor] would have a foe in reach of an attack it can make with its action. */
internal fun DndState.reachesFrom(actor: Actor, square: Square, rulebook: Rulebook): Boolean =
    actor.attacks(apply(DndEvent.Moved(actor.id, square, 0)), rulebook).isNotEmpty()

/** A walk that never gets there. */
private const val UNREACHABLE = Int.MAX_VALUE

/** The farthest a melee attack reaches: a creature that attacks from farther fights from range. */
private const val MELEE_REACH = 10
