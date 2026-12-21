package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame

/**
 * What a system's handler did: [events] to fold, in the order they happened, and what comes [next], the first one
 * listed first.
 */
class SystemResult<out V : SystemEvent, out F : SystemFrame, out R : Resume<F>>(
    events: List<Occurrence<V>> = emptyList(),
    next: List<Next<F, R>> = emptyList(),
) {
    val events: List<Occurrence<V>> = events.toList()
    val next: List<Next<F, R>> = next.toList()
}
