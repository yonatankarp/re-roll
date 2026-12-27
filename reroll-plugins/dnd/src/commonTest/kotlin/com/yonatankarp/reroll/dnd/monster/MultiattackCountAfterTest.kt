package com.yonatankarp.reroll.dnd.monster

import kotlin.test.Test
import kotlin.test.assertEquals

class MultiattackCountAfterTest {
    @Test
    fun `a count of times written after an attack's name is its count`() {
        // Given
        val beast = aBeast(1, "Bite", "Ray", text = "Multiattack. The beast makes one Bite attack and uses Ray three times. x")
        val routine = listOf(place(0), place(1), place(1), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `twice written after an attack's name counts it two times`() {
        // Given: the rust monster's shape, its Antennae an attack here
        val beast = aBeast(1, "Bite", "Antennae", text = "Multiattack. The beast makes one Bite attack and uses Antennae Twice. x")
        val routine = listOf(place(0), place(1), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an or before uses offers another routine to choose instead`() {
        // Given: its routines Slam or the spark twice, never both
        val golem = aBeast(
            2, "Slam", "Spark",
            text = "Multiattack. The golem makes two Slam attacks or uses Spark twice. x",
        )
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(1), place(1)))

        // When
        val actual = golem.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an or before it uses offers another routine to choose instead`() {
        // Given
        val giant = aBeast(
            2, "Club", "Rock",
            text = "Multiattack. The giant makes two Club attacks, or it uses Rock twice. x",
        )
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(1), place(1)))

        // When
        val actual = giant.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
