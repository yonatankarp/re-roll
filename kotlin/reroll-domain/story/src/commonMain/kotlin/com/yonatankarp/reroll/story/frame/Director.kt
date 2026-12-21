package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/**
 * The story's own turn, once a scene is entered: it cuts to one of the beats whose condition holds, the heavier
 * the likelier. Each beat fires once in a run, so two scenes can't send the party back and forth forever. Nothing
 * is rolled when no beat can fire, and none does where the story has ended.
 */
internal fun <P : SystemPredicate> Adventure<*, P, *, *>.direct(
    story: StoryState,
    rules: Rules<*, P, *, *, *>,
    dice: Dice,
): StoryResult<Nothing, Nothing> {
    val here = story.scene ?: return StoryResult()
    if (scene(here).isEnding) return StoryResult()
    val ready = beats.filter { !story.fired(it.id) && (it.condition?.holds(story, rules) ?: true) }
    if (ready.isEmpty()) return StoryResult()
    var remaining = dice.below(ready.sumOf { it.weight })
    val beat = ready.first { beat ->
        remaining -= beat.weight
        remaining < 0
    }
    return StoryResult(
        events = listOf(StoryEvent.BeatFired(beat.id)),
        frames = listOf(StoryFrame.EnterScene(beat.scene)),
    )
}
