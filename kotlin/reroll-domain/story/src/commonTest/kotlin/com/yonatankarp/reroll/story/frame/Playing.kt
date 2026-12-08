package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.fixtures.Logged
import com.yonatankarp.reroll.story.fixtures.afterAll
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/**
 * What running a frame came to, as a test can compare it: what the rule system made of what it was handed, or null
 * when it was handed nothing; the story's own events; then the story's own frames.
 */
internal data class Came(val made: Made?, val events: List<StoryEvent>, val frames: List<StoryFrame<*>>)

/** A rule system's result, as a test can compare it: what it says happened, and what it wants next. */
internal data class Made(val events: List<Occurrence<SystemEvent>>, val next: List<Wanted>)

/** One thing a rule system wants next, as a test can compare it. */
internal sealed interface Wanted {
    /** A frame of the system's own to run. */
    data class Run(val frame: SystemFrame) : Wanted

    /** A decision the system stops the run on: what it asks, and how it resumes. */
    data class Waiting(val asked: Offered, val resume: Resume<SystemFrame>) : Wanted
}

internal fun <V : SystemEvent, F : SystemFrame, R : Resume<F>> came(
    result: StoryResult<*, SystemResult<V, F, R>>,
) = Came(
    result.made?.let { made ->
        Made(
            made.events,
            made.next.map { next ->
                when (next) {
                    is Next.Run -> Wanted.Run(next.frame)
                    is Next.Ask -> Wanted.Waiting(offered(next.decision), next.decision.resume)
                }
            },
        )
    },
    result.events,
    result.frames,
)

/** The frame in which these effects wait their turn. */
internal fun <E : SystemEffect> frameOf(effects: List<StoryEffect<E>>) = StoryFrame.ApplyEffects(Effects(effects))

/** What a scene puts to the player, as a test can compare it. */
internal sealed interface Put

/** A decision as a test can compare it: its options as each one's id and label. */
internal data class Offered(
    val id: String,
    val actor: ActorId,
    val prompt: String,
    val options: List<Pair<String, String>>,
) : Put

/** The scene has no choices: the story is over. */
internal data object TheEnd : Put

/** The scene has choices and every one of them is closed. */
internal data object NoWayOn : Put

internal fun offered(asked: Decision<*, *>) =
    Offered(asked.id, asked.actor, asked.prompt, asked.options.map { it.id.value to it.label })

/** What a scene offers, as a test can compare it: the decision by what it holds, an end as itself. */
internal fun offered(decision: StoryDecision): Put = when (decision) {
    is StoryDecision.Asked -> offered(decision.decision)
    StoryDecision.Ending -> TheEnd
    StoryDecision.DeadEnd -> NoWayOn
}

private val FOE_W = requireNotNull(ContentId.parse("a:foe/w"))

/**
 * What a scripted rule system asks for beside its events: a round of the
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
internal val ROUND_ASK_ROUND_CAME: List<Wanted> = listOf(
    Wanted.Run(D6Frame.Round(Encounter.Id("x"), emptyList())),
    Wanted.Waiting(
        Offered(
            "d6:cost:w:a:foe/w",
            ActorId.PLAYER,
            "You win through, but at what cost?",
            listOf("spendLuck" to "Spend your luck", "takeTime" to "Take your time"),
        ),
        ChooseCost(Encounter.Id("w"), listOf(FOE_W)),
    ),
    Wanted.Run(D6Frame.Round(Encounter.Id("y"), emptyList())),
)

/** After one answer: what happened, and what the scene the story then stands in offers. */
internal data class Turn(val events: List<Logged>, val then: Put)

/** A story as a trail leaves it between two answers, so the next step starts where the last one ended. */
internal class Playthrough<E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter>(
    private val adventure: Adventure<E, P, C, N>,
    private var story: StoryState,
    private val rules: Rules<E, P, C, N, SystemResult<*, *, *>>,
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
     * event applied to the story before the next frame runs, what the rule system says happened before the story's
     * own. What the run's loop will do with a story frame.
     */
    fun settle(first: StoryFrame<E>): List<Logged> {
        val waiting = mutableListOf(first)
        val events = mutableListOf<Logged>()
        var frames = 0
        while (waiting.isNotEmpty()) {
            // Far beyond any trail a test plays, so reaching it means a frame keeps asking for itself.
            check(frames++ < 1_000) { "The story did not settle" }
            val result = adventure.run(waiting.removeLast(), story, rules, dice)
            val made = result.made
            check(made == null || made.next.isEmpty()) { "Only the rule system can run ${made?.next}" }
            val happened = made?.events.orEmpty().map(Logged::System) + result.events.map(Logged::Story)
            story = story.afterAll(happened)
            events += happened
            waiting += result.frames.reversed()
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
    rules: Rules<E, P, C, N, SystemResult<*, *, *>>,
    dice: Dice,
    answers: List<String>,
): List<Turn> = Playthrough(this, from, rules, dice).let { trail -> answers.map(trail::answer) }

/** Every event of running [first] and all that comes of it from [from], as [Playthrough.settle] has it. */
internal fun <E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> Adventure<E, P, C, N>.play(
    first: StoryFrame<E>,
    from: StoryState,
    rules: Rules<E, P, C, N, SystemResult<*, *, *>>,
    dice: Dice,
): List<Logged> = Playthrough(this, from, rules, dice).settle(first)
