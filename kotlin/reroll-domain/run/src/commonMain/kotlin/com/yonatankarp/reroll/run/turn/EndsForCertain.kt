package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.story.state.EndReason

/**
 * Whether [answer] surely ends the story at one of its endings from [state]: an answer to the scene's own decision
 * whose step comes to an ending, not a dead end or a defeat, with no die rolled on the way, since a check could go
 * either way and only its roll decides, so the answer is tried no further than its first roll. The rule system's
 * decisions come back to the scene, so they are never tried. Trying an answer changes nothing, and a fault met trying it
 * leaves it uncertain: playing it for real meets the fault again where it is told.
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
    > Game<S, C, N, F, E, P, V, R>.endsForCertain(state: GameState<S, F, R, E>, answer: Input.Answer): Boolean {
    return try {
        if (pending(state) !is Pending.OfStory) return false
        when (val step = step(state, answer, untilRolled = true)) {
            is Step.Taken -> step.turn.state.story.ended == EndReason.Ending && step.turn.state.dice == state.dice
            is Step.Refused -> false
        }
    } catch (fault: Exception) {
        false
    }
}
