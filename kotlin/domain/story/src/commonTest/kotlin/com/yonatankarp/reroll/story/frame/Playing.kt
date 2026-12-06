package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.GameEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.fixtures.afterAll
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.state.StoryState
import com.yonatankarp.reroll.testing.d6.ChooseCost
import com.yonatankarp.reroll.testing.d6.Cost
import com.yonatankarp.reroll.testing.d6.D6Frame

/**
 * What running a frame came to, as a test can compare it: what the rule system asked for, a frame of its own as
 * itself and a decision of its own as [Waiting]; then a frame of effects by its effects, an entry by its scene, the
 * wait for an encounter by the encounter and what was still to happen, the director's turn as itself.
 */
internal data class Came(val events: List<GameEvent>, val systemFrames: List<Any>, val storyFrames: List<Any>)

internal fun came(result: StoryResult<*>) = Came(
    result.events,
    result.systemFrames.map { next ->
        when (next) {
            is Next.Run -> next.frame
            is Next.Ask -> Waiting(offered(next.decision), next.decision.resume)
        }
    },
    result.storyFrames.map { frame ->
        when (frame) {
            is StoryFrame.ApplyEffects -> frame.effects.all
            is StoryFrame.EnterScene -> frame.scene
            is StoryFrame.ResolveChoice -> frame
            is StoryFrame.AfterEncounter -> frame.encounter to frame.effects
            StoryFrame.Director -> frame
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

internal fun offered(asked: Decision<*, *>) =
    Offered(asked.id, asked.actor, asked.prompt, asked.options.map { it.id.value to it.label })

/** What a scene offers, as a test can compare it: the decision by what it holds, an end as itself. */
internal fun offered(decision: StoryDecision): Any = when (decision) {
    is StoryDecision.Asked -> offered(decision.decision)
    StoryDecision.Ending, StoryDecision.DeadEnd -> decision
}

/** A decision the rule system stops the run on, as a test can compare it: what it asks, and how it resumes. */
internal data class Waiting(val asked: Offered, val resume: Resume<SystemFrame>)

private val FOE_W = requireNotNull(ContentId.parse("a:foe/w"))

/**
 * What a scripted rule system asks for beside its events (scratchpad slice11/oracle-ford-next.ts): a round of the
 * d6 system's, then the d6 system's own cost decision for an encounter "w" with one foe left, then another round.
 */
internal val ROUND_ASK_ROUND: List<Next<D6Frame, ChooseCost>> = listOf(
    Next.Run(D6Frame.Round(Encounter.Id("x"), emptyList())),
    Next.Ask(
        Decision(
            "d6:cost:w:a:foe/w",
            ActorId.PLAYER,
            "You win through, but at what cost?",
            listOf(Option(Cost.SpendLuck.option, "Spend your luck"), Option(Cost.TakeTime.option, "Take your time")),
            ChooseCost(Encounter.Id("w"), listOf(FOE_W)),
        ),
    ),
    Next.Run(D6Frame.Round(Encounter.Id("y"), emptyList())),
)

/** [ROUND_ASK_ROUND] as a story's result lists it once it has passed it on, as [came] spells it. */
internal val ROUND_ASK_ROUND_CAME: List<Any> = listOf(
    D6Frame.Round(Encounter.Id("x"), emptyList()),
    Waiting(
        Offered(
            "d6:cost:w:a:foe/w",
            ActorId.PLAYER,
            "You win through, but at what cost?",
            listOf("spendLuck" to "Spend your luck", "takeTime" to "Take your time"),
        ),
        ChooseCost(Encounter.Id("w"), listOf(FOE_W)),
    ),
    D6Frame.Round(Encounter.Id("y"), emptyList()),
)

/** After one answer: what happened, and what the scene the story then stands in offers. */
internal data class Turn(val events: List<GameEvent>, val then: Any)

/** A story as a trail leaves it between two answers, so the next step starts where the last one ended. */
internal class Playthrough<E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter>(
    private val adventure: Adventure<E, P, C, N>,
    private var story: StoryState,
    private val rules: Rules<E, P, C, N>,
    private val dice: Dice,
) {
    /** The story is asked, [answer] is given, and everything that comes of it happens. */
    fun answer(answer: String): Turn {
        val asked = when (val decision = adventure.offer(story, rules)) {
            is StoryDecision.Asked -> decision.decision
            StoryDecision.Ending, StoryDecision.DeadEnd -> error("Nothing to answer \"$answer\" to: $decision")
        }
        // The scene's decision gives back the story's own frame.
        return turn(asked.answered(Option.Id(answer)))
    }

    /** What running [first] and all that comes of it came to, and what the story offers then. */
    fun turn(first: StoryFrame<E>): Turn = Turn(settle(first), offered(adventure.offer(story, rules)))

    /**
     * Every event of running [first] and each story frame that comes of it, the last one given first, and each
     * event applied to the story before the next frame runs. What the run's loop will do with a story frame.
     */
    fun settle(first: StoryFrame<E>): List<GameEvent> {
        val waiting = mutableListOf(first)
        val events = mutableListOf<GameEvent>()
        var frames = 0
        while (waiting.isNotEmpty()) {
            // Far beyond any trail a test plays, so reaching it means a frame keeps asking for itself.
            check(frames++ < 1_000) { "The story did not settle" }
            val result = adventure.run(waiting.removeLast(), story, rules, dice)
            check(result.systemFrames.isEmpty()) { "Only the rule system can run ${result.systemFrames}" }
            // The run's fold (slice 16) is to fold each family of events without a type test.
            story = story.afterAll(result.events)
            events += result.events
            waiting += result.storyFrames.reversed()
        }
        return events
    }
}

/**
 * What answering each of [answers] in turn comes to, from [from]: the decision is asked, answered, every frame that
 * comes of the answer is run and every event applied, and the story is asked again. What the run's loop will do.
 */
internal fun <E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> Adventure<E, P, C, N>.answering(
    from: StoryState,
    rules: Rules<E, P, C, N>,
    dice: Dice,
    answers: List<String>,
): List<Turn> = Playthrough(this, from, rules, dice).let { trail -> answers.map(trail::answer) }

/** Every event of running [first] and all that comes of it from [from], as [Playthrough.settle] has it. */
internal fun <E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> Adventure<E, P, C, N>.play(
    first: StoryFrame<E>,
    from: StoryState,
    rules: Rules<E, P, C, N>,
    dice: Dice,
): List<GameEvent> = Playthrough(this, from, rules, dice).settle(first)
