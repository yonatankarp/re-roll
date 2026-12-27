package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// Magic Missile in the wizard's threat: its three darts always strike, for 1d4 + 1 each (3.5 on average), whatever the
// goblins' Armor Class, while a slot is left for it; with none the wizard's best is what it rolls to hit with. The
// wizard pregen on 5,5, goblin warriors on 5,4 and 6,4, or one 115 feet off.

private fun theWizardFacing(wizard: Actor, vararg goblins: Pair<Actor, Square>): DndState =
    anArena(wizard to Square(5, 5), *goblins)

class ThreatDartsTest {
    @Test
    fun `with a slot left the wizard's threat is magic missile's three darts`() {
        // Given
        val fight = theWizardFacing(aWizard(1), aGoblin() to Square(5, 4))
        val expected = 10.5

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darts are not spread over a second goblin`() {
        // Given
        val fight = theWizardFacing(aWizard(1), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 4))
        val expected = 10.5

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darts count however far off the goblin is`() {
        // Given
        val fight = theWizardFacing(aWizard(1), aGoblin() to Square(5, 28))
        val expected = 10.5

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no slot left the wizard's threat falls to an attack`() {
        // Given
        val fight = theWizardFacing(aWizard(1, slotsSpent(1 to 2)), aGoblin() to Square(5, 4))
        val expected = 2.3625000000000003

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's fight on the roadside begins at the share its darts weigh`() {
        // Given
        val expected = 0.44755244755244755

        // When
        val actual = aRunAs(SRD_WIZARD).fighting(ROADSIDE_FIGHT, "start-0").combat?.partyShare?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's fight at the rearguard begins at the share its darts weigh`() {
        // Given
        val expected = 0.35804195804195804

        // When
        val actual = aRunAs(SRD_WIZARD).fighting(REARGUARD_FIGHT, "start-0").combat?.partyShare?.fraction

        // Then
        assertEquals(expected, actual)
    }
}
