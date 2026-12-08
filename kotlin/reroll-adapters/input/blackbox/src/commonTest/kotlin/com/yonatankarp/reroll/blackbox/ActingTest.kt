package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.AnsweringOnce
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import kotlin.test.Test
import kotlin.test.assertEquals

// An act answers option ids one after another, as the map sends them; each must be on screen when its turn comes.
class ActingTest {
    private val gate = theGate()

    private fun act(vararg ids: String) = Command.Act(ids.toList())

    @Test
    fun `an act tells what each of its answers told in turn`() {
        // Given
        val expected = Played.Shown(
            gate.screenAt("road", listOf("Dawn breaks.", "The gate stands open.", "The road winds on.")),
            null,
        )

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(act("1", "0")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answers given in another order tell in that order`() {
        // Given
        val expected = Played.Shown(
            gate.screenAt("gate", listOf("The road winds on.", "The gate stands open.", "Dawn breaks.", "The gate stands open.")),
            null,
        )

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(act("0", "back", "1")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id not on screen when its turn comes keeps the answers before it and what they told`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", listOf("The road winds on.")), Refusal.NotAChoice)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(act("0", "1", "on")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `play goes on from where an act was refused`() {
        // Given
        val expected = Played.Shown(gate.screenAt("inn", listOf("The inn is warm.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(act("0", "9"), place(1)).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an act whose first id is not on screen tells nothing and changes nothing`() {
        // Given
        val expected = listOf(
            Played.Shown(gate.screenAt("gate", emptyList()), Refusal.NotAChoice),
            Played.Shown(gate.screenAt("road", listOf("The road winds on.")), null),
        )

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(act("on", "0"), place(1)).drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an act names a choice by its id alone never by its label or place`() {
        // Given
        val acts = listOf(act("Take the road"), act("1.0"))
        val expected = acts.map { Played.Shown(gate.screenAt("gate", emptyList()), Refusal.NotAChoice) }

        // When
        val actual = acts.map { aBlackBox(Opening(gate)).playedAfterAStart(it).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer on screen that the run refuses stops the act where the answers before it left the run`() {
        // Given
        val expected = listOf(
            Played.Stopped("No decision is waiting"),
            Played.Shown(gate.screenAt("road", emptyList()), Refusal.NotAChoice),
        )

        // When
        val actual = aBlackBox(Opening(gate), answering = AnsweringOnce()).playedAfterAStart(act("0", "on"), act("9")).drop(1)

        // Then
        assertEquals(expected, actual)
    }
}
