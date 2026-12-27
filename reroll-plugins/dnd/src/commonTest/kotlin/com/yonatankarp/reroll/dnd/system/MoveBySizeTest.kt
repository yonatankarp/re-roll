package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.creature.size.Size
import kotlin.test.Test
import kotlin.test.assertEquals

// Moving through other creatures' spaces by size alone, as every creature may: a Tiny creature's, as over open ground,
// and one at least two sizes larger or smaller, as through Difficult Terrain; never one a size apart, nor by a size
// unknown. The oracles are the squares reached past allies (open ground) and past Stunned foes (Difficult Terrain).

class MoveBySizeTest {
    @Test
    fun `a fighter walks out through a ring of tiny foes as past allies`() {
        // Given
        val expected = aField(*partyOn(ROUND_THE_FIGHTER)).passesOf()

        // When
        val actual = aField(*foesOfSize(Size.Tiny, ROUND_THE_FIGHTER)).disengaged().passesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter walks out through a ring of huge foes as through difficult terrain`() {
        // Given
        val expected = THROUGH_STUNNED_FOES

        // When
        val actual = aField(*foesOfSize(Size.Huge, ROUND_THE_FIGHTER)).disengaged().passesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter ringed by large foes goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aField(*foesOfSize(Size.Large, ROUND_THE_FIGHTER)).passesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a huge monster walks through a medium foe's space as through difficult terrain`() {
        // Given: 10 feet into the fighter's square on 1, then 5 a square
        val expected = listOf("2/15", "3/20", "4/25", "5/30")

        // When
        val actual = aWalledStrip(".F....", mover = OF_SIZE.getValue(Size.Huge)).stripPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature of no known size ringed by huge foes goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aField(*foesOfSize(Size.Huge, ROUND_THE_FIGHTER)).withPlayer { it.copy(build = A_NIMBLE_HALFLING_OF_NO_SIZE) }.passesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature of no known size still walks out through tiny foes`() {
        // Given
        val expected = aField(*partyOn(ROUND_THE_FIGHTER)).passesOf()

        // When
        val actual = aField(*foesOfSize(Size.Tiny, ROUND_THE_FIGHTER))
            .withPlayer { it.copy(build = A_NIMBLE_HALFLING_OF_NO_SIZE) }.disengaged().passesOf()

        // Then
        assertEquals(expected, actual)
    }
}
