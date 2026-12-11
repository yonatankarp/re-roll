package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.run.state.Game

/** The d6 system with a fault in its rules: passing into any scene after the first breaks them. */
internal class Brittle : GameSystem<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost>(
    D6System.definition,
) {
    private var entered = 0

    override fun sceneEntered(state: D6State): List<LuckChanged> {
        entered++
        check(entered < 2) { "The rules break passing into another scene" }
        return emptyList()
    }

    override fun createRun(setup: RunSetup) = D6System.createRun(setup)

    override fun applyEvent(state: D6State, event: LuckChanged) = D6System.applyEvent(state, event)

    override fun decideCheck(asked: D6Check, state: D6State, dice: Dice) = D6System.resolveCheck(asked, state, dice)

    override fun startEncounter(encounter: D6Encounter, options: Encounter.Options, state: D6State, dice: Dice) =
        D6System.startEncounter(encounter, options, state, dice)

    override fun runFrame(frame: D6Frame, state: D6State, dice: Dice) = D6System.runFrame(frame, state, dice)

    override fun applyEffect(effect: GainLuck, state: D6State, dice: Dice) = D6System.applyEffect(effect, state, dice)

    override fun holds(predicate: HasLuck, state: D6State) = D6System.holds(predicate, state)

    override fun nextDecision(state: D6State): Decision<D6Frame, ChooseCost>? = D6System.nextDecision(state)

    override fun decidePolicy(decision: Decision<D6Frame, ChooseCost>, state: D6State, dice: Dice) =
        D6System.decidePolicy(decision, state, dice)
}

/** The goblin ambush set out under the d6 system whose rules break past its first scene, shown through the chronicle. */
internal fun theBrittleAmbush() = BoundTable(GOBLIN_AMBUSH, Game(Brittle(), goblinAmbush), D6Saves(), Chronicle, THE_AMBUSH_SHOWN)
