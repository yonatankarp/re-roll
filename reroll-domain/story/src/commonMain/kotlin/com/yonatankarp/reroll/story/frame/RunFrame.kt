package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/**
 * What comes of running [frame] in this adventure where [story] stands. The story itself changes only when the
 * events this gives are applied to it. The [dice] are rolled for a check and for the director's pick of a beat,
 * and for nothing else.
 */
fun <E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter, X : Any> Adventure<E, P, C, N>.run(
    frame: StoryFrame<E>,
    story: StoryState,
    rules: Rules<E, P, C, N, X>,
    dice: Dice,
): StoryResult<E, X> = when (frame) {
    is StoryFrame.ApplyEffects -> applyFirst(frame, story, rules)
    // The director has its turn after every entry, whatever brought the story there.
    is StoryFrame.EnterScene -> StoryResult(
        events = listOf(StoryEvent.SceneEntered(frame.scene)),
        frames = listOf(StoryFrame.Director),
        follows = rules.entered(),
    )
    is StoryFrame.ResolveChoice -> resolve(frame, story, rules, dice)
    is StoryFrame.AfterEncounter -> afterEncounter(frame, story)
    StoryFrame.Director -> direct(story, rules, dice)
}
