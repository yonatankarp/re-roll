package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange

internal object Tossed : SystemState
internal object Toss : Check

// The smallest system there is: every check comes out as [result]. It has no encounters, frames, effects or
// predicates, so those are Nothing and the compiler lets nobody hand it one.
internal class CoinSystem(private val result: String) : GameSystem<Tossed, Toss, Nothing, Nothing, Nothing, Nothing>(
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
    override fun createRun(setup: RunSetup) = Tossed
    override fun decideCheck(asked: Toss, dice: Dice) = CheckResult(Outcomes.Key(result))
    override fun startEncounter(encounter: Nothing): SystemResult = encounter
    override fun runFrame(frame: Nothing, dice: Dice): SystemResult = frame
    override fun applyEffect(effect: Nothing): SystemResult = effect
    override fun holds(predicate: Nothing, state: Tossed): Boolean = predicate
    override fun applyEvent(state: Tossed, event: SystemEvent) = state
    override fun decidePolicy(decision: Decision): Option.Id = decision.options.first().id
}
