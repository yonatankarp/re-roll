package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.Frame

/** What a system's handler did: [events] to fold, and [frames] to run next, the first one listed first. */
class SystemResult(val events: List<SystemEvent> = emptyList(), val frames: List<Frame> = emptyList())
