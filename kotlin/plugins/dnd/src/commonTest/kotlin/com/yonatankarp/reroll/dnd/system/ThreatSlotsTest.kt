package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// A levelled spell counts toward a caster's threat only while it has a slot left for it. The cleric pregen at level 1
// (two level 1 slots; Guiding Bolt at +5 for 4d6, with Disadvantage beside a foe, or its mace at +3 for 1d6+1) on 5,5,
// a goblin warrior (Armor Class 15) beside it on 5,4.

private fun theClericBesideAGoblin(cleric: Actor): DndState = anArena(cleric to Square(5, 5), aGoblin() to Square(5, 4))

class ThreatSlotsTest {
    @Test
    fun `with its slots the cleric's threat is guiding bolt's`() {
        // Given
        val fight = theClericBesideAGoblin(aCleric(1))
        val expected = 4.446750000000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one slot of two spent guiding bolt still counts`() {
        // Given
        val fight = theClericBesideAGoblin(aCleric(1, slotsSpent(1 to 1)))
        val expected = 4.446750000000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both slots spent the cleric's threat is its mace's`() {
        // Given
        val fight = theClericBesideAGoblin(aCleric(1, slotsSpent(1 to 2)))
        val expected = 2.12625

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }
}
