package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.Frame
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked

/**
 * The run at [state] carried on by [answer]. The answer must be to the decision the run waits on, and one of its
 * options; otherwise it is refused, for the first of those it fails, and nothing happens. Taken, the decision's own
 * frame for the answer goes on top, over the decision taken off where it waited on top, and the run settles from
 * there. An answer the rules refuse to play (a [Refusal], their way of saying so, from the decision's answering or
 * from the frames it stacks as the run settles) is refused as [Step.Refused.Unplayable] in their words, and nothing
 * happens: only a run taken up from a damaged save meets one. Anything else thrown is a fault and escapes.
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
    > Game<S, C, N, F, E, P, V, R>.step(state: GameState<S, F, R, E>, answer: Input.Answer): Step<S, F, R, E, V> =
    step(state, answer, untilRolled = false)

/** The run at [state] carried on by [answer] as [step] carries it, settled, when [untilRolled], only until the play dice roll. */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.step(
    state: GameState<S, F, R, E>,
    answer: Input.Answer,
    untilRolled: Boolean,
): Step<S, F, R, E, V> {
    val pending = pending(state) ?: return Step.Refused.NothingWaiting
    // Only a Refusal is the rules': anything else thrown while answering or settling is a fault, and escapes.
    return try {
        val answered: List<Happened<S, F, R, E, V>> = when (pending) {
            is Pending.OfStory -> refusal(pending.decision, answer)?.let { return it }
                ?: listOf(pushed(Stacked.Story(pending.decision.answered(answer.option))))
            is Pending.OfSystem -> refusal(pending.decision, answer)?.let { return it }
                ?: (takenOff(state) + pushed(Stacked.System(pending.decision.answered(answer.option))))
        }
        Step.Taken(settle(answered.fold(state, ::apply), answered, untilRolled))
    } catch (refused: Refusal) {
        Step.Refused.Unplayable(refused.message.orEmpty())
    }
}

private fun refusal(decision: Decision<Frame, *>, answer: Input.Answer): Step.Refused? = when {
    decision.id != answer.decision -> Step.Refused.AnotherWaiting(decision.id, answer.decision)
    !decision.takes(answer.option) -> Step.Refused.NotOffered(answer.option)
    else -> null
}

// A decision waiting on top is done with once answered; one the system asks for by its own rules never waited there.
internal fun takenOff(state: GameState<*, *, *, *>): List<Happened.OfRun<Nothing, Nothing, Nothing, Nothing>> =
    when (state.stack.lastOrNull()) {
        is Stacked.Waiting -> listOf(Happened.OfRun(RunEvent.FramePopped))
        is Stacked.Story, is Stacked.System, null -> emptyList()
    }

internal fun <F : SystemFrame, R : Resume<F>, E : SystemEffect> pushed(frame: Stacked<F, R, E>) =
    Happened.OfRun(RunEvent.FramePushed(frame))
