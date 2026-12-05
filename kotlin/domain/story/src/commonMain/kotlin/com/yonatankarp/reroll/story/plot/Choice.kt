package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.OutcomeName
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate

/** Something the player may do in a scene, on offer while its [condition] holds. */
sealed interface Choice<out E : SystemEffect, out P : SystemPredicate> {
    val id: ChoiceId?
    val condition: Condition<P>?

    /** Each thing that may come of choosing it: the one of a direct choice, or one for each result of a check. */
    val branches: List<Effects<E>>

    /** Choosing it makes its effects happen. */
    class Direct<out E : SystemEffect, out P : SystemPredicate>(
        override val id: ChoiceId?,
        override val condition: Condition<P>?,
        effects: Effects<E>,
    ) : Choice<E, P> {
        override val branches: List<Effects<E>> = listOf(effects)
    }

    /** Choosing it has the system resolve a check, and what happens is the result named for how that came out. */
    class Check<out E : SystemEffect, out P : SystemPredicate>(
        override val id: ChoiceId?,
        override val condition: Condition<P>?,
        results: Map<OutcomeName, Effects<E>>,
    ) : Choice<E, P> {
        private val results: Map<OutcomeName, Effects<E>> = results.toMap()
        override val branches: List<Effects<E>> = this.results.values.toList()

        /** What the results are called, in the order written. */
        internal val resultNames: Set<OutcomeName> get() = results.keys
    }
}
