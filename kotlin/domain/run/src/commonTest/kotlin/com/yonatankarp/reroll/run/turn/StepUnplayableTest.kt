package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.goblinAmbush
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

// A run taken up from a damaged save may wait on a decision that offers what its rules cannot play. The answer is
// refused in the rules' words, and nothing happens, rather than the rules' refusal escaping to whoever answered.
class StepUnplayableTest {
    private val goblins = Game(D6System, goblinAmbush)

    /** The goblins' cost waiting on top, offering besides d6's own costs one that d6 has none of. */
    private fun aCostOffering(option: String) = goblins.answered(goblins.started("ambush"), "0").state.let { cost ->
        val offering = cost.stack.map { stacked ->
            when (stacked) {
                is Stacked.Waiting -> Stacked.Waiting(
                    stacked.decision.let { Decision(it.id, it.actor, it.prompt, it.options + Option(Option.Id(option), option), it.resume) },
                )
                is Stacked.Story, is Stacked.System -> stacked
            }
        }
        GameState(cost.dice, offering, cost.story, cost.system)
    }

    @Test
    fun `an answer offered that the rules cannot play is refused in their words`() {
        // Given
        val expected = Step.Refused.Unplayable("Not a cost: giveUp")

        // When
        val actual = goblins.step(aCostOffering("giveUp"), Input.Answer("d6:cost:roadside:d6-base:foe/goblin", Option.Id("giveUp")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the costs the rules know are still played where one more is offered`() {
        // Given
        val expected = true

        // When
        val step = goblins.step(aCostOffering("giveUp"), Input.Answer("d6:cost:roadside:d6-base:foe/goblin", Option.Id("takeTime")))
        val actual = when (step) {
            is Step.Taken -> true
            is Step.Refused -> false
        }

        // Then
        assertEquals(expected, actual)
    }
}
