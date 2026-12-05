package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.story.plot.Effects
import com.yonatankarp.reroll.story.plot.SceneId
import com.yonatankarp.reroll.story.plot.StoryEffect

/** Every scene the story can come to: the [entries], and whatever the [exits] of a scene it can come to lead to. */
internal fun reachable(entries: List<SceneId>, exits: Map<SceneId, List<SceneId>>): Set<SceneId> {
    val reached = mutableSetOf<SceneId>()
    val toVisit = ArrayDeque(entries)
    while (toVisit.isNotEmpty()) {
        val scene = toVisit.removeLast()
        if (reached.add(scene)) toVisit += exits[scene].orEmpty()
    }
    return reached
}

/** The scenes these effects send the story to. */
internal fun destinations(effects: Effects<*>): List<SceneId> =
    effects.all.filterIsInstance<StoryEffect.Goto>().map { it.scene }
