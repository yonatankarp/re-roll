package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

// A decision that takes typed text hands what is typed to the rules that asked, as an option would be; text it does
// not take, and text typed where nothing may be typed, is refused as no option offered, and nothing happens.
class StepTypedTest {
    private val goblins = Game(D6System, goblinAmbush)

    private val cost = "d6:cost:roadside:d6-base:foe/goblin"

    /** The goblins' cost waiting on top, taking typed text as [text] allows. */
    private fun aCostTyped(text: TextAnswer?) = goblins.answered(goblins.started("ambush"), "0").state.let { waiting ->
        val typed = waiting.stack.map { stacked ->
            when (stacked) {
                is Stacked.Waiting -> Stacked.Waiting(
                    stacked.decision.let { Decision(it.id, it.actor, it.prompt, it.options, it.resume, text = text) },
                )
                is Stacked.Story, is Stacked.System -> stacked
            }
        }
        GameState(waiting.dice, typed, waiting.story, waiting.system)
    }

    @Test
    fun `typed text the decision takes is handed to the rules that asked`() {
        // Given: d6 knows no cost by that name, so its refusal shows the text reached it
        val expected = Step.Refused.Unplayable("Not a cost: Bob")

        // When
        val actual = goblins.step(aCostTyped(TextAnswer("Cost", 10)), Input.Answer(cost, Option.Id("Bob")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `typed text the decision does not take is refused as no option offered`() {
        // Given
        val expected = Step.Refused.NotOffered(Option.Id("Bobby Tables"))

        // When
        val actual = goblins.step(aCostTyped(TextAnswer("Cost", 10)), Input.Answer(cost, Option.Id("Bobby Tables")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text typed where nothing may be typed is refused as no option offered`() {
        // Given
        val expected = Step.Refused.NotOffered(Option.Id("Bob"))

        // When
        val actual = goblins.step(aCostTyped(null), Input.Answer(cost, Option.Id("Bob")))

        // Then
        assertEquals(expected, actual)
    }
}
