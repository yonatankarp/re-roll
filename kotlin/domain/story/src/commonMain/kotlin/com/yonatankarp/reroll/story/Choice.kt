package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.OutcomeName
import com.yonatankarp.reroll.kernel.system.Outcomes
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

        /** What keeps the results from answering each of the system's [outcomes] exactly once. */
        internal fun coverage(outcomes: Outcomes, scene: SceneId): List<Finding> {
            val named = results.keys.associateWith(outcomes::named)
            val covered = named.values.filterNotNull().flatten()
            return named.filterValues { it == null }.keys.map { UndeclaredOutcome(scene, it) } +
                outcomes.keys.mapNotNull { outcome ->
                    when (covered.count { it == outcome }) {
                        0 -> UncoveredOutcome(scene, outcome)
                        1 -> null
                        else -> OutcomeCoveredTwice(scene, outcome)
                    }
                }
        }
    }
}
