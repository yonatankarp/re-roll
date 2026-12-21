package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.frame.StoryFrame

/** The next piece of work a run has before it: settling does it, and the decision the run waits on is read off it. */
internal sealed interface Work<out F : SystemFrame, out R : Resume<F>, out E : SystemEffect> {
    /** The rule system's [decision], answered by its policy or waited on by the run. */
    data class Decide<out F : SystemFrame, out R : Resume<F>>(val decision: Decision<F, R>) : Work<F, R, Nothing>

    data class RunSystem<out F : SystemFrame>(val frame: F) : Work<F, Nothing, Nothing>

    data class RunStory<out E : SystemEffect>(val frame: StoryFrame<E>) : Work<Nothing, Nothing, E>

    /** Nothing is stacked or asked for, so the scene the story stands in is asked what it offers. */
    data object AskScene : Work<Nothing, Nothing, Nothing>
}

/**
 * The next piece of work for the run at [state], read off the state alone, so settling and the decision the run waits
 * on follow one order: none once its story has ended; the rule system's frame on top runs; a decision waiting on top
 * is decided; with the story's frame on top, or nothing, a decision the system asks for by its own rules is decided
 * first, else the story's frame runs or, with nothing on top, the scene is asked what it offers.
 */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.work(state: GameState<S, F, R, E>): Work<F, R, E>? {
    if (state.story.ended != null) return null
    return when (val top = state.stack.lastOrNull()) {
        is Stacked.System -> Work.RunSystem(top.frame)
        is Stacked.Waiting -> Work.Decide(top.decision)
        is Stacked.Story -> system.nextDecision(state.system)?.let { Work.Decide(it) } ?: Work.RunStory(top.frame)
        null -> system.nextDecision(state.system)?.let { Work.Decide(it) } ?: Work.AskScene
    }
}
