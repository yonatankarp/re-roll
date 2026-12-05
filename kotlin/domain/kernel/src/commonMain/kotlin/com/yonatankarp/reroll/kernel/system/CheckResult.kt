package com.yonatankarp.reroll.kernel.system

/** [outcome] is one of the system's outcome keys. */
class CheckResult(
    val outcome: OutcomeKey,
    val events: List<SystemEvent> = emptyList(),
    val frames: List<Frame> = emptyList(),
)
