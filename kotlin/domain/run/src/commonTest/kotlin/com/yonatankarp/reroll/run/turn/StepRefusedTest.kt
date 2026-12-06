package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.aRunInTheCasino
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.cashIn
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.gainLuck
import com.yonatankarp.reroll.run.fixtures.goblinAmbush
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private fun answer(decision: String, option: String) = Input.Answer(decision, Option.Id(option))

/** The casino's floor with the croupier's cash-in waiting on top, which deals a mark once answered. */
private val CASHING_IN = aRunInTheCasino(stack = listOf(Stacked.Waiting(cashIn(Call(listOf(Occurrence.Own(Marked)))))))

// An answer the run cannot take, refused for the first thing wrong with it: no decision waits, another decision
// waits, or the decision waiting does not offer the option. The croupier's cash-in would deal whatever it was
// answered with; the d6 system's cost knows only its own costs.
class StepRefusedTest {
    private val game = Game(Croupier(), casino)

    @Test
    fun `an answer to a run whose story has ended is refused as nothing waits`() {
        // Given
        val street = game.answering(game.started("chips"), "bet", "1").last()
        val expected = Step.Refused.NothingWaiting

        // When
        val actual = game.step(street.state, answer("scene:street", "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to a run with the rule systems own frame on top is refused as nothing waits`() {
        // Given
        val run = aRunInTheCasino(stack = listOf(Stacked.System(CroupierFrame.Countdown(0))))
        val expected = Step.Refused.NothingWaiting

        // When
        val actual = game.step(run, answer("croupier:cash-in", "cash-in"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to a run with the storys frame on top and nothing asked for is refused as nothing waits`() {
        // Given
        val run = aRunInTheCasino(stack = listOf(toDo(gainLuck(1))))
        val expected = Step.Refused.NothingWaiting

        // When
        val actual = game.step(run, answer("scene:floor", "bet"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to another decision than the scenes is refused naming both`() {
        // Given
        val expected = Step.Refused.AnotherWaiting("scene:floor", "wrong")

        // When
        val actual = game.step(aRunInTheCasino(), answer("wrong", "bet"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to the rule systems decision while the scenes waits is refused`() {
        // Given
        val expected = Step.Refused.AnotherWaiting("scene:floor", "croupier:cash-in")

        // When
        val actual = game.step(aRunInTheCasino(), answer("croupier:cash-in", "cash-in"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to the scenes decision while the rule systems waits is refused`() {
        // Given
        val expected = Step.Refused.AnotherWaiting("croupier:cash-in", "scene:floor")

        // When
        val actual = game.step(CASHING_IN, answer("scene:floor", "bet"))

        // Then
        assertEquals(expected, actual)
    }

    // The fight's cost waits once the treeline is looked at from the ambush seed.
    @Test
    fun `an answer to the scene left behind while a cost waits is refused`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val cost = goblins.answered(goblins.started("ambush"), "0")
        val expected = Step.Refused.AnotherWaiting("d6:cost:roadside:d6-base:foe/goblin", "scene:road")

        // When
        val actual = goblins.step(cost.state, answer("scene:road", "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer to another decision is refused for that though its option is none either`() {
        // Given
        val expected = Step.Refused.AnotherWaiting("scene:floor", "wrong")

        // When
        val actual = game.step(aRunInTheCasino(), answer("wrong", "99"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option the scene does not offer is refused`() {
        // Given
        val expected = Step.Refused.NotOffered(Option.Id("99"))

        // When
        val actual = game.step(aRunInTheCasino(), answer("scene:floor", "99"))

        // Then
        assertEquals(expected, actual)
    }

    // The back room needs two marks, and the croupier has made none.
    @Test
    fun `a choice closed to the party is refused as not offered`() {
        // Given
        val expected = Step.Refused.NotOffered(Option.Id("vip"))

        // When
        val actual = game.step(aRunInTheCasino(), answer("scene:floor", "vip"))

        // Then
        assertEquals(expected, actual)
    }

    // Every choice on the floor has an id, so none is answered by its place.
    @Test
    fun `a choice with an id is not answered by its place`() {
        // Given
        val expected = Step.Refused.NotOffered(Option.Id("0"))

        // When
        val actual = game.step(aRunInTheCasino(), answer("scene:floor", "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option the rule systems decision does not offer is refused though the decision would take any`() {
        // Given
        val expected = Step.Refused.NotOffered(Option.Id("fold"))

        // When
        val actual = game.step(CASHING_IN, answer("croupier:cash-in", "fold"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cost that is none of the costs is refused`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val cost = goblins.answered(goblins.started("ambush"), "0")
        val expected = Step.Refused.NotOffered(Option.Id("giveUp"))

        // When
        val actual = goblins.step(cost.state, answer("d6:cost:roadside:d6-base:foe/goblin", "giveUp"))

        // Then
        assertEquals(expected, actual)
    }
}
