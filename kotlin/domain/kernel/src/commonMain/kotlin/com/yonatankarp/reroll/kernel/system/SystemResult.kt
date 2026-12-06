package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.Frame

/**
 * What a system's handler did: [events] to fold, in the order they happened, and [frames] to run next, the first
 * one listed first.
 */
class SystemResult<out V : SystemEvent>(
    val events: List<Occurrence<V>> = emptyList(),
    val frames: List<Frame> = emptyList(),
)
