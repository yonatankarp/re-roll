package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.system.Frame
import com.yonatankarp.reroll.kernel.system.GameEvent
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.StoryResult
import com.yonatankarp.reroll.story.frame.run
import com.yonatankarp.reroll.story.plot.Rules
import com.yonatankarp.reroll.story.plot.StoryEvent
import com.yonatankarp.reroll.story.plot.StoryState

/** What running a frame came to, as a test can compare it: a frame of effects by its effects, an entry by its scene. */
internal data class Came(val events: List<GameEvent>, val systemFrames: List<Frame>, val storyFrames: List<Any>)

internal fun came(result: StoryResult<*>) = Came(
    result.events,
    result.systemFrames,
    result.storyFrames.map { frame ->
        when (frame) {
            is StoryFrame.ApplyEffects -> frame.effects.all
            is StoryFrame.EnterScene -> frame.scene
        }
    },
)

/**
 * Every event of running [first] and each story frame that comes of it, the last one given first, and each event
 * applied to the story before the next frame runs: what the run's loop will do with a story frame.
 */
internal fun <E : SystemEffect> Adventure<E, *>.play(
    first: StoryFrame<E>,
    from: StoryState,
    rules: Rules<E, *>,
): List<GameEvent> {
    var story = from
    val waiting = mutableListOf(first)
    val events = mutableListOf<GameEvent>()
    var frames = 0
    while (waiting.isNotEmpty()) {
        // Far beyond any trail a test plays, so reaching it means a frame keeps asking for itself.
        check(frames++ < 1_000) { "The story did not settle" }
        val result = run(waiting.removeLast(), story, rules)
        check(result.systemFrames.isEmpty()) { "Only the rule system can run ${result.systemFrames}" }
        story = story.after(*result.events.filterIsInstance<StoryEvent>().toTypedArray())
        events += result.events
        waiting += result.storyFrames.reversed()
    }
    return events
}
