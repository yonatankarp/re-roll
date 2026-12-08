package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure

/**
 * What a run of this adventure starts with, the first one listed to run first. Each variant is rolled for with the
 * [dice], in the order the adventure lists them, and what its option does is a frame of its own. Those run from the
 * last variant back to the first, and only then is the start scene entered, so the story begins in a world already
 * settled.
 */
fun <E : SystemEffect> Adventure<E, *, *, *>.opening(dice: Dice): List<StoryFrame<E>> =
    variants.map { StoryFrame.ApplyEffects(it.rolled(dice).effects) }.reversed() + StoryFrame.EnterScene(startScene)
