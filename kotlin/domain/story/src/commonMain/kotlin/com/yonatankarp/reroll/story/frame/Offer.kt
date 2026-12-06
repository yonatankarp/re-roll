package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.state.StoryState

/**
 * What the scene [story] stands in offers the player: each choice whose condition holds, in the order written. A
 * choice with no condition is always open.
 */
fun <P : SystemPredicate> Adventure<*, P, *, *>.offer(story: StoryState, rules: Rules<*, P, *, *, *>): StoryDecision {
    val scene = scene(checkNotNull(story.scene) { "The run has no current scene" })
    if (scene.isEnding) return StoryDecision.Ending
    val options = scene.choices.withIndex()
        .filter { (_, choice) -> choice.isOpen(story, rules) }
        // Its place is among all the scene's choices, so it names the same choice whichever others are open.
        .map { (place, choice) -> Option(Option.Id(choice.id?.toString() ?: place.toString()), choice.label) }
    if (options.isEmpty()) return StoryDecision.DeadEnd
    // Whoever holds the decision can reach its resume, so the resume itself keeps to what was on offer.
    val resume = Resume { answer ->
        require(options.any { it.id == answer }) { "Scene ${scene.id} does not offer \"$answer\"" }
        StoryFrame.ResolveChoice(scene.id, answer)
    }
    return StoryDecision.Asked(Decision("scene:${scene.id}", ActorId.PLAYER, scene.text(story, rules), options, resume))
}
