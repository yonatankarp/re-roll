package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.story.frame.StoryFrame

/**
 * The decision a run has stopped on, of whoever asked it: the scene the story stands in, or the rule system. Two
 * that ask the same are equal.
 */
sealed interface Pending<out F : SystemFrame, out R : Resume<F>> {
    data class OfStory(
        val decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>,
    ) : Pending<Nothing, Nothing>

    data class OfSystem<out F : SystemFrame, out R : Resume<F>>(val decision: Decision<F, R>) : Pending<F, R>
}
