package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// The steps of moving in a fight: where to, the Opportunity Attacks the walk provokes, the walk finished, and the
// escape that ends a run from the fight.

/**
 * Where [actor] moves: the squares beside its nearest standing foe its side knows of first, then the
 * cheapest, or nowhere. A foe with no square stands 0 feet from every square, so then the cheapest come first.
 */
internal fun whereTo(state: DndState, actor: ActorId, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val mover = state.actors.getValue(actor)
    val combat = checkNotNull(state.combat) { "Moving outside a fight" }
    val foes = state.knownFoes(mover.side, rulebook)
        .map { combat.placement.positions[it.id] }
    val nearest = { square: Square -> foes.minOfOrNull { foe -> foe?.let { square.feetTo(it) } ?: 0 } ?: Int.MAX_VALUE }
    val walks = mover.squaresToMove(state, rulebook)
        .sortedWith(compareBy({ nearest(it.reach.square) }, { it.reach.feet }))
    val choice = MoveTo(actor, walks)
    return Decision(
        "dnd5.5e:moveTo:${actor.value}:${combat.moved(actor)}",
        actor,
        "Where does ${actor.value} move?",
        choice.options,
        choice,
    )
}

/**
 * [frame]'s creature sets out for the square it chose, by the way it chose there: the Opportunity Attacks come before
 * the move, so one that drops the mover stops it where it stood.
 */
internal fun moveStarted(frame: DndFrame.Move, state: DndState, rulebook: Rulebook): Stepped {
    val mover = state.actors.getValue(frame.actor)
    val safest = checkNotNull(mover.squaresToMove(state, rulebook).find { it.reach.square == frame.to }) {
        "${frame.actor.value} can't reach ${frame.to}"
    }
    val walk = if (frame.shorter) checkNotNull(safest.shorter) { "${frame.actor.value} has no shorter way to ${frame.to}" } else safest
    return state.walked(mover, walk, walk.reach.feet, rulebook)
}

/**
 * [mover] sets out on [walk], spending [feet] of its movement: the Opportunity Attacks it provokes come before the
 * walk, so one that drops it stops it where it stood, then a look at the fight.
 */
internal fun DndState.walked(mover: Actor, walk: Walk, feet: Int, rulebook: Rulebook): Stepped {
    val attacks = provokedByWalking(mover, walk, rulebook)
    val path = combat?.placement?.positions?.get(mover.id)?.let { walk.pathFrom(it) }.orEmpty()
    return SystemResult(
        next = attacks.map { Next.Run(rollOf(it, mover.id)) } +
            Next.Run(DndFrame.FinishMove(mover.id, walk.reach.square, feet, walk.dragged, path)) +
            Next.Run(DndFrame.CheckCombatEnd),
    )
}

/**
 * [frame]'s walk ends on its square along its path, with whoever it drags along, unless the fight ended, the walker
 * went down or died, or it has no movement left for a walk that costs some. A walker dropped on its own turn, as an
 * Opportunity Attack drops it, can do no more with it, so its turn ends, as a run's does.
 */
internal fun moveFinished(frame: DndFrame.FinishMove, state: DndState, rulebook: Rulebook): Stepped {
    val walker = state.actors[frame.actor]
    val stopped = state.combat == null || walker == null || walker.isDown || walker.isDead ||
        (frame.feet > 0 && walker.feetLeft(state, rulebook) <= 0)
    val droppedOnItsTurn = walker != null && walker.isDown && state.combat?.current == walker.id
    return if (stopped) {
        if (droppedOnItsTurn) SystemResult(next = listOf(Next.Run(DndFrame.EndTurn))) else SystemResult()
    } else {
        val moves = listOf(DndEvent.Moved(frame.actor, frame.to, frame.feet, frame.path)) + state.draggedAlong(frame.dragged, frame.actor)
        SystemResult(events = moves.map { Occurrence.Own(it) })
    }
}

/**
 * [frame]'s runner gets away from the fight, after the Opportunity Attacks its run provoked: nothing outside a fight,
 * and its turn ends where one of them dropped it. A monster fleeing leaves the fight alone, as the turn it flees at
 * the end of goes on, and stays down in it where one of them dropped it.
 */
internal fun escapeMade(frame: DndFrame.Escape, state: DndState, rulebook: Rulebook): Stepped {
    val combat = state.combat
    val runner = state.actors[frame.actor]
    return when {
        combat == null || runner == null -> SystemResult()
        runner.side == Actor.Side.Enemy ->
            if (runner.isDown) SystemResult() else SystemResult(events = state.leaving(runner, DndEvent.LeftFight.Way.Fled))
        runner.isDown -> SystemResult(next = listOf(Next.Run(DndFrame.EndTurn)))
        else -> SystemResult(events = fled(state, rulebook))
    }
}
