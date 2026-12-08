package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.cost
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

class PendingTest {
    // The floor's offer comes of two runs opened apart; the costs are asked anew each time.
    @Test
    fun `two decisions a run stopped on that ask the same are equal`() {
        // Given
        val game = Game(Croupier(), casino)
        val pairs = mapOf(
            "the scene's" to (game.started("chips").pending to game.started("chips").pending),
            "the rule system's" to
                (
                    Pending.OfSystem(cost("roadside", "d6-base:foe/goblin")) to
                        Pending.OfSystem(cost("roadside", "d6-base:foe/goblin"))
                    ),
        )
        val expected = pairs.mapValues { true }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision a run stopped on differs from one that asks anything else`() {
        // Given
        val game = Game(Croupier(), casino)
        val floor = game.started("chips")
        val pairs = mapOf(
            "the floor's and the bar's" to (floor.pending to game.answered(floor, "bet").pending),
            "a cost for the goblin and one for the chief" to (
                Pending.OfSystem(cost("roadside", "d6-base:foe/goblin")) to
                    Pending.OfSystem(cost("roadside", "goblin-ambush:foe/chief"))
                ),
        )
        val expected = pairs.mapValues { false }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }
}
