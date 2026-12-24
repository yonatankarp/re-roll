package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.turnPassed
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What Shield does once cast: the hit it turns deals nothing, and the wizard's Armor Class is 17 until its next turn
// starts. The wizard (Armor Class 12, 8 Hit Points) on 5,9 first in the order, a goblin warrior (scimitar +4) on 5,8.

private val PLAYER = ActorId.PLAYER

private fun theGoblinBeside(wizard: Actor = aWizard(1)): DndState = anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8))

/** The wizard already shielded this round, its Reaction spent on it. */
private fun theShieldedWizard() = aWizard(1).copy(effects = listOf(shieldFrom()), budget = REACTION_SPENT)

class ShieldWardTest {
    @Test
    fun `the turned hit rolls no damage and leaves the wizard unhurt`() {
        // Given
        val fight = theGoblinBeside()
        val expected = fight.actors.getValue(PLAYER).hp

        // When
        val actual = fight.played(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER), 10, answering = TAKING_THE_REACTION).state.actors.getValue(PLAYER).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shielded a hit of 17 lands against armor class 17`() {
        // Given
        val fight = theGoblinBeside(theShieldedWizard())
        val expected = listOf(reported(GOBLIN, SCIMITAR, 13, 17, PLAYER, 17, A_HIT))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 13).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shielded a roll of 16 misses`() {
        // Given
        val fight = theGoblinBeside(theShieldedWizard())
        val expected = listOf(reported(GOBLIN, SCIMITAR, 12, 16, PLAYER, 17, A_MISS))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shield ends as the wizard's next turn starts`() {
        // Given
        val fight = theGoblinBeside(theShieldedWizard()).atTurnOf(GOBLIN)
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.turnPassed().actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shield holds as the goblin's turn starts`() {
        // Given
        val fight = theGoblinBeside(theShieldedWizard())
        val expected = listOf(shieldFrom())

        // When
        val actual = fight.turnPassed().actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }
}
