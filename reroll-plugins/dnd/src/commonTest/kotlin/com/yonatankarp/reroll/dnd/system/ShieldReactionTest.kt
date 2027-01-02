package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// When the wizard casts Shield: an attack roll hitting it below its Armor Class and 5, no Critical Hit, while it has
// its Reaction and a slot, and is neither down nor Incapacitated. The player is offered it and takes it here; a
// companion casts it unasked. A goblin warrior's scimitar (+4) at the wizard (Armor Class 12) on 5,9 from 5,8; what the
// attack roll alone gives, then the Reaction taken.

private val PLAYER = ActorId.PLAYER

private fun theGoblinBeside(wizard: Actor = aWizard(1)): DndState = anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8))

private fun DndState.scimitarRolling(vararg faces: Int) = attackedTakingTheReaction(this, GOBLIN, SCIMITAR, PLAYER, *faces)

class ShieldReactionTest {
    @Test
    fun `a hit of 16, four above its armor class, is still turned`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(reported(GOBLIN, SCIMITAR, 12, 16, PLAYER, 12, A_HIT)) + shieldTaken()

        // When
        val actual = fight.scimitarRolling(12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit of 12, just its armor class, is turned`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(reported(GOBLIN, SCIMITAR, 8, 12, PLAYER, 12, A_HIT)) + shieldTaken()

        // When
        val actual = fight.scimitarRolling(8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit of 17, five above its armor class, is taken`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(reported(GOBLIN, SCIMITAR, 13, 17, PLAYER, 12, A_HIT))

        // When
        val actual = fight.scimitarRolling(13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit is taken`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(reported(GOBLIN, SCIMITAR, 20, 24, PLAYER, 12, A_CRITICAL_HIT))

        // When
        val actual = fight.scimitarRolling(20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit from a goblin worn out to 16 is taken all the same`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 9), aGoblin(exhaustion = 4) to Square(5, 8))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 20, 16, PLAYER, 12, A_CRITICAL_HIT))

        // When
        val actual = fight.scimitarRolling(20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its reaction spent the hit is taken`() {
        // Given
        val fight = theGoblinBeside(aWizard(1).copy(budget = REACTION_SPENT))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT))

        // When
        val actual = fight.scimitarRolling(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `kept from taking reactions, the hit is taken`() {
        // Given
        val fight = theGoblinBeside(aWizard(1).takingNoReactions())
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT))

        // When
        val actual = fight.scimitarRolling(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its slots spent the hit is taken`() {
        // Given
        val fight = theGoblinBeside(aWizard(1, slotsSpent(1 to 2)))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT))

        // When
        val actual = fight.scimitarRolling(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated wizard takes the hit`() {
        // Given
        val fight = theGoblinBeside(aWizard(1).copy(effects = listOf(given(Condition.Incapacitated, GOBLIN))))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT))

        // When
        val actual = fight.scimitarRolling(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard that spent a slot on its own turn may still cast it`() {
        // Given
        val fight = theGoblinBeside(aWizard(1, slotsSpent(1 to 1)).copy(usedThisTurn = listOf(Actor.TurnMark.of("slotSpent"))))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT)) + shieldTaken()

        // When
        val actual = fight.scimitarRolling(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard with its level 1 slots spent casts it with a level 2 slot`() {
        // Given
        val fight = theGoblinBeside(aWizard(3, slotsSpent(1 to 4)))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT)) + shieldTaken(slot = 2)

        // When
        val actual = fight.scimitarRolling(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under mage armor a hit of 17 against 15 is turned`() {
        // Given
        val fight = theGoblinBeside(aWizard(1).copy(effects = listOf(mageArmorFrom())))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 13, 17, PLAYER, 15, A_HIT)) + shieldTaken()

        // When
        val actual = fight.scimitarRolling(13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden wizard casting it stays hidden`() {
        // Given
        val fight = theGoblinBeside(aWizard(1).copy(effects = hiding(PLAYER)))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT, setAside = 10)) + shieldTaken()

        // When
        val actual = fight.scimitarRolling(10, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard companion casts it as the player does`() {
        // Given
        val fight = anArena(
            aCompanion(pregen = SRD_WIZARD, build = aWizard(1).build) to Square(5, 9), aGoblin() to Square(5, 8),
            thePlayer(SRD_FIGHTER) to Square(20, 20),
        )
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, ALLY, 12, A_HIT)) + shieldTaken(ALLY)

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 10).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shortbow's hit from 40 feet is turned`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 9), aGoblin() to Square(5, 1))
        val expected = listOf(reported(GOBLIN, GOBLIN_SHORTBOW, 10, 14, PLAYER, 12, A_HIT)) + shieldTaken()

        // When
        val actual = attackedTakingTheReaction(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shortbow's hit of 18 past half cover, below its armor class 14 and 5, is turned`() {
        // Given
        val halfCover = terrainOf(List(30) { ".".repeat(30) }.marked('h', Square(5, 8)))
        val fight = anArena(aWizard(1) to Square(5, 9), aGoblin() to Square(5, 1), terrain = halfCover)
        val expected = listOf(reported(GOBLIN, GOBLIN_SHORTBOW, 14, 18, PLAYER, 14, A_HIT)) + shieldTaken()

        // When
        val actual = attackedTakingTheReaction(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at a downed ally that goes to the wizard instead is turned`() {
        // Given
        val fight = anArena(
            aWizard(1) to Square(5, 9), aGoblin() to Square(5, 8), aCompanion(pregen = SRD_FIGHTER, hp = 0) to Square(6, 8),
        ).onTurnOf(GOBLIN)
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT)) + shieldTaken()

        // When
        val actual = attackedTakingTheReaction(fight, GOBLIN, SCIMITAR, ALLY, 10)

        // Then
        assertEquals(expected, actual)
    }
}
