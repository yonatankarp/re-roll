package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.frame.StoryFrame

/** One thing a run waits on: a step of the story, a step of the rule system, or a decision someone has to answer. */
sealed interface Stacked<out F : SystemFrame, out R : Resume<F>, out E : SystemEffect> {
    data class Story<out E : SystemEffect>(val frame: StoryFrame<E>) : Stacked<Nothing, Nothing, E>

    data class System<out F : SystemFrame>(val frame: F) : Stacked<F, Nothing, Nothing>

    /** Only a rule system's own decision waits on the stack: the story asks again from where it stands. */
    data class Waiting<out F : SystemFrame, out R : Resume<F>>(val decision: Decision<F, R>) : Stacked<F, R, Nothing>
}
