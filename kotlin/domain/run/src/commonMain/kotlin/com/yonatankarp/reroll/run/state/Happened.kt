package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.story.state.StoryEvent

/**
 * One thing that happened in a run, of the family it is of: the run's own, the story's, or what the rule system
 * said. The families share nothing: each is held as it came. Two that say the same are equal.
 */
sealed interface Happened<
    out S : SystemState,
    out F : SystemFrame,
    out R : Resume<F>,
    out E : SystemEffect,
    out V : SystemEvent,
    > {
    data class OfRun<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect>(
        val event: RunEvent<S, F, R, E>,
    ) : Happened<S, F, R, E, Nothing>

    data class OfStory(val event: StoryEvent) : Happened<Nothing, Nothing, Nothing, Nothing, Nothing>

    data class OfSystem<out V : SystemEvent>(val occurrence: Occurrence<V>) :
        Happened<Nothing, Nothing, Nothing, Nothing, V>
}
