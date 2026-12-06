package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.plot.Rules
import com.yonatankarp.reroll.story.plot.StoryEvent
import com.yonatankarp.reroll.story.plot.StoryState

/**
 * What comes of running [frame] in this adventure where [story] stands. The story itself changes only when the
 * events this gives are applied to it.
 */
// Internal until an encounter can be started: an effect that starts one stops the run here.
internal fun <E : SystemEffect> Adventure<E, *>.run(
    frame: StoryFrame<E>,
    story: StoryState,
    rules: Rules<E, *>,
): StoryResult<E> = when (frame) {
    is StoryFrame.ApplyEffects -> applyFirst(frame, story, rules)
    is StoryFrame.EnterScene -> StoryResult(events = listOf(StoryEvent.SceneEntered(frame.scene)))
}
