package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Dragging the creatures a grappler holds wherever it walks out of their reach.

/** The living creatures [this] one holds in a grapple, each with a square, as they are listed in [state]. */
internal fun Actor.heldIn(state: DndState): List<Actor> {
    val positions = state.combat?.placement?.positions.orEmpty()
    return state.actors.values.filter { held ->
        held.id != id && positions[held.id] != null && !held.isDead && held.grapples().any { it.caster == id }
    }
}

/**
 * [walk] from [from] with [held] dragged along: on the squares the walk left behind, the last first, or else on those
 * around its end, the nearest the dragged creature first, each a free square within 5 feet of the end. Null when one
 * has nowhere to go.
 */
internal fun DndState.dragging(walk: Terrain.Reach, from: Square, held: List<Actor>): Walk? {
    val combat = combat ?: return null
    val positions = combat.placement.positions
    val moving = held.map { it.id }.toSet()
    val others = actors.values.filter { !it.isDead && it.id !in moving }.mapNotNull { positions[it.id] }
    val taken = (combat.terrain.walls.squares + walk.square + others - from).toMutableSet()
    val around = (-1..1).flatMap { dy -> (-1..1).mapNotNull { dx -> walk.square.step(dx, dy) } }
        .filter { it in combat.terrain.grid }
    val trail = walk.path.dropLast(1).reversed() + from
    val dragged = held.map { creature ->
        val at = checkNotNull(positions[creature.id]) { "${creature.id.value} has no square" }
        val to = (trail + around.sortedBy { it.feetTo(at) })
            .find { it !in taken && it.feetTo(walk.square) <= HOLDS } ?: return null
        taken += to
        Walk.Dragged(creature.id, to)
    }
    return Walk(walk, dragged)
}

/**
 * [dragged] coming along on [grappler]'s walk, each still held by it moved to its square without spending movement.
 * shortcut: a creature dragged along keeps no path, as no walk is worked out for it, so its token jumps to its square;
 * give it one once the drag works out the squares it is pulled through.
 */
internal fun DndState.draggedAlong(dragged: List<Walk.Dragged>, grappler: ActorId): List<DndEvent> =
    dragged.filter { held -> actors[held.actor]?.grapples().orEmpty().any { it.caster == grappler } }
        .map { DndEvent.Moved(it.actor, it.to, 0) }

private const val HOLDS = 5
