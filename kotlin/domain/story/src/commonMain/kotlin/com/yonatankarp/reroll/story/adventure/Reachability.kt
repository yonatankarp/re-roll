package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect

/** Every scene the story can come to: the [entries], and whatever the [exits] of a scene it can come to lead to. */
internal fun reachable(entries: List<Scene.Id>, exits: Map<Scene.Id, List<Scene.Id>>): Set<Scene.Id> {
    val reached = mutableSetOf<Scene.Id>()
    val toVisit = ArrayDeque(entries)
    while (toVisit.isNotEmpty()) {
        val scene = toVisit.removeLast()
        if (reached.add(scene)) toVisit += exits[scene].orEmpty()
    }
    return reached
}

/** The scenes these effects send the story to. */
internal fun destinations(effects: Effects<*>): List<Scene.Id> =
    effects.all.filterIsInstance<StoryEffect.Goto>().map { it.scene }
