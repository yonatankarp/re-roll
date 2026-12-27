package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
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
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** How many marks the croupier has made in a run. */
internal data class Tally(val marks: Int) : SystemState

/** The croupier made one more mark. */
internal data object Marked : SystemEvent

/** What the croupier says when it is handed something: what it tells happened, then what it wants next. */
internal data class Call(
    val told: List<Occurrence<Marked>> = emptyList(),
    val next: List<Next<CroupierFrame, Raise>> = emptyList(),
)

internal sealed interface CroupierFrame : SystemFrame {
    /** The croupier makes [call] when it comes to this. */
    data class Deal(val call: Call) : CroupierFrame

    /** A count down from [left]: each count asks for the next, until none is left. */
    data class Countdown(val left: Int) : CroupierFrame
}

/**
 * The croupier's question answered: it deals the [call] it held, unless its wheel [jams], a fault in its rules thrown
 * as a broken `require` is, and so never their refusal.
 */
internal data class Raise(val call: Call, val jams: Boolean = false) : Resume<CroupierFrame> {
    override fun answered(answer: Option.Id): CroupierFrame {
        require(!jams) { "The croupier's wheel jams" }
        return CroupierFrame.Deal(call)
    }
}

/** The croupier asking the player to cash in, and then making [call], unless its wheel [jams]. */
internal fun cashIn(call: Call, jams: Boolean = false) = Decision(
    "croupier:cash-in", ActorId.PLAYER, "Cash in your marks?", listOf(Option(Option.Id("cash-in"), "Cash in")),
    Raise(call, jams),
)

/** An effect the croupier was handed: the effect, the run's marks as it was handed them, and the d6 it rolled. */
internal data class Applied(val effect: GainLuck, val tally: Tally, val rolled: Int)

/** A check the croupier was handed, with the run's marks and what its two d6 came to. */
internal data class Resolved(val check: D6Check, val tally: Tally, val rolled: Int)

/** An encounter the croupier started, what the adventure planned for its end, the run's marks and the d6 it rolled. */
internal data class Started(
    val encounter: Encounter.Id,
    val options: Encounter.Options,
    val tally: Tally,
    val rolled: Int,
)

/** What the croupier was asked whether it holds, and the run's marks it answered by. */
internal data class Asked(val predicate: HasLuck, val tally: Tally)

/**
 * A rule system for the run's tests that plays d6's checks, encounters, effects and predicates by a script. Handed
 * an effect or an encounter it rolls one d6, and handed a check two, and it makes the call it was given for that:
 * [onEffect], [onCheck] (which comes out as [checksComeOut]) or [onStart]. A deal makes the call it holds. Luck is
 * what it has marked, and once it has marked [asksFrom] times it asks the player to cash in. Between a scene's choices
 * it offers its [restsOffered] and its [actionsOffered], and as a scene is entered it tells [onEntered], unless that
 * scene is the [jamsAtEntry]th entered, where its wheel jams, a fault in its rules. Once its [chalkSnaps], folding a
 * mark is a fault in its rules, thrown as a broken `require` is. Given what it [refusesDeals] in, it refuses every deal
 * in those words, as rules refuse what a damaged save stacked. A deal stands on the stack only once it has marked
 * [dealsFrom] times. It remembers all it was handed.
 */
internal class Croupier(
    private val onEffect: Call = Call(),
    private val onStart: Call = Call(),
    private val onCheck: Call = Call(),
    private val checksComeOut: Outcomes.Key = Outcomes.Key("hit"),
    private val asksFrom: Int? = null,
    private val restsOffered: List<RestOption<GainLuck>> = emptyList(),
    private val actionsOffered: List<SceneAction<GainLuck>> = emptyList(),
    private val onEntered: List<Marked> = emptyList(),
    private val jamsAtEntry: Int? = null,
    private val chalkSnaps: Boolean = false,
    private val refusesDeals: String? = null,
    private val dealsFrom: Int = 0,
) : GameSystem<Tally, D6Check, D6Encounter, CroupierFrame, GainLuck, HasLuck, Marked, Raise>(
    SystemDefinition(
        PluginId.of("croupier"), Version.of("1.0.0"), CaretRange.of("^1"), D6System.definition.outcomes, emptyMap(),
    ),
) {
    private val appliedTo = mutableListOf<Applied>()
    val applied: List<Applied> get() = appliedTo.toList()
    private val resolvedBy = mutableListOf<Resolved>()
    val resolved: List<Resolved> get() = resolvedBy.toList()
    private val startedBy = mutableListOf<Started>()
    val started: List<Started> get() = startedBy.toList()
    private val dealtWith = mutableListOf<Tally>()

    /** The run's marks each deal was run with, in turn. */
    val dealt: List<Tally> get() = dealtWith.toList()
    private val askedBy = mutableListOf<Asked>()
    val asked: List<Asked> get() = askedBy.toList()

    override fun createRun(setup: RunSetup) = Tally(0)

    override fun applyEffect(effect: GainLuck, state: Tally, dice: Dice): SystemResult<Marked, CroupierFrame, Raise> {
        appliedTo += Applied(effect, state, dice.roll(6))
        return SystemResult(onEffect.told, onEffect.next)
    }

    override fun decideCheck(asked: D6Check, state: Tally, dice: Dice): CheckResult<Marked, CroupierFrame, Raise> {
        resolvedBy += Resolved(asked, state, dice.roll(6) + dice.roll(6))
        return CheckResult(checksComeOut, onCheck.told, onCheck.next)
    }

    override fun startEncounter(encounter: D6Encounter, options: Encounter.Options, state: Tally, dice: Dice):
        SystemResult<Marked, CroupierFrame, Raise> {
        startedBy += Started(encounter.id, options, state, dice.roll(6))
        return SystemResult(onStart.told, onStart.next)
    }

    override fun runFrame(frame: CroupierFrame, state: Tally, dice: Dice): SystemResult<Marked, CroupierFrame, Raise> =
        when (frame) {
            is CroupierFrame.Deal -> {
                refusesDeals?.let { throw Refusal(it) }
                dealtWith += state
                SystemResult(frame.call.told, frame.call.next)
            }
            is CroupierFrame.Countdown ->
                SystemResult(next = listOf(Next.Run(CroupierFrame.Countdown(frame.left - 1))).filter { frame.left > 0 })
        }

    override fun holds(predicate: HasLuck, state: Tally): Boolean {
        askedBy += Asked(predicate, state)
        return state.marks >= predicate.atLeast
    }

    override fun applyEvent(state: Tally, event: Marked): Tally {
        require(!chalkSnaps) { "The croupier's chalk snaps" }
        return Tally(state.marks + 1)
    }

    override fun stands(frame: CroupierFrame, state: Tally): Boolean = when (frame) {
        is CroupierFrame.Deal -> state.marks >= dealsFrom
        is CroupierFrame.Countdown -> true
    }

    private val decidingFor = mutableListOf<Tally>()

    /** The run's marks each time the croupier was asked for a decision of its own, in turn. */
    val decided: List<Tally> get() = decidingFor.toList()

    override fun nextDecision(state: Tally): Decision<CroupierFrame, Raise>? {
        decidingFor += state
        return cashIn(Call()).takeIf { asksFrom != null && state.marks >= asksFrom }
    }

    override fun decidePolicy(decision: Decision<CroupierFrame, Raise>, state: Tally, dice: Dice): Option.Id =
        decision.options.first().id

    override fun rests(state: Tally): List<RestOption<GainLuck>> = restsOffered

    override fun sceneActions(state: Tally): List<SceneAction<GainLuck>> = actionsOffered

    private val enteredWith = mutableListOf<Tally>()

    /** The run's marks each time a scene was entered, in turn. */
    val scenesEntered: List<Tally> get() = enteredWith.toList()

    override fun sceneEntered(state: Tally): List<Marked> {
        enteredWith += state
        check(enteredWith.size != jamsAtEntry) { "The croupier's wheel jams" }
        return onEntered
    }
}
