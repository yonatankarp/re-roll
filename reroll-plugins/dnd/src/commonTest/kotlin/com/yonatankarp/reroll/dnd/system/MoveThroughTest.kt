package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// Moving through other creatures' spaces by a trait: a halfling's Halfling Nimbleness passes a creature of a larger size,
// and a stat block's passage any creature, each foe passed Difficult Terrain and no space stopped in. The oracles are the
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
}
