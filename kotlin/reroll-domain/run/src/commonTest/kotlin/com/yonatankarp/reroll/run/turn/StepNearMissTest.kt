package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// An answer names its decision and its option exactly as the decision does: one that comes near, in another case,
// with a space or a zero more, or with part of the name, is refused.
class StepNearMissTest {
    private val game = Game(Croupier(), casino)

    // Each row comes near an option offered in a way of its own: the bar's choices are named by their place, the
    // floor's by their ids.
    @Test
    fun `an option that only comes near one offered is refused as not offered`() {
        // Given
        val floor = game.started("chips")
        val bar = game.answered(floor, "bet")
        val table = listOf(
            Triple(bar, "scene:bar", "01") to Step.Refused.NotOffered(Option.Id("01")),
            Triple(floor, "scene:floor", "BET") to Step.Refused.NotOffered(Option.Id("BET")),
            Triple(floor, "scene:floor", "bet ") to Step.Refused.NotOffered(Option.Id("bet ")),
            Triple(floor, "scene:floor", " bet") to Step.Refused.NotOffered(Option.Id(" bet")),
        )
        val expected = table.map { (_, refused) -> refused }

        // When
        val actual = table.map { (answer, _) ->
            val (turn, decision, option) = answer
            game.step(turn.state, Input.Answer(decision, Option.Id(option)))
        }

        // Then
        assertEquals(expected, actual)
    }

    // Each row comes near the floor's decision id in a way of its own.
    @Test
    fun `an answer to a decision id that only comes near the one waiting is refused as another`() {
        // Given
        val floor = game.started("chips")
        val table = listOf(
            "SCENE:FLOOR" to Step.Refused.AnotherWaiting("scene:floor", "SCENE:FLOOR"),
            "scene:" to Step.Refused.AnotherWaiting("scene:floor", "scene:"),
            "scene:floo" to Step.Refused.AnotherWaiting("scene:floor", "scene:floo"),
            "scene:floor " to Step.Refused.AnotherWaiting("scene:floor", "scene:floor "),
            " scene:floor" to Step.Refused.AnotherWaiting("scene:floor", " scene:floor"),
        )
        val expected = table.map { (_, refused) -> refused }

        // When
        val actual = table.map { (decision, _) -> game.step(floor.state, Input.Answer(decision, Option.Id("bet"))) }

        // Then
        assertEquals(expected, actual)
    }
}
