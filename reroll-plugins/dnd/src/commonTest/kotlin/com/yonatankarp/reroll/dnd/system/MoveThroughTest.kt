package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// Moving through other creatures' spaces by a trait: a halfling's Halfling Nimbleness passes a creature of a larger size,
// and a stat block's passage any creature, each foe passed Difficult Terrain and no space stopped in; an incorporeal one
// passes walls too, each wall and each creature passed Difficult Terrain, and an amorphous one squeezes past walls'
// corners. The oracles are the
// squares a creature reaches past foes every creature may pass (the Stunned ring, the dying party), worked out apart.

class MoveThroughTest {
    @Test
    fun `a nimble halfling walks out through a ring of medium foes as through difficult terrain`() {
        // Given
        val expected = THROUGH_STUNNED_FOES

        // When
        val actual = aField(*apesOn(ROUND_THE_FIGHTER)).withPlayer { it.copy(build = A_NIMBLE_HALFLING) }.disengaged().passesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a nimble halfling ringed by foes of its own size goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aField(*goblinsOn(ROUND_THE_FIGHTER)).withPlayer { it.copy(build = A_NIMBLE_HALFLING) }.passesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a nimble halfling of no known size ringed by medium foes goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aField(*apesOn(ROUND_THE_FIGHTER)).withPlayer { it.copy(build = A_NIMBLE_HALFLING_OF_NO_SIZE) }.passesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster that passes any creature walks out through the party standing round it as through difficult terrain`() {
        // Given
        val expected = A_GOBLIN_PAST_THE_DYING

        // When
        val actual = aField(*partyOn(ROUND_THE_FIRST_GOBLIN)).withThePasser().passesOf(ROADSIDE_GOBLIN_1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incorporeal monster passes a wall as difficult terrain but does not stop in it`() {
        // Given: 5 feet to 1, 10 into the wall on 2, then 5 a square
        val expected = listOf("1/5", "3/20", "4/25", "5/30")

        // When
        val actual = aWalledStrip("..#...").stripPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster that passes creatures but not walls is stopped by a wall`() {
        // Given
        val expected = listOf("1/5")

        // When
        val actual = aWalledStrip("..#...", mover = A_PASSER).stripPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incorporeal monster passes an ally's space as difficult terrain`() {
        // Given: 10 feet into the goblin's square on 1, then 5 a square
        val expected = listOf("2/15", "3/20", "4/25", "5/30")

        // When
        val actual = aWalledStrip(".G....").stripPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amorphous monster squeezes between two walls that meet at a corner`() {
        // Given
        val expected = listOf("1,1/5/1,1")

        // When
        val actual = aWalledMap(".#", "#.", mover = A_SQUEEZER).mapPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster that neither squeezes nor passes walls is shut in by two walls that meet at a corner`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aWalledMap(".#", "#.", mover = A_PASSER).mapPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incorporeal monster cuts the corner of the walls it passes`() {
        // Given: 5 feet across the corner, where through either wall would cost 15
        val expected = listOf("1,1/5/1,1")

        // When
        val actual = aWalledMap(".#", "#.").mapPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amorphous monster passes no creature's space`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aWalledStrip(".F....", mover = A_SQUEEZER).stripPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incorporeal monster strong enough to jump walks through a wall rather than leap it`() {
        // Given: 10 feet of run-up to 2, 10 into the wall on 3, 5 to 4; a leap from 2 would land on 4 for 20
        val expected = listOf("1/5", "2/10", "4/25", "5/30")

        // When
        val actual = aWalledStrip("...#..", mover = A_STRONG_INCORPOREAL).stripPassesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incorporeal monster passes a tiny creature's space as difficult terrain`() {
        // Given: 10 feet into the Tiny monster's square on 1, then 5 a square
        val expected = listOf("2/15", "3/20", "4/25", "5/30")

        // When
        val actual = aWalledStrip(".T....").stripPassesOf()

        // Then
        assertEquals(expected, actual)
    }
}
