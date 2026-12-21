package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/**
 * The choice [frame] answers with is made: what it does waits in a frame of its own. A check is resolved by the
 * rule system first, and what waits is the result named for how it came out. A rest the system offers where [story]
 * stands is taken, once for the visit, and the system's effect for it waits; so does the effect of one of the system's
 * actions between the scene's choices, after which the scene offers its choices again.
 */
internal fun <E : SystemEffect, C : Check, X : Any> Adventure<E, *, C, *>.resolve(
    frame: StoryFrame.ResolveChoice,
    story: StoryState,
    rules: Rules<E, *, C, *, X>,
    dice: Dice,
): StoryResult<E, X> {
    val answer = frame.answer.value
    val scene = scene(frame.scene)
    if (answer.startsWith(RestOption.PREFIX)) {
        val rest = requireNotNull(rules.restsIn(scene, story).find { it.offered.id == frame.answer }) {
            "No rest \"$answer\" is allowed here"
        }
        return StoryResult(events = listOf(StoryEvent.RestTaken), frames = listOf(theSystems(rest.effect)))
    }
    rules.actionsIn(scene).find { it.option.id == frame.answer }?.let {
        return StoryResult(frames = listOf(theSystems(it.effect)))
    }
    val choices = scene.choices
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

/** The rule system's [effect], waiting in a frame of its own. */
private fun <E : SystemEffect> theSystems(effect: E) = StoryFrame.ApplyEffects(Effects(listOf(StoryEffect.System(effect))))
