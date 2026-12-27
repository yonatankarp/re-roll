package com.yonatankarp.reroll.ui.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.theFightWithOnTheChiefsSquare
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard's first turn on the road, with one of the party come to stand on the goblin chief's square: Enter there
// goes round those standing on it, passing over any with nothing to do to them.
class NextOnASquareTest {
    private val theChiefsSquare = Combat.Square(10, 7)

    @Test
    fun `with no one picked enter picks oren first where he stands first on the chiefs square`() {
        // Given
        val expected = OREN

        // When
        val actual = nextOn(theChiefsSquare, theFightWithOnTheChiefsSquare("Oren").fighters, picked = null)?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with oren picked enter goes on to the chief`() {
        // Given
        val expected = THE_CHIEF

        // When
        val actual = nextOn(theChiefsSquare, theFightWithOnTheChiefsSquare("Oren").fighters, picked = OREN)?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the chief picked enter goes round again to oren`() {
        // Given
        val expected = OREN

        // When
        val actual = nextOn(theChiefsSquare, theFightWithOnTheChiefsSquare("Oren").fighters, picked = THE_CHIEF)?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `enter passes over bram with nothing to do to him for the chief`() {
        // Given
        val expected = THE_CHIEF

        // When
        val actual = nextOn(theChiefsSquare, theFightWithOnTheChiefsSquare("Bram").fighters, picked = null)?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on bram's own square with nothing to do to him enter takes him all the same`() {
        // Given
        val fighters = theFightWithOnTheChiefsSquare("Oren").fighters
        val expected = ActorId("companion-2")

        // When
        val actual = nextOn(Combat.Square(5, 6), fighters, picked = null)?.id

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val OREN = ActorId("companion-3")
        val THE_CHIEF = ActorId("rearguard:chief-1")
    }
}
