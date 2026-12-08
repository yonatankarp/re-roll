package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.answerTo
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.gatehouse
import com.yonatankarp.reroll.run.fixtures.hauntedHouse
import com.yonatankarp.reroll.run.fixtures.goblinAmbush
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether an answer surely ends the story at an ending: the goblin ambush's road from the seed 1, its fight after
// checking the treeline there, and its cost after a miss from bot-4; the haunted house's cellar door from the seed 2;
// the gatehouse's gate, and its gatekeeper's cost from gate-1.
class EndsForCertainTest {
    private val ambush = Game(D6System, goblinAmbush)
    private val gates = Game(D6System, gatehouse)
    private val house = Game(D6System, hauntedHouse)

    @Test
    fun `turning back to the village ends the ambush for certain`() {
        // Given
        val road = ambush.started("1")
        val expected = true

        // When
        val actual = ambush.endsForCertain(road.state, answerTo(road, "1"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `checking the treeline does not end the ambush for certain since it rolls a die`() {
        // Given
        val road = ambush.started("1")
        val expected = false

        // When
        val actual = ambush.endsForCertain(road.state, answerTo(road, "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `driving the goblins off ends the ambush for certain on the safe road`() {
        // Given
        val fight = ambush.answered(ambush.started("1"), "0")
        val expected = true

        // When
        val actual = ambush.endsForCertain(fight.state, answerTo(fight, "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending luck on the goblins cost is the rule systems decision and never tried`() {
        // Given
        val cost = ambush.answered(ambush.started("bot-4"), "0")
        val expected = false

        // When
        val actual = ambush.endsForCertain(cost.state, answerTo(cost, "spendLuck"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking on to a locked door is a dead end and no ending`() {
        // Given
        val gate = gates.started("gate")
        val expected = false

        // When
        val actual = gates.endsForCertain(gate.state, answerTo(gate, "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning home from the gate ends the story for certain`() {
        // Given
        val gate = gates.started("gate")
        val expected = true

        // When
        val actual = gates.endsForCertain(gate.state, answerTo(gate, "1"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer the gate does not offer ends nothing`() {
        // Given
        val gate = gates.started("gate")
        val expected = false

        // When
        val actual = gates.endsForCertain(gate.state, answerTo(gate, "7"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `forcing the cellar lock rolls a die so it ends the house only by chance though here it does`() {
        // Given
        val door = house.answered(house.started("2"), "0")
        val expected = false

        // When
        val actual = house.endsForCertain(door.state, answerTo(door, "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending luck on the gatekeeper is the rule systems decision and never tried though it would end the story`() {
        // Given
        val cost = gates.answered(gates.started("gate-1"), "2")
        val expected = false

        // When
        val actual = gates.endsForCertain(cost.state, answerTo(cost, "spendLuck"))

        // Then
        assertEquals(expected, actual)
    }
}
