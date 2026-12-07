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
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup

/**
 * The d6 system, remembering each event of its own it was handed to fold and the state it was handed with it, each
 * time it set a run up, the rolls it made to do so, and how many times it was asked for a decision of its own.
 */
internal class WatchedSystem :
    GameSystem<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost>(
        D6System.definition,
    ) {
    private val handed = mutableListOf<Pair<D6State, LuckChanged>>()
    val folded: List<Pair<D6State, LuckChanged>> get() = handed

    override fun applyEvent(state: D6State, event: LuckChanged): D6State {
        handed += state to event
        return D6System.applyEvent(state, event)
    }

    private val setUp = mutableListOf<List<Dice.Roll>>()
    val setups: List<List<Dice.Roll>> get() = setUp.toList()

    override fun createRun(setup: RunSetup): D6State {
        val dice = WatchedDice(setup.dice)
        return D6System.createRun(RunSetup(setup.settings, setup.party, dice)).also { setUp += dice.rolls }
    }

    override fun decideCheck(
        asked: D6Check,
        state: D6State,
        dice: Dice,
    ): CheckResult<LuckChanged, D6Frame, ChooseCost> = D6System.resolveCheck(asked, state, dice)

    override fun startEncounter(encounter: D6Encounter, options: Encounter.Options, state: D6State, dice: Dice) =
        D6System.startEncounter(encounter, options, state, dice)

    override fun runFrame(frame: D6Frame, state: D6State, dice: Dice) = D6System.runFrame(frame, state, dice)

    override fun applyEffect(effect: GainLuck, state: D6State, dice: Dice) = D6System.applyEffect(effect, state, dice)

    override fun holds(predicate: HasLuck, state: D6State) = D6System.holds(predicate, state)

    var decisionsAsked = 0
        private set

    override fun nextDecision(state: D6State): Decision<D6Frame, ChooseCost>? {
        decisionsAsked += 1
        return D6System.nextDecision(state)
    }

    override fun decidePolicy(decision: Decision<D6Frame, ChooseCost>, state: D6State, dice: Dice) =
        D6System.decidePolicy(decision, state, dice)
}
