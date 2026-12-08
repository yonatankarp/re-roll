package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.state.StoryEvent

/**
 * The choice [frame] answers with is made: what it does waits in a frame of its own. A check is resolved by the
 * rule system first, and what waits is the result named for how it came out.
 */
internal fun <E : SystemEffect, C : Check, X : Any> Adventure<E, *, C, *>.resolve(
    frame: StoryFrame.ResolveChoice,
    rules: Rules<*, *, C, *, X>,
    dice: Dice,
): StoryResult<E, X> {
    val answer = frame.answer.value
    val choices = scene(frame.scene).choices
    // By id first. A place is how a choice without an id is answered, and only such a choice: an id is never a number.
    val choice = choices.find { it.id?.toString() == answer }
        ?: answer.takeIf { it.all { digit -> digit in '0'..'9' } }?.toIntOrNull()?.let(choices::getOrNull)
            ?.takeIf { it.id == null }
    return when (val made = requireNotNull(choice) { "Unknown choice $answer" }) {
        is Choice.Direct -> StoryResult(frames = listOf(StoryFrame.ApplyEffects(made.effects)))
        is Choice.Check -> {
            val resolved = rules.resolve(made.check, dice)
            StoryResult(
                resolved.made,
                listOf(StoryEvent.CheckResolved(resolved.outcome)),
                listOf(StoryFrame.ApplyEffects(made.result(resolved.outcome, outcomes))),
            )
        }
    }
}
