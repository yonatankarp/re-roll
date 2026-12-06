package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange

/** The coin in play and whose coin it is. */
internal data class Coin(val faces: List<String>, val holders: List<String> = emptyList()) : SystemState

internal object Toss : Check

/**
 * A system that reads what a check and a run's start are handed, so a test can tell what the seam carried: a check
 * tosses the coin of the state it was given with the dice it was given. It has no encounters, frames, effects or
 * predicates, so those are Nothing and the compiler lets nobody hand it one. scratchpad oracle-coin.ts is the same
 * system over the TypeScript seam and dice.
 */
internal object CoinSystem : GameSystem<Coin, Toss, Nothing, Nothing, Nothing, Nothing>(
    SystemDefinition(
        PluginId.of("coin"),
        CaretRange.of("^1"),
        Outcomes(
            listOf(Outcomes.Key("heads"), Outcomes.Key("edge"), Outcomes.Key("tails")),
            mapOf(Outcomes.Name("either") to listOf(Outcomes.Key("heads"), Outcomes.Key("tails"))),
        ),
        contentKinds = emptyMap(),
    ),
) {
    val COIN = SystemSetting.Id("coin")
    val TWO_HEADED = Option.Id("two-headed")

    // Each companion costs one roll, in the party's order; the coin belongs to whoever plays.
    override fun createRun(setup: RunSetup): Coin {
        setup.party.filter { it.role == RunSetup.Member.Role.Companion }.forEach { _ -> setup.dice.below(10) }
        return Coin(
            faces = if (setup.settings[COIN] == TWO_HEADED) listOf("heads", "heads") else listOf("heads", "tails"),
            holders = setup.party.filter { it.role == RunSetup.Member.Role.Player }.map { it.name },
        )
    }

    override fun decideCheck(asked: Toss, state: Coin, dice: Dice) =
        CheckResult(Outcomes.Key(state.faces[dice.below(state.faces.size)]))

    override fun startEncounter(
        encounter: Nothing,
        options: Encounter.Options,
        state: Coin,
        dice: Dice,
    ): SystemResult = encounter

    override fun runFrame(frame: Nothing, state: Coin, dice: Dice): SystemResult = frame

    override fun applyEffect(effect: Nothing, state: Coin, dice: Dice): SystemResult = effect

    override fun holds(predicate: Nothing, state: Coin): Boolean = predicate

    override fun applyEvent(state: Coin, event: SystemEvent) = state

    override fun decidePolicy(decision: Decision, state: Coin, dice: Dice): Option.Id = decision.options.first().id
}
