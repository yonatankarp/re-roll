package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.AnsweringOnce
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import com.yonatankarp.reroll.blackbox.fixtures.theGateReordered
import kotlin.test.Test
import kotlin.test.assertEquals

// A number names the choice at that place on screen, counted from 1, as the choices are numbered there.
class ChoosingByPlaceTest {
    private val gate = theGate()

    @Test
    fun `the first choice on screen is the one at place one`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", listOf("The road winds on.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(1)).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last choice on screen is the one at the place of their count`() {
        // Given
        val expected = Played.Shown(gate.screenAt("inn", listOf("The inn is warm.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(3)).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a place names the choice there in the order the decision offers them`() {
        // Given
        val reordered = theGateReordered(2, 0, 1)
        val expected = listOf(
            Played.Shown(reordered.screenAt("inn", listOf("The inn is warm.")), null),
            Played.Shown(reordered.screenAt("road", listOf("The road winds on.")), null),
            Played.Shown(reordered.screenAt("gate", listOf("Dawn breaks.", "The gate stands open.")), null),
        )

        // When
        val actual = (1..3).map { aBlackBox(Opening(reordered)).playedAfterAStart(place(it)).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `places before the first after the last and between two are no choice and change nothing`() {
        // Given
        val places = listOf(0, -1, 4, 1.5)
        val expected = places.map { Played.Shown(gate.screenAt("gate", emptyList()), Refusal.NotAChoice) }

        // When
        val actual = places.map { aBlackBox(Opening(gate)).playedAfterAStart(place(it)).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice refused leaves the run where it stood so the next answer plays from there`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", listOf("The road winds on.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(9), place(1)).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the story has ended no place is a choice`() {
        // Given
        val expected = Played.Shown(gate.screenAt("inn", emptyList()), Refusal.NotAChoice)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(3), place(1)).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice on screen that the run refuses stops the case in the runs words`() {
        // Given
        val expected = listOf(
            Played.Stopped("No decision is waiting"),
            Played.Shown(gate.screenAt("road", emptyList()), Refusal.NotAChoice),
        )

        // When
        val actual = aBlackBox(Opening(gate), answering = AnsweringOnce()).playedAfterAStart(place(1), place(1), place(9)).drop(2)

        // Then
        assertEquals(expected, actual)
    }
}
