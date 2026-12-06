package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/**
 * What comes of running [frame] in this adventure where [story] stands. The story itself changes only when the
 * events this gives are applied to it.
 */
// Internal until slice 8: an effect that starts an encounter, and a choice that asks for a check, stop the run here.
internal fun <E : SystemEffect> Adventure<E, *>.run(
    frame: StoryFrame<E>,
    story: StoryState,
    rules: Rules<E, *>,
): StoryResult<E> = when (frame) {
    is StoryFrame.ApplyEffects -> applyFirst(frame, story, rules)
    is StoryFrame.EnterScene -> StoryResult(events = listOf(StoryEvent.SceneEntered(frame.scene)))
    is StoryFrame.ResolveChoice -> resolve(frame)
}
