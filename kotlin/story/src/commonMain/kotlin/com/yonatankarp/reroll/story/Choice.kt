package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.OutcomeName
import com.yonatankarp.reroll.kernel.system.Outcomes

/** Something the player may do in a scene, on offer while its [condition] holds. */
sealed interface Choice {
    val id: ChoiceId?
    val condition: Condition?

    /** Each thing that may come of choosing it: the one of a direct choice, or one for each result of a check. */
    val branches: List<Effects>

    /** Choosing it makes its effects happen. */
    class Direct(override val id: ChoiceId?, override val condition: Condition?, effects: Effects) : Choice {
        override val branches: List<Effects> = listOf(effects)
    }

    /** Choosing it has the system resolve a check, and what happens is the result named for how that came out. */
    class Check(
        override val id: ChoiceId?,
        override val condition: Condition?,
        results: Map<OutcomeName, Effects>,
    ) : Choice {
        private val results: Map<OutcomeName, Effects> = results.toMap()
        override val branches: List<Effects> = this.results.values.toList()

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
