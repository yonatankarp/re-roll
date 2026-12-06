package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.GameEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect

/**
 * What running a story frame came to: [events] to fold, in order, and what to do next, what the rule system asked
 * for (a frame of its own to run, or a decision of its own to wait on) before the story's own frames, each list
 * from its first.
 */
class StoryResult<out E : SystemEffect>(
    val events: List<GameEvent> = emptyList(),
    val systemFrames: List<Next<SystemFrame, Resume<SystemFrame>>> = emptyList(),
    val storyFrames: List<StoryFrame<E>> = emptyList(),
)
