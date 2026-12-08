package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.Replay
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.aFightBegun
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.state.StoryState

// A shipped fight played step by step by the rules' policy for everyone, as a run plays it: the steps waiting, top
// first, each either a step of the rules or a decision waiting on an answer, the dice, and the state. It can stop at
// any step, be saved there and loaded, and play on.

/** Where a fight stands between two steps: the [state], the [stack] of what is still to do, top first, and the [dice]. */
data class FightPoint(val state: DndState, val stack: List<Stacked<DndFrame, DndResume, DndEffect>>, val dice: RngState)

/**
 * What a fight logged, each answer and each thing that happened in order, where it stood when it stopped, and how many
 * [steps] it took.
 */
data class Played(val log: List<String>, val at: FightPoint, val steps: Int)

/** [replay]'s fight as it begins, on the dice of its seed. */
fun theStartOf(replay: Replay): FightPoint = FightPoint(aFightBegun(replay), emptyList(), RngState.fromSeed(replay.seed))

/** The fight from [point] played for [steps] steps at most, or to its end: the party defeated, or the fight over. */
fun played(point: FightPoint, steps: Int = MOST_STEPS): Played {
    var state = point.state
    var stack = point.stack
    val dice = SeededDice(point.dice)
    val log = mutableListOf<String>()
    repeat(steps) { step ->
        if (stack.isEmpty()) {
            val decision = THE_RULES.nextDecision(state) ?: return Played(log, FightPoint(state, stack, dice.state), step)
            stack = listOf(Stacked.Waiting(decision))
        }
        when (val top = stack.first()) {
            is Stacked.Waiting -> {
                val chosen = THE_RULES.decidePolicy(top.decision, state, noDice())
                log += "> ${top.decision.actor.value}: ${chosen.value}"
                stack = listOf(Stacked.System(top.decision.answered(chosen))) + stack.drop(1)
            }
            is Stacked.System -> {
                val result = THE_RULES.runFrame(top.frame, state, dice)
                log += result.events.map { it.toString() }
                state = state.after(result.events)
                val next = result.next.map { next ->
                    when (next) {
                        is Next.Run -> Stacked.System(next.frame)
                        is Next.Ask -> Stacked.Waiting(next.decision)
                    }
                }
                stack = next + stack.drop(1)
                val over = result.events.contains(Occurrence.Told(NarrativeEvent.PartyDefeated)) ||
                    (state.combat == null && stack.isEmpty())
                if (over) return Played(log, FightPoint(state, emptyList(), dice.state), step + 1)
            }
            is Stacked.Story -> error("A fight runs no step of the story")
        }
    }
    return Played(log, FightPoint(state, stack, dice.state), steps)
}

/** [point] saved, as a run that starts there, stored, and loaded again. */
fun savedAndLoaded(point: FightPoint): FightPoint {
    val save: DndSave = Save(
        aSaveHolding().header,
        listOf(
            LogEntry(
                Input.Start(emptyMap()),
                listOf(
                    Happened.OfRun(
                        RunEvent.RunStarted(
                            GameState(
                                point.dice,
                                point.stack,
                                StoryState(null, emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptySet(), emptySet(), null, null),
                                point.state,
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )
    return when (val read = storedAndRead(save)) {
        is SaveFormat.Read.Saved -> when (val started = read.save.log.single().events.single()) {
            is Happened.OfRun -> when (val event = started.event) {
                is RunEvent.RunStarted -> FightPoint(event.state.system, event.state.stack, event.state.dice)
                is RunEvent.DiceRolled, is RunEvent.FramePushed, RunEvent.FramePopped -> error("Not a start: $event")
            }
            is Happened.OfStory, is Happened.OfSystem -> error("Not a start: $started")
        }
        is SaveFormat.Read.Unreadable -> error("The saved fight could not be read: ${read.flaw}")
    }
}

private const val MOST_STEPS = 2000
