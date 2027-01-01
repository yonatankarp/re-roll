package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** The lines a fencer lunges along, in the order offered. */
internal val LINES = listOf(Option(Option.Id("high"), "Lunge high"), Option(Option.Id("low"), "Lunge low"))

/** A bout: where the player lunged, and where the riposte landed, none until the lunge. */
internal data class Bout(val lunged: Option.Id?, val riposte: Int?) : SystemState

/** The player's lunge along [line]. */
internal data class Lunge(val line: Option.Id) : SystemFrame

/** The player lunged along [line], and the riposte landed on [riposte]. */
internal data class Lunged(val line: Option.Id, val riposte: Int) : SystemEvent

/** On guard, the player is asked where to lunge. */
internal data object OnGuard : Resume<Lunge> {
    override fun answered(answer: Option.Id): Lunge = Lunge(answer)
}

/**
 * Fencing: before anything else the player lunges high or low, once, and the riposte rolls a d6. With [tactics], its
 * tactics suggest a line drawn on the asker's dice; without, they suggest none. With [faulting], asking its tactics throws it.
 * With [refusing], the lunge the answer stacks is refused as the run settles, as a damaged save's answer is.
 */
internal class Fencing(private val tactics: Boolean, private val faulting: Throwable? = null, private val refusing: Refusal? = null) :
    GameSystem<Bout, Nothing, Nothing, Lunge, Nothing, Nothing, Lunged, OnGuard>(
        SystemDefinition(
            PluginId.of("fencing"), Version.of("1.0.0"), CaretRange.of("^1"),
            Outcomes(listOf(Outcomes.Key("touched")), emptyMap()), emptyMap(), emptyList(),
        ),
    ) {
    override fun createRun(setup: RunSetup) = Bout(null, null)

    override fun nextDecision(state: Bout): Decision<Lunge, OnGuard>? =
        if (state.lunged == null) Decision("guard", ActorId.PLAYER, "Where do you lunge?", LINES, OnGuard) else null

    override fun runFrame(frame: Lunge, state: Bout, dice: Dice): SystemResult<Lunged, Lunge, OnGuard> =
        if (refusing != null) throw refusing else SystemResult(listOf(Occurrence.Own(Lunged(frame.line, dice.roll(6)))))

    override fun applyEvent(state: Bout, event: Lunged): Bout = Bout(event.line, event.riposte)

    override fun tactical(decision: Decision<Lunge, OnGuard>, state: Bout, dice: Dice): Option.Id? =
        if (faulting != null) throw faulting else if (tactics) decision.options[dice.below(decision.options.size)].id else super.tactical(decision, state, dice)

    override fun decidePolicy(decision: Decision<Lunge, OnGuard>, state: Bout, dice: Dice) = decision.options.first().id

    override fun holds(predicate: Nothing, state: Bout) = predicate

    // Nothing reaches any of these: none of what each is handed can be made.
    override fun decideCheck(asked: Nothing, state: Bout, dice: Dice) = asked

    override fun startEncounter(encounter: Nothing, options: Encounter.Options, state: Bout, dice: Dice) = encounter

    override fun applyEffect(effect: Nothing, state: Bout, dice: Dice) = effect
}
