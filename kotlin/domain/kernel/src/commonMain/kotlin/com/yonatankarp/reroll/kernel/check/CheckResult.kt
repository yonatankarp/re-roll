package com.yonatankarp.reroll.kernel.check

import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.Frame

/** [outcome] is one of the system's outcome keys. */
class CheckResult(
    val outcome: Outcomes.Key,
    val events: List<SystemEvent> = emptyList(),
    val frames: List<Frame> = emptyList(),
)
