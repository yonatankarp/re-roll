package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.Frame
import com.yonatankarp.reroll.kernel.system.GameEvent
import com.yonatankarp.reroll.kernel.system.SystemEffect

/**
 * What running a story frame came to: [events] to fold, in order, and the frames to run next, the rule system's
 * before the story's own, each list from its first.
 */
class StoryResult<out E : SystemEffect>(
    val events: List<GameEvent> = emptyList(),
    val systemFrames: List<Frame> = emptyList(),
    val storyFrames: List<StoryFrame<E>> = emptyList(),
)
