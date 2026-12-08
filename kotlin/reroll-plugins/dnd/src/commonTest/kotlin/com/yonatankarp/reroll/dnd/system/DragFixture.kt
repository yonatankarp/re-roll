package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Fights with a creature held in a grapple: the fighter on 5,5 holding a goblin warrior on 5,4, on ground of 30 by 30.

/** A goblin warrior the fighter holds in a grapple. */
fun aHeldGoblin(id: ActorId = GOBLIN) = aGoblin(id, effects = listOf(grappledBy(ActorId.PLAYER)))

/** A goblin warrior held in grapples by [grapplers], in that order. */
fun aGoblinHeldBy(grapplers: List<ActorId>) = aGoblin(effects = grapplers.map { grappledBy(it) })

/** [fighter] on 5,5 and [goblin] on 5,4, with [others] where given, its turn first. */
fun theFighterHolding(
    vararg others: Pair<Actor, Square>,
    fighter: Actor = thePlayer(SRD_FIGHTER),
    goblin: Actor = aHeldGoblin(),
    terrain: Terrain = openGround(30, 30),
): DndState = anArena(fighter to Square(5, 5), goblin to Square(5, 4), *others, terrain = terrain)

/** Ground of 30 by 30 with walls on [squares]. */
fun walledOn(vararg squares: Square) =
    Terrain(GridSize(30, 30), Walls(squares.toSet(), emptySet()), emptySet(), emptySet(), emptySet())

/** The walk [actor] can take to [square] in this fight, or null when it can't get there. */
fun DndState.walkTo(square: Square, actor: ActorId = ActorId.PLAYER): Walk? =
    actors.getValue(actor).squaresToMove(this, SRD_RULEBOOK).find { it.reach.square == square }

/** A walk of [feet] by [path], ending on its last square, dragging [dragged] along. */
fun aWalk(feet: Int, vararg path: Square, dragged: List<Walk.Dragged> = emptyList()) =
    Walk(Terrain.Reach(path.last(), feet, path.toList()), dragged)

/** [actor] dragged onto [x], [y]. */
fun draggedTo(actor: ActorId, x: Int, y: Int) = Walk.Dragged(actor, Square(x, y))
