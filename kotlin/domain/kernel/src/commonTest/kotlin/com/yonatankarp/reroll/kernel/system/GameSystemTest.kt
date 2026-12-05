package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

private object Tossed : SystemState
private object Toss : Check

// The smallest system there is: every check comes out as [result]. It has no encounters, frames, effects or
// predicates, so those are Nothing and the compiler lets nobody hand it one.
private class CoinSystem(private val result: String) : GameSystem<Tossed, Toss, Nothing, Nothing, Nothing, Nothing>(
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

private fun dice() = SeededDice(RngState.fromSeed("coin"))

class GameSystemTest {
    // Rule: a story maps each outcome key to what happens next, so a check must come out as one of the system's
    // keys. A group is a story's shorthand for several keys, not a result.
    @Test
    fun aCheckComesOutAsOneOfTheSystemsOutcomes() {
        for (key in listOf("heads", "edge", "tails")) {
            assertEquals(key, CoinSystem(key).resolveCheck(Toss, dice()).outcome.value)
        }
        for (stray in listOf("rim", "either", "Tails")) {
            val failure = assertFailsWith<IllegalStateException>(stray) { CoinSystem(stray).resolveCheck(Toss, dice()) }
            assertContains(failure.message.orEmpty(), "System coin: \"$stray\" is not one of its outcomes")
        }
    }

    // TypeScript nextDecision returns null when the system waits on nothing; a system with no turns need not say so.
    @Test
    fun aSystemWaitsOnNoDecisionUnlessItSaysSo() {
        assertNull(CoinSystem("heads").nextDecision(Tossed))
    }
}
