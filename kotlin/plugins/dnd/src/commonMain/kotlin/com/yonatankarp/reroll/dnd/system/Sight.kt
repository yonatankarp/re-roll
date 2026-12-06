package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// What stands between creatures in a fight, and what a creature can see of another.

/**
 * The feet between two creatures in this fight. One with no square (the map had no room for it) is taken to stand
 * with everyone, 0 feet from all.
 */
internal fun DndState.feetBetween(one: Actor, other: Actor): Int {
    val positions = combat?.placement?.positions.orEmpty()
    val from = positions[one.id] ?: return 0
    val to = positions[other.id] ?: return 0
    return from.feetTo(to)
}

/**
 * The cover [target] has against what [from] aims at it: the ground's, and half from each living creature standing
 * between them. None when either has no square.
 */
internal fun DndState.coverAgainst(from: Actor, target: Actor): Cover {
    val combat = combat ?: return Cover.None
    val positions = combat.placement.positions
    val start = positions[from.id] ?: return Cover.None
    val end = positions[target.id] ?: return Cover.None
    return coverBetween(start, end, setOf(from.id, target.id))
}

/**
 * The cover something on [to] has against what comes from [from]: the ground's, and half from each living creature
 * standing between them other than those [leaving] the count, as the two the line runs between.
 */
internal fun DndState.coverBetween(from: Square, to: Square, leaving: Set<ActorId>): Cover {
    val combat = combat ?: return Cover.None
    val positions = combat.placement.positions
    val between = actors.values.filter { it.id !in leaving && !it.isDead }.mapNotNull { positions[it.id] }.toSet()
    return combat.terrain.cover(from, to, between)
}

/**
 * Whether this creature is Frightened of something it can see. Out of a fight, and for a creature with no square or a
 * fear whose source is not in the run, every fear counts; in a fight, a source counts while it has a square, lives,
 * and is not behind Total Cover from the creature (a fear the creature gave itself always does).
 */
internal fun Actor.frightenedInSight(state: DndState): Boolean = effects.any { effect ->
    if (effect.what != ActiveEffect.What.Has(Condition.Frightened)) return@any false
    val source = state.actors[effect.caster]
    val positions = state.combat?.placement?.positions
    if (positions == null || source == null || positions[id] == null) return@any true
    positions[source.id] != null && !source.isDead && state.coverAgainst(this, source) != Cover.Total
}
