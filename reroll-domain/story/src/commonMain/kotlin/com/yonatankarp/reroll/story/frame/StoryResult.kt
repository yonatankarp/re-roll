package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.state.StoryEvent

/**
 * What running a story frame came to. [made] is what the rule system made of what the frame handed it, as the
 * system gave it, and null when the frame asked nothing of the system: a frame asks at most once, and only for an
 * effect, a check or the start of an encounter. For those three, whatever it holds comes first, what the system says
 * happened before the story's own [events], to fold in order, and what the system wants next before the story's own
 * [frames], the first one listed first. Entering a scene asks the system what the passing does, which follows the
 * story's own event for the entry, so it is never a [made] but [follows]: what the system says happened after the
 * story's own [events].
 */
class StoryResult<out E : SystemEffect, out X : Any>(
    val made: X? = null,
    events: List<StoryEvent> = emptyList(),
    frames: List<StoryFrame<E>> = emptyList(),
    val follows: X? = null,
) {
    val events: List<StoryEvent> = events.toList()
    val frames: List<StoryFrame<E>> = frames.toList()
}
