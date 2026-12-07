package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * The d6 system as a keeper of records: it folds its own events as d6 does and remembers each, with the state it was
 * handed it, says as d6 does what it waits on and whether something holds, and fails the test if it is asked to play
 * anything: to set a run up, roll, run a frame, apply an effect, start an encounter, or answer a decision.
 */
internal class Archivist :
    GameSystem<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost>(
        D6System.definition,
    ) {
    private val handed = mutableListOf<Pair<D6State, LuckChanged>>()
    val folded: List<Pair<D6State, LuckChanged>> get() = handed.toList()

    override fun applyEvent(state: D6State, event: LuckChanged): D6State {
        handed += state to event
        return D6System.applyEvent(state, event)
    }

    override fun createRun(setup: RunSetup): D6State = played("set a run up")

    override fun decideCheck(asked: D6Check, state: D6State, dice: Dice): CheckResult<LuckChanged, D6Frame, ChooseCost> =
        played("roll a check")

    override fun startEncounter(
        encounter: D6Encounter,
        options: Encounter.Options,
        state: D6State,
        dice: Dice,
    ): SystemResult<LuckChanged, D6Frame, ChooseCost> = played("start an encounter")

    override fun runFrame(frame: D6Frame, state: D6State, dice: Dice): SystemResult<LuckChanged, D6Frame, ChooseCost> =
        played("run a frame")

    override fun applyEffect(effect: GainLuck, state: D6State, dice: Dice): SystemResult<LuckChanged, D6Frame, ChooseCost> =
        played("apply an effect")

    override fun holds(predicate: HasLuck, state: D6State): Boolean = D6System.holds(predicate, state)

    override fun nextDecision(state: D6State): Decision<D6Frame, ChooseCost>? = D6System.nextDecision(state)

    override fun decidePolicy(decision: Decision<D6Frame, ChooseCost>, state: D6State, dice: Dice): Option.Id =
        played("answer a decision")

    private fun played(what: String): Nothing = error("A run taken up from its log asked the rule system to $what")
}
