package com.yonatankarp.reroll.kernel.system

/** What a system's handler did: [events] to fold, and [frames] to run next, the first one listed first. */
class SystemResult(val events: List<SystemEvent> = emptyList(), val frames: List<Frame> = emptyList())
