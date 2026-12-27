package com.yonatankarp.reroll.kernel.check

import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame

/**
 * [outcome] is one of the system's outcome keys, [events] what happened, in the order it happened, and [next] what
 * the system wants done before the story carries on, the first one listed first.
 */
class CheckResult<out V : SystemEvent, out F : SystemFrame, out R : Resume<F>>(
    val outcome: Outcomes.Key,
    events: List<Occurrence<V>> = emptyList(),
    next: List<Next<F, R>> = emptyList(),
) {
    val events: List<Occurrence<V>> = events.toList()
    val next: List<Next<F, R>> = next.toList()
}
