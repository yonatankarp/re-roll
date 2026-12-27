package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.state.StoryState

/**
 * What the scene [story] stands in offers the player: each choice whose condition holds, in the order written, then
 * the rule system's rests and its actions, each in the order the system gives them. A choice with no condition is
 * always open. A scene whose every choice is closed offers nothing, whatever the system would.
 */
fun <E : SystemEffect, P : SystemPredicate> Adventure<E, P, *, *>.offer(
    story: StoryState,
    rules: Rules<E, P, *, *, *>,
): StoryDecision {
    val scene = scene(checkNotNull(story.scene) { "The run has no current scene" })
    if (scene.isEnding) return StoryDecision.Ending
    val choices = scene.choices.withIndex()
        .filter { (_, choice) -> choice.isOpen(story, rules) }
        // Its place is among all the scene's choices, so it names the same choice whichever others are open.
        .map { (place, choice) -> Option(Option.Id(choice.id?.toString() ?: place.toString()), choice.label) }
    if (choices.isEmpty()) return StoryDecision.DeadEnd
    val rests = rules.restsIn(scene, story).map { it.offered }
    val actions = rules.actionsIn(scene).map { it.option }
    val options = choices + rests + actions
    val resume = StoryDecision.Asked.OnOffer(scene.id, options.map { it.id })
    val decision = Decision("scene:${scene.id}", ActorId.PLAYER, scene.text(story, rules), options, resume)
    return StoryDecision.Asked(decision, rests.map { it.id }.toSet(), actions.map { it.id }.toSet())
}
