package com.yonatankarp.reroll.run.start

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.run.fixtures.ALERT
import com.yonatankarp.reroll.run.fixtures.ASLEEP
import com.yonatankarp.reroll.run.fixtures.COME_TO_THE_GATE
import com.yonatankarp.reroll.run.fixtures.HouseRules
import com.yonatankarp.reroll.run.fixtures.RAIN
import com.yonatankarp.reroll.run.fixtures.SALT
import com.yonatankarp.reroll.run.fixtures.SILK
import com.yonatankarp.reroll.run.fixtures.SPICE
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.story.party.Party
import kotlin.test.Test
import kotlin.test.assertEquals

private fun below3(vararg values: Int) = values.map { Dice.Roll(3, it) }

class OpeningWorldTest {
    // The d6 system rolls below 3 for each of the four in the party, on the world dice, after three companions were
    // drawn from them, and it is set up once a run.
    @Test
    fun `the rule system sets the run up once with the world dice after the companions are drawn`() {
        // Given
        val seeds = listOf("gate", "oasis", "wind")
        val expected = mapOf(
            "gate" to listOf(below3(1, 2, 1, 1)),
            "oasis" to listOf(below3(2, 2, 0, 0)),
            "wind" to listOf(below3(2, 0, 0, 0)),
        )

        // When
        val actual = seeds.associateWith { seed ->
            val system = WatchedSystem()
            Game(system, caravan()).opening(Seed(seed), emptyMap())
            system.setups
        }

        // Then
        assertEquals(expected, actual)
    }

    // The player and the three companions each start with the luck the d6 system rolled for them.
    @Test
    fun `a run stands in the rule systems state as it set the run up`() {
        // Given
        val game = Game(WatchedSystem(), caravan())
        val expected = mapOf(
            "gate" to luck("player" to 1, "companion-1" to 2, "companion-2" to 1, "companion-3" to 1),
            "oasis" to luck("player" to 2, "companion-1" to 2, "companion-2" to 0, "companion-3" to 0),
        )

        // When
        val actual = expected.keys.associateWith { game.opening(Seed(it), emptyMap()).state.system }

        // Then
        assertEquals(expected, actual)
    }

    // From the same seed, the d6 system rolls four times to set the run up and the house rules not at all, so the
    // variants, rolled for after it, come out otherwise: the guard is alert under d6 and asleep under the house rules.
    @Test
    fun `the variants are rolled for after the rule system has set the run up`() {
        // Given
        val caravan = caravan()
        val games = mapOf("d6" to Game(WatchedSystem(), caravan), "house rules" to Game(HouseRules(), caravan))
        val expected = mapOf(
            "d6" to listOf(COME_TO_THE_GATE, toDo(RAIN), toDo(ALERT), toDo(SILK)),
            "house rules" to listOf(COME_TO_THE_GATE, toDo(RAIN), toDo(ASLEEP), toDo(SPICE)),
        )

        // When
        val actual = games.mapValues { (_, game) -> game.opening(Seed("oasis"), emptyMap()).state.stack }

        // Then
        assertEquals(expected, actual)
    }

    // A party of one has no companion to draw, so the d6 system's one roll, for the player, is the world dice's first
    // and the variants come out otherwise than for a party of four from the same seed.
    @Test
    fun `a party of one draws no companion before the rule system sets the run up`() {
        // Given
        val system = WatchedSystem()
        val game = Game(system, caravan(party = Party(1)))
        val expectedSetups = listOf(below3(1))
        val expected = listOf(COME_TO_THE_GATE, toDo(RAIN), toDo(ALERT), toDo(SALT))

        // When
        val actual = game.opening(Seed("oasis"), emptyMap()).state.stack
        val actualSetups = system.setups

        // Then
        assertEquals(expectedSetups, actualSetups)
        assertEquals(expected, actual)
    }
}
