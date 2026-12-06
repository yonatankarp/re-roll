package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.run.turn.Pending

/**
 * The decision a run stopped on, as a line a test can compare: whose it is, its id and its options' ids, or "none"
 * when the run stopped on none.
 */
internal fun Pending<*, *>?.shown(): String = when (this) {
    null -> "none"
    is Pending.OfStory -> "scene ${decision.id} options ${decision.options.joinToString(",") { it.id.value }}"
    is Pending.OfSystem -> "system ${decision.id} options ${decision.options.joinToString(",") { it.id.value }}"
}
