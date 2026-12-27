package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.OutcomeCoveredTwice
import com.yonatankarp.reroll.story.finding.UncoveredOutcome
import com.yonatankarp.reroll.story.finding.UndeclaredOutcome
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Scene

/** What keeps the results from answering each of the system's [outcomes] exactly once. */
internal fun Choice.Check<*, *, *>.coverage(outcomes: Outcomes, scene: Scene.Id): List<Finding> {
    val named = resultNames.associateWith(outcomes::named)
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
