package com.yonatankarp.reroll.kernel.check

import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.Frame

/** [outcome] is one of the system's outcome keys, and [events] what happened, in the order it happened. */
class CheckResult<out V : SystemEvent>(
    val outcome: Outcomes.Key,
    events: List<Occurrence<V>> = emptyList(),
    frames: List<Frame> = emptyList(),
) {
    val events: List<Occurrence<V>> = events.toList()
    val frames: List<Frame> = frames.toList()
}
