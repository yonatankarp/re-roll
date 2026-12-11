package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.story.frame.StoryDecision
import com.yonatankarp.reroll.story.frame.StoryFrame

/**
 * The decision a run has stopped on, of whoever asked it: the scene the story stands in, or the rule system. Two
 * that ask the same are equal.
 */
sealed interface Pending<out F : SystemFrame, out R : Resume<F>> {
    /**
     * The scene's [decision]: of its options, [rests] are the rule system's rests and [actions] what the system lets
     * the player do between the scene's choices; the rest are the scene's own choices.
     */
    data class OfStory(
        val decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>,
        val rests: Set<Option.Id> = emptySet(),
        val actions: Set<Option.Id> = emptySet(),
    ) : Pending<Nothing, Nothing>

    data class OfSystem<out F : SystemFrame, out R : Resume<F>>(val decision: Decision<F, R>) : Pending<F, R>
}

/** What the scene asks, as the run waits on it. */
internal val StoryDecision.Asked.pending: Pending.OfStory get() = Pending.OfStory(decision, rests, actions)
