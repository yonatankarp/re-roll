package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.SystemEffect

/**
 * What comes of running [frame] in this adventure where [story] stands. The story itself changes only when the
 * events this gives are applied to it.
 */
fun <E : SystemEffect> Adventure<E, *>.run(
    frame: StoryFrame<E>,
    story: StoryState,
    rules: Rules<E, *>,
): StoryResult<E> = when (frame) {
    is StoryFrame.ApplyEffects -> applyFirst(frame.effects, story, rules)
    is StoryFrame.EnterScene -> StoryResult(events = listOf(StoryEvent.SceneEntered(frame.scene)))
}
