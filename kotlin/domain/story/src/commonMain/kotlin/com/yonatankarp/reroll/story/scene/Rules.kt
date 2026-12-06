package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * The run's rule system, as far as a story needs one: something to ask and something to hand an effect to. The
 * kernel's GameSystem answers a predicate only when given its own state, which a story must neither know nor
 * carry, so whoever runs the story gives it the system and that state behind this.
 */
interface Rules<in E : SystemEffect, in P : SystemPredicate> {
    fun holds(predicate: P): Boolean

    /** What the system makes of [effect]. Like the story, it changes nothing itself. */
    fun apply(effect: E): SystemResult
}
