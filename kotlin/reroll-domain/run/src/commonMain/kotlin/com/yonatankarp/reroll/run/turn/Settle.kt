package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.frame.StoryDecision
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.StoryResult
import com.yonatankarp.reroll.story.frame.offer
import com.yonatankarp.reroll.story.frame.run
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent

/**
 * The run carried on from [state], which [events] brought it to, until a decision for the player stops it or its
 * story ends. One piece of work at a time, each folded into the run before the next: the rule system's frame on top
 * runs; else a decision waiting on top, or one the system asks for by its own rules, stops the run when it is the
 * player's and is answered by the system's policy when it is another actor's; else the story's frame on top runs;
 * else the story is asked what its scene offers, and a scene with nothing to offer ends it. Run [untilRolled], it stops
 * waiting on nothing once the play dice have rolled, as when an answer is only tried.
 */
fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.settle(
    state: GameState<S, F, R, E>,
    events: List<Happened<S, F, R, E, V>>,
    untilRolled: Boolean = false,
): Turn<S, F, R, E, V> {
    var now = state
    val happened = events.toMutableList()
    val record = { more: List<Happened<S, F, R, E, V>> ->
        for (event in more) {
            now = apply(now, event)
            happened += event
        }
    }
    repeat(WORK_LIMIT) {
        if (now.story.ended != null || untilRolled && now.dice != state.dice) return Turn(now, happened, null)
        val dice = SeededDice(now.dice)
        val rules = SystemRules(system, now.system, dice)
        when (val top = now.stack.lastOrNull()) {
            is Stacked.System -> record(worked(dice, StoryResult(system.runFrame(top.frame, now.system, dice))))
            is Stacked.Waiting ->
                record(byPolicy(top.decision, now, dice) ?: return Turn(now, happened, Pending.OfSystem(top.decision)))
            is Stacked.Story -> record(
                system.nextDecision(now.system)
                    ?.let { byPolicy(it, now, dice) ?: return Turn(now, happened, Pending.OfSystem(it)) }
                    ?: worked(dice, adventure.run(top.frame, now.story, rules, dice)),
            )
            null -> {
                system.nextDecision(now.system)?.let {
                    record(byPolicy(it, now, dice) ?: return Turn(now, happened, Pending.OfSystem(it)))
                    return@repeat
                }
                when (val offered = adventure.offer(now.story, rules)) {
                    is StoryDecision.Asked -> return Turn(now, happened, offered.pending)
                    StoryDecision.Ending -> record(listOf(ended(EndReason.Ending)))
                    StoryDecision.DeadEnd -> record(listOf(ended(EndReason.DeadEnd)))
                }
            }
        }
    }
    error("The game did not settle within $WORK_LIMIT steps. A handler is probably looping.")
}

// Far beyond any real chain of rules, so reaching it means a handler is looping.
private const val WORK_LIMIT = 10_000

private fun ended(reason: EndReason) = Happened.OfStory(StoryEvent.AdventureEnded(reason))

/**
 * What a piece of work that took the frame on top records, in order: the frame taken off, the play dice when they
 * rolled, what the rule system says happened, then the story's own events, then what the system says followed from
 * them, as passing into another scene; the director's turn when the system gave
 * the game master an opening, to come once the rest is done; then what comes next, what the system wants before
 * what the story does, pushed last first so the first listed runs first; and the adventure's end in defeat when the
 * system told of the party's, which stops the run with whatever is still stacked.
 */
private fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> worked(
    dice: SeededDice,
    result: StoryResult<E, SystemResult<V, F, R>>,
): List<Happened<S, F, R, E, V>> {
    val told = result.made?.events.orEmpty()
    val followed = result.follows?.events.orEmpty()
    val director = listOf(Stacked.Story(StoryFrame.Director))
        .filter { told.contains(Occurrence.Told(NarrativeEvent.GmOpportunity)) }
    val next = result.made?.next.orEmpty().map(::waitingOn) + result.frames.map { Stacked.Story(it) }
    val defeat = listOf(ended(EndReason.Defeat))
        .filter { told.contains(Occurrence.Told(NarrativeEvent.PartyDefeated)) }
    return listOf(Happened.OfRun(RunEvent.FramePopped)) +
        listOfNotNull(dice.takeIf { it.rolls.isNotEmpty() }?.let(::rolled)) +
        told.map { Happened.OfSystem(it) } +
        result.events.map { Happened.OfStory(it) } +
        followed.map { Happened.OfSystem(it) } +
        (director + next.reversed()).map { Happened.OfRun(RunEvent.FramePushed(it)) } +
        defeat
}

internal fun rolled(dice: SeededDice) = Happened.OfRun(RunEvent.DiceRolled(dice.rolls, dice.state))

private fun <F : SystemFrame, R : Resume<F>> waitingOn(next: Next<F, R>): Stacked<F, R, Nothing> = when (next) {
    is Next.Run -> Stacked.System(next.frame)
    is Next.Ask -> Stacked.Waiting(next.decision)
}
