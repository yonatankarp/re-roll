package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.system.ActorId
import com.yonatankarp.reroll.kernel.system.Frame
import com.yonatankarp.reroll.kernel.system.GameEvent
import com.yonatankarp.reroll.kernel.system.Option
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.frame.StoryDecision
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.StoryResult
import com.yonatankarp.reroll.story.frame.offer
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
            is StoryFrame.ResolveChoice -> frame
        }
    },
)

/** A decision as a test can compare it: its options as each one's id and label. */
internal data class Offered(
    val id: String,
    val actor: ActorId,
    val prompt: String,
    val options: List<Pair<String, String>>,
)

/** What a scene offers, as a test can compare it: the decision by what it holds, an end as itself. */
internal fun offered(decision: StoryDecision): Any = when (decision) {
    is StoryDecision.Asked -> decision.decision.let { asked ->
        Offered(asked.id, asked.actor, asked.prompt, asked.options.map { it.id.value to it.label })
    }
    StoryDecision.Ending, StoryDecision.DeadEnd -> decision
}

/** After one answer: what happened, and what the scene the story then stands in offers. */
internal data class Turn(val events: List<GameEvent>, val then: Any)

/**
 * What answering each of [answers] in turn comes to, from [from]: the decision is asked, answered, every frame that
 * comes of the answer is run and every event applied, and the story is asked again. What the run's loop will do.
 */
internal fun <E : SystemEffect, P : SystemPredicate> Adventure<E, P>.answering(
    from: StoryState,
    rules: Rules<E, P>,
    answers: List<String>,
): List<Turn> {
    var story = from
    return answers.map { answer ->
        val asked = when (val decision = offer(story, rules)) {
            is StoryDecision.Asked -> decision.decision
            StoryDecision.Ending, StoryDecision.DeadEnd -> error("Nothing to answer \"$answer\" to: $decision")
        }
        // The kernel's decision gives back the kernel's frame. The run's loop (slice 10) is to keep the type.
        val frame = when (val resumed = asked.answered(Option.Id(answer))) {
            is StoryFrame.ResolveChoice -> resumed
            else -> error("Not the story's frame: $resumed")
        }
        val events = play(frame, story, rules)
        story = story.after(*events.filterIsInstance<StoryEvent>().toTypedArray())
        Turn(events, offered(offer(story, rules)))
    }
}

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
