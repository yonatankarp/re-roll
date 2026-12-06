package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Choice

/** The choice [frame] answers with is made: what it does waits in a frame of its own. */
internal fun <E : SystemEffect> Adventure<E, *>.resolve(frame: StoryFrame.ResolveChoice): StoryResult<E> {
    val answer = frame.answer.value
    val choices = scene(frame.scene).choices
    // By id first. A place is how a choice without an id is answered, and an id is never a number.
    val choice = choices.find { it.id?.toString() == answer }
        ?: answer.takeIf { it.all { digit -> digit in '0'..'9' } }?.toIntOrNull()?.let(choices::getOrNull)
    return when (val made = requireNotNull(choice) { "Unknown choice $answer" }) {
        is Choice.Direct -> StoryResult(storyFrames = listOf(StoryFrame.ApplyEffects(made.effects)))
        is Choice.Check -> TODO("Resolving a check hands over to the rule system: slice 8")
    }
}
